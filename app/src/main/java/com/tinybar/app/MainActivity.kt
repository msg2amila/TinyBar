package com.tinybar.app

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tinybar.app.data.TinyBarNotification
import com.tinybar.app.data.TinyBarPreferences
import com.tinybar.app.data.TinyBarSettings
import com.tinybar.app.overlay.BannerOverlayManager
import com.tinybar.app.service.TinyBarListenerService
import com.tinybar.app.ui.theme.TinyBarAccent
import com.tinybar.app.ui.theme.TinyBarAccentContainer
import com.tinybar.app.ui.theme.TinyBarBackground
import com.tinybar.app.ui.theme.TinyBarOutline
import com.tinybar.app.ui.theme.TinyBarSuccess
import com.tinybar.app.ui.theme.TinyBarSuccessContainer
import com.tinybar.app.ui.theme.TinyBarSurface
import com.tinybar.app.ui.theme.TinyBarSurfaceElevated
import com.tinybar.app.ui.theme.TinyBarTextPrimary
import com.tinybar.app.ui.theme.TinyBarTextSecondary
import com.tinybar.app.ui.theme.TinyBarTheme
import com.tinybar.app.ui.theme.TinyBarWarning
import com.tinybar.app.ui.theme.TinyBarWarningContainer
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        val preferences = TinyBarPreferences(this)
        val overlayManager = BannerOverlayManager.getInstance(this)

        setContent {
            TinyBarTheme {
                TinyBarSettingsScreen(
                    preferences = preferences,
                    onShowPreview = { settings, isLong ->
                        triggerPreview(overlayManager, settings, isLong)
                    },
                    onOpenNotificationAccess = { openNotificationAccessSettings() },
                    onOpenOverlayPermission = { openOverlaySettings() },
                    onOpenAppInfo = { openAppInfoSettings() }
                )
            }
        }
    }

    private fun triggerPreview(
        overlayManager: BannerOverlayManager,
        settings: TinyBarSettings,
        isLong: Boolean
    ) {
        val previewIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            this,
            if (isLong) 1001 else 1002,
            previewIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val previewNotification = TinyBarNotification(
            key = if (isLong) "tinybar_preview_long" else "tinybar_preview_short",
            packageName = packageName,
            appIcon = ContextCompat.getDrawable(this, R.mipmap.ic_launcher),
            title = if (isLong) "TinyBar Preview" else "TinyBar",
            text = if (isLong) {
                "Hey! This is a live TinyBar scrolling preview tailored for Galaxy S25 Ultra. " +
                    "Tap to reopen TinyBar or swipe up right now to dismiss immediately."
            } else {
                "Short notification preview · Tap or swipe up"
            },
            contentIntent = contentIntent,
            isPreview = true
        )

        overlayManager.show(previewNotification, settings)
    }

    private fun openNotificationAccessSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    private fun openOverlaySettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    private fun openAppInfoSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:$packageName")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }
}

