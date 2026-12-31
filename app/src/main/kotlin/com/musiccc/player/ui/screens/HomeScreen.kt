package com.musiccc.player.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musiccc.player.data.model.AlbumSummary
import com.musiccc.player.data.model.ArtistSummary
import com.musiccc.player.data.model.HomeFilter
import com.musiccc.player.data.model.PlaylistKind
import com.musiccc.player.data.model.PlaylistSummary
import com.musiccc.player.data.model.ScanProgress
import com.musiccc.player.data.model.Track
import com.musiccc.player.ui.components.AlbumArtwork
import com.musiccc.player.ui.components.ArtistArtwork
import com.musiccc.player.ui.components.EmptyFolderPrompt
import com.musiccc.player.ui.components.EqualizerBars
import com.musiccc.player.ui.components.FilterChipRow
import com.musiccc.player.ui.components.PlaylistArtwork
import com.musiccc.player.ui.components.QueueDropTarget
import com.musiccc.player.ui.components.SectionHeader
import com.musiccc.player.ui.components.TrackArtwork
import com.musiccc.player.ui.components.TrackRow
import com.musiccc.player.ui.theme.SpotifyBlack
import com.musiccc.player.ui.theme.SpotifyCard
import com.musiccc.player.ui.theme.SpotifyElevated
import com.musiccc.player.ui.theme.SpotifyGray
import com.musiccc.player.ui.theme.SpotifyGreen
import com.musiccc.player.ui.theme.SpotifyWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    selectedFilter: HomeFilter,
    onSelectFilter: (HomeFilter) -> Unit,
    hasFolderSelected: Boolean,
    scanProgress: ScanProgress,
    quickGridPlaylists: List<PlaylistSummary>,
    folderPlaylists: List<PlaylistSummary>,
    recentlyPlayed: List<Track>,
    mostPlayed: List<Track>,
    recentlyAdded: List<Track>,
    artists: List<ArtistSummary>,
    albums: List<AlbumSummary>,
    activePlaylistKey: String,
    currentTrackId: String?,
    isPlaying: Boolean,
    bottomPadding: PaddingValues,
    onPickFolder: () -> Unit,
    onRescan: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPlaylist: (PlaylistSummary) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onPlayTrack: (Track, List<Track>, String, String) -> Unit,
    onTrackMore: (Track) -> Unit,
    onDragDropped: (Track, QueueDropTarget) -> Unit,
) {
    val homeContent: @Composable () -> Unit = {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(SpotifyBlack),
            contentPadding = PaddingValues(
                top = 8.dp,
                bottom = bottomPadding.calculateBottomPadding() + 24.dp,
            ),
        ) {
            // Spotify-style top bar: avatar + filter chips + refresh icon
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(SpotifyElevated)
                            .clickable(onClick = onOpenSettings),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = SpotifyWhite,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    FilterChipRow(
                        items = HomeFilter.entries,
                        selected = selectedFilter,
                        labelOf = { it.label },
                        onSelect = onSelectFilter,
                        contentPadding = PaddingValues(horizontal = 2.dp),
                        modifier = Modifier.weight(1f),
                    )
                    if (hasFolderSelected) {
                        IconButton(
                            onClick = onRescan,
                            enabled = !scanProgress.isScanning,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Rescan music folder",
                                tint = if (scanProgress.isScanning) SpotifyGreen else SpotifyGray,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }
            }

            // Scanning progress banner
            item {
                AnimatedVisibility(visible = scanProgress.isScanning) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = scanProgress.statusText.ifBlank { "Scanning folders..." },
                            style = MaterialTheme.typography.labelMedium,
                            color = SpotifyGreen,
                        )
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape),
                            color = SpotifyGreen,
                            trackColor = SpotifyElevated,
                        )
                    }
                }
            }

            // Empty state if no music folder picked yet
            if (!hasFolderSelected || (quickGridPlaylists.isEmpty() && recentlyAdded.isEmpty() && !scanProgress.isScanning)) {
                item {
                    EmptyFolderPrompt(
                        onPickFolder = onPickFolder,
                        hasFolderButEmpty = hasFolderSelected,
                    )
                }
                return@LazyColumn
            }

            // Spotify 2-column quick access shortcut grid
            if (selectedFilter == HomeFilter.ALL || selectedFilter == HomeFilter.PLAYLISTS) {
                val gridItems = quickGridPlaylists.take(8)
                val rows = gridItems.chunked(2)
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                pair.forEach { pl ->
                                    QuickAccessTile(
                                        playlist = pl,
                                        isActive = pl.key == activePlaylistKey,
                                        isPlaying = isPlaying,
                                        onClick = { onOpenPlaylist(pl) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                }
            }

            // Recently Played shelf
            if ((selectedFilter == HomeFilter.ALL || selectedFilter == HomeFilter.RECENT) && recentlyPlayed.isNotEmpty()) {
                item {
                    SectionHeader(title = "Recently played")
                    TrackShelf(
                        tracks = recentlyPlayed,
                        contextKey = "recent",
                        contextName = "Recently Played",
                        onPlayTrack = onPlayTrack,
                    )
                    Spacer(Modifier.height(20.dp))
                }
            }

            // On Repeat (Most Played) shelf
            if ((selectedFilter == HomeFilter.ALL || selectedFilter == HomeFilter.RECENT) && mostPlayed.isNotEmpty()) {
                item {
                    SectionHeader(title = "On repeat")
                    TrackShelf(
                        tracks = mostPlayed,
                        contextKey = "on_repeat",
                        contextName = "On Repeat",
                        onPlayTrack = onPlayTrack,
                    )
                    Spacer(Modifier.height(20.dp))
                }
            }

            // Your folder playlists shelf
            if ((selectedFilter == HomeFilter.ALL || selectedFilter == HomeFilter.PLAYLISTS) && folderPlaylists.isNotEmpty()) {
                item {
                    SectionHeader(title = "Your folder playlists")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(folderPlaylists.filter { it.kind == PlaylistKind.FOLDER || it.kind == PlaylistKind.CUSTOM }, key = { it.key }) { pl ->
                            HomePlaylistCard(
                                playlist = pl,
                                onClick = { onOpenPlaylist(pl) },
                            )
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }

            // Recently Added shelf
            if ((selectedFilter == HomeFilter.ALL || selectedFilter == HomeFilter.RECENT) && recentlyAdded.isNotEmpty()) {
                item {
                    SectionHeader(title = "Recently added")
                    TrackShelf(
                        tracks = recentlyAdded,
                        contextKey = "recently_added",
                        contextName = "Recently Added",
                        onPlayTrack = onPlayTrack,
                    )
                    Spacer(Modifier.height(20.dp))
                }
            }

            // Artists view
            if ((selectedFilter == HomeFilter.ALL || selectedFilter == HomeFilter.ARTISTS) && artists.isNotEmpty()) {
                item {
                    SectionHeader(title = "Your artists")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(artists.take(15), key = { it.name }) { artist ->
                            Column(
                                modifier = Modifier
                                    .width(126.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenArtist(artist.name) }
                                    .padding(vertical = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                ArtistArtwork(
                                    artworkPath = artist.artworkPath,
                                    artistName = artist.name,
                                    modifier = Modifier.size(124.dp),
                                    iconSize = 44.dp,
                                )
                                Spacer(Modifier.height(9.dp))
                                Text(
                                    text = artist.name,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        letterSpacing = (-0.1).sp,
                                    ),
                                    color = SpotifyWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "${artist.trackCount} ${if (artist.trackCount == 1) "song" else "songs"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SpotifyGray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }

            // Albums view
            if (selectedFilter == HomeFilter.ALBUMS && albums.isNotEmpty()) {
                item {
                    SectionHeader(title = "Albums")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(albums, key = { it.name }) { album ->
                            Column(
                                modifier = Modifier
                                    .width(150.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onOpenAlbum(album.name) },
                            ) {
                                AlbumArtwork(
                                    artworkPath = album.artworkPath,
                                    albumName = album.name,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f),
                                    shape = RoundedCornerShape(6.dp),
                                    iconSize = 46.dp,
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = album.name,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        lineHeight = 17.sp,
                                        letterSpacing = (-0.1).sp,
                                    ),
                                    color = SpotifyWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = album.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SpotifyGray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
            }

            // Quick playable list under Recent filter
            if (selectedFilter == HomeFilter.RECENT && recentlyPlayed.isNotEmpty()) {
                item {
                    SectionHeader(title = "Jump back in")
                }
                items(recentlyPlayed.take(10), key = { "recent_row_${it.id}" }) { track ->
                    TrackRow(
                        track = track,
                        isCurrentTrack = track.id == currentTrackId,
                        isPlaying = isPlaying,
                        onClick = { onPlayTrack(track, recentlyPlayed, "recent", "Recently Played") },
                        onMoreClick = { onTrackMore(track) },
                        onDragDropped = onDragDropped,
                    )
                }
            }
        }
    }

    if (hasFolderSelected) {
        val pullToRefreshState = rememberPullToRefreshState()
        PullToRefreshBox(
            isRefreshing = scanProgress.isScanning,
            onRefresh = onRescan,
            state = pullToRefreshState,
            modifier = Modifier
                .fillMaxSize()
                .background(SpotifyBlack),
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullToRefreshState,
                    isRefreshing = scanProgress.isScanning,
                    modifier = Modifier.align(Alignment.TopCenter),
                    containerColor = SpotifyElevated,
                    color = SpotifyGreen,
                )
            },
        ) {
            homeContent()
        }
    } else {
        homeContent()
    }
}

@Composable
private fun QuickAccessTile(
    playlist: PlaylistSummary,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick),
        color = if (isActive) SpotifyElevated else SpotifyCard,
        shape = RoundedCornerShape(4.dp),
        border = if (isActive) BorderStroke(0.5.dp, SpotifyGreen.copy(alpha = 0.25f)) else null,
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlaylistArtwork(
                playlist = playlist,
                modifier = Modifier
                    .width(56.dp)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp),
                iconSize = 24.dp,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.1).sp,
                ),
                color = SpotifyWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = if (isActive) 6.dp else 8.dp),
            )
            if (isActive) {
                EqualizerBars(
                    isPlaying = isPlaying,
                    modifier = Modifier.padding(end = 9.dp),
                )
            }
        }
    }
}

