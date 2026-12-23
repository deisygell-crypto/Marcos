package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val Sm27DarkColorScheme = darkColorScheme(
    primary = PitchEmerald,
    onPrimary = StadiumNight,
    primaryContainer = PitchEmeraldDark,
    onPrimaryContainer = PitchEmerald,
    secondary = FloodlightGold,
    onSecondary = StadiumNight,
    secondaryContainer = FloodlightGoldDark,
    onSecondaryContainer = FloodlightGold,
    tertiary = TacticalSky,
    onTertiary = StadiumNight,
    tertiaryContainer = TacticalSkyDark,
    onTertiaryContainer = TacticalSky,
    background = StadiumNight,
    onBackground = TextPrimary,
    surface = TurfSurface,
    onSurface = TextPrimary,
    surfaceVariant = TurfCard,
    onSurfaceVariant = TextSecondary,
    outline = TurfOutline,
    error = CardCrimson,
    onError = TextPrimary,
    errorContainer = CardCrimsonDark,
    onErrorContainer = CardCrimson
)

@Composable
fun Sm27Theme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = Sm27DarkColorScheme,
            typography = Sm27Typography,
            content = content
        )
    }
}
