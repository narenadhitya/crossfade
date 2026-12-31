package com.musiccc.player.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private val SpotifyDarkColorScheme = darkColorScheme(
    primary = SpotifyGreen,
    onPrimary = SpotifyAccentInk,
    secondary = SpotifyWhite,
    onSecondary = SpotifyTrueBlack,
    tertiary = SpotifyGreenDark,
    background = SpotifyBlack,
    onBackground = SpotifyWhite,
    surface = SpotifySurface,
    onSurface = SpotifyWhite,
    surfaceVariant = SpotifyCard,
    onSurfaceVariant = SpotifyGray,
    outline = SpotifyDivider,
    outlineVariant = SpotifyHairline,
    error = SpotifyError,
    onError = SpotifyWhite,
)

@Composable
fun MusicccTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SpotifyDarkColorScheme,
        typography = SpotifyTypography,
    ) {
        CompositionLocalProvider(LocalContentColor provides SpotifyWhite) {
            content()
        }
    }
}
