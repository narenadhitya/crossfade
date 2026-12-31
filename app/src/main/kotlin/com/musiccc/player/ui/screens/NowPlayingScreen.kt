package com.musiccc.player.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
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
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musiccc.player.data.model.RepeatModeState
import com.musiccc.player.data.model.formatDuration
import com.musiccc.player.playback.PlayerUiState
import com.musiccc.player.ui.components.TrackArtwork
import com.musiccc.player.ui.components.rememberSubtleArtTint
import com.musiccc.player.ui.theme.SpotifyBlack
import com.musiccc.player.ui.theme.SpotifyCard
import com.musiccc.player.ui.theme.SpotifyElevated
import com.musiccc.player.ui.theme.SpotifyGray
import com.musiccc.player.ui.theme.SpotifyGreen
import com.musiccc.player.ui.theme.SpotifyTrueBlack
import com.musiccc.player.ui.theme.SpotifyWhite
import kotlinx.coroutines.flow.distinctUntilChanged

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
    onOpenSleepTimer: () -> Unit,
    onOpenTrackOptions: () -> Unit,
    onOpenArtist: (String) -> Unit,
    onEditTags: () -> Unit,
) {
    val track = playerState.currentTrack ?: return
    val rawTint = rememberSubtleArtTint(track.artworkPath, dynamicTintEnabled, SpotifyElevated)
    // Subtle gradient per user answer #23 ("subtle not too much")
    val topBg by animateColorAsState(
        targetValue = if (dynamicTintEnabled) lerp(SpotifyBlack, rawTint, 0.36f) else SpotifyCard,
        animationSpec = tween(500),
        label = "npTop",
    )
    val midBg by animateColorAsState(
        targetValue = if (dynamicTintEnabled) lerp(SpotifyBlack, rawTint, 0.14f) else SpotifyBlack,
        animationSpec = tween(500),
        label = "npMid",
    )
    val explorePillBg by animateColorAsState(
        targetValue = if (dynamicTintEnabled) lerp(SpotifyElevated, rawTint, 0.42f) else SpotifyElevated,
        animationSpec = tween(500),
        label = "npPill",
    )

    // Swipeable album art pager synced with active queue (#25)
    val queueSize = playerState.queue.size.coerceAtLeast(1)
    val safeCurrentIndex = playerState.currentIndex.coerceIn(0, queueSize - 1)
    val pagerState = rememberPagerState(initialPage = safeCurrentIndex, pageCount = { queueSize })

    LaunchedEffect(safeCurrentIndex, queueSize) {
        if (pagerState.currentPage != safeCurrentIndex && !pagerState.isScrollInProgress) {
            pagerState.animateScrollToPage(safeCurrentIndex)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { settled ->
                if (settled != playerState.currentIndex && settled in playerState.queue.indices) {
                    onSkipToIndex(settled)
                }
            }
    }

    var isSeeking by remember { mutableStateOf(false) }
    var seekSliderValue by remember { mutableFloatStateOf(0f) }
    val duration = playerState.durationMs.coerceAtLeast(1L)
    val displayProgress = if (isSeeking) seekSliderValue else (playerState.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    val displayPositionMs = if (isSeeking) (seekSliderValue * duration).toLong() else playerState.positionMs

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(topBg, midBg, SpotifyBlack)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(bottom = 10.dp),
    ) {
        // Top header matching Screenshot 1
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onCollapse) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Minimize player",
                    tint = SpotifyWhite,
                    modifier = Modifier.size(32.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "PLAYING FROM",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp, fontSize = 10.sp),
                    color = SpotifyGray,
                )
                Text(
                    text = playerState.playlistContextName.ifBlank { track.folderPath.ifBlank { "Local Library" } },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = SpotifyWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onOpenTrackOptions) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Song options",
                    tint = SpotifyWhite,
                )
            }
        }

        // Swipeable Album Art Pager
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 24.dp),
                pageSpacing = 16.dp,
                modifier = Modifier.fillMaxWidth(),
            ) { page ->
                val item = playerState.queue.getOrNull(page) ?: track
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    TrackArtwork(
                        artworkPath = item.artworkPath,
                        fallbackSeed = item.displayTitle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .shadow(24.dp, RoundedCornerShape(10.dp)),
                        shape = RoundedCornerShape(10.dp),
                        iconSize = 96.dp,
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Track metadata row (thumbnail + title/artist + Like/Add button — matches Screenshot 1!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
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
                Text(
                    text = track.displayArtist,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Normal),
                    color = SpotifyGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { onOpenArtist(track.displayArtist) },
                )
            }
            IconButton(onClick = onToggleLike) {
                Icon(
                    imageVector = if (track.isLiked) Icons.Rounded.Favorite else Icons.Rounded.AddCircleOutline,
                    contentDescription = if (track.isLiked) "Remove like" else "Like song",
                    tint = if (track.isLiked) SpotifyGreen else SpotifyWhite,
                    modifier = Modifier.size(28.dp),
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Seek bar + elapsed / total duration
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Slider(
                value = displayProgress,
                onValueChange = {
                    isSeeking = true
                    seekSliderValue = it
                },
                onValueChangeFinished = {
                    onSeek((seekSliderValue * duration).toLong())
                    isSeeking = false
                },
                colors = SliderDefaults.colors(
                    thumbColor = SpotifyWhite,
                    activeTrackColor = SpotifyWhite,
                    inactiveTrackColor = SpotifyWhite.copy(alpha = 0.25f),
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatDuration(displayPositionMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = SpotifyGray,
                )
                Text(
                    text = formatDuration(playerState.durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = SpotifyGray,
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Main playback controls (Shuffle, Prev, giant white Play/Pause, Next, Sleep Timer)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            IconButton(onClick = onToggleShuffle) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playerState.shuffleEnabled) SpotifyGreen else SpotifyWhite,
                        modifier = Modifier.size(25.dp),
                    )
                    if (playerState.shuffleEnabled) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(SpotifyGreen),
                        )
                    }
                }
            }
            IconButton(onClick = onSkipPrevious, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous",
                    tint = SpotifyWhite,
                    modifier = Modifier.size(38.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .clip(CircleShape)
                    .background(SpotifyWhite)
                    .clickable(onClick = onPlayPause),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                    tint = SpotifyTrueBlack,
                    modifier = Modifier.size(38.dp),
                )
            }
            IconButton(onClick = onSkipNext, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = SpotifyWhite,
                    modifier = Modifier.size(38.dp),
                )
            }
            IconButton(onClick = onOpenSleepTimer) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = "Sleep timer",
                        tint = if (playerState.sleepTimer.active) SpotifyGreen else SpotifyWhite,
                        modifier = Modifier.size(25.dp),
                    )
                    if (playerState.sleepTimer.active) {
                        Text(
                            text = if (playerState.sleepTimer.endOfTrack) "End" else playerState.sleepTimer.label.substringBefore(" "),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = SpotifyGreen,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Utility row (Repeat, Edit Tags, Queue)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onCycleRepeat) {
                Icon(
                    imageVector = if (playerState.repeatMode == RepeatModeState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = "Repeat mode",
                    tint = if (playerState.repeatMode == RepeatModeState.OFF) SpotifyGray else SpotifyGreen,
                    modifier = Modifier.size(22.dp),
                )
            }
            IconButton(onClick = onEditTags) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Edit tags",
                    tint = SpotifyGray,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = onOpenQueue) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = "Queue",
                    tint = SpotifyWhite,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Bottom "Explore [Artist]" pill card matching Screenshot 1!
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { onOpenArtist(track.displayArtist) },
            color = explorePillBg,
            shape = RoundedCornerShape(14.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Explore ${track.displayArtist}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = SpotifyWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = SpotifyWhite,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
