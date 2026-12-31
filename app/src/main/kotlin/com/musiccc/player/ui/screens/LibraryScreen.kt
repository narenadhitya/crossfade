package com.musiccc.player.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musiccc.player.data.model.AlbumSummary
import com.musiccc.player.data.model.ArtistSummary
import com.musiccc.player.data.model.LibraryFilter
import com.musiccc.player.data.model.LibrarySortOption
import com.musiccc.player.data.model.PlaylistKind
import com.musiccc.player.data.model.PlaylistSummary
import com.musiccc.player.ui.components.AlbumArtwork
import com.musiccc.player.ui.components.ArtistArtwork
import com.musiccc.player.ui.components.EmptyFolderPrompt
import com.musiccc.player.ui.components.FilterChipRow
import com.musiccc.player.ui.components.PlaylistArtwork
import com.musiccc.player.ui.theme.SpotifyBlack
import com.musiccc.player.ui.theme.SpotifyElevated
import com.musiccc.player.ui.theme.SpotifyGray
import com.musiccc.player.ui.theme.SpotifyGreen
import com.musiccc.player.ui.theme.SpotifyWhite

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(
    hasFolderSelected: Boolean,
    playlists: List<PlaylistSummary>,
    artists: List<ArtistSummary>,
    albums: List<AlbumSummary>,
    selectedFilter: LibraryFilter,
    onSelectFilter: (LibraryFilter) -> Unit,
    sortOption: LibrarySortOption,
    onSelectSort: (LibrarySortOption) -> Unit,
    isGridView: Boolean,
    onToggleGridView: () -> Unit,
    bottomPadding: PaddingValues,
    onOpenSettings: () -> Unit,
    onGoToSearch: () -> Unit,
    onCreatePlaylist: () -> Unit,
    onPickFolder: () -> Unit,
    onOpenPlaylist: (PlaylistSummary) -> Unit,
    onPlaylistMore: (PlaylistSummary) -> Unit,
    onSwapOrder: (PlaylistSummary, PlaylistSummary) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
) {
    var showAddMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    val filteredPlaylists = remember(playlists, selectedFilter, sortOption) {
        val base = when (selectedFilter) {
            LibraryFilter.ALL -> playlists
            LibraryFilter.FOLDERS -> playlists.filter { it.kind == PlaylistKind.FOLDER }
            LibraryFilter.PLAYLISTS -> playlists.filter { it.kind == PlaylistKind.CUSTOM || it.kind == PlaylistKind.LIKED || it.kind == PlaylistKind.ALL_SONGS }
            else -> emptyList()
        }
        val sorted = when (sortOption) {
            LibrarySortOption.RECENT -> base.sortedWith(compareByDescending<PlaylistSummary> { it.isPinned }.thenByDescending { it.lastOpenedAt }.thenBy { it.name.lowercase() })
            LibrarySortOption.PINNED_CUSTOM -> base.sortedWith(compareByDescending<PlaylistSummary> { it.isPinned }.thenBy { it.pinOrder }.thenBy { it.sortOrder }.thenBy { it.name.lowercase() })
            LibrarySortOption.NAME_ASC -> base.sortedWith(compareByDescending<PlaylistSummary> { it.isPinned }.thenBy { it.name.lowercase() })
            LibrarySortOption.MOST_SONGS -> base.sortedWith(compareByDescending<PlaylistSummary> { it.isPinned }.thenByDescending { it.trackCount })
            LibrarySortOption.RECENTLY_ADDED -> base.sortedWith(compareByDescending<PlaylistSummary> { it.isPinned }.thenByDescending { it.dateAdded })
        }
        sorted
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpotifyBlack),
    ) {
        // Header matching Spotify's Your Library
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 14.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(SpotifyElevated)
                    .clickable(onClick = onOpenSettings),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = SpotifyWhite, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = "Your Library",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onGoToSearch) {
                Icon(Icons.Rounded.Search, contentDescription = "Search", tint = SpotifyWhite)
            }
            Box {
                IconButton(onClick = { showAddMenu = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add", tint = SpotifyWhite, modifier = Modifier.size(28.dp))
                }
                DropdownMenu(
                    expanded = showAddMenu,
                    onDismissRequest = { showAddMenu = false },
                    containerColor = SpotifyElevated,
                ) {
                    DropdownMenuItem(
                        text = { Text("Create custom playlist", color = SpotifyWhite) },
                        leadingIcon = { Icon(Icons.Rounded.Add, null, tint = SpotifyGreen) },
                        onClick = { showAddMenu = false; onCreatePlaylist() },
                    )
                    DropdownMenuItem(
                        text = { Text("Choose music folder", color = SpotifyWhite) },
                        leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, null, tint = SpotifyWhite) },
                        onClick = { showAddMenu = false; onPickFolder() },
                    )
                }
            }
        }

        FilterChipRow(
            items = LibraryFilter.entries,
            selected = selectedFilter,
            labelOf = { it.label },
            onSelect = onSelectFilter,
        )

        Spacer(Modifier.height(8.dp))

        // Sort + Grid/List toggle row
        if (selectedFilter != LibraryFilter.ARTISTS && selectedFilter != LibraryFilter.ALBUMS) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { showSortMenu = true }
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = "Sort",
                            tint = SpotifyWhite,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = sortOption.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = SpotifyWhite,
                        )
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                        containerColor = SpotifyElevated,
                    ) {
                        LibrarySortOption.entries.forEach { opt ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = opt.label,
                                        color = if (opt == sortOption) SpotifyGreen else SpotifyWhite,
                                    )
                                },
                                onClick = {
                                    showSortMenu = false
                                    onSelectSort(opt)
                                },
                            )
                        }
                    }
                }
                IconButton(onClick = onToggleGridView, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = if (isGridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                        contentDescription = "Toggle layout",
                        tint = SpotifyWhite,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        if (!hasFolderSelected && playlists.size <= 1) {
            EmptyFolderPrompt(onPickFolder = onPickFolder)
            return@Column
        }

        when (selectedFilter) {
            LibraryFilter.ARTISTS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomPadding.calculateBottomPadding() + 20.dp),
                ) {
                    itemsIndexed(artists, key = { _, a -> a.name }) { _, artist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenArtist(artist.name) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ArtistArtwork(artist.artworkPath, artist.name, Modifier.size(56.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(artist.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Artist • ${artist.trackCount} songs", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            LibraryFilter.ALBUMS -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = bottomPadding.calculateBottomPadding() + 20.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(albums, key = { it.name }) { album ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenAlbum(album.name) },
                        ) {
                            AlbumArtwork(
                                artworkPath = album.artworkPath,
                                albumName = album.name,
                                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                                shape = RoundedCornerShape(8.dp),
                                iconSize = 46.dp,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(album.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(album.artist, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            else -> {
                if (isGridView) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = bottomPadding.calculateBottomPadding() + 20.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(filteredPlaylists, key = { it.key }) { pl ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = { onOpenPlaylist(pl) },
                                        onLongClick = { onPlaylistMore(pl) },
                                    ),
                            ) {
                                PlaylistArtwork(
                                    playlist = pl,
                                    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    iconSize = 48.dp,
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (pl.isPinned) {
                                        Icon(
                                            imageVector = Icons.Rounded.PushPin,
                                            contentDescription = "Pinned",
                                            tint = SpotifyGreen,
                                            modifier = Modifier.size(13.dp).padding(end = 4.dp),
                                        )
                                    }
                                    Text(
                                        text = pl.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(pl.subtitle, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                } else {
                    val allowReorder = sortOption == LibrarySortOption.PINNED_CUSTOM
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = bottomPadding.calculateBottomPadding() + 20.dp),
                    ) {
                        itemsIndexed(filteredPlaylists, key = { _, p -> p.key }) { idx, pl ->
                            val canReorder = allowReorder && (pl.kind == PlaylistKind.FOLDER || pl.kind == PlaylistKind.CUSTOM)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = { onOpenPlaylist(pl) },
                                        onLongClick = { onPlaylistMore(pl) },
                                    )
                                    .padding(start = 16.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PlaylistArtwork(pl, Modifier.size(58.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pl.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (pl.isPinned) {
                                            Icon(
                                                imageVector = Icons.Rounded.PushPin,
                                                contentDescription = "Pinned",
                                                tint = SpotifyGreen,
                                                modifier = Modifier.size(13.dp).padding(end = 4.dp),
                                            )
                                        }
                                        Text(
                                            text = pl.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SpotifyGray,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (canReorder) {
                                    if (idx > 0 && filteredPlaylists[idx - 1].kind.let { it == PlaylistKind.FOLDER || it == PlaylistKind.CUSTOM }) {
                                        IconButton(onClick = { onSwapOrder(pl, filteredPlaylists[idx - 1]) }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up", tint = SpotifyGray)
                                        }
                                    }
                                    if (idx < filteredPlaylists.lastIndex && filteredPlaylists[idx + 1].kind.let { it == PlaylistKind.FOLDER || it == PlaylistKind.CUSTOM }) {
                                        IconButton(onClick = { onSwapOrder(pl, filteredPlaylists[idx + 1]) }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down", tint = SpotifyGray)
                                        }
                                    }
                                }
                                if (pl.kind == PlaylistKind.FOLDER || pl.kind == PlaylistKind.CUSTOM) {
                                    IconButton(onClick = { onPlaylistMore(pl) }) {
                                        Icon(Icons.Rounded.MoreVert, contentDescription = "Playlist options", tint = SpotifyGray)
                                    }
                                } else {
                                    Spacer(Modifier.width(12.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
