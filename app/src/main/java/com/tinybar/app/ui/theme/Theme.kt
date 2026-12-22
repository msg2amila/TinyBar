package com.tinybar.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val TinyBarBackground = Color(0xFF0A0C10)
val TinyBarSurface = Color(0xFF131720)
val TinyBarSurfaceElevated = Color(0xFF1A202C)
val TinyBarOutline = Color(0xFF262E3D)
val TinyBarAccent = Color(0xFF38BDF8)
val TinyBarAccentContainer = Color(0xFF0C344D)
val TinyBarTextPrimary = Color(0xFFF3F6FC)
val TinyBarTextSecondary = Color(0xFF94A3B8)
val TinyBarSuccess = Color(0xFF10B981)
val TinyBarSuccessContainer = Color(0xFF0A2E23)
val TinyBarWarning = Color(0xFFF59E0B)
val TinyBarWarningContainer = Color(0xFF332308)

private val TinyBarDarkColorScheme = darkColorScheme(
    primary = TinyBarAccent,
    onPrimary = Color(0xFF001E2E),
    primaryContainer = TinyBarAccentContainer,
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = Color(0xFF7DD3FC),
    onSecondary = Color(0xFF002030),
    background = TinyBarBackground,
    onBackground = TinyBarTextPrimary,
    surface = TinyBarSurface,
    onSurface = TinyBarTextPrimary,
    surfaceVariant = TinyBarSurfaceElevated,
    onSurfaceVariant = TinyBarTextSecondary,
    outline = TinyBarOutline
)

@Composable
fun TinyBarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TinyBarDarkColorScheme,
        content = content
    )
}
