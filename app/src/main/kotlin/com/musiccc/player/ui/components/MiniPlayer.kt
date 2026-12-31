package com.musiccc.player.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.musiccc.player.data.model.Track
import com.musiccc.player.ui.theme.SpotifyBlack
import com.musiccc.player.ui.theme.AccentTheme
import com.musiccc.player.ui.theme.DiamondIcon
import com.musiccc.player.ui.theme.DiamondPrism
import com.musiccc.player.ui.theme.LocalAccentTheme
import com.musiccc.player.ui.theme.SpotifyElevated
import com.musiccc.player.ui.theme.SpotifyGray
import com.musiccc.player.ui.theme.SpotifyGreen
import com.musiccc.player.ui.theme.SpotifyWhite
import com.musiccc.player.ui.theme.diamondChromaticGlow
import com.musiccc.player.ui.theme.UnslopEaseOut
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MiniPlayer(
    track: Track,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    dynamicTintEnabled: Boolean,
    onOpenNowPlaying: () -> Unit,
    onPlayPause: () -> Unit,
    onToggleLike: () -> Unit,
    onSwipeNext: () -> Unit,
    onSwipePrevious: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val outputDevice = rememberAudioOutputDevice()
    val dragController = LocalDragToQueueController.current
    val haptics = LocalHapticFeedback.current
    val rawTint = rememberSubtleArtTint(track.artworkPath, dynamicTintEnabled, SpotifyElevated)
    val bgColor by animateColorAsState(
        targetValue = if (dynamicTintEnabled) lerp(SpotifyBlack, rawTint, 0.48f) else SpotifyElevated,
        animationSpec = tween(360, easing = UnslopEaseOut),
        label = "miniBg",
    )

    val dragOffsetX = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val latestOnSwipeNext by rememberUpdatedState(onSwipeNext)
    val latestOnSwipePrevious by rememberUpdatedState(onSwipePrevious)

    val swipeThreshold = 90f
    val currentDrag = dragOffsetX.value
    val prevChevronAlpha = ((currentDrag - 30f) / (swipeThreshold - 30f)).coerceIn(0f, 1f)
    val nextChevronAlpha = ((-currentDrag - 30f) / (swipeThreshold - 30f)).coerceIn(0f, 1f)

    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val outerShape = RoundedCornerShape(8.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .onGloballyPositioned { dragController?.setMiniPlayerBounds(it.boundsInWindow()) }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val value = dragOffsetX.value
                        if (value < -swipeThreshold) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            latestOnSwipeNext()
                        } else if (value > swipeThreshold) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            latestOnSwipePrevious()
                        }
                        scope.launch {
                            dragOffsetX.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(220, easing = UnslopEaseOut),
                            )
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            dragOffsetX.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(220, easing = UnslopEaseOut),
                            )
                        }
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        scope.launch {
                            dragOffsetX.snapTo((dragOffsetX.value + dragAmount).coerceIn(-160f, 160f))
                        }
                    },
                )
            }
            .clip(outerShape)
            .clickable(onClick = onOpenNowPlaying),
        shape = outerShape,
        color = bgColor,
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (prevChevronAlpha > 0f) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = null,
                        tint = if (currentDrag > swipeThreshold) SpotifyGreen else SpotifyGray,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 8.dp)
                            .size(18.dp)
                            .graphicsLayer { alpha = prevChevronAlpha },
                    )
                }
                if (nextChevronAlpha > 0f) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = if (currentDrag < -swipeThreshold) SpotifyGreen else SpotifyGray,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 8.dp)
                            .size(18.dp)
                            .graphicsLayer { alpha = nextChevronAlpha },
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .offset { IntOffset((dragOffsetX.value * 0.35f).roundToInt(), 0) }
                        .padding(start = 8.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TrackArtwork(
                        artworkPath = track.artworkPath,
                        fallbackSeed = track.displayTitle,
                        modifier = Modifier.size(42.dp),
                        shape = RoundedCornerShape(4.dp),
                        iconSize = 20.dp,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.displayTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = SpotifyWhite,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = track.displayArtist,
                            style = MaterialTheme.typography.bodySmall,
                            color = SpotifyWhite.copy(alpha = 0.68f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = { openAudioOutputPanel(context) },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = outputDevice.icon,
                            contentDescription = outputDevice.label,
                            tint = if (outputDevice.isExternal) SpotifyGreen else SpotifyWhite.copy(alpha = 0.90f),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    IconButton(onClick = onPlayPause, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = SpotifyWhite,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }
            val isDiamond = LocalAccentTheme.current == AccentTheme.DIAMOND
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .height(2.dp)
                    .background(SpotifyWhite.copy(alpha = 0.22f)),
            ) {
                if (isDiamond) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(2.dp)
                            .diamondChromaticGlow(isCircle = false, cornerRadius = 1.dp, scale = 0.45f, glowScale = 0.7f)
                            .background(DiamondPrism.barBrush()),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(2.dp)
                            .background(SpotifyWhite),
                    )
                }
            }
        }
    }
}
