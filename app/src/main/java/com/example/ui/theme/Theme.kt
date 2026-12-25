package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkClassicScheme = darkColorScheme(
    primary = SteelBlue,
    onPrimary = Color.White,
    primaryContainer = SteelBlueContainer,
    onPrimaryContainer = SteelBlueLight,
    secondary = ServerEmeraldBright,
    onSecondary = Color(0xFF06210C),
    secondaryContainer = ServerEmeraldContainer,
    onSecondaryContainer = ServerEmeraldBright,
    tertiary = WarnAmberBright,
    onTertiary = Color(0xFF281A00),
    tertiaryContainer = WarnAmberContainer,
    onTertiaryContainer = WarnAmberBright,
    error = CriticalCrimson,
    onError = Color.White,
    errorContainer = CriticalContainer,
    onErrorContainer = Color(0xFFFFB4AE),
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = RackSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = RackSurfaceElevated,
    onSurfaceVariant = TextSecondaryDark,
    outline = RackBorder,
    outlineVariant = RackBorderSubtle
)

private val LightClassicScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = NavyContainer,
    onPrimaryContainer = NavyPrimary,
    secondary = EmeraldLightTheme,
    onSecondary = Color.White,
    secondaryContainer = EmeraldLightContainer,
    onSecondaryContainer = EmeraldLightTheme,
    tertiary = Color(0xFFB45309),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF92400E),
    error = Color(0xFFCF222E),
    onError = Color.White,
    errorContainer = Color(0xFFFFEBE9),
    onErrorContainer = Color(0xFF82071E),
    background = PorcelainBg,
    onBackground = TextPrimaryLight,
    surface = PorcelainSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = PorcelainSurfaceElevated,
    onSurfaceVariant = TextSecondaryLight,
    outline = PorcelainBorder,
    outlineVariant = Color(0xFFE5E9F0)
)

private val ClassicShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

@Composable
fun PyHostTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkClassicScheme else LightClassicScheme,
        typography = PyHostTypography,
        shapes = ClassicShapes,
        content = content
    )
}
