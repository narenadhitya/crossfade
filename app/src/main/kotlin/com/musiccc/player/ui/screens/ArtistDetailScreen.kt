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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import com.musiccc.player.data.model.AlbumSummary
import com.musiccc.player.data.model.Track
import com.musiccc.player.data.model.formatTotalDurationHuman
import com.musiccc.player.ui.components.AlbumArtwork
import com.musiccc.player.ui.components.ArtistArtwork
import com.musiccc.player.ui.components.QueueDropTarget
import com.musiccc.player.ui.components.SectionHeader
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
fun ArtistDetailScreen(
    artistName: String,
    tracks: List<Track>,
    currentTrackId: String?,
    isPlaying: Boolean,
    dynamicTintEnabled: Boolean,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onPlayAll: (List<Track>) -> Unit,
    onShufflePlay: (List<Track>) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onTrackMore: (Track) -> Unit,
    onDragDropped: (Track, QueueDropTarget) -> Unit,
) {
    val artPath = remember(tracks) { tracks.firstNotNullOfOrNull { it.artworkPath } }
    val rawTint = rememberSubtleArtTint(artPath, dynamicTintEnabled, SpotifyElevated)
    val headerTint = if (dynamicTintEnabled) lerp(SpotifyBlack, rawTint, 0.34f) else SpotifyCard

    val sortedTracks = remember(tracks) {
        tracks.sortedWith(compareByDescending<Track> { it.playCount }.thenBy { it.displayTitle.lowercase() })
    }
    val artistAlbums = remember(tracks) {
        tracks.groupBy { it.displayAlbum }.map { (album, list) ->
            AlbumSummary(
                name = album,
                artist = artistName,
                year = list.maxOfOrNull { it.year } ?: 0,
                trackCount = list.size,
                totalDurationMs = list.sumOf { it.durationMs },
                artworkPath = list.firstNotNullOfOrNull { it.artworkPath },
            )
        }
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
                    ArtistArtwork(artPath, artistName, Modifier.size(164.dp), iconSize = 60.dp)
                }
                Spacer(Modifier.height(16.dp))
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(artistName, style = MaterialTheme.typography.headlineLarge, color = SpotifyWhite, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${tracks.size} ${if (tracks.size == 1) "song" else "songs"} · ${artistAlbums.size} ${if (artistAlbums.size == 1) "album" else "albums"} · ${formatTotalDurationHuman(tracks.sumOf { it.durationMs })}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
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

        if (artistAlbums.isNotEmpty()) {
            item {
                SectionHeader("Albums")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(artistAlbums, key = { it.name }) { album ->
                        Column(
                            modifier = Modifier
                                .width(138.dp)
                                .clickable { onOpenAlbum(album.name) },
                        ) {
                            AlbumArtwork(album.artworkPath, album.name, Modifier.size(138.dp), shape = RoundedCornerShape(8.dp), iconSize = 40.dp)
                            Spacer(Modifier.height(6.dp))
                            Text(album.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = if (album.year > 0) "${album.year} • ${album.trackCount} songs" else "${album.trackCount} songs",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }

        item { SectionHeader("Songs") }
        itemsIndexed(sortedTracks, key = { _, t -> t.id }) { idx, track ->
            TrackRow(
                track = track,
                isCurrentTrack = track.id == currentTrackId,
                isPlaying = isPlaying,
                onClick = { onPlayTrack(track, sortedTracks) },
                onMoreClick = { onTrackMore(track) },
                onDragDropped = onDragDropped,
                trackIndexNumber = idx + 1,
            )
        }
    }
}
