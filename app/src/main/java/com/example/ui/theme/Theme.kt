package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val GuardDarkColorScheme = darkColorScheme(
    primary = TelegramCyan,
    onPrimary = Color.White,
    primaryContainer = TelegramCyanContainer,
    onPrimaryContainer = TelegramCyanBright,
    secondary = ShieldEmerald,
    onSecondary = Color(0xFF022C22),
    secondaryContainer = ShieldEmeraldContainer,
    onSecondaryContainer = ShieldEmeraldBright,
    tertiary = GuardAmber,
    onTertiary = Color(0xFF281900),
    tertiaryContainer = GuardAmberContainer,
    onTertiaryContainer = GuardAmberBright,
    error = GuardCrimson,
    onError = Color.White,
    errorContainer = GuardCrimsonContainer,
    onErrorContainer = GuardCrimsonBright,
    background = GuardObsidianBg,
    onBackground = GuardTextPrimaryDark,
    surface = GuardSurface,
    onSurface = GuardTextPrimaryDark,
    surfaceVariant = GuardSurfaceElevated,
    onSurfaceVariant = GuardTextSecondaryDark,
    outline = GuardBorder,
    outlineVariant = GuardBorderSubtle
)

private val GuardLightColorScheme = lightColorScheme(
    primary = TelegramCyanLight,
    onPrimary = Color.White,
    primaryContainer = TelegramCyanLightContainer,
    onPrimaryContainer = TelegramCyanLight,
    secondary = ShieldEmeraldLight,
    onSecondary = Color.White,
    secondaryContainer = ShieldEmeraldLightContainer,
    onSecondaryContainer = ShieldEmeraldLight,
    tertiary = GuardAmberLight,
    onTertiary = Color.White,
    tertiaryContainer = GuardAmberLightContainer,
    onTertiaryContainer = GuardAmberLight,
    error = GuardCrimsonLight,
    onError = Color.White,
    errorContainer = GuardCrimsonLightContainer,
    onErrorContainer = GuardCrimsonLight,
    background = GuardLightBg,
    onBackground = GuardTextPrimaryLight,
    surface = GuardLightSurface,
    onSurface = GuardTextPrimaryLight,
    surfaceVariant = GuardLightSurfaceElevated,
    onSurfaceVariant = GuardTextSecondaryLight,
    outline = GuardLightBorder,
    outlineVariant = GuardLightBorderSubtle
)

private val GuardShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun GuardBotTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) GuardDarkColorScheme else GuardLightColorScheme,
        typography = GuardTypography,
        shapes = GuardShapes,
        content = content
    )
}
