package com.musiccc.player.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musiccc.player.data.model.Track
import com.musiccc.player.data.model.formatDuration
import com.musiccc.player.ui.theme.AccentTheme
import com.musiccc.player.ui.theme.DiamondGemIndicator
import com.musiccc.player.ui.theme.DiamondIcon
import com.musiccc.player.ui.theme.DiamondPrism
import com.musiccc.player.ui.theme.DiamondText
import com.musiccc.player.ui.theme.LocalAccentTheme
import com.musiccc.player.ui.theme.SpotifyAccentSoft
import com.musiccc.player.ui.theme.SpotifyGray
import com.musiccc.player.ui.theme.SpotifyGreen
import com.musiccc.player.ui.theme.SpotifyMuted
import com.musiccc.player.ui.theme.SpotifyWhite
import com.musiccc.player.ui.theme.UnslopEaseOut

@Composable
fun TrackRow(
    track: Track,
    isCurrentTrack: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    onDragDropped: ((Track, QueueDropTarget) -> Unit)? = null,
    showArtwork: Boolean = true,
    showDuration: Boolean = false,
    trackIndexNumber: Int? = null,
    modifier: Modifier = Modifier,
) {
    val dragController = LocalDragToQueueController.current
    val haptics = LocalHapticFeedback.current
    var rowWindowPos by remember { mutableStateOf(Offset.Zero) }
    var lastTarget by remember { mutableStateOf(QueueDropTarget.NONE) }
    var isThisRowDragging by remember { mutableStateOf(false) }

    val isDraggingThis = isThisRowDragging && dragController?.draggingTrack?.id == track.id
    val dragBg by animateColorAsState(
        targetValue = if (isDraggingThis) SpotifyAccentSoft else Color.Transparent,
        animationSpec = tween(160, easing = UnslopEaseOut),
        label = "trackDragBg",
    )
    val dragBorder by animateColorAsState(
        targetValue = if (isDraggingThis) SpotifyGreen.copy(alpha = 0.5f) else Color.Transparent,
        animationSpec = tween(160, easing = UnslopEaseOut),
        label = "trackDragBorder",
    )
    val dragAlpha by animateFloatAsState(
        targetValue = if (isDraggingThis) 0.72f else 1f,
        animationSpec = tween(160, easing = UnslopEaseOut),
        label = "trackDragAlpha",
    )

    val dragModifier = if (dragController != null && onDragDropped != null) {
        Modifier
            .onGloballyPositioned { rowWindowPos = it.positionInWindow() }
            .pointerInput(track.id) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { localOffset ->
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        isThisRowDragging = true
                        lastTarget = QueueDropTarget.NONE
                        dragController.startDrag(track, rowWindowPos + localOffset)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val target = dragController.updateDrag(rowWindowPos + change.position)
                        if (target != lastTarget && target != QueueDropTarget.NONE) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        lastTarget = target
                    },
                    onDragEnd = {
                        isThisRowDragging = false
                        val dropped = dragController.endDrag()
                        if (dropped != null && dropped.second != QueueDropTarget.NONE) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDragDropped(dropped.first, dropped.second)
                        }
                        lastTarget = QueueDropTarget.NONE
                    },
                    onDragCancel = {
                        isThisRowDragging = false
                        dragController.cancelDrag()
                        lastTarget = QueueDropTarget.NONE
                    },
                )
            }
    } else {
        Modifier
    }

    val rowShape = RoundedCornerShape(8.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .then(dragModifier)
            .clip(rowShape)
            .background(dragBg, rowShape)
            .border(1.dp, dragBorder, rowShape)
            .graphicsLayer { alpha = dragAlpha }
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val isDiamond = LocalAccentTheme.current == AccentTheme.DIAMOND
        if (trackIndexNumber != null) {
            Box(
                modifier = Modifier.width(28.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (isCurrentTrack) {
                    if (isDiamond && !isPlaying) {
                        DiamondGemIndicator(size = 8.dp, glowScale = 0.55f)
                    } else {
                        EqualizerBars(isPlaying = isPlaying)
                    }
                } else {
                    Text(
                        text = trackIndexNumber.toString(),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        color = SpotifyMuted,
                        textAlign = TextAlign.Start,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
        } else if (showArtwork) {
            TrackArtwork(
                artworkPath = track.artworkPath,
                fallbackSeed = track.displayTitle,
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(6.dp),
                iconSize = 20.dp,
            )
            Spacer(Modifier.width(12.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isCurrentTrack && trackIndexNumber == null) {
                    if (isDiamond && !isPlaying) {
                        DiamondGemIndicator(
                            size = 8.dp,
                            glowScale = 0.55f,
                            modifier = Modifier.padding(start = 2.dp, end = 9.dp),
                        )
                    } else {
                        EqualizerBars(
                            isPlaying = isPlaying,
                            modifier = Modifier.padding(end = 8.dp),
                        )
                    }
                }
                if (isCurrentTrack && isDiamond) {
                    DiamondText(
                        text = track.displayTitle,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Text(
                        text = track.displayTitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isCurrentTrack) LocalAccentTheme.current.primary else SpotifyWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (track.isLiked) {
                    if (isDiamond) {
                        DiamondIcon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Liked",
                            tint = DiamondPrism.Accent,
                            fringeOffset = 0.7.dp,
                            fringeAlpha = 0.45f,
                            iconModifier = Modifier.size(12.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Liked",
                            tint = LocalAccentTheme.current.primary,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = track.displayArtist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SpotifyGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (showDuration) {
            Text(
                text = formatDuration(track.durationMs),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = SpotifyMuted,
                modifier = Modifier.padding(start = 8.dp),
            )
        }

        IconButton(onClick = onMoreClick, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Song options",
                tint = SpotifyMuted,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
