package com.musiccc.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.musiccc.player.data.model.Track
import com.musiccc.player.ui.components.EqualizerBars
import com.musiccc.player.ui.components.TrackArtwork
import com.musiccc.player.ui.theme.SpotifyError
import com.musiccc.player.ui.theme.SpotifyGray
import com.musiccc.player.ui.theme.SpotifyGreen
import com.musiccc.player.ui.theme.SpotifySurface
import com.musiccc.player.ui.theme.SpotifyWhite
import kotlin.math.roundToInt

/**
 * Queue bottom sheet with drag-to-reorder handles and swipe-to-remove (#12).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(
    queue: List<Track>,
    currentIndex: Int,
    isPlaying: Boolean,
    contextName: String,
    onDismiss: () -> Unit,
    onSelectIndex: (Int) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (Int) -> Unit,
    onClearUpcoming: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current
    val rowHeightPx = with(LocalDensity.current) { 64.dp.toPx() }

    val currentTrack = queue.getOrNull(currentIndex)
    val upcomingStart = (currentIndex + 1).coerceAtMost(queue.size)
    val upcoming = if (upcomingStart < queue.size) queue.subList(upcomingStart, queue.size) else emptyList()

    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragAccumulatedPx by remember { mutableFloatStateOf(0f) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SpotifySurface,
        contentColor = SpotifyWhite,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .padding(bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Queue", style = MaterialTheme.typography.titleLarge)
                    if (contextName.isNotBlank()) {
                        Text("Playing from $contextName", style = MaterialTheme.typography.bodySmall, color = SpotifyGray)
                    }
                }
                if (upcoming.isNotEmpty()) {
                    TextButton(onClick = onClearUpcoming) {
                        Text("Clear queue", color = SpotifyGreen)
                    }
                }
            }

            if (currentTrack != null) {
                Text(
                    text = "Now playing",
                    style = MaterialTheme.typography.labelMedium,
                    color = SpotifyGray,
                    modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 6.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TrackArtwork(currentTrack.artworkPath, currentTrack.displayTitle, Modifier.size(48.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            currentTrack.displayTitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = SpotifyGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            currentTrack.displayArtist,
                            style = MaterialTheme.typography.bodySmall,
                            color = SpotifyGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    EqualizerBars(isPlaying = isPlaying)
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = if (upcoming.isEmpty()) "Queue is empty" else "Next up (${upcoming.size}) • Drag handle to reorder, swipe left to remove",
                style = MaterialTheme.typography.labelSmall,
                color = SpotifyGray,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                itemsIndexed(
                    items = upcoming,
                    key = { idx, t -> "${t.id}_${upcomingStart + idx}" },
                ) { localIdx, track ->
                    val globalIdx = upcomingStart + localIdx
                    val isDraggingThis = draggingIndex == globalIdx
                    val dismissState = rememberSwipeToDismissBoxState()

                    SwipeToDismissBox(
                        state = dismissState,
                        enableDismissFromStartToEnd = false,
                        onDismiss = {
                            if (it == SwipeToDismissBoxValue.EndToStart) {
                                onRemoveItem(globalIdx)
                            }
                        },
                        backgroundContent = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(SpotifyError.copy(alpha = 0.85f))
                                    .padding(end = 24.dp),
                                contentAlignment = Alignment.CenterEnd,
                            ) {
                                Icon(Icons.Rounded.Delete, "Remove from queue", tint = SpotifyWhite)
                            }
                        },
                        modifier = Modifier
                            .zIndex(if (isDraggingThis) 10f else 0f)
                            .offset { IntOffset(0, if (isDraggingThis) dragAccumulatedPx.roundToInt() else 0) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isDraggingThis) SpotifySurface.copy(alpha = 0.96f) else SpotifySurface)
                                .clickable { onSelectIndex(globalIdx) }
                                .padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TrackArtwork(track.artworkPath, track.displayTitle, Modifier.size(44.dp), RoundedCornerShape(4.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.displayTitle, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(track.displayArtist, style = MaterialTheme.typography.bodySmall, color = SpotifyGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            // Drag-to-reorder handle
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .pointerInput(globalIdx, queue.size) {
                                        detectVerticalDragGestures(
                                            onDragStart = {
                                                draggingIndex = globalIdx
                                                dragAccumulatedPx = 0f
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            },
                                            onDragEnd = {
                                                draggingIndex = -1
                                                dragAccumulatedPx = 0f
                                            },
                                            onDragCancel = {
                                                draggingIndex = -1
                                                dragAccumulatedPx = 0f
                                            },
                                            onVerticalDrag = { change, dragAmount ->
                                                change.consume()
                                                dragAccumulatedPx += dragAmount
                                                val steps = (dragAccumulatedPx / rowHeightPx).toInt()
                                                if (steps != 0 && draggingIndex != -1) {
                                                    val target = (draggingIndex + steps).coerceIn(upcomingStart, queue.lastIndex)
                                                    if (target != draggingIndex) {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onMoveItem(draggingIndex, target)
                                                        draggingIndex = target
                                                        dragAccumulatedPx -= steps * rowHeightPx
                                                    }
                                                }
                                            },
                                        )
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DragHandle,
                                    contentDescription = "Reorder",
                                    tint = if (isDraggingThis) SpotifyGreen else SpotifyGray,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
