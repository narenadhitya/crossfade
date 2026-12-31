package com.musiccc.player.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musiccc.player.ui.theme.AccentTheme
import com.musiccc.player.ui.theme.DiamondGemIndicator
import com.musiccc.player.ui.theme.DiamondPrism
import com.musiccc.player.ui.theme.LocalAccentTheme
import com.musiccc.player.ui.theme.SpotifyAccentInk
import com.musiccc.player.ui.theme.SpotifyChipInactive
import com.musiccc.player.ui.theme.SpotifyElevated
import com.musiccc.player.ui.theme.SpotifyGray
import com.musiccc.player.ui.theme.SpotifyGreen
import com.musiccc.player.ui.theme.SpotifyHairline
import com.musiccc.player.ui.theme.SpotifyWhite
import com.musiccc.player.ui.theme.diamondChromaticGlow

@Composable
fun SpotifyFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDiamond = LocalAccentTheme.current == AccentTheme.DIAMOND
    val chipModifier = if (selected && isDiamond) {
        modifier
            .height(34.dp)
            .diamondChromaticGlow(isCircle = false, cornerRadius = 999.dp, scale = 0.65f, glowScale = 0.85f)
            .clip(CircleShape)
            .background(DiamondPrism.faceBrush(), CircleShape)
            .border(0.75.dp, Color.White.copy(alpha = 0.65f), CircleShape)
            .clickable(onClick = onClick)
    } else {
        modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(if (selected) LocalAccentTheme.current.primary else SpotifyChipInactive, CircleShape)
            .clickable(onClick = onClick)
    }
    Box(
        modifier = chipModifier,
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = if (selected) LocalAccentTheme.current.ink else SpotifyWhite,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

@Composable
fun <T> FilterChipRow(
    items: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { item ->
            SpotifyFilterChip(
                label = labelOf(item),
                selected = item == selected,
                onClick = { onSelect(item) },
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = SpotifyWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null && onActionClick != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = SpotifyGray,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * Slim, hardware-inspired slider replacing the oversized Material 3 expressive vertical bar thumb.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    activeColor: Color = SpotifyGreen,
    inactiveColor: Color = SpotifyWhite.copy(alpha = 0.16f),
    thumbColor: Color = SpotifyWhite,
) {
    val isDiamond = LocalAccentTheme.current == AccentTheme.DIAMOND
    val resolvedActiveColor = if (activeColor == SpotifyGreen) LocalAccentTheme.current.primary else activeColor
    Slider(
        value = value,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        valueRange = valueRange,
        steps = steps,
        modifier = modifier.height(32.dp),
        colors = SliderDefaults.colors(
            thumbColor = thumbColor,
            activeTrackColor = resolvedActiveColor,
            inactiveTrackColor = inactiveColor,
            activeTickColor = Color.Transparent,
            inactiveTickColor = Color.Transparent,
        ),
        thumb = {
            if (isDiamond && activeColor == SpotifyGreen) {
                Box(
                    modifier = Modifier.size(18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    DiamondGemIndicator(size = 10.dp, glowScale = 0.75f)
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(thumbColor),
                )
            }
        },
        track = { sliderState ->
            val fraction = if (sliderState.valueRange.endInclusive > sliderState.valueRange.start) {
                ((sliderState.value - sliderState.valueRange.start) /
                    (sliderState.valueRange.endInclusive - sliderState.valueRange.start)).coerceIn(0f, 1f)
            } else 0f
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(inactiveColor),
            ) {
                if (isDiamond && activeColor == SpotifyGreen) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .height(4.dp)
                            .diamondChromaticGlow(isCircle = false, cornerRadius = 2.dp, scale = 0.5f, glowScale = 0.85f)
                            .background(DiamondPrism.barBrush()),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(resolvedActiveColor),
                    )
                }
            }
        },
    )
}

/**
 * Live 3-bar equalizer indicator for the currently playing track or folder.
 */
@Composable
fun EqualizerBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    color: Color = SpotifyGreen,
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val bar1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "b1",
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse),
        label = "b2",
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(380, easing = LinearEasing), RepeatMode.Reverse),
        label = "b3",
    )

    val isDiamond = LocalAccentTheme.current == AccentTheme.DIAMOND && color == SpotifyGreen
    Row(
        modifier = modifier.height(12.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        val heights = if (isPlaying) listOf(bar1, bar2, bar3) else listOf(0.45f, 0.8f, 0.55f)
        heights.forEach { frac ->
            val barMod = if (isDiamond) {
                Modifier
                    .width(2.5.dp)
                    .height((12f * frac).dp)
                    .diamondChromaticGlow(isCircle = false, cornerRadius = 1.5.dp, scale = 0.3f, glowScale = 0.5f)
                    .clip(RoundedCornerShape(2.dp))
                    .background(DiamondPrism.faceBrush())
            } else {
                Modifier
                    .width(2.5.dp)
                    .height((12f * frac).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (color == SpotifyGreen) LocalAccentTheme.current.primary else color)
            }
            Box(modifier = barMod)
        }
    }
}

@Composable
fun EmptyFolderPrompt(
    onPickFolder: () -> Unit,
    modifier: Modifier = Modifier,
    hasFolderButEmpty: Boolean = false,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            modifier = Modifier.size(64.dp),
            shape = RoundedCornerShape(16.dp),
            color = SpotifyElevated,
            border = BorderStroke(1.dp, SpotifyHairline),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (hasFolderButEmpty) Icons.Rounded.FolderOpen else Icons.Rounded.CreateNewFolder,
                    contentDescription = null,
                    tint = SpotifyGreen,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = if (hasFolderButEmpty) "No songs found yet" else "Choose your music folder",
            style = MaterialTheme.typography.headlineMedium,
            color = SpotifyWhite,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (hasFolderButEmpty) {
                "Add audio files (MP3, FLAC, M4A, WAV, OGG, Opus) inside subfolders or adjust the short-clip filter in Settings."
            } else {
                "Pick your parent music folder. Every subfolder inside becomes its own playlist automatically."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = SpotifyGray,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 300.dp),
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onPickFolder,
            colors = ButtonDefaults.buttonColors(
                containerColor = SpotifyGreen,
                contentColor = SpotifyAccentInk,
            ),
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 24.dp),
            modifier = Modifier.height(48.dp),
        ) {
            Text(
                text = if (hasFolderButEmpty) "Choose another folder" else "Choose folder",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = SpotifyAccentInk,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}
