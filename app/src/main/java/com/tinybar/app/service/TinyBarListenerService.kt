package com.tinybar.app.service

import android.app.Notification
import android.content.ComponentName
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.tinybar.app.data.TinyBarNotification
import com.tinybar.app.data.TinyBarPreferences
import com.tinybar.app.overlay.BannerOverlayManager

class TinyBarListenerService : NotificationListenerService() {

    private lateinit var preferences: TinyBarPreferences
    private lateinit var overlayManager: BannerOverlayManager

    override fun onCreate() {
        super.onCreate()
        preferences = TinyBarPreferences(this)
        overlayManager = BannerOverlayManager.getInstance(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName == packageName) return

        val settings = preferences.snapshot()
        if (!settings.isEnabled) return
        if (!Settings.canDrawOverlays(this)) return

        val notification = sbn.notification ?: return
        if (sbn.isOngoing) return

        val flags = notification.flags
        if ((flags and Notification.FLAG_ONGOING_EVENT) != 0) return
        if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)
            ?.toString()
            ?.flattenWhitespace()
            .orEmpty()

        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?.toString()
            ?.flattenWhitespace()
            .orEmpty()

        val regularText = extras.getCharSequence(Notification.EXTRA_TEXT)
            ?.toString()
            ?.flattenWhitespace()
            .orEmpty()

        val tickerText = notification.tickerText
            ?.toString()
            ?.flattenWhitespace()
            .orEmpty()

        val messageText = when {
            bigText.isNotBlank() -> bigText
            regularText.isNotBlank() -> regularText
            else -> tickerText
        }

        if (title.isBlank() && messageText.isBlank()) return

        val icon = loadAppIcon(sbn)
        val tinyBarNotification = TinyBarNotification(
            key = sbn.key,
            packageName = sbn.packageName,
            appIcon = icon,
            title = title,
            text = messageText,
            contentIntent = notification.contentIntent,
            isPreview = false
        )

        overlayManager.show(tinyBarNotification, settings)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        requestRebind(ComponentName(this, TinyBarListenerService::class.java))
    }

    private fun loadAppIcon(sbn: StatusBarNotification): Drawable? {
        return try {
            packageManager.getApplicationIcon(sbn.packageName)
        } catch (_: PackageManager.NameNotFoundException) {
            try {
                sbn.notification.smallIcon?.loadDrawable(this)
            } catch (_: Exception) {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun String.flattenWhitespace(): String {
        return this.replace(WHITESPACE_REGEX, " ").trim()
    }

    companion object {
        private val WHITESPACE_REGEX = Regex("\\s+")
    }
}
