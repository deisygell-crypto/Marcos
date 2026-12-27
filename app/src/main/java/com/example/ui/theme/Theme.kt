package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MoodVoiceColors = darkColorScheme(
    primary = VoiceRose,
    onPrimary = VoiceStudioBg,
    primaryContainer = VoiceRoseSoft,
    onPrimaryContainer = VoiceRose,
    secondary = VoiceCyan,
    onSecondary = VoiceStudioBg,
    secondaryContainer = VoiceCyanSoft,
    onSecondaryContainer = VoiceCyan,
    tertiary = VoiceEmerald,
    onTertiary = VoiceStudioBg,
    background = VoiceStudioBg,
    onBackground = VoiceTextPrimary,
    surface = VoiceSurface,
    onSurface = VoiceTextPrimary,
    surfaceVariant = VoiceSurfaceElevated,
    onSurfaceVariant = VoiceTextSecondary,
    outline = VoiceBorder,
    error = VoiceDanger,
    onError = VoiceStudioBg
)

private val MoodVoiceShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MoodVoiceTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MoodVoiceColors,
        typography = VoiceTypography,
        shapes = MoodVoiceShapes,
        content = content
    )
}
