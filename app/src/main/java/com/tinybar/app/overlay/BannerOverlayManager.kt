package com.tinybar.app.overlay

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Context
import android.graphics.Color
import android.graphics.Outline
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewOutlineProvider
import android.view.WindowInsets
import android.view.WindowManager
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.tinybar.app.data.TinyBarNotification
import com.tinybar.app.data.TinyBarSettings
import kotlin.math.abs

class BannerOverlayManager private constructor(context: Context) {

    private val appContext: Context = context.applicationContext
    private val windowManager: WindowManager =
        appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler: Handler = Handler(Looper.getMainLooper())
    private val density: Float = appContext.resources.displayMetrics.density
    private val touchSlop: Int = ViewConfiguration.get(appContext).scaledTouchSlop

    private val queue: ArrayDeque<QueuedBanner> = ArrayDeque()

    private var rootView: LinearLayout? = null
    private var contentRow: LinearLayout? = null
    private var iconView: ImageView? = null
    private var scrollView: NonTouchHorizontalScrollView? = null
    private var messageTextView: TextView? = null
    private var activeNotification: TinyBarNotification? = null
    private var activeSettings: TinyBarSettings? = null

    private var isShowing: Boolean = false
    private var isDismissing: Boolean = false
    private var currentCutoutTop: Int = 0
    private var currentCutoutLeft: Int = 0
    private var currentCutoutRight: Int = 0

    private var slideAnimator: ValueAnimator? = null
    private var scrollAnimator: ValueAnimator? = null
    private var startScrollRunnable: Runnable? = null
    private var dismissRunnable: Runnable? = null

    private data class QueuedBanner(
        val notification: TinyBarNotification,
        val settings: TinyBarSettings
    )

    fun show(notification: TinyBarNotification, settings: TinyBarSettings) {
        mainHandler.post {
            if (!Settings.canDrawOverlays(appContext)) {
                queue.clear()
                removeOverlayNow()
                return@post
            }

            if (notification.isPreview) {
                queue.clear()
                presentBanner(notification, settings)
                return@post
            }

            if (isShowing && !isDismissing) {
                if (activeNotification?.key == notification.key) {
                    presentBanner(notification, settings)
                    return@post
                }
                if (queue.size >= MAX_QUEUE_SIZE) {
                    queue.removeFirst()
                }
                queue.addLast(QueuedBanner(notification, settings))
                return@post
            }

            presentBanner(notification, settings)
        }
    }

    fun dismiss() {
        mainHandler.post {
            dismissCurrent(animateOut = true, advanceQueue = true)
        }
    }

    private fun presentBanner(notification: TinyBarNotification, settings: TinyBarSettings) {
        cancelScheduledWork()
        activeNotification = notification
        activeSettings = settings
        isDismissing = false

        val wasShowing = isShowing && rootView?.windowToken != null
        val root = ensureOverlayView()
        bindBannerContent(notification, settings)
        applyCutoutAndSize(root, settings)

        if (!wasShowing) {
            try {
                windowManager.addView(root, createLayoutParams())
                isShowing = true
            } catch (_: Exception) {
                isShowing = false
                removeOverlayNow()
                return
            }
            root.alpha = 1f
            root.post {
                val measuredHeight = root.height.takeIf { it > 0 }
                    ?: (dpToPx(settings.bannerHeightDp) + currentCutoutTop)
                val offset = -measuredHeight.toFloat()
                root.translationY = offset
                slideAnimator = ValueAnimator.ofFloat(offset, 0f).apply {
                    duration = SLIDE_IN_MS
                    interpolator = DecelerateInterpolator()
                    addUpdateListener { anim ->
                        root.translationY = anim.animatedValue as Float
                    }
                    start()
                }
                scheduleScrollingAndDismiss(notification, settings)
            }
        } else {
            root.translationY = 0f
            root.alpha = 1f
            try {
                windowManager.updateViewLayout(root, createLayoutParams())
            } catch (_: Exception) {
                // Ignore if window is transiently invalid
            }
            root.post {
                scheduleScrollingAndDismiss(notification, settings)
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun ensureOverlayView(): LinearLayout {
        rootView?.let { return it }

        val root = LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(BANNER_BG_COLOR)
            elevation = dpToPx(6).toFloat()
            isClickable = true
            isFocusable = false
        }

        val row = LinearLayout(appContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = false
            isFocusable = false
        }

        val icon = ImageView(appContext).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            clipToOutline = true
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    val corner = dpToPx(5).toFloat()
                    outline.setRoundRect(0, 0, view.width, view.height, corner)
                }
            }
        }

