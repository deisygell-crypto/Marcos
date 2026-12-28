package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ArabVoiceDarkScheme = darkColorScheme(
    primary = StudioEmerald,
    onPrimary = StudioBg,
    primaryContainer = StudioEmeraldSoft,
    onPrimaryContainer = StudioEmeraldBright,
    secondary = StudioTeal,
    onSecondary = StudioBg,
    secondaryContainer = StudioTealSoft,
    onSecondaryContainer = StudioTeal,
    tertiary = StudioAmber,
    onTertiary = StudioBg,
    tertiaryContainer = StudioAmberSoft,
    onTertiaryContainer = StudioAmber,
    background = StudioBg,
    onBackground = StudioTextPrimary,
    surface = StudioSurface,
    onSurface = StudioTextPrimary,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = StudioTextSecondary,
    outline = StudioBorder,
    error = StudioDanger,
    onError = StudioTextPrimary,
    errorContainer = StudioDangerSoft,
    onErrorContainer = StudioDanger
)

@Composable
fun ArabVoiceTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ArabVoiceDarkScheme,
        typography = StudioTypography,
        content = content
    )
}
