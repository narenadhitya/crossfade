package com.musiccc.player.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.graphics.Color

// Motion curve (single shared easing across the entire app)
val UnslopEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

// Matte graphite neutral ramp (apps keep surfaces neutral so album art carries the color)
val SpotifyTrueBlack = Color(0xFF0E0E10)   // Deepest surface (bottom bar)
val SpotifyBlack = Color(0xFF131315)       // Page background
val SpotifySurface = Color(0xFF18181B)     // Sheets & persistent chrome
val SpotifyCard = Color(0xFF1D1D21)        // Cards & grouped tiles
val SpotifyElevated = Color(0xFF25252A)    // Raised inputs, active rows, dialogs
val SpotifyChipInactive = Color(0xFF242429)
val SpotifyHairline = Color(0x14ECECEE)    // 8% primary text quiet border
val SpotifyDivider = Color(0x1AECECEE)     // 10% primary text divider

// Three text roles
val SpotifyWhite = Color(0xFFEDEDEF)       // Primary text
val SpotifyGray = Color(0xFFA1A1AA)        // Secondary text
val SpotifyMuted = Color(0xFF84848E)       // Muted text & icons (~5.0:1 on card)

// Single refined sage-emerald accent (dark ink #0C120E achieves >9:1 contrast on fill)
val SpotifyGreen = Color(0xFF32C973)
val SpotifyGreenDark = Color(0xFF269B59)
val SpotifyAccentInk = Color(0xFF0C120E)
val SpotifyAccentSoft = Color(0x2432C973)  // 14% tint for subtle active pills

// Toned semantic error
val SpotifyError = Color(0xFFDF5459)

// Quiet tonal duotones for built-in smart playlists (no neon violet/blue slop)
val LikedGradientTop = Color(0xFF28263D)
val LikedGradientBottom = Color(0xFF191922)
val AllSongsGradientTop = Color(0xFF1A3027)
val AllSongsGradientBottom = Color(0xFF141B19)

// Restrained tonal palette for fallback artwork only (no loud rainbow UI chrome)
val BrowseCardColors = listOf(
    Color(0xFF344845),
    Color(0xFF3B3544),
    Color(0xFF473B35),
    Color(0xFF323E4D),
    Color(0xFF44363C),
    Color(0xFF3F4536),
    Color(0xFF3A3A40),
    Color(0xFF2F434A),
)