@Composable
private fun HomePlaylistCard(
    playlist: PlaylistSummary,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(150.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
    ) {
        PlaylistArtwork(
            playlist = playlist,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
            shape = RoundedCornerShape(6.dp),
            iconSize = 48.dp,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = playlist.name,
            style = MaterialTheme.typography.titleSmall.copy(
                lineHeight = 17.sp,
                letterSpacing = (-0.1).sp,
            ),
            color = SpotifyWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "${playlist.trackCount} ${if (playlist.trackCount == 1) "song" else "songs"}",
            style = MaterialTheme.typography.bodySmall,
            color = SpotifyGray,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TrackShelf(
    tracks: List<Track>,
    contextKey: String,
    contextName: String,
    onPlayTrack: (Track, List<Track>, String, String) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(tracks.take(14), key = { "${contextKey}_${it.id}" }) { track ->
            Column(
                modifier = Modifier
                    .width(146.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onPlayTrack(track, tracks, contextKey, contextName) },
            ) {
                TrackArtwork(
                    artworkPath = track.artworkPath,
                    fallbackSeed = track.displayTitle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f),
                    shape = RoundedCornerShape(6.dp),
                    iconSize = 46.dp,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = track.displayTitle,
                    style = MaterialTheme.typography.titleSmall.copy(
                        lineHeight = 17.sp,
                        letterSpacing = (-0.1).sp,
                    ),
                    color = SpotifyWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = track.displayArtist,
                    style = MaterialTheme.typography.bodySmall,
                    color = SpotifyGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
