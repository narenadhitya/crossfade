package com.musiccc.player.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import com.musiccc.player.ui.theme.DiamondGemIndicator
import com.musiccc.player.ui.theme.DiamondIcon
import com.musiccc.player.ui.theme.DiamondPlayButton
import com.musiccc.player.ui.theme.DiamondPrism
import com.musiccc.player.ui.theme.SpotifyBlack
import com.musiccc.player.ui.theme.SpotifyCard
import com.musiccc.player.ui.theme.SpotifyElevated
import com.musiccc.player.ui.theme.SpotifyGray
import com.musiccc.player.ui.theme.SpotifyGreen
import com.musiccc.player.ui.theme.SpotifyWhite
import com.musiccc.player.ui.theme.diamondChromaticGlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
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
        targetValue = if (dynamicTintEnabled) lerp(SpotifyCard, rawTint, 0.28f) else SpotifyElevated,
        animationSpec = tween(500),
        label = "npPill",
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

        // Subtle active Sleep Timer pill (tappable to adjust/cancel)
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.animation.AnimatedVisibility(visible = playerState.sleepTimer.active) {
                val timerText = if (playerState.sleepTimer.endOfTrack) {
                    "Sleep after this track"
                } else {
                    "Sleep in ${playerState.sleepTimer.label}"
                }
                Surface(
                    modifier = Modifier
                        .padding(bottom = 2.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenSleepTimer),
                    shape = CircleShape,
                    color = SpotifyGreen.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SpotifyGreen.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = SpotifyGreen,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = timerText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = SpotifyGreen,
                            maxLines = 1,
                        )
                    }
                }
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
                if (track.isLiked) {
                    DiamondIcon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "Remove like",
                        tint = DiamondPrism.Accent,
                        fringeOffset = 1.3.dp,
                        iconModifier = Modifier.size(28.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AddCircleOutline,
                        contentDescription = "Like song",
                        tint = SpotifyWhite,
                        modifier = Modifier.size(28.dp),
                    )
                }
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
                thumb = {
                    Box(
                        modifier = Modifier.size(18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        DiamondGemIndicator(size = 10.dp, glowScale = 0.75f)
                    }
                },
                track = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(SpotifyWhite.copy(alpha = 0.22f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(displayProgress.coerceIn(0f, 1f))
                                .height(4.dp)
                                .diamondChromaticGlow(isCircle = false, cornerRadius = 2.dp, scale = 0.5f, glowScale = 0.85f)
                                .background(DiamondPrism.barBrush()),
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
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
                    if (playerState.shuffleEnabled) {
                        DiamondIcon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = DiamondPrism.Accent,
                            fringeOffset = 1.2.dp,
                            iconModifier = Modifier.size(25.dp),
                        )
                        DiamondGemIndicator(
                            size = 4.dp,
                            glowScale = 0.45f,
                            modifier = Modifier.padding(top = 3.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = SpotifyWhite,
                            modifier = Modifier.size(25.dp),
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
            DiamondPlayButton(
                icon = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                onClick = onPlayPause,
                size = 66.dp,
                iconSize = 38.dp,
            )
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
                val repeatIcon = if (playerState.repeatMode == RepeatModeState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat
                if (playerState.repeatMode != RepeatModeState.OFF) {
                    DiamondIcon(
                        imageVector = repeatIcon,
                        contentDescription = "Repeat mode",
                        tint = DiamondPrism.Accent,
                        fringeOffset = 1.1.dp,
                        iconModifier = Modifier.size(22.dp),
                    )
                } else {
                    Icon(
                        imageVector = repeatIcon,
                        contentDescription = "Repeat mode",
                        tint = SpotifyGray,
                        modifier = Modifier.size(22.dp),
                    )
                }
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

        // Bottom "Explore [Artist]" pill card — sleek & subtle
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onOpenArtist(track.displayArtist) },
            color = explorePillBg,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, SpotifyWhite.copy(alpha = 0.08f)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Explore ${track.displayArtist}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = SpotifyWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = SpotifyGray,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
