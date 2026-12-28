package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ForgeDarkColorScheme = darkColorScheme(
    primary = ForgeEmerald,
    onPrimary = ForgeBg,
    primaryContainer = ForgeEmeraldSoft,
    onPrimaryContainer = ForgeEmerald,
    secondary = ForgeCyan,
    onSecondary = ForgeBg,
    secondaryContainer = ForgeCyanSoft,
    onSecondaryContainer = ForgeCyan,
    tertiary = ForgeViolet,
    onTertiary = ForgeBg,
    background = ForgeBg,
    onBackground = ForgeTextPrimary,
    surface = ForgeSurface,
    onSurface = ForgeTextPrimary,
    surfaceVariant = ForgeSurfaceElevated,
    onSurfaceVariant = ForgeTextSecondary,
    outline = ForgeBorder,
    error = ForgeDanger,
    onError = ForgeTextPrimary
)

@Composable
fun MoodApkTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ForgeDarkColorScheme,
        typography = ForgeTypography,
        content = content
    )
}
