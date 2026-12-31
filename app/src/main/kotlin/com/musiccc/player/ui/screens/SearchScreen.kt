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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musiccc.player.data.model.ALL_SONGS_PLAYLIST_KEY
import com.musiccc.player.data.model.AlbumSummary
import com.musiccc.player.data.model.ArtistSummary
import com.musiccc.player.data.model.LIKED_PLAYLIST_KEY
import com.musiccc.player.data.model.PlaylistSummary
import com.musiccc.player.data.model.SearchFilter
import com.musiccc.player.data.model.Track
import com.musiccc.player.ui.components.AlbumArtwork
import com.musiccc.player.ui.components.ArtistArtwork
import com.musiccc.player.ui.components.FilterChipRow
import com.musiccc.player.ui.components.PlaylistArtwork
import com.musiccc.player.ui.components.QueueDropTarget
import com.musiccc.player.ui.components.SectionHeader
import com.musiccc.player.ui.components.TrackRow
import com.musiccc.player.ui.theme.BrowseCardColors
import com.musiccc.player.ui.theme.SpotifyBlack
import com.musiccc.player.ui.theme.SpotifyChipInactive
import com.musiccc.player.ui.theme.SpotifyGray
import com.musiccc.player.ui.theme.SpotifyGreen
import com.musiccc.player.ui.theme.SpotifyTrueBlack
import com.musiccc.player.ui.theme.SpotifyWhite

