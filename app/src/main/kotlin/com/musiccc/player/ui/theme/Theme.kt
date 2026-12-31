package com.musiccc.player.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private fun buildColorScheme(accent: AccentTheme) = darkColorScheme(
    primary = accent.primary,
    onPrimary = accent.ink,
    secondary = SpotifyWhite,
    onSecondary = SpotifyTrueBlack,
    tertiary = accent.primaryDark,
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
fun CrossfadeTheme(
    accentTheme: AccentTheme = AccentTheme.GREEN,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = buildColorScheme(accentTheme),
        typography = SpotifyTypography,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides SpotifyWhite,
            LocalAccentTheme provides accentTheme,
        ) {
            content()
        }
    }
}
