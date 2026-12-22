package com.tinybar.app.data

import android.app.PendingIntent
import android.graphics.drawable.Drawable

data class TinyBarNotification(
    val key: String,
    val packageName: String,
    val appIcon: Drawable?,
    val title: String,
    val text: String,
    val contentIntent: PendingIntent?,
    val isPreview: Boolean = false
)
