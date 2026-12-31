package com.musiccc.player.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.musiccc.player.data.model.PlaylistKind
import com.musiccc.player.data.model.PlaylistSummary
import com.musiccc.player.data.model.Track
import com.musiccc.player.data.model.TrackSortOption
import com.musiccc.player.data.model.formatTotalDurationHuman
import com.musiccc.player.ui.components.PlaylistArtwork
import com.musiccc.player.ui.components.QueueDropTarget
import com.musiccc.player.ui.components.SortTracksSheet
import com.musiccc.player.ui.components.TrackRow
import com.musiccc.player.ui.components.rememberSubtleArtTint
import com.musiccc.player.ui.theme.SpotifyBlack
import com.musiccc.player.ui.theme.SpotifyCard
import com.musiccc.player.ui.theme.SpotifyElevated
import com.musiccc.player.ui.theme.SpotifyGray
import com.musiccc.player.ui.theme.SpotifyGreen
import com.musiccc.player.ui.theme.SpotifyMuted
import com.musiccc.player.ui.theme.SpotifyTrueBlack
import com.musiccc.player.ui.theme.SpotifyWhite

@Composable
fun PlaylistDetailScreen(
    playlist: PlaylistSummary,
    tracks: List<Track>,
    subfolders: List<PlaylistSummary>,
    currentTrackId: String?,
    activePlaylistKey: String,
    isPlaying: Boolean,
    dynamicTintEnabled: Boolean,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onOpenSubfolder: (PlaylistSummary) -> Unit,
    onPlayAll: (List<Track>) -> Unit,
    onShufflePlay: (List<Track>) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onTrackMore: (Track) -> Unit,
    onPlaylistMore: () -> Unit,
    onTogglePin: () -> Unit,
    onChangeCover: () -> Unit,
    onDragDropped: (Track, QueueDropTarget) -> Unit,
    onOpenFolderPath: ((String) -> Unit)? = null,
) {
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var sortOption by remember { mutableStateOf(TrackSortOption.CUSTOM) }
    var showSortSheet by remember { mutableStateOf(false) }
    var hintDismissed by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val showStickyTopBar by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 480
        }
    }

    val tintSourcePath = playlist.coverArtPath ?: playlist.fallbackArtPaths.firstOrNull()
    val rawTint = rememberSubtleArtTint(tintSourcePath, dynamicTintEnabled, SpotifyElevated)
    // Subtle header gradient matching user's "subtle not too much" preference
    val headerTint = if (dynamicTintEnabled) lerp(SpotifyBlack, rawTint, 0.34f) else SpotifyCard
    val stickyBarColor = if (dynamicTintEnabled) lerp(SpotifyBlack, rawTint, 0.28f).copy(alpha = 0.96f) else SpotifyCard.copy(alpha = 0.96f)

    val breadcrumbSegments = remember(playlist.kind, playlist.folderPath) {
        if (playlist.kind != PlaylistKind.FOLDER) {
            emptyList()
        } else {
            val raw = playlist.folderPath?.trim('/')?.takeIf { it.isNotEmpty() } ?: return@remember emptyList()
            val parts = raw.split('/').filter { it.isNotBlank() }
            if (parts.size <= 1) {
                emptyList()
            } else {
                parts.mapIndexed { idx, segment ->
                    segment to parts.take(idx + 1).joinToString("/")
                }
            }
        }
    }

    val displayedTracks = remember(tracks, searchQuery, sortOption) {
        val q = searchQuery.trim().lowercase()
        val filtered = if (q.isEmpty()) tracks else tracks.filter {
            it.displayTitle.lowercase().contains(q) ||
                it.displayArtist.lowercase().contains(q) ||
                it.displayAlbum.lowercase().contains(q) ||
                it.fileName.lowercase().contains(q)
        }
        when (sortOption) {
            TrackSortOption.CUSTOM -> filtered
            TrackSortOption.TITLE_ASC -> filtered.sortedBy { it.displayTitle.lowercase() }
            TrackSortOption.TITLE_DESC -> filtered.sortedByDescending { it.displayTitle.lowercase() }
            TrackSortOption.ARTIST -> filtered.sortedWith(compareBy({ it.displayArtist.lowercase() }, { it.displayTitle.lowercase() }))
            TrackSortOption.ALBUM -> filtered.sortedWith(compareBy({ it.displayAlbum.lowercase() }, { it.trackNumber }))
            TrackSortOption.DURATION_ASC -> filtered.sortedBy { it.durationMs }
            TrackSortOption.DURATION_DESC -> filtered.sortedByDescending { it.durationMs }
            TrackSortOption.DATE_ADDED_NEW -> filtered.sortedByDescending { it.dateAdded }
            TrackSortOption.FILENAME -> filtered.sortedBy { it.fileName.lowercase() }
        }
    }

    val isThisPlaylistPlaying = activePlaylistKey == playlist.key && isPlaying

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpotifyBlack),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(SpotifyBlack),
            contentPadding = PaddingValues(bottom = bottomPadding.calculateBottomPadding() + 24.dp),
        ) {
            // Spotify-style Playlist hero header
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(headerTint, headerTint.copy(alpha = 0.5f), SpotifyBlack),
                            )
                        )
                        .padding(top = 6.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = SpotifyWhite)
                        }
                        Row {
                            IconButton(onClick = { searchExpanded = !searchExpanded }) {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = "Find in playlist",
                                    tint = if (searchExpanded || searchQuery.isNotEmpty()) SpotifyGreen else SpotifyWhite,
                                )
                            }
                            IconButton(onClick = { showSortSheet = true }) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Sort,
                                    contentDescription = "Sort",
                                    tint = if (sortOption != TrackSortOption.CUSTOM) SpotifyGreen else SpotifyWhite,
                                )
                            }
                        }
                    }

                    // Clickable folder breadcrumb for nested folder playlists
                    if (breadcrumbSegments.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = SpotifyGreen,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            breadcrumbSegments.forEachIndexed { idx, (label, path) ->
                                val isLast = idx == breadcrumbSegments.lastIndex
                                if (idx > 0) {
                                    Text(
                                        text = " / ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SpotifyMuted,
                                    )
                                }
                                val clickableModifier = if (!isLast && onOpenFolderPath != null) {
                                    Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .clickable { onOpenFolderPath(path) }
                                        .padding(horizontal = 2.dp, vertical = 1.dp)
                                } else {
                                    Modifier.padding(horizontal = 1.dp, vertical = 1.dp)
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isLast) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (isLast) SpotifyWhite else SpotifyGray,
                                    maxLines = 1,
                                    modifier = clickableModifier,
                                )
                            }
                        }
                    }

                    // Expandable in-playlist filter input
                    AnimatedVisibility(visible = searchExpanded) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .height(42.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = SpotifyWhite.copy(alpha = 0.14f),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Search, null, tint = SpotifyWhite, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                    if (searchQuery.isEmpty()) {
                                        Text("Find in this playlist", style = MaterialTheme.typography.bodyMedium, color = SpotifyGray)
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = SpotifyWhite),
                                        cursorBrush = SolidColor(SpotifyGreen),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(26.dp)) {
                                        Icon(Icons.Rounded.Close, "Clear", tint = SpotifyWhite, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Centered Square Cover Art
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        PlaylistArtwork(
                            playlist = playlist,
                            modifier = Modifier
                                .size(212.dp)
                                .shadow(20.dp, RoundedCornerShape(8.dp)),
                            shape = RoundedCornerShape(8.dp),
                            iconSize = 72.dp,
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    // Playlist Title & Metadata
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text(
                            text = playlist.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = SpotifyWhite,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(6.dp))
                        if (playlist.description.isNotBlank()) {
                            Text(
                                text = playlist.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = SpotifyGray,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        Text(
                            text = "${displayedTracks.size} ${if (displayedTracks.size == 1) "song" else "songs"} • ${formatTotalDurationHuman(displayedTracks.sumOf { it.durationMs })}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SpotifyGray,
                        )
                        if (subfolders.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = CircleShape,
                                color = SpotifyWhite.copy(alpha = 0.08f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Folder,
                                        contentDescription = null,
                                        tint = SpotifyGreen,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = "Playing from ${subfolders.size} ${if (subfolders.size == 1) "subfolder" else "subfolders"}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = SpotifyWhite.copy(alpha = 0.88f),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Action Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 16.dp, top = 2.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (playlist.kind == PlaylistKind.FOLDER || playlist.kind == PlaylistKind.CUSTOM) {
                            IconButton(onClick = onTogglePin) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = "Pin",
                                    tint = if (playlist.isPinned) SpotifyGreen else SpotifyGray,
                                )
                            }
                            IconButton(onClick = onChangeCover) {
                                Icon(
                                    imageVector = Icons.Rounded.Image,
                                    contentDescription = "Change cover",
                                    tint = SpotifyGray,
                                )
                            }
                            IconButton(onClick = onPlaylistMore) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "More options", tint = SpotifyGray)
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(
                            onClick = { onShufflePlay(displayedTracks) },
                            enabled = displayedTracks.isNotEmpty(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = "Shuffle play",
                                tint = SpotifyGreen,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(SpotifyGreen)
                                .clickable(enabled = displayedTracks.isNotEmpty()) {
                                    onPlayAll(displayedTracks)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isThisPlaylistPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Play",
                                tint = SpotifyTrueBlack,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }
                }
            }

            // Nested subfolders strip
            if (subfolders.isNotEmpty()) {
                item {
                    Text(
                        text = "Subfolders",
                        style = MaterialTheme.typography.labelMedium,
                        color = SpotifyGray,
                        modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 8.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(subfolders, key = { it.key }) { sub ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenSubfolder(sub) },
                                color = SpotifyCard,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.Folder, null, tint = SpotifyGreen, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = sub.name,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = SpotifyWhite,
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = "${sub.trackCount} ${if (sub.trackCount == 1) "song" else "songs"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SpotifyGray,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }

            // Subtle dismissible caption when tracks exist
            if (displayedTracks.isNotEmpty() && !hintDismissed) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Long-press a song to queue • ${sortOption.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SpotifyMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { hintDismissed = true },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss hint",
                                tint = SpotifyMuted,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }

            if (displayedTracks.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 56.dp, horizontal = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (searchQuery.isNotBlank()) "No songs match \"$searchQuery\"" else "This playlist is empty.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SpotifyGray,
                        )
                    }
                }
            } else {
                items(displayedTracks, key = { it.id }) { track ->
                    TrackRow(
                        track = track,
                        isCurrentTrack = track.id == currentTrackId,
                        isPlaying = isPlaying,
                        onClick = { onPlayTrack(track, displayedTracks) },
                        onMoreClick = { onTrackMore(track) },
                        onDragDropped = onDragDropped,
                    )
                }
            }
        }

        // Compact sticky top bar once hero scrolls past
        AnimatedVisibility(
            visible = showStickyTopBar,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(stickyBarColor)
                    .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = SpotifyWhite)
                }
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = SpotifyWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                )
                IconButton(onClick = {
                    val willExpand = !searchExpanded
                    searchExpanded = willExpand
                    if (willExpand) {
                        coroutineScope.launch { listState.animateScrollToItem(0) }
                    }
                }) {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = "Find in playlist",
                        tint = if (searchExpanded || searchQuery.isNotEmpty()) SpotifyGreen else SpotifyWhite,
                    )
                }
                IconButton(onClick = { showSortSheet = true }) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = "Sort",
                        tint = if (sortOption != TrackSortOption.CUSTOM) SpotifyGreen else SpotifyWhite,
                    )
                }
            }
        }
    }

    if (showSortSheet) {
        SortTracksSheet(
            selected = sortOption,
            onDismiss = { showSortSheet = false },
            onSelect = { sortOption = it },
        )
    }
}