@Composable
fun SearchScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: (String) -> Unit,
    recentSearches: List<String>,
    onDeleteRecent: (String) -> Unit,
    onClearRecent: () -> Unit,
    allTracks: List<Track>,
    allPlaylists: List<PlaylistSummary>,
    artists: List<ArtistSummary>,
    albums: List<AlbumSummary>,
    currentTrackId: String?,
    isPlaying: Boolean,
    bottomPadding: PaddingValues,
    onOpenPlaylistKey: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onPlayTrack: (Track, List<Track>, String, String) -> Unit,
    onTrackMore: (Track) -> Unit,
    onDragDropped: (Track, QueueDropTarget) -> Unit,
    onBrowseFolders: (() -> Unit)? = null,
    onBrowseArtists: (() -> Unit)? = null,
    onBrowseAlbums: (() -> Unit)? = null,
) {
    var selectedFilter by remember { mutableStateOf(SearchFilter.ALL) }
    val q = query.trim().lowercase()

    val topPlayedTrackIds = remember(allTracks) {
        allTracks
            .filter { it.playCount > 0 }
            .sortedByDescending { it.playCount }
            .take(3)
            .map { it.id }
            .toSet()
    }

    val matchingTracks = remember(allTracks, q) {
        if (q.isEmpty()) emptyList()
        else allTracks.filter {
            it.displayTitle.lowercase().contains(q) ||
                it.displayArtist.lowercase().contains(q) ||
                it.displayAlbum.lowercase().contains(q) ||
                it.fileName.lowercase().contains(q) ||
                it.folderPath.lowercase().contains(q)
        }
    }
    val matchingPlaylists = remember(allPlaylists, q) {
        if (q.isEmpty()) emptyList()
        else allPlaylists.filter {
            it.name.lowercase().contains(q) || (it.folderPath?.lowercase()?.contains(q) == true)
        }
    }
    val matchingArtists = remember(artists, q) {
        if (q.isEmpty()) emptyList()
        else artists.filter { it.name.lowercase().contains(q) }
    }
    val matchingAlbums = remember(albums, q) {
        if (q.isEmpty()) emptyList()
        else albums.filter {
            it.name.lowercase().contains(q) || it.artist.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpotifyBlack),
    ) {
        // Header
        Text(
            text = "Search",
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
        )

        // Spotify-style white pill search bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(48.dp),
            shape = RoundedCornerShape(8.dp),
            color = SpotifyWhite,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = SpotifyTrueBlack,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Songs, folders, artists, or albums",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = Color(0xFF535353),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = SpotifyTrueBlack,
                            fontWeight = FontWeight.Medium,
                        ),
                        cursorBrush = SolidColor(SpotifyTrueBlack),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmitQuery(query) }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear",
                            tint = SpotifyTrueBlack,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        if (q.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            FilterChipRow(
                items = SearchFilter.entries,
                selected = selectedFilter,
                labelOf = { it.label },
                onSelect = { selectedFilter = it },
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 12.dp,
                bottom = bottomPadding.calculateBottomPadding() + 20.dp,
            ),
        ) {
            if (q.isEmpty()) {
                // Recent Searches
                if (recentSearches.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "Recent searches",
                            actionLabel = "Clear",
                            onActionClick = onClearRecent,
                        )
                    }
                    items(recentSearches.take(6), key = { "recent_$it" }) { term ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onQueryChange(term) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = SpotifyGray,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = term,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            IconButton(onClick = { onDeleteRecent(term) }, modifier = Modifier.size(28.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove",
                                    tint = SpotifyGray,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    item { Spacer(Modifier.height(10.dp)) }
                }

                // Spotify-style colorful Browse All grid
                item {
                    SectionHeader(title = "Browse your library")
                    Spacer(Modifier.height(4.dp))
                    val browseCards = listOf(
                        BrowseItem("All Songs", Icons.Rounded.LibraryMusic, BrowseCardColors[1]) {
                            onOpenPlaylistKey(ALL_SONGS_PLAYLIST_KEY)
                        },
                        BrowseItem("Liked Songs", Icons.Rounded.Favorite, BrowseCardColors[2]) {
                            onOpenPlaylistKey(LIKED_PLAYLIST_KEY)
                        },
                        BrowseItem("Folders", Icons.Rounded.Folder, BrowseCardColors[5]) {
                            onQueryChange("")
                            if (onBrowseFolders != null) {
                                onBrowseFolders()
                            } else {
                                allPlaylists.firstOrNull { it.folderPath != null }?.let { onOpenPlaylistKey(it.key) }
                            }
                        },
                        BrowseItem("On Repeat", Icons.Rounded.Whatshot, BrowseCardColors[0]) {
                            val top = allTracks.filter { it.playCount > 0 }.sortedByDescending { it.playCount }
                            top.firstOrNull()?.let { onPlayTrack(it, top, "on_repeat", "On Repeat") }
                        },
                        BrowseItem("Artists", Icons.Rounded.Person, BrowseCardColors[3]) {
                            if (onBrowseArtists != null) {
                                onBrowseArtists()
                            } else {
                                artists.firstOrNull()?.let { onOpenArtist(it.name) }
                            }
                        },
                        BrowseItem("Albums", Icons.Rounded.Album, BrowseCardColors[4]) {
                            if (onBrowseAlbums != null) {
                                onBrowseAlbums()
                            } else {
                                albums.firstOrNull()?.let { onOpenAlbum(it.name) }
                            }
                        },
                    )
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        browseCards.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                pair.forEach { card ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(92.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(card.color)
                                            .clickable(onClick = card.onClick)
                                            .padding(14.dp),
                                    ) {
                                        Text(
                                            text = card.title,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = SpotifyWhite,
                                            modifier = Modifier.align(Alignment.TopStart),
                                        )
                                        Icon(
                                            imageVector = card.icon,
                                            contentDescription = null,
                                            tint = SpotifyWhite.copy(alpha = 0.28f),
                                            modifier = Modifier
                                                .size(46.dp)
                                                .align(Alignment.BottomEnd),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Results
                val showPlaylists = (selectedFilter == SearchFilter.ALL || selectedFilter == SearchFilter.PLAYLISTS) && matchingPlaylists.isNotEmpty()
                val showArtists = (selectedFilter == SearchFilter.ALL || selectedFilter == SearchFilter.ARTISTS) && matchingArtists.isNotEmpty()
                val showAlbums = (selectedFilter == SearchFilter.ALL || selectedFilter == SearchFilter.ALBUMS) && matchingAlbums.isNotEmpty()
                val showSongs = (selectedFilter == SearchFilter.ALL || selectedFilter == SearchFilter.SONGS) && matchingTracks.isNotEmpty()

                if (!showPlaylists && !showArtists && !showAlbums && !showSongs) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp, horizontal = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("No matches for \"$query\"", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Try searching by song title, artist, album, or folder name.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }

                if (showPlaylists) {
                    item { SectionHeader(title = "Playlists & Folders (${matchingPlaylists.size})") }
                    items(matchingPlaylists.take(if (selectedFilter == SearchFilter.ALL) 5 else 50), key = { "sp_${it.key}" }) { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSubmitQuery(query)
                                    onOpenPlaylistKey(pl.key)
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PlaylistArtwork(pl, Modifier.size(48.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(pl.subtitle, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                if (showArtists) {
                    item { SectionHeader(title = "Artists (${matchingArtists.size})") }
                    items(matchingArtists.take(if (selectedFilter == SearchFilter.ALL) 4 else 50), key = { "sa_${it.name}" }) { artist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSubmitQuery(query)
                                    onOpenArtist(artist.name)
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ArtistArtwork(artist.artworkPath, artist.name, Modifier.size(48.dp), iconSize = 22.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(artist.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Artist • ${artist.trackCount} songs", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                if (showAlbums) {
                    item { SectionHeader(title = "Albums (${matchingAlbums.size})") }
                    items(matchingAlbums.take(if (selectedFilter == SearchFilter.ALL) 4 else 50), key = { "sal_${it.name}" }) { album ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSubmitQuery(query)
                                    onOpenAlbum(album.name)
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AlbumArtwork(album.artworkPath, album.name, Modifier.size(48.dp), iconSize = 22.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(album.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Album • ${album.artist}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                if (showSongs) {
                    item { SectionHeader(title = "Songs (${matchingTracks.size})") }
                    items(matchingTracks, key = { "st_${it.id}" }) { track ->
                        val isMostPlayed = track.id in topPlayedTrackIds
                        val folderLabel = track.folderPath.substringAfterLast('/').ifBlank { track.folderPath }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            TrackRow(
                                track = track,
                                isCurrentTrack = track.id == currentTrackId,
                                isPlaying = isPlaying,
                                onClick = {
                                    onSubmitQuery(query)
                                    onPlayTrack(track, matchingTracks, "search", "Search: $query")
                                },
                                onMoreClick = { onTrackMore(track) },
                                onDragDropped = onDragDropped,
                            )
                            if (isMostPlayed || folderLabel.isNotBlank()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onSubmitQuery(query)
                                            onPlayTrack(track, matchingTracks, "search", "Search: $query")
                                        }
                                        .padding(start = 76.dp, end = 16.dp, bottom = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (isMostPlayed) {
                                        Surface(
                                            shape = CircleShape,
                                            color = SpotifyGreen.copy(alpha = 0.16f),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Whatshot,
                                                    contentDescription = null,
                                                    tint = SpotifyGreen,
                                                    modifier = Modifier.size(11.dp),
                                                )
                                                Text(
                                                    text = "Most played",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SpotifyGreen,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                    if (folderLabel.isNotBlank()) {
                                        Surface(
                                            shape = CircleShape,
                                            color = SpotifyChipInactive,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.FolderOpen,
                                                    contentDescription = null,
                                                    tint = SpotifyGray,
                                                    modifier = Modifier.size(11.dp),
                                                )
                                                Text(
                                                    text = folderLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SpotifyGray,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class BrowseItem(
    val title: String,
    val icon: ImageVector,
    val color: Color,
    val onClick: () -> Unit,
)
