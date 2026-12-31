package com.musiccc.player.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.musiccc.player.data.model.Track
import com.musiccc.player.ui.theme.SpotifyAccentInk
import com.musiccc.player.ui.theme.SpotifyElevated
import com.musiccc.player.ui.theme.SpotifyGreen
import com.musiccc.player.ui.theme.SpotifyHairline
import com.musiccc.player.ui.theme.SpotifyWhite
import com.musiccc.player.ui.theme.UnslopEaseOut
import kotlin.math.roundToInt

enum class QueueDropTarget {
    NONE,
    PLAY_NEXT,
    ADD_TO_QUEUE,
}

@Stable
class DragToQueueController {
    var draggingTrack by mutableStateOf<Track?>(null)
        private set
    var pointerPosition by mutableStateOf(Offset.Zero)
        private set
    var hoveredTarget by mutableStateOf(QueueDropTarget.NONE)
        private set

    private var playNextBounds: Rect = Rect.Zero
    private var addQueueBounds: Rect = Rect.Zero
    private var miniPlayerBounds: Rect = Rect.Zero

    val isDragging: Boolean get() = draggingTrack != null

    fun setPlayNextBounds(rect: Rect) {
        playNextBounds = rect
    }

    fun setAddQueueBounds(rect: Rect) {
        addQueueBounds = rect
    }

    fun setMiniPlayerBounds(rect: Rect) {
        miniPlayerBounds = rect
    }

    fun startDrag(track: Track, windowPosition: Offset) {
        draggingTrack = track
        pointerPosition = windowPosition
        updateTarget()
    }

    fun updateDrag(windowPosition: Offset): QueueDropTarget {
        pointerPosition = windowPosition
        return updateTarget()
    }

    private fun updateTarget(): QueueDropTarget {
        val next = when {
            playNextBounds != Rect.Zero && playNextBounds.inflate(24f).contains(pointerPosition) -> QueueDropTarget.PLAY_NEXT
            addQueueBounds != Rect.Zero && addQueueBounds.inflate(24f).contains(pointerPosition) -> QueueDropTarget.ADD_TO_QUEUE
            miniPlayerBounds != Rect.Zero && miniPlayerBounds.inflate(20f).contains(pointerPosition) -> QueueDropTarget.ADD_TO_QUEUE
            else -> QueueDropTarget.NONE
        }
        hoveredTarget = next
        return next
    }

    fun endDrag(): Pair<Track, QueueDropTarget>? {
        val track = draggingTrack ?: return null
        val target = hoveredTarget
        draggingTrack = null
        pointerPosition = Offset.Zero
        hoveredTarget = QueueDropTarget.NONE
        return track to target
    }

    fun cancelDrag() {
        draggingTrack = null
        pointerPosition = Offset.Zero
        hoveredTarget = QueueDropTarget.NONE
    }
}

val LocalDragToQueueController = compositionLocalOf<DragToQueueController?> { null }

@Composable
fun DragToQueueOverlay(
    controller: DragToQueueController,
    bottomOffsetPadding: androidx.compose.ui.unit.Dp,
) {
    val track = controller.draggingTrack
    val density = LocalDensity.current
    var overlayWindowPos by remember { mutableStateOf(Offset.Zero) }
    var overlaySize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                overlayWindowPos = coords.positionInWindow()
                overlaySize = coords.size
            },
    ) {
        AnimatedVisibility(
            visible = controller.isDragging,
            enter = fadeIn(tween(180, easing = UnslopEaseOut)) + slideInVertically(tween(220, easing = UnslopEaseOut)) { it / 2 },
            exit = fadeOut(tween(160, easing = UnslopEaseOut)) + slideOutVertically(tween(160, easing = UnslopEaseOut)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp)
                .padding(bottom = bottomOffsetPadding),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DropZonePill(
                    label = "Play next",
                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    active = controller.hoveredTarget == QueueDropTarget.PLAY_NEXT,
                    modifier = Modifier
                        .weight(1f)
                        .onGloballyPositioned { controller.setPlayNextBounds(it.boundsInWindow()) },
                )
                DropZonePill(
                    label = "Add to queue",
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    active = controller.hoveredTarget == QueueDropTarget.ADD_TO_QUEUE,
                    modifier = Modifier
                        .weight(1f)
                        .onGloballyPositioned { controller.setAddQueueBounds(it.boundsInWindow()) },
                )
            }
        }

        if (track != null) {
            val localPointer = controller.pointerPosition - overlayWindowPos
            val chipWidthPx = with(density) { 220.dp.toPx() }
            val chipHalfWidthPx = chipWidthPx / 2f
            val chipHeightPx = with(density) { 52.dp.toPx() }
            val chipOffsetYPx = with(density) { 68.dp.toPx() }

            val rawX = (localPointer.x - chipHalfWidthPx).roundToInt()
            val rawY = (localPointer.y - chipOffsetYPx).roundToInt()
            val xOff = if (overlaySize.width > 0) {
                rawX.coerceIn(0, (overlaySize.width - chipWidthPx.roundToInt()).coerceAtLeast(0))
            } else {
                rawX
            }
            val yOff = if (overlaySize.height > 0) {
                rawY.coerceIn(0, (overlaySize.height - chipHeightPx.roundToInt()).coerceAtLeast(0))
            } else {
                rawY
            }
            Surface(
                modifier = Modifier
                    .offset { IntOffset(xOff, yOff) }
                    .width(220.dp),
                shape = RoundedCornerShape(10.dp),
                color = SpotifyElevated,
                border = BorderStroke(1.dp, SpotifyGreen.copy(alpha = 0.7f)),
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TrackArtwork(
                        artworkPath = track.artworkPath,
                        fallbackSeed = track.displayTitle,
                        modifier = Modifier.size(36.dp),
                        shape = RoundedCornerShape(4.dp),
                        iconSize = 18.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = track.displayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = SpotifyWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun DropZonePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(
        targetValue = if (active) SpotifyGreen else SpotifyElevated,
        animationSpec = tween(150, easing = UnslopEaseOut),
        label = "dropBg",
    )
    val content by animateColorAsState(
        targetValue = if (active) SpotifyAccentInk else SpotifyWhite,
        animationSpec = tween(150, easing = UnslopEaseOut),
        label = "dropFg",
    )
    val scale by animateFloatAsState(
        targetValue = if (active) 1.02f else 1f,
        animationSpec = tween(150, easing = UnslopEaseOut),
        label = "dropScale",
    )

    Surface(
        modifier = modifier
            .scale(scale)
            .height(48.dp),
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, if (active) SpotifyGreen else SpotifyHairline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = content,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}
