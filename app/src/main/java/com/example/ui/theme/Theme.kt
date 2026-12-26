package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CameraMoodDarkScheme = darkColorScheme(
    primary = MoodGold,
    onPrimary = MoodObsidian,
    primaryContainer = MoodGoldContainer,
    onPrimaryContainer = MoodGoldBright,
    secondary = MoodZeissBlue,
    onSecondary = MoodTextPrimary,
    secondaryContainer = MoodZeissContainer,
    onSecondaryContainer = MoodTextPrimary,
    tertiary = MoodEmerald,
    onTertiary = MoodObsidian,
    error = MoodCrimson,
    onError = MoodTextPrimary,
    background = MoodObsidian,
    onBackground = MoodTextPrimary,
    surface = MoodCharcoal,
    onSurface = MoodTextPrimary,
    surfaceVariant = MoodSurfaceElevated,
    onSurfaceVariant = MoodTextSecondary,
    outline = MoodBorder,
    outlineVariant = MoodBorderSubtle
)

private val CameraMoodShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CameraMoodTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CameraMoodDarkScheme,
        typography = CameraMoodTypography,
        shapes = CameraMoodShapes,
        content = content
    )
}
