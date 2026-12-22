package com.tinybar.app.data

import android.content.Context
import android.content.SharedPreferences

data class TinyBarSettings(
    val isEnabled: Boolean = true,
    val showAppIcon: Boolean = true,
    val showTitle: Boolean = false,
    val bannerHeightDp: Int = 32,
    val scrollSpeedDpPerSec: Float = 65f,
    val shortDurationSec: Float = 3.0f,
    val longDurationSec: Float = 8.0f
)

class TinyBarPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var isEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, DEFAULT_ENABLED)
        set(value) = prefs.edit().putBoolean(KEY_ENABLED, value).apply()

    var showAppIcon: Boolean
        get() = prefs.getBoolean(KEY_SHOW_APP_ICON, DEFAULT_SHOW_APP_ICON)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_APP_ICON, value).apply()

    var showTitle: Boolean
        get() = prefs.getBoolean(KEY_SHOW_TITLE, DEFAULT_SHOW_TITLE)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_TITLE, value).apply()

    var bannerHeightDp: Int
        get() = prefs.getInt(KEY_BANNER_HEIGHT_DP, DEFAULT_BANNER_HEIGHT_DP)
            .coerceIn(MIN_BANNER_HEIGHT_DP, MAX_BANNER_HEIGHT_DP)
        set(value) = prefs.edit()
            .putInt(KEY_BANNER_HEIGHT_DP, value.coerceIn(MIN_BANNER_HEIGHT_DP, MAX_BANNER_HEIGHT_DP))
            .apply()

    var scrollSpeedDpPerSec: Float
        get() = prefs.getFloat(KEY_SCROLL_SPEED, DEFAULT_SCROLL_SPEED)
            .coerceIn(MIN_SCROLL_SPEED, MAX_SCROLL_SPEED)
        set(value) = prefs.edit()
            .putFloat(KEY_SCROLL_SPEED, value.coerceIn(MIN_SCROLL_SPEED, MAX_SCROLL_SPEED))
            .apply()

    var shortDurationSec: Float
        get() = prefs.getFloat(KEY_SHORT_DURATION_SEC, DEFAULT_SHORT_DURATION_SEC)
            .coerceIn(MIN_SHORT_DURATION_SEC, MAX_SHORT_DURATION_SEC)
        set(value) = prefs.edit()
            .putFloat(KEY_SHORT_DURATION_SEC, value.coerceIn(MIN_SHORT_DURATION_SEC, MAX_SHORT_DURATION_SEC))
            .apply()

    var longDurationSec: Float
        get() = prefs.getFloat(KEY_LONG_DURATION_SEC, DEFAULT_LONG_DURATION_SEC)
            .coerceIn(MIN_LONG_DURATION_SEC, MAX_LONG_DURATION_SEC)
        set(value) = prefs.edit()
            .putFloat(KEY_LONG_DURATION_SEC, value.coerceIn(MIN_LONG_DURATION_SEC, MAX_LONG_DURATION_SEC))
            .apply()

    fun snapshot(): TinyBarSettings = TinyBarSettings(
        isEnabled = isEnabled,
        showAppIcon = showAppIcon,
        showTitle = showTitle,
        bannerHeightDp = bannerHeightDp,
        scrollSpeedDpPerSec = scrollSpeedDpPerSec,
        shortDurationSec = shortDurationSec,
        longDurationSec = longDurationSec
    )

    companion object {
        private const val PREFS_NAME = "tinybar_prefs"

        private const val KEY_ENABLED = "enabled"
        private const val KEY_SHOW_APP_ICON = "show_app_icon"
        private const val KEY_SHOW_TITLE = "show_title"
        private const val KEY_BANNER_HEIGHT_DP = "banner_height_dp"
        private const val KEY_SCROLL_SPEED = "scroll_speed_dp_per_sec"
        private const val KEY_SHORT_DURATION_SEC = "short_duration_sec"
        private const val KEY_LONG_DURATION_SEC = "long_duration_sec"

        const val DEFAULT_ENABLED = true
        const val DEFAULT_SHOW_APP_ICON = true
        const val DEFAULT_SHOW_TITLE = false
        const val DEFAULT_BANNER_HEIGHT_DP = 32
        const val DEFAULT_SCROLL_SPEED = 65f
        const val DEFAULT_SHORT_DURATION_SEC = 3.0f
        const val DEFAULT_LONG_DURATION_SEC = 8.0f

        const val MIN_BANNER_HEIGHT_DP = 24
        const val MAX_BANNER_HEIGHT_DP = 48
        const val MIN_SCROLL_SPEED = 20f
        const val MAX_SCROLL_SPEED = 150f
        const val MIN_SHORT_DURATION_SEC = 1.5f
        const val MAX_SHORT_DURATION_SEC = 8.0f
        const val MIN_LONG_DURATION_SEC = 3.0f
        const val MAX_LONG_DURATION_SEC = 20.0f
    }
}
