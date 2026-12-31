package com.musiccc.player.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musiccc.player.data.model.ALL_SONGS_PLAYLIST_KEY
import com.musiccc.player.data.model.AlbumSummary
import com.musiccc.player.data.model.ArtistSummary
import com.musiccc.player.data.model.LIKED_PLAYLIST_KEY
import com.musiccc.player.data.model.PlaylistKind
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
import com.musiccc.player.ui.theme.SpotifyAccentSoft
import com.musiccc.player.ui.theme.SpotifyBlack
import com.musiccc.player.ui.theme.SpotifyCard
import com.musiccc.player.ui.theme.SpotifyChipInactive
import com.musiccc.player.ui.theme.SpotifyElevated
import com.musiccc.player.ui.theme.SpotifyGray
import com.musiccc.player.ui.theme.SpotifyGreen
import com.musiccc.player.ui.theme.SpotifyHairline
import com.musiccc.player.ui.theme.SpotifyMuted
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
    val likedCount = remember(allTracks) { allTracks.count { it.isLiked } }
    val folderCount = remember(allPlaylists) { allPlaylists.count { it.kind == PlaylistKind.FOLDER } }
    val repeatCount = remember(allTracks) { allTracks.count { it.playCount > 0 } }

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
        Text(
            text = "Search",
            style = MaterialTheme.typography.headlineLarge,
            color = SpotifyWhite,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
        )

        // Quiet graphite search field with hairline border
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(48.dp),
            shape = RoundedCornerShape(10.dp),
            color = SpotifyElevated,
            border = BorderStroke(1.dp, SpotifyHairline),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = SpotifyMuted,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search library",
                            style = MaterialTheme.typography.bodyLarge,
                            color = SpotifyMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = SpotifyWhite,
                        ),
                        cursorBrush = SolidColor(SpotifyGreen),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmitQuery(query) }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear",
                            tint = SpotifyGray,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        if (q.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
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
                top = 16.dp,
                bottom = bottomPadding.calculateBottomPadding() + 24.dp,
            ),
        ) {
            if (q.isEmpty()) {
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
                                .height(48.dp)
                                .clickable { onQueryChange(term) }
                                .padding(start = 16.dp, end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.size(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = SpotifyMuted,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = term,
                                style = MaterialTheme.typography.bodyLarge,
                                color = SpotifyWhite,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            IconButton(onClick = { onDeleteRecent(term) }, modifier = Modifier.size(36.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove",
                                    tint = SpotifyMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }

                // Quiet graphite browse grid (no rainbow block slop)
                item {
                    SectionHeader(title = "Browse")
                    Spacer(Modifier.height(4.dp))
                    val browseCards = listOf(
                        BrowseItem(
                            title = "All songs",
                            countLabel = "${allTracks.size} ${if (allTracks.size == 1) "song" else "songs"}",
                            icon = Icons.Rounded.LibraryMusic,
                            isHighlighted = false,
                        ) {
                            onOpenPlaylistKey(ALL_SONGS_PLAYLIST_KEY)
                        },
                        BrowseItem(
                            title = "Liked songs",
                            countLabel = "$likedCount ${if (likedCount == 1) "song" else "songs"}",
                            icon = Icons.Rounded.Favorite,
                            isHighlighted = true,
                        ) {
                            onOpenPlaylistKey(LIKED_PLAYLIST_KEY)
                        },
                        BrowseItem(
                            title = "Folders",
                            countLabel = "$folderCount ${if (folderCount == 1) "folder" else "folders"}",
                            icon = Icons.Rounded.Folder,
                            isHighlighted = false,
                        ) {
                            onQueryChange("")
                            if (onBrowseFolders != null) {
                                onBrowseFolders()
                            } else {
                                allPlaylists.firstOrNull { it.folderPath != null }?.let { onOpenPlaylistKey(it.key) }
                            }
                        },
                        BrowseItem(
                            title = "On repeat",
                            countLabel = "$repeatCount played",
                            icon = Icons.Rounded.Whatshot,
                            isHighlighted = false,
                        ) {
                            val top = allTracks.filter { it.playCount > 0 }.sortedByDescending { it.playCount }
                            top.firstOrNull()?.let { onPlayTrack(it, top, "on_repeat", "On repeat") }
                        },
                        BrowseItem(
                            title = "Artists",
                            countLabel = "${artists.size} ${if (artists.size == 1) "artist" else "artists"}",
                            icon = Icons.Rounded.Person,
                            isHighlighted = false,
                        ) {
                            if (onBrowseArtists != null) {
                                onBrowseArtists()
                            } else {
                                artists.firstOrNull()?.let { onOpenArtist(it.name) }
                            }
                        },
                        BrowseItem(
                            title = "Albums",
                            countLabel = "${albums.size} ${if (albums.size == 1) "album" else "albums"}",
                            icon = Icons.Rounded.Album,
                            isHighlighted = false,
                        ) {
                            if (onBrowseAlbums != null) {
                                onBrowseAlbums()
                            } else {
                                albums.firstOrNull()?.let { onOpenAlbum(it.name) }
                            }
                        },
                    )
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        browseCards.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                pair.forEach { card ->
                                    BrowseTile(
                                        item = card,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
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
                            Text(
                                "No matches for \"$query\"",
                                style = MaterialTheme.typography.titleMedium,
                                color = SpotifyWhite,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Try a song title, artist, album, or folder name",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SpotifyGray,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                if (showPlaylists) {
                    item { SectionHeader(title = "Folders & playlists") }
                    items(matchingPlaylists.take(if (selectedFilter == SearchFilter.ALL) 5 else 50), key = { "sp_${it.key}" }) { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .clickable {
                                    onSubmitQuery(query)
                                    onOpenPlaylistKey(pl.key)
                                }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PlaylistArtwork(pl, Modifier.size(48.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.name, style = MaterialTheme.typography.bodyLarge, color = SpotifyWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(2.dp))
                                Text(pl.subtitle, style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"), color = SpotifyGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                if (showArtists) {
                    item { SectionHeader(title = "Artists") }
                    items(matchingArtists.take(if (selectedFilter == SearchFilter.ALL) 4 else 50), key = { "sa_${it.name}" }) { artist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .clickable {
                                    onSubmitQuery(query)
                                    onOpenArtist(artist.name)
                                }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ArtistArtwork(artist.artworkPath, artist.name, Modifier.size(48.dp), iconSize = 20.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(artist.name, style = MaterialTheme.typography.bodyLarge, color = SpotifyWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "Artist · ${artist.trackCount} ${if (artist.trackCount == 1) "song" else "songs"}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = SpotifyGray,
                                )
                            }
                        }
                    }
                }

                if (showAlbums) {
                    item { SectionHeader(title = "Albums") }
                    items(matchingAlbums.take(if (selectedFilter == SearchFilter.ALL) 4 else 50), key = { "sal_${it.name}" }) { album ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .clickable {
                                    onSubmitQuery(query)
                                    onOpenAlbum(album.name)
                                }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AlbumArtwork(album.artworkPath, album.name, Modifier.size(48.dp), iconSize = 20.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(album.name, style = MaterialTheme.typography.bodyLarge, color = SpotifyWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(2.dp))
                                Text("Album · ${album.artist}", style = MaterialTheme.typography.bodySmall, color = SpotifyGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                if (showSongs) {
                    item { SectionHeader(title = "Songs") }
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
                                        .padding(start = 76.dp, end = 16.dp, bottom = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (isMostPlayed) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = SpotifyAccentSoft,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Whatshot,
                                                    contentDescription = null,
                                                    tint = SpotifyGreen,
                                                    modifier = Modifier.size(12.dp),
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
                                            shape = RoundedCornerShape(6.dp),
                                            color = SpotifyChipInactive,
                                            border = BorderStroke(1.dp, SpotifyHairline),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.FolderOpen,
                                                    contentDescription = null,
                                                    tint = SpotifyMuted,
                                                    modifier = Modifier.size(12.dp),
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

@Composable
private fun BrowseTile(
    item: BrowseItem,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        modifier = modifier
            .height(92.dp)
            .clip(shape)
            .clickable(onClick = item.onClick),
        shape = shape,
        color = SpotifyCard,
        border = BorderStroke(1.dp, SpotifyHairline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = SpotifyWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = if (item.isHighlighted) SpotifyGreen else SpotifyMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = item.countLabel,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = SpotifyMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class BrowseItem(
    val title: String,
    val countLabel: String,
    val icon: ImageVector,
    val isHighlighted: Boolean,
    val onClick: () -> Unit,
)