        val hScroll = NonTouchHorizontalScrollView(appContext).apply {
            isHorizontalScrollBarEnabled = false
            isVerticalScrollBarEnabled = false
            isHorizontalFadingEdgeEnabled = true
            setFadingEdgeLength(dpToPx(16))
            overScrollMode = View.OVER_SCROLL_NEVER
            isFillViewport = false
            isFocusable = false
            isFocusableInTouchMode = false
        }

        val tv = TextView(appContext).apply {
            maxLines = 1
            isSingleLine = true
            ellipsize = null
            setTextColor(TEXT_COLOR_PRIMARY)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            includeFontPadding = false
            gravity = Gravity.CENTER_VERTICAL
            isFocusable = false
            isClickable = false
        }

        hScroll.addView(
            tv,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
                Gravity.CENTER_VERTICAL
            )
        )

        val iconSize = dpToPx(24)
        row.addView(
            icon,
            LinearLayout.LayoutParams(iconSize, iconSize).apply {
                marginEnd = dpToPx(8)
            }
        )
        row.addView(
            hScroll,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
        )

        val divider = View(appContext).apply {
            setBackgroundColor(DIVIDER_COLOR)
        }

        root.addView(
            row,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dpToPx(32)
            )
        )
        root.addView(
            divider,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                maxOf(1, (0.5f * density).toInt())
            )
        )

        root.setOnApplyWindowInsetsListener { _, insets ->
            updateCutoutInsets(insets)
            activeSettings?.let { applyCutoutAndSize(root, it) }
            insets
        }

        attachTouchHandler(root)

        rootView = root
        contentRow = row
        iconView = icon
        scrollView = hScroll
        messageTextView = tv
        return root
    }

    private fun bindBannerContent(notification: TinyBarNotification, settings: TinyBarSettings) {
        val icon = iconView ?: return
        val tv = messageTextView ?: return
        val hScroll = scrollView ?: return

        val shouldShowIcon = settings.showAppIcon && notification.appIcon != null
        icon.visibility = if (shouldShowIcon) View.VISIBLE else View.GONE
        if (shouldShowIcon) {
            icon.setImageDrawable(notification.appIcon)
            val iconSizePx = dpToPx((settings.bannerHeightDp - 8).coerceIn(14, 34))
            val iconLp = icon.layoutParams as LinearLayout.LayoutParams
            if (iconLp.width != iconSizePx || iconLp.height != iconSizePx) {
                iconLp.width = iconSizePx
                iconLp.height = iconSizePx
                icon.layoutParams = iconLp
            }
            icon.invalidateOutline()
        }

        val textSizeSp = (settings.bannerHeightDp * 0.42f).coerceIn(11f, 16f)
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeSp)

        val formattedText = buildDisplayText(notification, settings.showTitle)
        tv.text = formattedText
        hScroll.scrollTo(0, 0)
    }

    private fun buildDisplayText(
        notification: TinyBarNotification,
        showTitle: Boolean
    ): CharSequence {
        val title = notification.title.trim()
        val body = notification.text.trim()

        if (!showTitle) {
            return body.ifEmpty { title }
        }

        if (title.isEmpty()) return body
        if (body.isEmpty()) {
            return SpannableStringBuilder(title).apply {
                setSpan(StyleSpan(Typeface.BOLD), 0, title.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }

        val separator = "  ·  "
        return SpannableStringBuilder().apply {
            append(title)
            setSpan(StyleSpan(Typeface.BOLD), 0, title.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(
                ForegroundColorSpan(TEXT_COLOR_TITLE),
                0,
                title.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            val sepStart = length
            append(separator)
            setSpan(
                ForegroundColorSpan(TEXT_COLOR_SEPARATOR),
                sepStart,
                length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            val bodyStart = length
            append(body)
            setSpan(
                ForegroundColorSpan(TEXT_COLOR_PRIMARY),
                bodyStart,
                length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
    }

    private fun scheduleScrollingAndDismiss(
        notification: TinyBarNotification,
        settings: TinyBarSettings
    ) {
        val hScroll = scrollView ?: return
        val tv = messageTextView ?: return

        // Guard against stale callbacks if another notification replaced this one
        if (activeNotification?.key != notification.key) return

        val viewportWidth = hScroll.width
        val textContent = tv.text?.toString().orEmpty()
        val measuredTextWidth = tv.paint.measureText(textContent)

        val overflowPx = (measuredTextWidth - viewportWidth).toInt()
        val shortDurationMs = (settings.shortDurationSec * 1000f).toLong().coerceAtLeast(1000L)

        if (viewportWidth <= 0 || overflowPx <= dpToPx(2)) {
            val runnable = Runnable { dismissCurrent(animateOut = true, advanceQueue = true) }
            dismissRunnable = runnable
            mainHandler.postDelayed(runnable, shortDurationMs)
            return
        }

        val longDurationMs = (settings.longDurationSec * 1000f).toLong().coerceAtLeast(2000L)
        val startPauseMs = START_PAUSE_MS.coerceAtMost(longDurationMs / 4L)
        val scrollTargetPx = overflowPx + dpToPx(6)
        val speedPxPerSec = (settings.scrollSpeedDpPerSec * density).coerceAtLeast(10f)
        val scrollDurationMs = ((scrollTargetPx / speedPxPerSec) * 1000f)
            .toLong()
            .coerceAtLeast(350L)

        // Hold cleanly at end if scrolling finishes early; otherwise cap at longDurationMs.
        val dismissTargetMs = longDurationMs

        val startRunnable = Runnable {
            if (activeNotification?.key != notification.key || !isShowing || isDismissing) {
                return@Runnable
            }
            scrollAnimator = ValueAnimator.ofInt(0, scrollTargetPx).apply {
                duration = scrollDurationMs
                interpolator = LinearInterpolator()
                addUpdateListener { anim ->
                    hScroll.scrollTo(anim.animatedValue as Int, 0)
                }
                start()
            }
        }
        startScrollRunnable = startRunnable
        mainHandler.postDelayed(startRunnable, startPauseMs)

        val endRunnable = Runnable {
            dismissCurrent(animateOut = true, advanceQueue = true)
        }
        dismissRunnable = endRunnable
        mainHandler.postDelayed(endRunnable, dismissTargetMs)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachTouchHandler(root: LinearLayout) {
        var downX = 0f
        var downY = 0f
        var downTime = 0L
        var isDraggingUp = false

        root.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    downTime = event.eventTime
                    isDraggingUp = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val deltaY = event.rawY - downY
                    if (deltaY < -touchSlop) {
                        isDraggingUp = true
                    }
                    if (isDraggingUp) {
                        view.translationY = deltaY.coerceAtMost(0f)
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    val deltaX = event.rawX - downX
                    val deltaY = event.rawY - downY
                    val elapsedMs = (event.eventTime - downTime).coerceAtLeast(1L)
                    val isQuickFlingUp = deltaY < -touchSlop && elapsedMs < 240L

                    when {
                        deltaY <= -dpToPx(DISMISS_DRAG_DP) || isQuickFlingUp -> {
                            dismissCurrent(animateOut = true, advanceQueue = true)
                        }

                        !isDraggingUp && abs(deltaX) < touchSlop && abs(deltaY) < touchSlop -> {
                            handleBannerTap()
                        }

                        else -> {
                            view.animate()
                                .translationY(0f)
                                .setDuration(140L)
                                .setInterpolator(DecelerateInterpolator())
                                .start()
                        }
                    }
                    true
                }

                MotionEvent.ACTION_CANCEL -> {
                    view.animate()
                        .translationY(0f)
                        .setDuration(140L)
                        .setInterpolator(DecelerateInterpolator())
                        .start()
                    true
                }

                else -> false
            }
        }
    }

    private fun handleBannerTap() {
        val intent = activeNotification?.contentIntent
        if (intent != null) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val options = ActivityOptions.makeBasic()
                        .setPendingIntentBackgroundActivityStartMode(
                            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                        )
                    intent.send(appContext, 0, null, null, null, null, options.toBundle())
                } else {
                    intent.send()
                }
            } catch (_: PendingIntent.CanceledException) {
                // PendingIntent was cancelled by source app
            } catch (_: Exception) {
                // Ignore launch failure from restricted background states
            }
        }
        dismissCurrent(animateOut = true, advanceQueue = true)
    }

    private fun dismissCurrent(animateOut: Boolean, advanceQueue: Boolean) {
        if (!isShowing || isDismissing) return
        val root = rootView ?: return

        cancelScheduledWork()
        isDismissing = true

        if (!animateOut) {
            removeOverlayNow()
            if (advanceQueue) showNextQueuedIfAny()
            return
        }

        val currentY = root.translationY
        val targetY = -maxOf(root.height, dpToPx(activeSettings?.bannerHeightDp ?: 32) + currentCutoutTop).toFloat()

        slideAnimator = ValueAnimator.ofFloat(currentY, targetY).apply {
            duration = SLIDE_OUT_MS
            interpolator = AccelerateInterpolator()
            addUpdateListener { anim ->
                root.translationY = anim.animatedValue as Float
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    removeOverlayNow()
                    if (advanceQueue) {
                        showNextQueuedIfAny()
                    }
                }
            })
            start()
        }
    }

    private fun showNextQueuedIfAny() {
        val next = queue.removeFirstOrNull() ?: return
        presentBanner(next.notification, next.settings)
    }

    private fun cancelScheduledWork() {
        startScrollRunnable?.let { mainHandler.removeCallbacks(it) }
        startScrollRunnable = null
        dismissRunnable?.let { mainHandler.removeCallbacks(it) }
        dismissRunnable = null
        scrollAnimator?.cancel()
        scrollAnimator = null
        slideAnimator?.cancel()
        slideAnimator = null
    }

    private fun removeOverlayNow() {
        cancelScheduledWork()
        val view = rootView
        if (view != null && isShowing) {
            try {
                windowManager.removeViewImmediate(view)
            } catch (_: Exception) {
                try {
                    windowManager.removeView(view)
                } catch (_: Exception) {
                    // Already removed
                }
            }
        }
        isShowing = false
        isDismissing = false
        activeNotification = null
    }

    private fun applyCutoutAndSize(root: LinearLayout, settings: TinyBarSettings) {
        readInitialCutoutInsets()

        val row = contentRow ?: return
        val heightPx = dpToPx(settings.bannerHeightDp)
        val baseHorizPad = dpToPx(12)

        root.setPadding(0, currentCutoutTop, 0, 0)
        row.setPadding(
            baseHorizPad + currentCutoutLeft,
            0,
            baseHorizPad + currentCutoutRight,
            0
        )

        val rowLp = row.layoutParams
        if (rowLp.height != heightPx) {
            rowLp.height = heightPx
            row.layoutParams = rowLp
        }
    }

    private fun readInitialCutoutInsets() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics = windowManager.currentWindowMetrics
            updateCutoutInsets(metrics.windowInsets)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            rootView?.rootWindowInsets?.let { updateCutoutInsets(it) }
        }
    }

    private fun updateCutoutInsets(insets: WindowInsets) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val cutout = insets.displayCutout
            currentCutoutTop = cutout?.safeInsetTop ?: 0
            currentCutoutLeft = cutout?.safeInsetLeft ?: 0
            currentCutoutRight = cutout?.safeInsetRight ?: 0
        } else {
            currentCutoutTop = 0
            currentCutoutLeft = 0
            currentCutoutRight = 0
        }
    }

    private fun createLayoutParams(): WindowManager.LayoutParams {
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN

        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = 0
            y = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    private fun dpToPx(dp: Int): Int = (dp * density + 0.5f).toInt()

    private class NonTouchHorizontalScrollView(context: Context) : HorizontalScrollView(context) {
        override fun onInterceptTouchEvent(ev: MotionEvent?): Boolean = false

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(ev: MotionEvent?): Boolean = false
    }

    companion object {
        private const val BANNER_BG_COLOR = 0xEB0B0D12.toInt()
        private const val DIVIDER_COLOR = 0x26FFFFFF
        private const val TEXT_COLOR_PRIMARY = 0xFFF4F6FB.toInt()
        private const val TEXT_COLOR_TITLE = Color.WHITE
        private const val TEXT_COLOR_SEPARATOR = 0xFF8C95A8.toInt()

        private const val SLIDE_IN_MS = 220L
        private const val SLIDE_OUT_MS = 190L
        private const val START_PAUSE_MS = 1000L
        private const val DISMISS_DRAG_DP = 16
        private const val MAX_QUEUE_SIZE = 5

        @Volatile
        private var instance: BannerOverlayManager? = null

        fun getInstance(context: Context): BannerOverlayManager {
            return instance ?: synchronized(this) {
                instance ?: BannerOverlayManager(context).also { instance = it }
            }
        }
    }
}