@Composable
private fun TinyBarSettingsScreen(
    preferences: TinyBarPreferences,
    onShowPreview: (TinyBarSettings, Boolean) -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenOverlayPermission: () -> Unit,
    onOpenAppInfo: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var hasNotificationAccess by remember { mutableStateOf(isNotificationListenerEnabled(context)) }
    var hasOverlayPermission by remember { mutableStateOf(Settings.canDrawOverlays(context)) }

    var isEnabled by remember { mutableStateOf(preferences.isEnabled) }
    var showAppIcon by remember { mutableStateOf(preferences.showAppIcon) }
    var showTitle by remember { mutableStateOf(preferences.showTitle) }
    var bannerHeightDp by remember { mutableIntStateOf(preferences.bannerHeightDp) }
    var scrollSpeed by remember { mutableFloatStateOf(preferences.scrollSpeedDpPerSec) }
    var shortDurationSec by remember { mutableFloatStateOf(preferences.shortDurationSec) }
    var longDurationSec by remember { mutableFloatStateOf(preferences.longDurationSec) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationAccess = isNotificationListenerEnabled(context)
                hasOverlayPermission = Settings.canDrawOverlays(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val currentSettings = TinyBarSettings(
        isEnabled = isEnabled,
        showAppIcon = showAppIcon,
        showTitle = showTitle,
        bannerHeightDp = bannerHeightDp,
        scrollSpeedDpPerSec = scrollSpeed,
        shortDurationSec = shortDurationSec,
        longDurationSec = longDurationSec
    )

    val allPermissionsGranted = hasNotificationAccess && hasOverlayPermission

    Scaffold(
        containerColor = TinyBarBackground,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            HeaderBanner(
                isReady = allPermissionsGranted,
                isEnabled = isEnabled
            )

            // Permissions card
            SectionCard(title = stringResource(R.string.section_permissions)) {
                PermissionRow(
                    iconRes = R.drawable.ic_notification_access,
                    title = stringResource(R.string.perm_notification_title),
                    subtitle = if (hasNotificationAccess) {
                        stringResource(R.string.perm_notification_granted)
                    } else {
                        stringResource(R.string.perm_notification_needed)
                    },
                    granted = hasNotificationAccess,
                    onClick = onOpenNotificationAccess
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = TinyBarOutline
                )

                PermissionRow(
                    iconRes = R.drawable.ic_overlay,
                    title = stringResource(R.string.perm_overlay_title),
                    subtitle = if (hasOverlayPermission) {
                        stringResource(R.string.perm_overlay_granted)
                    } else {
                        stringResource(R.string.perm_overlay_needed)
                    },
                    granted = hasOverlayPermission,
                    onClick = onOpenOverlayPermission
                )

                if (!hasNotificationAccess) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = TinyBarSurfaceElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, TinyBarOutline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.restricted_settings_hint),
                                color = TinyBarTextSecondary,
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = onOpenAppInfo,
                                border = BorderStroke(1.dp, TinyBarOutline),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                    horizontal = 10.dp,
                                    vertical = 4.dp
                                ),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.app_info),
                                    color = TinyBarAccent,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Live Preview Card
            SectionCard(title = stringResource(R.string.section_preview)) {
                MiniTickerMockup(
                    bannerHeightDp = bannerHeightDp,
                    showAppIcon = showAppIcon,
                    showTitle = showTitle
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (!Settings.canDrawOverlays(context)) {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(
                                        context.getString(R.string.overlay_required_snackbar)
                                    )
                                }
                                onOpenOverlayPermission()
                            } else {
                                onShowPreview(currentSettings, true)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TinyBarAccent,
                            contentColor = Color(0xFF001E2E)
                        )
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_play),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.test_banner),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (!Settings.canDrawOverlays(context)) {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(
                                        context.getString(R.string.overlay_required_snackbar)
                                    )
                                }
                                onOpenOverlayPermission()
                            } else {
                                onShowPreview(currentSettings, false)
                            }
                        },
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, TinyBarOutline)
                    ) {
                        Text(
                            text = stringResource(R.string.short_preview),
                            color = TinyBarTextPrimary,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.5.sp
                        )
                    }
                }
            }

            // Behavior toggles
            SectionCard(title = stringResource(R.string.section_behavior)) {
                ToggleRow(
                    title = stringResource(R.string.toggle_master_enable),
                    subtitle = stringResource(R.string.toggle_master_enable_desc),
                    checked = isEnabled,
                    onCheckedChange = {
                        isEnabled = it
                        preferences.isEnabled = it
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = TinyBarOutline
                )
                ToggleRow(
                    title = stringResource(R.string.toggle_show_icon),
                    subtitle = stringResource(R.string.toggle_show_icon_desc),
                    checked = showAppIcon,
                    onCheckedChange = {
                        showAppIcon = it
                        preferences.showAppIcon = it
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = TinyBarOutline
                )
                ToggleRow(
                    title = stringResource(R.string.toggle_show_title),
                    subtitle = stringResource(R.string.toggle_show_title_desc),
                    checked = showTitle,
                    onCheckedChange = {
                        showTitle = it
                        preferences.showTitle = it
                    }
                )
            }

            // Sizing & timing sliders
            SectionCard(title = stringResource(R.string.section_appearance_timing)) {
                SliderRow(
                    title = stringResource(R.string.slider_banner_height),
                    subtitle = stringResource(R.string.slider_banner_height_desc),
                    valueText = "$bannerHeightDp dp",
                    value = bannerHeightDp.toFloat(),
                    valueRange = TinyBarPreferences.MIN_BANNER_HEIGHT_DP.toFloat()..
                        TinyBarPreferences.MAX_BANNER_HEIGHT_DP.toFloat(),
                    steps = (TinyBarPreferences.MAX_BANNER_HEIGHT_DP -
                        TinyBarPreferences.MIN_BANNER_HEIGHT_DP) - 1,
                    onValueChange = {
                        val snapped = it.roundToInt()
                        bannerHeightDp = snapped
                        preferences.bannerHeightDp = snapped
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 10.dp),
                    color = TinyBarOutline
                )
                SliderRow(
                    title = stringResource(R.string.slider_scroll_speed),
                    subtitle = stringResource(R.string.slider_scroll_speed_desc),
                    valueText = "${scrollSpeed.roundToInt()} dp/s",
                    value = scrollSpeed,
                    valueRange = TinyBarPreferences.MIN_SCROLL_SPEED..
                        TinyBarPreferences.MAX_SCROLL_SPEED,
                    steps = 0,
                    onValueChange = {
                        val snapped = (it / 5f).roundToInt() * 5f
                        scrollSpeed = snapped
                        preferences.scrollSpeedDpPerSec = snapped
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 10.dp),
                    color = TinyBarOutline
                )
                SliderRow(
                    title = stringResource(R.string.slider_short_duration),
                    subtitle = stringResource(R.string.slider_short_duration_desc),
                    valueText = String.format(Locale.US, "%.1f s", shortDurationSec),
                    value = shortDurationSec,
                    valueRange = TinyBarPreferences.MIN_SHORT_DURATION_SEC..
                        TinyBarPreferences.MAX_SHORT_DURATION_SEC,
                    steps = 0,
                    onValueChange = {
                        val snapped = (it * 2f).roundToInt() / 2f
                        shortDurationSec = snapped
                        preferences.shortDurationSec = snapped
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 10.dp),
                    color = TinyBarOutline
                )
                SliderRow(
                    title = stringResource(R.string.slider_long_duration),
                    subtitle = stringResource(R.string.slider_long_duration_desc),
                    valueText = String.format(Locale.US, "%.1f s", longDurationSec),
                    value = longDurationSec,
                    valueRange = TinyBarPreferences.MIN_LONG_DURATION_SEC..
                        TinyBarPreferences.MAX_LONG_DURATION_SEC,
                    steps = 0,
                    onValueChange = {
                        val snapped = (it * 2f).roundToInt() / 2f
                        longDurationSec = snapped
                        preferences.longDurationSec = snapped
                    }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.footer_tip),
                color = TinyBarTextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun HeaderBanner(isReady: Boolean, isEnabled: Boolean) {
    val active = isReady && isEnabled
    val statusText = when {
        !isReady -> stringResource(R.string.status_setup_needed)
        !isEnabled -> stringResource(R.string.status_paused)
        else -> stringResource(R.string.status_active)
    }
    val statusBg by animateColorAsState(
        targetValue = when {
            active -> TinyBarSuccessContainer
            !isReady -> TinyBarWarningContainer
            else -> TinyBarSurfaceElevated
        },
        label = "status_bg"
    )
    val statusColor by animateColorAsState(
        targetValue = when {
            active -> TinyBarSuccess
            !isReady -> TinyBarWarning
            else -> TinyBarTextSecondary
        },
        label = "status_fg"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = TinyBarTextPrimary,
                letterSpacing = (-0.5).sp
            )
            Text(
                text = stringResource(R.string.app_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = TinyBarTextSecondary
            )
        }

        Surface(
            color = statusBg,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = statusText,
                    color = statusColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        color = TinyBarSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, TinyBarOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title.uppercase(Locale.US),
                color = TinyBarAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.9.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun PermissionRow(
    iconRes: Int,
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    val badgeBg = if (granted) TinyBarSuccessContainer else TinyBarWarningContainer
    val badgeFg = if (granted) TinyBarSuccess else TinyBarWarning

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(badgeBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = if (granted) R.drawable.ic_check else iconRes),
                contentDescription = null,
                tint = badgeFg,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TinyBarTextPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = if (granted) TinyBarSuccess else TinyBarTextSecondary,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        if (granted) {
            OutlinedButton(
                onClick = onClick,
                border = BorderStroke(1.dp, TinyBarOutline),
                shape = RoundedCornerShape(10.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = 12.dp,
                    vertical = 6.dp
                ),
                modifier = Modifier.height(34.dp)
            ) {
                Text(
                    text = stringResource(R.string.manage),
                    color = TinyBarTextSecondary,
                    fontSize = 12.5.sp
                )
            }
        } else {
            Button(
                onClick = onClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TinyBarAccentContainer,
                    contentColor = TinyBarAccent
                ),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = 14.dp,
                    vertical = 6.dp
                ),
                modifier = Modifier.height(34.dp)
            ) {
                Text(
                    text = stringResource(R.string.grant),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun MiniTickerMockup(
    bannerHeightDp: Int,
    showAppIcon: Boolean,
    showTitle: Boolean
) {
    val iconSize = (bannerHeightDp - 8).coerceIn(14, 34).dp
    val textSize = (bannerHeightDp * 0.42f).coerceIn(11f, 16f).sp

    Surface(
        color = Color(0xFF06070A),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, TinyBarOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Subtle simulated camera punch-hole cutout bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .background(Color(0xFF0B0D12)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF000000))
                )
            }

            // Scaled ticker preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(bannerHeightDp.dp)
                    .background(Color(0xEB0B0D12))
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showAppIcon) {
                    Box(
                        modifier = Modifier
                            .size(iconSize)
                            .clip(RoundedCornerShape(4.dp))
                            .background(TinyBarAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "T",
                            color = Color(0xFF001E2E),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = (iconSize.value * 0.56f).sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = if (showTitle) {
                        "Messages  ·  Meeting moved to 3:30 PM at the studio..."
                    } else {
                        "Meeting moved to 3:30 PM at the studio..."
                    },
                    color = Color(0xFFF4F6FB),
                    fontSize = textSize,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color(0x26FFFFFF))
            )
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TinyBarTextPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = TinyBarTextSecondary,
                fontSize = 12.sp
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF001E2E),
                checkedTrackColor = TinyBarAccent,
                uncheckedThumbColor = TinyBarTextSecondary,
                uncheckedTrackColor = TinyBarSurfaceElevated,
                uncheckedBorderColor = TinyBarOutline
            )
        )
    }
}

@Composable
private fun SliderRow(
    title: String,
    subtitle: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = TinyBarTextPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = subtitle,
                    color = TinyBarTextSecondary,
                    fontSize = 11.5.sp
                )
            }
            Surface(
                color = TinyBarAccentContainer,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = valueText,
                    color = TinyBarAccent,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = TinyBarAccent,
                activeTrackColor = TinyBarAccent,
                inactiveTrackColor = TinyBarOutline
            )
        )
    }
}

private fun isNotificationListenerEnabled(context: Context): Boolean {
    val flat = Settings.Secure.getString(
        context.contentResolver,
        "enabled_notification_listeners"
    ) ?: return false
    val expected = ComponentName(context, TinyBarListenerService::class.java)
    return flat.split(":").any { entry ->
        val component = ComponentName.unflattenFromString(entry)
        component == expected
    }
}
