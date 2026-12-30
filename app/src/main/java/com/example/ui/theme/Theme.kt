package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val LockPhoneDarkScheme = darkColorScheme(
    primary = VaultEmerald,
    onPrimary = VaultBg,
    primaryContainer = VaultEmeraldSoft,
    onPrimaryContainer = VaultEmeraldBright,
    secondary = VaultCyan,
    onSecondary = VaultBg,
    secondaryContainer = VaultCyanSoft,
    onSecondaryContainer = VaultCyan,
    tertiary = VaultAmber,
    onTertiary = VaultBg,
    tertiaryContainer = VaultAmberSoft,
    onTertiaryContainer = VaultAmber,
    background = VaultBg,
    onBackground = VaultTextPrimary,
    surface = VaultSurface,
    onSurface = VaultTextPrimary,
    surfaceVariant = VaultElevated,
    onSurfaceVariant = VaultTextSecondary,
    outline = VaultBorder,
    error = VaultDanger,
    onError = VaultTextPrimary,
    errorContainer = VaultDangerSoft,
    onErrorContainer = VaultDanger
)

@Composable
fun LockPhoneTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LockPhoneDarkScheme,
        typography = StudioTypography,
        content = content
    )
}
