package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NetPulseDarkScheme = darkColorScheme(
    primary = PulseAmber,
    onPrimary = Color(0xFF1B1000),
    primaryContainer = PulseAmberContainer,
    onPrimaryContainer = PulseAmberBright,
    secondary = PulseCyan,
    onSecondary = Color(0xFF041C24),
    secondaryContainer = PulseCyanContainer,
    onSecondaryContainer = PulseCyanBright,
    tertiary = PulseEmerald,
    onTertiary = Color(0xFF02261A),
    tertiaryContainer = PulseEmeraldContainer,
    onTertiaryContainer = PulseEmeraldBright,
    error = PulseCrimson,
    onError = Color.White,
    errorContainer = PulseCrimsonContainer,
    onErrorContainer = PulseCrimsonBright,
    background = PulseBgDark,
    onBackground = PulseTextPrimaryDark,
    surface = PulseSurfaceDark,
    onSurface = PulseTextPrimaryDark,
    surfaceVariant = PulseSurfaceElevatedDark,
    onSurfaceVariant = PulseTextSecondaryDark,
    outline = PulseBorderDark,
    outlineVariant = PulseBorderSubtleDark
)

private val NetPulseLightScheme = lightColorScheme(
    primary = Color(0xFFD97706),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFEF3C7),
    onPrimaryContainer = Color(0xFF78350F),
    secondary = Color(0xFF0891B2),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF155E75),
    tertiary = Color(0xFF059669),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF065F46),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF991B1B),
    background = PulseBgLight,
    onBackground = PulseTextPrimaryLight,
    surface = PulseSurfaceLight,
    onSurface = PulseTextPrimaryLight,
    surfaceVariant = PulseSurfaceElevatedLight,
    onSurfaceVariant = PulseTextSecondaryLight,
    outline = PulseBorderLight,
    outlineVariant = PulseBorderSubtleLight
)

private val NetPulseShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun NetPulseTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) NetPulseDarkScheme else NetPulseLightScheme,
        typography = NetPulseTypography,
        shapes = NetPulseShapes,
        content = content
    )
}
