package com.musiccc.player.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.musiccc.player.ui.theme.DiamondPrism
import com.musiccc.player.ui.theme.SpotifyChipInactive
import com.musiccc.player.ui.theme.SpotifyGray
import com.musiccc.player.ui.theme.SpotifyGreen
import com.musiccc.player.ui.theme.SpotifyTrueBlack
import com.musiccc.player.ui.theme.SpotifyWhite
import com.musiccc.player.ui.theme.diamondChromaticGlow

@Composable
fun SpotifyFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chipModifier = if (selected) {
        modifier
            .diamondChromaticGlow(isCircle = false, cornerRadius = 999.dp, scale = 0.65f, glowScale = 0.85f)
            .clip(CircleShape)
            .background(DiamondPrism.faceBrush(), CircleShape)
            .border(0.75.dp, Color.White.copy(alpha = 0.65f), CircleShape)
            .clickable(onClick = onClick)
    } else {
        modifier
            .clip(CircleShape)
            .background(SpotifyChipInactive, CircleShape)
            .clickable(onClick = onClick)
    }
    Box(
        modifier = chipModifier,
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) SpotifyTrueBlack else SpotifyWhite,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            maxLines = 1,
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
        )
        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelMedium,
                color = SpotifyGray,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }
    }
}

/**
 * Animated 3-bar diamond equalizer indicator matching the active track badge.
 */
@Composable
fun EqualizerBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    color: Color = DiamondPrism.Accent,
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

    val usePrism = color == DiamondPrism.Accent || color == SpotifyGreen
    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        val heights = if (isPlaying) listOf(bar1, bar2, bar3) else listOf(0.45f, 0.8f, 0.55f)
        heights.forEach { frac ->
            val barMod = Modifier
                .width(3.dp)
                .height((14f * frac).dp)
                .let {
                    if (usePrism) {
                        it.diamondChromaticGlow(isCircle = false, cornerRadius = 1.5.dp, scale = 0.3f, glowScale = 0.5f)
                            .clip(RoundedCornerShape(1.5.dp))
                            .background(DiamondPrism.faceBrush())
                    } else {
                        it.clip(RoundedCornerShape(1.5.dp))
                            .background(color)
                    }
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
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(SpotifyChipInactive),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (hasFolderButEmpty) Icons.Rounded.FolderOpen else Icons.Rounded.CreateNewFolder,
                contentDescription = null,
                tint = SpotifyGreen,
                modifier = Modifier.size(40.dp),
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = if (hasFolderButEmpty) "No songs found yet" else "Select your Music folder",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (hasFolderButEmpty) {
                "Add audio files (MP3, FLAC, M4A, WAV, OGG, Opus) inside subfolders or adjust your short-clip filter in Settings."
            } else {
                "Choose your parent music folder. Every subfolder inside (including nested ones) automatically becomes a playlist."
            },
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Box(
            modifier = Modifier
                .diamondChromaticGlow(isCircle = true, scale = 0.75f, glowScale = 0.85f)
                .clip(CircleShape)
                .background(DiamondPrism.faceBrush())
                .border(0.8.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                .clickable(onClick = onPickFolder)
                .padding(horizontal = 28.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (hasFolderButEmpty) "Choose another folder" else "Choose Music folder",
                style = MaterialTheme.typography.titleSmall,
                color = SpotifyTrueBlack,
            )
        }
    }
}
