package com.musiccc.player.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val SpotifyDarkColorScheme = darkColorScheme(
    primary = DiamondPrism.Accent,
    onPrimary = SpotifyTrueBlack,
    secondary = SpotifyWhite,
    onSecondary = SpotifyTrueBlack,
    tertiary = DiamondPrism.AccentPressed,
    background = SpotifyBlack,
    onBackground = SpotifyWhite,
    surface = SpotifySurface,
    onSurface = SpotifyWhite,
    surfaceVariant = SpotifyCard,
    onSurfaceVariant = SpotifyGray,
    outline = SpotifyDivider,
    error = SpotifyError,
    onError = SpotifyWhite,
)

@Composable
fun MusicccTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SpotifyDarkColorScheme,
        typography = SpotifyTypography,
        content = content,
    )
}
