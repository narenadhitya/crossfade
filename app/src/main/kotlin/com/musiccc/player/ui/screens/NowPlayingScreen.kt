package com.musiccc.player.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musiccc.player.data.model.RepeatModeState
import com.musiccc.player.data.model.formatDuration
import com.musiccc.player.playback.PlayerUiState
import com.musiccc.player.ui.components.StudioSlider
import com.musiccc.player.ui.components.TrackArtwork
import com.musiccc.player.ui.components.openAudioOutputPanel
import com.musiccc.player.ui.components.rememberAudioOutputDevice
import com.musiccc.player.ui.components.rememberSubtleArtTint
import com.musiccc.player.ui.theme.SpotifyAccentInk
import com.musiccc.player.ui.theme.SpotifyBlack
import com.musiccc.player.ui.theme.SpotifyCard
import com.musiccc.player.ui.theme.SpotifyElevated
import com.musiccc.player.ui.theme.SpotifyGray
import com.musiccc.player.ui.theme.SpotifyGreen
import com.musiccc.player.ui.theme.SpotifyMuted
import com.musiccc.player.ui.theme.SpotifyWhite
import com.musiccc.player.ui.theme.UnslopEaseOut
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingScreen(
    playerState: PlayerUiState,
    dynamicTintEnabled: Boolean,
    onCollapse: () -> Unit,
    onPlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipToIndex: (Int) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenTrackOptions: () -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    val context = LocalContext.current
    val outputDevice = rememberAudioOutputDevice()
    val track = playerState.currentTrack ?: return
    val rawTint = rememberSubtleArtTint(track.artworkPath, dynamicTintEnabled, SpotifyElevated)
    val topBg by animateColorAsState(
        targetValue = if (dynamicTintEnabled) lerp(SpotifyBlack, rawTint, 0.32f) else SpotifyCard,
        animationSpec = tween(420, easing = UnslopEaseOut),
        label = "npTop",
    )
    val midBg by animateColorAsState(
        targetValue = if (dynamicTintEnabled) lerp(SpotifyBlack, rawTint, 0.12f) else SpotifyBlack,
        animationSpec = tween(420, easing = UnslopEaseOut),
        label = "npMid",
    )

    // Swipeable album art pager synced safely with dynamic queue size changes
    val queueSize = playerState.queue.size.coerceAtLeast(1)
    val safeCurrentIndex = playerState.currentIndex.coerceIn(0, queueSize - 1)
    val pagerState = rememberPagerState(initialPage = safeCurrentIndex, pageCount = { queueSize })

    val latestCurrentIndex by rememberUpdatedState(playerState.currentIndex)
    val latestQueueSize by rememberUpdatedState(playerState.queue.size)
    val latestOnSkipToIndex by rememberUpdatedState(onSkipToIndex)

    var lastProgrammaticPage by remember { mutableIntStateOf(safeCurrentIndex) }
    var userInitiatedDrag by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.interactionSource) {
        pagerState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                userInitiatedDrag = true
            }
        }
    }

    LaunchedEffect(safeCurrentIndex, queueSize) {
        lastProgrammaticPage = safeCurrentIndex
        if (pagerState.currentPage != safeCurrentIndex && !pagerState.isScrollInProgress) {
            userInitiatedDrag = false
            val distance = abs(pagerState.currentPage - safeCurrentIndex)
            if (distance > 1) {
                pagerState.scrollToPage(safeCurrentIndex)
            } else {
                pagerState.animateScrollToPage(safeCurrentIndex)
            }
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.isScrollInProgress to pagerState.settledPage }
            .distinctUntilChanged()
            .collect { (inProgress, settled) ->
                if (!inProgress && userInitiatedDrag) {
                    userInitiatedDrag = false
                    if (settled != latestCurrentIndex &&
                        settled != lastProgrammaticPage &&
                        settled in 0 until latestQueueSize
                    ) {
                        lastProgrammaticPage = settled
                        latestOnSkipToIndex(settled)
                    }
                }
            }
    }

    var isSeeking by remember { mutableStateOf(false) }
    var seekSliderValue by remember { mutableFloatStateOf(0f) }
    var showRemainingTime by remember { mutableStateOf(false) }
    val duration = playerState.durationMs.coerceAtLeast(1L)
    val displayProgress = if (isSeeking) seekSliderValue else (playerState.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    val displayPositionMs = if (isSeeking) (seekSliderValue * duration).toLong() else playerState.positionMs
    val remainingMs = (playerState.durationMs - displayPositionMs).coerceAtLeast(0L)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(topBg, midBg, SpotifyBlack)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(bottom = 10.dp),
    ) {
        // Top header (56dp tall, sentence-case context label)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onCollapse, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Minimize player",
                    tint = SpotifyWhite,
                    modifier = Modifier.size(28.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Playing from",
                    style = MaterialTheme.typography.labelSmall,
                    color = SpotifyMuted,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = playerState.playlistContextName.ifBlank { track.folderPath.ifBlank { "Local library" } },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = SpotifyWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onOpenTrackOptions, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Song options",
                    tint = SpotifyWhite,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        // Swipeable album art pager (hairline edge instead of heavy glow shadow)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth(),
            ) { page ->
                val item = playerState.queue.getOrNull(page) ?: track
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    TrackArtwork(
                        artworkPath = item.artworkPath,
                        fallbackSeed = item.displayTitle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f),
                        shape = RoundedCornerShape(12.dp),
                        iconSize = 84.dp,
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Track metadata row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackArtwork(
                artworkPath = track.artworkPath,
                fallbackSeed = track.displayTitle,
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(6.dp),
                iconSize = 20.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.displayTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = SpotifyWhite,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = track.displayArtist,
                    style = MaterialTheme.typography.bodyLarge,
                    color = SpotifyGray,
                    maxLines = 1,
                    modifier = Modifier
                        .basicMarquee(iterations = Int.MAX_VALUE)
                        .clickable { onOpenArtist(track.displayArtist) },
                )
            }
            IconButton(onClick = onToggleLike, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = if (track.isLiked) Icons.Rounded.Favorite else Icons.Rounded.AddCircleOutline,
                    contentDescription = if (track.isLiked) "Remove like" else "Like song",
                    tint = if (track.isLiked) SpotifyGreen else SpotifyGray,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Slim studio seek bar + tabular timestamps
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
        ) {
            StudioSlider(
                value = displayProgress,
                onValueChange = {
                    isSeeking = true
                    seekSliderValue = it
                },
                onValueChangeFinished = {
                    onSeek((seekSliderValue * duration).toLong())
                    isSeeking = false
                },
                activeColor = SpotifyWhite,
                inactiveColor = SpotifyWhite.copy(alpha = 0.18f),
                thumbColor = SpotifyWhite,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatDuration(displayPositionMs),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = SpotifyGray,
                )
                Text(
                    text = if (showRemainingTime) "-${formatDuration(remainingMs)}" else formatDuration(playerState.durationMs),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = SpotifyGray,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { showRemainingTime = !showRemainingTime }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Main playback controls locked on one exact horizontal centerline
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleShuffle),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (playerState.shuffleEnabled) SpotifyGreen else SpotifyGray,
                    modifier = Modifier.size(22.dp),
                )
                if (playerState.shuffleEnabled) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 4.dp)
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(SpotifyGreen),
                    )
                }
            }
            IconButton(onClick = onSkipPrevious, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous",
                    tint = SpotifyWhite,
                    modifier = Modifier.size(34.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(SpotifyWhite)
                    .clickable(onClick = onPlayPause),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                    tint = SpotifyAccentInk,
                    modifier = Modifier.size(34.dp),
                )
            }
            IconButton(onClick = onSkipNext, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = SpotifyWhite,
                    modifier = Modifier.size(34.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onCycleRepeat),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (playerState.repeatMode == RepeatModeState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = "Repeat mode",
                    tint = if (playerState.repeatMode == RepeatModeState.OFF) SpotifyGray else SpotifyGreen,
                    modifier = Modifier.size(22.dp),
                )
                if (playerState.repeatMode != RepeatModeState.OFF) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 4.dp)
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(SpotifyGreen),
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Utility row: active audio output device (left) and Queue button (right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { openAudioOutputPanel(context) }
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = outputDevice.icon,
                    contentDescription = "Audio output",
                    tint = if (outputDevice.isExternal) SpotifyGreen else SpotifyGray,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = outputDevice.label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (outputDevice.isExternal) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (outputDevice.isExternal) SpotifyGreen else SpotifyGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onOpenQueue, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = "Queue",
                    tint = SpotifyGray,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
