package com.musiccc.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musiccc.player.data.model.Track
import com.musiccc.player.data.model.formatTotalDurationHuman
import com.musiccc.player.ui.components.AlbumArtwork
import com.musiccc.player.ui.components.QueueDropTarget
import com.musiccc.player.ui.components.TrackRow
import com.musiccc.player.ui.components.rememberSubtleArtTint
import com.musiccc.player.ui.theme.SpotifyAccentInk
import com.musiccc.player.ui.theme.SpotifyBlack
import com.musiccc.player.ui.theme.SpotifyCard
import com.musiccc.player.ui.theme.SpotifyElevated
import com.musiccc.player.ui.theme.SpotifyGray
import com.musiccc.player.ui.theme.SpotifyGreen
import com.musiccc.player.ui.theme.SpotifyMuted
import com.musiccc.player.ui.theme.SpotifyWhite

@Composable
fun AlbumDetailScreen(
    albumName: String,
    tracks: List<Track>,
    currentTrackId: String?,
    isPlaying: Boolean,
    dynamicTintEnabled: Boolean,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onOpenArtist: (String) -> Unit,
    onPlayAll: (List<Track>) -> Unit,
    onShufflePlay: (List<Track>) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onTrackMore: (Track) -> Unit,
    onDragDropped: (Track, QueueDropTarget) -> Unit,
) {
    val artPath = remember(tracks) { tracks.firstNotNullOfOrNull { it.artworkPath } }
    val primaryArtist = remember(tracks) {
        tracks.flatMap { it.artistNames }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key ?: "Unknown Artist"
    }
    val year = remember(tracks) { tracks.maxOfOrNull { it.year } ?: 0 }
    val rawTint = rememberSubtleArtTint(artPath, dynamicTintEnabled, SpotifyElevated)
    val headerTint = if (dynamicTintEnabled) lerp(SpotifyBlack, rawTint, 0.34f) else SpotifyCard
    val sortedTracks = remember(tracks) {
        tracks.sortedWith(compareBy({ if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }, { it.displayTitle.lowercase() }))
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SpotifyBlack),
        contentPadding = PaddingValues(bottom = bottomPadding.calculateBottomPadding() + 24.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(headerTint, SpotifyBlack)))
                    .padding(top = 8.dp, bottom = 14.dp),
            ) {
                IconButton(onClick = onBack, modifier = Modifier.padding(start = 4.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = SpotifyWhite)
                }
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    AlbumArtwork(
                        artworkPath = artPath,
                        albumName = albumName,
                        modifier = Modifier.size(208.dp),
                        shape = RoundedCornerShape(12.dp),
                        iconSize = 64.dp,
                    )
                }
                Spacer(Modifier.height(20.dp))
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(albumName, style = MaterialTheme.typography.headlineMedium, color = SpotifyWhite, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = primaryArtist,
                        style = MaterialTheme.typography.titleSmall,
                        color = SpotifyWhite,
                        modifier = Modifier.clickable { onOpenArtist(primaryArtist) },
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = buildString {
                            append("Album")
                            if (year > 0) append(" · $year")
                            append(" · ${tracks.size} ${if (tracks.size == 1) "song" else "songs"} · ${formatTotalDurationHuman(tracks.sumOf { it.durationMs })}")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = SpotifyMuted,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                ) {
                    IconButton(onClick = { onShufflePlay(sortedTracks) }, enabled = sortedTracks.isNotEmpty(), modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Rounded.Shuffle, "Shuffle", tint = SpotifyGreen, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(SpotifyGreen)
                            .clickable(enabled = sortedTracks.isNotEmpty()) { onPlayAll(sortedTracks) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.PlayArrow, "Play", tint = SpotifyAccentInk, modifier = Modifier.size(28.dp))
                    }
                }
            }
        }

        itemsIndexed(sortedTracks, key = { _, t -> t.id }) { idx, track ->
            TrackRow(
                track = track,
                isCurrentTrack = track.id == currentTrackId,
                isPlaying = isPlaying,
                onClick = { onPlayTrack(track, sortedTracks) },
                onMoreClick = { onTrackMore(track) },
                onDragDropped = onDragDropped,
                showArtwork = false,
                showDuration = true,
                trackIndexNumber = if (track.trackNumber > 0) track.trackNumber else idx + 1,
            )
        }
    }
}
