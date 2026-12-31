package com.musiccc.player.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.musiccc.player.data.model.Track
import com.musiccc.player.ui.components.EqualizerBars
import com.musiccc.player.ui.components.TrackArtwork
import com.musiccc.player.ui.theme.SpotifyElevated
import com.musiccc.player.ui.theme.SpotifyError
import com.musiccc.player.ui.theme.SpotifyGray
import com.musiccc.player.ui.theme.SpotifyGreen
import com.musiccc.player.ui.theme.SpotifySurface
import com.musiccc.player.ui.theme.SpotifyWhite
import kotlin.math.abs

private data class KeyedQueueItem(
    val uid: Long,
    val track: Track,
)

/**
 * Maintains stable per-item UIDs across reorders and duplicate removals so
 * SwipeToDismissBox states and drag gestures stay anchored to the right track.
 */
private class QueueKeyAssigner {
    private var nextUid = 1L
    private var previous: List<KeyedQueueItem> = emptyList()
    private val dismissedUids = mutableSetOf<Long>()

    fun markRemoved(uid: Long) {
        dismissedUids.add(uid)
    }

    fun assign(items: List<Track>): List<KeyedQueueItem> {
        val usedPrev = BooleanArray(previous.size)
        val result = arrayOfNulls<KeyedQueueItem>(items.size)

        // Pass 1: preserve UIDs for unchanged index + track.id matches
        for (i in items.indices) {
            if (i < previous.size) {
                val prev = previous[i]
                if (!usedPrev[i] && prev.uid !in dismissedUids && prev.track.id == items[i].id) {
                    usedPrev[i] = true
                    result[i] = KeyedQueueItem(prev.uid, items[i])
                }
            }
        }

        // Pass 2: match moved/shifted items by closest unused track.id match
        for (i in items.indices) {
            if (result[i] != null) continue
            val trackId = items[i].id
            var bestIdx = -1
            var bestDist = Int.MAX_VALUE
            for (j in previous.indices) {
                if (usedPrev[j]) continue
                val prev = previous[j]
                if (prev.uid in dismissedUids) continue
                if (prev.track.id == trackId) {
                    val dist = abs(j - i)
                    if (dist < bestDist) {
                        bestDist = dist
                        bestIdx = j
                    }
                }
            }
            if (bestIdx != -1) {
                usedPrev[bestIdx] = true
                result[i] = KeyedQueueItem(previous[bestIdx].uid, items[i])
            } else {
                result[i] = KeyedQueueItem(nextUid++, items[i])
            }
        }

        val finalList = result.mapNotNull { it }
        val activeUids = finalList.map { it.uid }.toSet()
        dismissedUids.retainAll(activeUids)
        previous = finalList
        return finalList
    }
}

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
    val density = LocalDensity.current
    val rowHeightPx = with(density) { 64.dp.toPx() }
    val dragElevationPx = with(density) { 10.dp.toPx() }

    val currentTrack = queue.getOrNull(currentIndex)
    val upcomingStart = (currentIndex + 1).coerceAtMost(queue.size)
    val upcoming = if (upcomingStart < queue.size) queue.subList(upcomingStart, queue.size) else emptyList()

    val keyAssigner = remember { QueueKeyAssigner() }
    val keyedUpcoming = remember(upcoming) { keyAssigner.assign(upcoming) }

    var draggingUid by remember { mutableLongStateOf(-1L) }
    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragAccumulatedPx by remember { mutableFloatStateOf(0f) }

    val latestUpcomingStart by rememberUpdatedState(upcomingStart)
    val latestQueueLastIndex by rememberUpdatedState(queue.lastIndex)
    val latestOnMoveItem by rememberUpdatedState(onMoveItem)
    val latestOnRemoveItem by rememberUpdatedState(onRemoveItem)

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
                    items = keyedUpcoming,
                    key = { _, entry -> entry.uid },
                ) { localIdx, entry ->
                    val track = entry.track
                    val globalIdx = upcomingStart + localIdx
                    val latestGlobalIdx by rememberUpdatedState(globalIdx)
                    val isDraggingThis = draggingUid == entry.uid
                    val dismissState = rememberSwipeToDismissBoxState()

                    val rowScale by animateFloatAsState(
                        targetValue = if (isDraggingThis) 1.02f else 1f,
                        label = "queueRowScale",
                    )
                    val rowElevation by animateFloatAsState(
                        targetValue = if (isDraggingThis) dragElevationPx else 0f,
                        label = "queueRowElevation",
                    )
                    val rowBg by animateColorAsState(
                        targetValue = if (isDraggingThis) SpotifyElevated else SpotifySurface,
                        label = "queueRowBg",
                    )
                    val rowBorder by animateColorAsState(
                        targetValue = if (isDraggingThis) SpotifyGreen.copy(alpha = 0.5f) else Color.Transparent,
                        label = "queueRowBorder",
                    )
                    val rowShape = if (isDraggingThis) RoundedCornerShape(8.dp) else RoundedCornerShape(0.dp)

                    SwipeToDismissBox(
                        state = dismissState,
                        enableDismissFromStartToEnd = false,
                        enableDismissFromEndToStart = draggingUid == -1L,
                        onDismiss = { direction ->
                            if (direction == SwipeToDismissBoxValue.EndToStart && !isDraggingThis) {
                                keyAssigner.markRemoved(entry.uid)
                                latestOnRemoveItem(latestGlobalIdx)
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
                            .graphicsLayer {
                                translationY = if (isDraggingThis) dragAccumulatedPx else 0f
                                scaleX = rowScale
                                scaleY = rowScale
                                shadowElevation = rowElevation
                                shape = rowShape
                                clip = isDraggingThis
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(rowBg, rowShape)
                                .border(1.dp, rowBorder, rowShape)
                                .clickable { onSelectIndex(latestGlobalIdx) }
                                .padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TrackArtwork(track.artworkPath, track.displayTitle, Modifier.size(44.dp), RoundedCornerShape(4.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.displayTitle, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(track.displayArtist, style = MaterialTheme.typography.bodySmall, color = SpotifyGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            // Drag-to-reorder handle (keyed by stable UID so gesture survives swaps)
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .pointerInput(entry.uid) {
                                        detectVerticalDragGestures(
                                            onDragStart = {
                                                draggingUid = entry.uid
                                                draggingIndex = latestGlobalIdx
                                                dragAccumulatedPx = 0f
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            },
                                            onDragEnd = {
                                                draggingUid = -1L
                                                draggingIndex = -1
                                                dragAccumulatedPx = 0f
                                            },
                                            onDragCancel = {
                                                draggingUid = -1L
                                                draggingIndex = -1
                                                dragAccumulatedPx = 0f
                                            },
                                            onVerticalDrag = { change, dragAmount ->
                                                change.consume()
                                                dragAccumulatedPx += dragAmount
                                                val steps = (dragAccumulatedPx / rowHeightPx).toInt()
                                                if (steps != 0 && draggingIndex != -1) {
                                                    val maxIdx = latestQueueLastIndex.coerceAtLeast(latestUpcomingStart)
                                                    val target = (draggingIndex + steps).coerceIn(latestUpcomingStart, maxIdx)
                                                    if (target != draggingIndex) {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        latestOnMoveItem(draggingIndex, target)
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
