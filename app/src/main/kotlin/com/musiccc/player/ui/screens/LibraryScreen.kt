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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SubdirectoryArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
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
import com.musiccc.player.ui.theme.SpotifyCard
import com.musiccc.player.ui.theme.SpotifyElevated
import com.musiccc.player.ui.theme.SpotifyGray
import com.musiccc.player.ui.theme.SpotifyGreen
import com.musiccc.player.ui.theme.SpotifyMuted
import com.musiccc.player.ui.theme.SpotifyTrueBlack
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
    parentFolderName: String? = null,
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
                if (artists.isEmpty()) {
                    LibraryEmptyStateCard(
                        icon = Icons.Rounded.Person,
                        title = "No artists yet",
                        description = "Artists appear automatically once songs with artist tags are scanned from your music folder.",
                        actionLabel = if (!hasFolderSelected) "Choose music folder" else null,
                        onAction = if (!hasFolderSelected) onPickFolder else null,
                    )
                } else {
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
            }
            LibraryFilter.ALBUMS -> {
                if (albums.isEmpty()) {
                    LibraryEmptyStateCard(
                        icon = Icons.Rounded.Album,
                        title = "No albums yet",
                        description = "Albums are grouped automatically from the metadata inside your audio files.",
                        actionLabel = if (!hasFolderSelected) "Choose music folder" else null,
                        onAction = if (!hasFolderSelected) onPickFolder else null,
                    )
                } else {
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
            }
            else -> {
                val hasCustomPlaylists = filteredPlaylists.any { it.kind == PlaylistKind.CUSTOM }
                val showCustomPlaylistCta = selectedFilter == LibraryFilter.PLAYLISTS && !hasCustomPlaylists
                val showParentFolderHint = !parentFolderName.isNullOrBlank() &&
                    (selectedFilter == LibraryFilter.ALL || selectedFilter == LibraryFilter.FOLDERS) &&
                    filteredPlaylists.any { it.kind == PlaylistKind.FOLDER }

                if (filteredPlaylists.isEmpty()) {
                    when (selectedFilter) {
                        LibraryFilter.PLAYLISTS -> LibraryEmptyStateCard(
                            icon = Icons.Rounded.LibraryMusic,
                            title = "No playlists yet",
                            description = "Create a custom playlist to group songs across any folder.",
                            actionLabel = "Create your first custom playlist",
                            onAction = onCreatePlaylist,
                        )
                        LibraryFilter.FOLDERS -> LibraryEmptyStateCard(
                            icon = Icons.Rounded.FolderOpen,
                            title = "No folders found",
                            description = "Add subfolders containing audio files inside your music folder, then rescan.",
                            actionLabel = "Choose music folder",
                            onAction = onPickFolder,
                        )
                        else -> LibraryEmptyStateCard(
                            icon = Icons.Rounded.CreateNewFolder,
                            title = "Your library is empty",
                            description = "Pick a music folder or create a custom playlist to get started.",
                            actionLabel = "Choose music folder",
                            onAction = onPickFolder,
                        )
                    }
                } else if (isGridView) {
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
                        if (showCustomPlaylistCta) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "empty_custom_playlists_cta") {
                                LibraryEmptyStateCard(
                                    icon = Icons.Rounded.LibraryMusic,
                                    title = "No custom playlists yet",
                                    description = "Mix songs from different folders into your own playlists.",
                                    actionLabel = "Create your first custom playlist",
                                    onAction = onCreatePlaylist,
                                    compact = true,
                                )
                            }
                        }
                        if (showParentFolderHint) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "parent_folder_hint") {
                                ParentFolderFooterHint(parentFolderName = parentFolderName!!)
                            }
                        }
                    }
                } else {
                    val allowReorder = sortOption == LibrarySortOption.PINNED_CUSTOM
                    val reorderableGroup = remember(filteredPlaylists) {
                        filteredPlaylists.filter {
                            !it.isPinned && (it.kind == PlaylistKind.FOLDER || it.kind == PlaylistKind.CUSTOM)
                        }
                    }

                    fun moveItemSafely(item: PlaylistSummary, delta: Int) {
                        val currentPos = reorderableGroup.indexOfFirst { it.key == item.key }
                        val targetPos = currentPos + delta
                        if (currentPos < 0 || targetPos !in reorderableGroup.indices) return
                        val hasCollision = reorderableGroup.map { it.sortOrder }.distinct().size != reorderableGroup.size
                        if (!hasCollision) {
                            onSwapOrder(reorderableGroup[currentPos], reorderableGroup[targetPos])
                        } else {
                            // Normalize the entire group into unique sequential sortOrder values
                            // using disjoint pairs compatible with swapPlaylistOrder(first, second).
                            val reordered = reorderableGroup.toMutableList()
                            val moved = reordered.removeAt(currentPos)
                            reordered.add(targetPos, moved)
                            var i = 0
                            while (i + 1 < reordered.size) {
                                val a = reordered[i]
                                val b = reordered[i + 1]
                                onSwapOrder(a.copy(sortOrder = i + 1), b.copy(sortOrder = i))
                                i += 2
                            }
                            if (reordered.size % 2 == 1 && reordered.size >= 3) {
                                val lastIdx = reordered.lastIndex
                                val last = reordered[lastIdx]
                                val prev = reordered[lastIdx - 1]
                                onSwapOrder(last.copy(sortOrder = lastIdx - 1), prev.copy(sortOrder = lastIdx))
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = bottomPadding.calculateBottomPadding() + 20.dp),
                    ) {
                        if (allowReorder && reorderableGroup.size > 1) {
                            item(key = "reorder_hint") {
                                Text(
                                    text = "Use the arrows to arrange unpinned folders and playlists",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SpotifyMuted,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                )
                            }
                        }
                        itemsIndexed(filteredPlaylists, key = { _, p -> p.key }) { _, pl ->
                            val isReorderable = allowReorder && !pl.isPinned &&
                                (pl.kind == PlaylistKind.FOLDER || pl.kind == PlaylistKind.CUSTOM)
                            val groupPos = if (isReorderable) reorderableGroup.indexOfFirst { it.key == pl.key } else -1
                            val canMoveUp = isReorderable && groupPos > 0
                            val canMoveDown = isReorderable && groupPos in 0 until reorderableGroup.lastIndex
                            val folderDepth = if (pl.kind == PlaylistKind.FOLDER && !pl.folderPath.isNullOrBlank()) {
                                pl.folderPath.count { it == '/' }.coerceAtMost(3)
                            } else {
                                0
                            }
                            val startPadding = (16 + folderDepth * 14).dp

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = { onOpenPlaylist(pl) },
                                        onLongClick = { onPlaylistMore(pl) },
                                    )
                                    .padding(start = startPadding, end = 4.dp, top = 7.dp, bottom = 7.dp),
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
                                        } else if (folderDepth > 0) {
                                            Icon(
                                                imageVector = Icons.Rounded.SubdirectoryArrowRight,
                                                contentDescription = null,
                                                tint = SpotifyMuted,
                                                modifier = Modifier.size(14.dp).padding(end = 2.dp),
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
                                if (isReorderable && reorderableGroup.size > 1) {
                                    IconButton(
                                        onClick = { moveItemSafely(pl, -1) },
                                        enabled = canMoveUp,
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowUp,
                                            contentDescription = "Move up",
                                            tint = if (canMoveUp) SpotifyWhite.copy(alpha = 0.85f) else SpotifyMuted.copy(alpha = 0.3f),
                                        )
                                    }
                                    IconButton(
                                        onClick = { moveItemSafely(pl, +1) },
                                        enabled = canMoveDown,
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Move down",
                                            tint = if (canMoveDown) SpotifyWhite.copy(alpha = 0.85f) else SpotifyMuted.copy(alpha = 0.3f),
                                        )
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
                        if (showCustomPlaylistCta) {
                            item(key = "empty_custom_playlists_cta") {
                                LibraryEmptyStateCard(
                                    icon = Icons.Rounded.LibraryMusic,
                                    title = "No custom playlists yet",
                                    description = "Mix songs from different folders into your own playlists.",
                                    actionLabel = "Create your first custom playlist",
                                    onAction = onCreatePlaylist,
                                    compact = true,
                                )
                            }
                        }
                        if (showParentFolderHint) {
                            item(key = "parent_folder_hint") {
                                ParentFolderFooterHint(parentFolderName = parentFolderName!!)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryEmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    compact: Boolean = false,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = if (compact) 12.dp else 24.dp),
        shape = RoundedCornerShape(14.dp),
        color = SpotifyCard,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = if (compact) 20.dp else 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(SpotifyElevated),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = SpotifyGreen,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = SpotifyWhite,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = SpotifyGray,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SpotifyGreen,
                        contentColor = SpotifyTrueBlack,
                    ),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = SpotifyTrueBlack,
                    )
                }
            }
        }
    }
}

@Composable
private fun ParentFolderFooterHint(parentFolderName: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.FolderOpen,
            contentDescription = null,
            tint = SpotifyMuted,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "All folders live inside $parentFolderName",
            style = MaterialTheme.typography.labelSmall,
            color = SpotifyMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
