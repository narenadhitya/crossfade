package com.musiccc.player.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.musiccc.player.data.model.LibraryFilter
import com.musiccc.player.data.model.PlaylistKind
import com.musiccc.player.data.model.PlaylistSummary
import com.musiccc.player.data.model.Track
import com.musiccc.player.data.model.splitArtists
import com.musiccc.player.ui.components.AddToPlaylistSheet
import com.musiccc.player.ui.components.ChooseArtistSheet
import com.musiccc.player.ui.components.ConfirmDeleteDialog
import com.musiccc.player.ui.components.DragToQueueController
import com.musiccc.player.ui.components.DragToQueueOverlay
import com.musiccc.player.ui.components.LocalDragToQueueController
import com.musiccc.player.ui.components.MiniPlayer
import com.musiccc.player.ui.components.SpotifyIcons
import com.musiccc.player.ui.components.MoveToFolderSheet
import com.musiccc.player.ui.components.PlaylistOptionsSheet
import com.musiccc.player.ui.components.SleepTimerSheet
import com.musiccc.player.ui.components.TextInputDialog
import com.musiccc.player.ui.components.TrackOptionsSheet
import com.musiccc.player.ui.main.MainViewModel
import com.musiccc.player.ui.screens.AlbumDetailScreen
import com.musiccc.player.ui.screens.ArtistDetailScreen
import com.musiccc.player.ui.screens.HomeScreen
import com.musiccc.player.ui.screens.LibraryScreen
import com.musiccc.player.ui.screens.NowPlayingScreen
import com.musiccc.player.ui.screens.PlaylistDetailScreen
import com.musiccc.player.ui.screens.QueueSheet
import com.musiccc.player.ui.screens.SearchScreen
import com.musiccc.player.ui.screens.SettingsScreen
import com.musiccc.player.ui.screens.TagEditorScreen
import com.musiccc.player.ui.theme.CrossfadeTheme
import com.musiccc.player.ui.theme.SpotifyBlack
import com.musiccc.player.ui.theme.SpotifyElevated
import com.musiccc.player.ui.theme.SpotifyGray
import com.musiccc.player.ui.theme.SpotifyHairline
import com.musiccc.player.ui.theme.SpotifyMuted
import com.musiccc.player.ui.theme.SpotifyTrueBlack
import com.musiccc.player.ui.theme.SpotifyWhite
import com.musiccc.player.ui.theme.UnslopEaseOut

enum class RootTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("Home", SpotifyIcons.HomeFilled, SpotifyIcons.HomeOutlined),
    SEARCH("Search", SpotifyIcons.SearchFilled, SpotifyIcons.SearchOutlined),
    LIBRARY("Your Library", SpotifyIcons.LibraryFilled, SpotifyIcons.LibraryOutlined),
}

sealed interface DetailRoute {
    data class Playlist(val key: String) : DetailRoute
    data class Artist(val name: String) : DetailRoute
    data class Album(val name: String) : DetailRoute
    data class TagEdit(val track: Track) : DetailRoute
    data object Settings : DetailRoute
}

@Composable
fun CrossfadeRoot(vm: MainViewModel = viewModel()) {
    val settings by vm.settings.collectAsState()
    val scanProgress by vm.scanProgress.collectAsState()
    val playerState by vm.playerState.collectAsState()
    CrossfadeTheme(accentTheme = settings.accentTheme) {
    val allTracks by vm.allTracks.collectAsState()
    val allPlaylists by vm.allPlaylists.collectAsState()
    val recentlyPlayed by vm.recentlyPlayed.collectAsState()
    val mostPlayed by vm.mostPlayed.collectAsState()
    val recentlyAdded by vm.recentlyAdded.collectAsState()
    val artists by vm.artists.collectAsState()
    val albums by vm.albums.collectAsState()
    val recentSearches by vm.recentSearches.collectAsState()
    val homeFilter by vm.homeFilter.collectAsState()
    val libraryFilter by vm.libraryFilter.collectAsState()
    val librarySort by vm.librarySort.collectAsState()
    val searchQuery by vm.searchQuery.collectAsState()
    val isSavingTags by vm.isSavingTags.collectAsState()

    var currentTab by remember { mutableStateOf(RootTab.HOME) }
    val detailStack = remember { mutableStateListOf<DetailRoute>() }
    var showNowPlaying by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }

    // Active sheets & dialogs
    var selectedTrackOptions by remember { mutableStateOf<Pair<Track, String?>?>(null) }
    var selectedPlaylistOptions by remember { mutableStateOf<PlaylistSummary?>(null) }
    var trackForAddToPlaylist by remember { mutableStateOf<Track?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf<Track?>(null) }
    var showCreateEmptyPlaylist by remember { mutableStateOf(false) }
    var playlistToRename by remember { mutableStateOf<PlaylistSummary?>(null) }
    var playlistToDelete by remember { mutableStateOf<PlaylistSummary?>(null) }
    var trackToRename by remember { mutableStateOf<Track?>(null) }
    var trackToMove by remember { mutableStateOf<Track?>(null) }
    var trackToDelete by remember { mutableStateOf<Track?>(null) }
    var playlistAwaitingCover by remember { mutableStateOf<PlaylistSummary?>(null) }
    var artistsToChoose by remember { mutableStateOf<List<String>?>(null) }

    val openArtistOrPick: (String) -> Unit = { rawArtist ->
        val split = splitArtists(rawArtist)
        if (split.size <= 1) {
            detailStack.add(DetailRoute.Artist(split.firstOrNull() ?: "Unknown Artist"))
        } else {
            artistsToChoose = split
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val dragController = remember { DragToQueueController() }

    // Launchers
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vm.onParentFolderPicked(uri)
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val pl = playlistAwaitingCover
        playlistAwaitingCover = null
        if (uri != null && pl != null) vm.setPlaylistCover(pl, uri)
    }
    val backupExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportBackup(uri)
    }
    val backupImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importBackup(uri)
    }

    LaunchedEffect(Unit) {
        vm.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = showNowPlaying || detailStack.isNotEmpty() || currentTab != RootTab.HOME) {
        when {
            showNowPlaying -> showNowPlaying = false
            detailStack.isNotEmpty() -> detailStack.removeAt(detailStack.lastIndex)
            currentTab != RootTab.HOME -> currentTab = RootTab.HOME
        }
    }

    val topDetail = detailStack.lastOrNull()
    val hideBottomChrome = topDetail is DetailRoute.TagEdit || topDetail is DetailRoute.Settings
    val hasMiniPlayer = playerState.currentTrack != null && !hideBottomChrome
    val bottomBarHeight = if (hideBottomChrome) 0.dp else 64.dp
    val miniPlayerHeight = if (hasMiniPlayer) 68.dp else 0.dp
    val listBottomPadding = PaddingValues(bottom = bottomBarHeight + miniPlayerHeight + 16.dp)

    CompositionLocalProvider(LocalDragToQueueController provides dragController) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SpotifyBlack),
        ) {
            // Main Screen / Detail Stack content
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                if (topDetail == null) {
                    when (currentTab) {
                        RootTab.HOME -> {
                            val quickGrid = remember(allPlaylists) {
                                allPlaylists
                                    .filter { it.kind == PlaylistKind.LIKED || it.kind == PlaylistKind.FOLDER || it.kind == PlaylistKind.CUSTOM }
                                    .sortedWith(
                                        compareByDescending<PlaylistSummary> { it.lastOpenedAt }
                                            .thenBy { it.name.lowercase() }
                                    )
                            }
                            HomeScreen(
                                selectedFilter = homeFilter,
                                onSelectFilter = vm::setHomeFilter,
                                hasFolderSelected = !settings.parentFolderUri.isNullOrBlank(),
                                scanProgress = scanProgress,
                                quickGridPlaylists = quickGrid,
                                folderPlaylists = allPlaylists.filter { it.kind == PlaylistKind.FOLDER || it.kind == PlaylistKind.CUSTOM },
                                recentlyPlayed = recentlyPlayed,
                                mostPlayed = mostPlayed,
                                recentlyAdded = recentlyAdded,
                                artists = artists,
                                albums = albums,
                                activePlaylistKey = playerState.playlistContextKey,
                                currentTrackId = playerState.currentTrack?.id,
                                isPlaying = playerState.isPlaying,
                                bottomPadding = listBottomPadding,
                                onPickFolder = { folderPicker.launch(null) },
                                onRescan = vm::rescanLibrary,
                                onOpenSettings = { detailStack.add(DetailRoute.Settings) },
                                onOpenPlaylist = { pl ->
                                    vm.markPlaylistOpened(pl.key)
                                    detailStack.add(DetailRoute.Playlist(pl.key))
                                },
                                onOpenArtist = { detailStack.add(DetailRoute.Artist(it)) },
                                onOpenAlbum = { detailStack.add(DetailRoute.Album(it)) },
                                onPlayTrack = { track, list, ctxKey, ctxName ->
                                    val idx = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                                    vm.playTracks(list, idx, ctxKey, ctxName)
                                },
                                onTrackMore = { selectedTrackOptions = it to null },
                                onDragDropped = vm::onTrackDragDropped,
                            )
                        }
                        RootTab.SEARCH -> {
                            SearchScreen(
                                query = searchQuery,
                                onQueryChange = vm::setSearchQuery,
                                onSubmitQuery = vm::saveSearchQuery,
                                recentSearches = recentSearches,
                                onDeleteRecent = vm::deleteSearchQuery,
                                onClearRecent = vm::clearSearchHistory,
                                allTracks = allTracks,
                                allPlaylists = allPlaylists,
                                artists = artists,
                                albums = albums,
                                currentTrackId = playerState.currentTrack?.id,
                                isPlaying = playerState.isPlaying,
                                bottomPadding = listBottomPadding,
                                onOpenPlaylistKey = { detailStack.add(DetailRoute.Playlist(it)) },
                                onOpenArtist = { detailStack.add(DetailRoute.Artist(it)) },
                                onOpenAlbum = { detailStack.add(DetailRoute.Album(it)) },
                                onBrowseFolders = {
                                    vm.setLibraryFilter(LibraryFilter.FOLDERS)
                                    currentTab = RootTab.LIBRARY
                                },
                                onBrowseArtists = {
                                    vm.setLibraryFilter(LibraryFilter.ARTISTS)
                                    currentTab = RootTab.LIBRARY
                                },
                                onBrowseAlbums = {
                                    vm.setLibraryFilter(LibraryFilter.ALBUMS)
                                    currentTab = RootTab.LIBRARY
                                },
                                onPlayTrack = { track, list, ctxKey, ctxName ->
                                    val idx = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                                    vm.playTracks(list, idx, ctxKey, ctxName)
                                },
                                onTrackMore = { selectedTrackOptions = it to null },
                                onDragDropped = vm::onTrackDragDropped,
                            )
                        }
                        RootTab.LIBRARY -> {
                            LibraryScreen(
                                hasFolderSelected = !settings.parentFolderUri.isNullOrBlank(),
                                playlists = allPlaylists,
                                artists = artists,
                                albums = albums,
                                selectedFilter = libraryFilter,
                                onSelectFilter = vm::setLibraryFilter,
                                sortOption = librarySort,
                                onSelectSort = vm::setLibrarySort,
                                isGridView = settings.libraryGridView,
                                onToggleGridView = vm::toggleLibraryGridView,
                                parentFolderName = settings.parentFolderName,
                                bottomPadding = listBottomPadding,
                                onOpenSettings = { detailStack.add(DetailRoute.Settings) },
                                onGoToSearch = { currentTab = RootTab.SEARCH },
                                onCreatePlaylist = { showCreateEmptyPlaylist = true },
                                onPickFolder = { folderPicker.launch(null) },
                                onOpenPlaylist = { pl ->
                                    vm.markPlaylistOpened(pl.key)
                                    detailStack.add(DetailRoute.Playlist(pl.key))
                                },
                                onPlaylistMore = { selectedPlaylistOptions = it },
                                onSwapOrder = vm::swapPlaylistOrder,
                                onOpenArtist = { detailStack.add(DetailRoute.Artist(it)) },
                                onOpenAlbum = { detailStack.add(DetailRoute.Album(it)) },
                            )
                        }
                    }
                } else {
                    when (topDetail) {
                        is DetailRoute.Playlist -> {
                            val summary = allPlaylists.firstOrNull { it.key == topDetail.key }
                            val tracks by remember(topDetail.key) { vm.observeTracksForPlaylist(topDetail.key) }.collectAsState(emptyList())
                            val subfolders = remember(allPlaylists, summary) {
                                if (summary?.kind == PlaylistKind.FOLDER) {
                                    allPlaylists.filter {
                                        it.kind == PlaylistKind.FOLDER && it.parentFolderPath == summary.folderPath
                                    }
                                } else emptyList()
                            }
                            if (summary != null) {
                                PlaylistDetailScreen(
                                    playlist = summary,
                                    tracks = tracks,
                                    subfolders = subfolders,
                                    currentTrackId = playerState.currentTrack?.id,
                                    activePlaylistKey = playerState.playlistContextKey,
                                    isPlaying = playerState.isPlaying,
                                    dynamicTintEnabled = settings.dynamicTintEnabled,
                                    bottomPadding = listBottomPadding,
                                    onBack = { detailStack.removeAt(detailStack.lastIndex) },
                                    onOpenSubfolder = { detailStack.add(DetailRoute.Playlist(it.key)) },
                                    onOpenFolderPath = { path ->
                                        allPlaylists.firstOrNull { it.kind == PlaylistKind.FOLDER && it.folderPath == path }
                                            ?.let { detailStack.add(DetailRoute.Playlist(it.key)) }
                                    },
                                    onPlayAll = { list ->
                                        if (playerState.playlistContextKey == summary.key && playerState.currentTrack != null) {
                                            vm.playerController.playPause()
                                        } else {
                                            vm.playTracks(list, 0, summary.key, summary.name, shuffle = false)
                                        }
                                    },
                                    onShufflePlay = { list ->
                                        vm.playTracks(list, 0, summary.key, summary.name, shuffle = true)
                                    },
                                    onPlayTrack = { track, list ->
                                        val idx = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                                        vm.playTracks(list, idx, summary.key, summary.name)
                                    },
                                    onTrackMore = { track ->
                                        val customId = if (summary.kind == PlaylistKind.CUSTOM) summary.id else null
                                        selectedTrackOptions = track to customId
                                    },
                                    onPlaylistMore = { selectedPlaylistOptions = summary },
                                    onChangeCover = {
                                        playlistAwaitingCover = summary
                                        coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    onDragDropped = vm::onTrackDragDropped,
                                )
                            } else {
                                detailStack.removeAt(detailStack.lastIndex)
                            }
                        }
                        is DetailRoute.Artist -> {
                            val artistTracks = remember(allTracks, topDetail.name) {
                                allTracks.filter { track ->
                                    track.artistNames.any { it.equals(topDetail.name, ignoreCase = true) }
                                }
                            }
                            ArtistDetailScreen(
                                artistName = topDetail.name,
                                tracks = artistTracks,
                                currentTrackId = playerState.currentTrack?.id,
                                isPlaying = playerState.isPlaying,
                                dynamicTintEnabled = settings.dynamicTintEnabled,
                                bottomPadding = listBottomPadding,
                                onBack = { detailStack.removeAt(detailStack.lastIndex) },
                                onOpenAlbum = { detailStack.add(DetailRoute.Album(it)) },
                                onPlayAll = { vm.playTracks(it, 0, "artist:${topDetail.name}", topDetail.name) },
                                onShufflePlay = { vm.playTracks(it, 0, "artist:${topDetail.name}", topDetail.name, shuffle = true) },
                                onPlayTrack = { track, list ->
                                    val idx = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                                    vm.playTracks(list, idx, "artist:${topDetail.name}", topDetail.name)
                                },
                                onTrackMore = { selectedTrackOptions = it to null },
                                onDragDropped = vm::onTrackDragDropped,
                            )
                        }
                        is DetailRoute.Album -> {
                            val albumTracks = remember(allTracks, topDetail.name) {
                                allTracks.filter { it.displayAlbum.equals(topDetail.name, ignoreCase = true) }
                            }
                            AlbumDetailScreen(
                                albumName = topDetail.name,
                                tracks = albumTracks,
                                currentTrackId = playerState.currentTrack?.id,
                                isPlaying = playerState.isPlaying,
                                dynamicTintEnabled = settings.dynamicTintEnabled,
                                bottomPadding = listBottomPadding,
                                onBack = { detailStack.removeAt(detailStack.lastIndex) },
                                onOpenArtist = { openArtistOrPick(it) },
                                onPlayAll = { vm.playTracks(it, 0, "album:${topDetail.name}", topDetail.name) },
                                onShufflePlay = { vm.playTracks(it, 0, "album:${topDetail.name}", topDetail.name, shuffle = true) },
                                onPlayTrack = { track, list ->
                                    val idx = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                                    vm.playTracks(list, idx, "album:${topDetail.name}", topDetail.name)
                                },
                                onTrackMore = { selectedTrackOptions = it to null },
                                onDragDropped = vm::onTrackDragDropped,
                            )
                        }
                        is DetailRoute.TagEdit -> {
                            TagEditorScreen(
                                track = topDetail.track,
                                isSaving = isSavingTags,
                                onBack = { detailStack.removeAt(detailStack.lastIndex) },
                                onSave = { req ->
                                    vm.saveTags(req) {
                                        if (detailStack.isNotEmpty()) detailStack.removeAt(detailStack.lastIndex)
                                    }
                                },
                            )
                        }
                        is DetailRoute.Settings -> {
                            SettingsScreen(
                                settings = settings,
                                scanProgress = scanProgress,
                                bottomPadding = listBottomPadding,
                                onBack = { detailStack.removeAt(detailStack.lastIndex) },
                                onPickFolder = { folderPicker.launch(null) },
                                onRescan = vm::rescanLibrary,
                                onToggleAutoRescan = vm::setAutoRescan,
                                onToggleHideShortClips = vm::setHideShortClips,
                                onChangeMinDuration = vm::setMinDurationSec,
                                onChangeCrossfade = vm::setCrossfadeSeconds,
                                onToggleDynamicTint = vm::setDynamicTintEnabled,
                                onSelectAccentTheme = vm::setAccentTheme,
                                onExportBackup = { backupExportLauncher.launch("crossfade_backup.json") },
                                onImportBackup = { backupImportLauncher.launch(arrayOf("application/json", "*/*")) },
                            )
                        }
                    }
                }
            }

            // Bottom MiniPlayer + opaque 3-tab navigation bar
            if (!hideBottomChrome) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    SpotifyTrueBlack.copy(alpha = 0.88f),
                                    SpotifyTrueBlack,
                                )
                            )
                        )
                        .navigationBarsPadding(),
                ) {
                    playerState.currentTrack?.let { currentTrack ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 2.dp),
                        ) {
                            MiniPlayer(
                                track = currentTrack,
                                isPlaying = playerState.isPlaying,
                                positionMs = playerState.positionMs,
                                durationMs = playerState.durationMs,
                                dynamicTintEnabled = settings.dynamicTintEnabled,
                                onOpenNowPlaying = { showNowPlaying = true },
                                onPlayPause = { vm.playerController.playPause() },
                                onToggleLike = { vm.toggleLike(currentTrack.id) },
                                onSwipeNext = { vm.playerController.skipToNext() },
                                onSwipePrevious = { vm.playerController.skipToPrevious() },
                            )
                        }
                    }
                    SpotifyBottomBar(
                        currentTab = currentTab,
                        onSelectTab = { tab ->
                            detailStack.clear()
                            currentTab = tab
                        },
                    )
                }
            }

            // Snackbar notifications positioned neatly above MiniPlayer
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = bottomBarHeight + miniPlayerHeight + 12.dp, start = 16.dp, end = 16.dp),
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = SpotifyElevated,
                    contentColor = SpotifyWhite,
                )
            }

            // Drag-to-Queue floating drop target overlay
            DragToQueueOverlay(
                controller = dragController,
                bottomOffsetPadding = bottomBarHeight + miniPlayerHeight + 18.dp,
            )

            // Full-screen Now Playing overlay
            AnimatedVisibility(
                visible = showNowPlaying && playerState.currentTrack != null,
                enter = slideInVertically(tween(340, easing = UnslopEaseOut), initialOffsetY = { it }) + fadeIn(tween(240, easing = UnslopEaseOut)),
                exit = slideOutVertically(tween(260, easing = UnslopEaseOut), targetOffsetY = { it }) + fadeOut(tween(180, easing = UnslopEaseOut)),
            ) {
                NowPlayingScreen(
                    playerState = playerState,
                    dynamicTintEnabled = settings.dynamicTintEnabled,
                    onCollapse = { showNowPlaying = false },
                    onPlayPause = { vm.playerController.playPause() },
                    onSeek = { vm.playerController.seekTo(it) },
                    onSkipNext = { vm.playerController.skipToNext() },
                    onSkipPrevious = { vm.playerController.skipToPrevious() },
                    onSkipToIndex = { vm.playerController.skipToQueueIndex(it) },
                    onToggleShuffle = { vm.playerController.toggleShuffle() },
                    onCycleRepeat = { vm.playerController.cycleRepeatMode() },
                    onToggleLike = { playerState.currentTrack?.let { vm.toggleLike(it.id) } },
                    onOpenQueue = { showQueueSheet = true },
                    onOpenTrackOptions = {
                        playerState.currentTrack?.let { selectedTrackOptions = it to null }
                    },
                    onOpenArtist = { artistName ->
                        showNowPlaying = false
                        openArtistOrPick(artistName)
                    },
                )
            }
        }
    }

    // Queue bottom sheet
    if (showQueueSheet) {
        QueueSheet(
            queue = playerState.queue,
            currentIndex = playerState.currentIndex,
            isPlaying = playerState.isPlaying,
            contextName = playerState.playlistContextName,
            sleepTimer = playerState.sleepTimer,
            onOpenSleepTimer = { showSleepTimerSheet = true },
            onDismiss = { showQueueSheet = false },
            onSelectIndex = { vm.playerController.skipToQueueIndex(it) },
            onMoveItem = { from, to -> vm.playerController.moveQueueItem(from, to) },
            onRemoveItem = { idx -> vm.playerController.removeQueueItem(idx) },
            onClearUpcoming = { vm.playerController.clearUpcomingQueue() },
        )
    }

    // Sleep timer bottom sheet
    if (showSleepTimerSheet) {
        SleepTimerSheet(
            current = playerState.sleepTimer,
            onDismiss = { showSleepTimerSheet = false },
            onSelectMinutes = { vm.playerController.setSleepTimerMinutes(it) },
            onSelectEndOfTrack = { vm.playerController.setSleepTimerEndOfTrack() },
            onCancelTimer = { vm.playerController.cancelSleepTimer() },
        )
    }

    // Track overflow options sheet
    selectedTrackOptions?.let { (track, customPlaylistId) ->
        TrackOptionsSheet(
            track = track,
            inCustomPlaylist = customPlaylistId != null,
            onDismiss = { selectedTrackOptions = null },
            onToggleLike = { vm.toggleLike(track.id) },
            onPlayNext = { vm.playNext(track) },
            onAddToQueue = { vm.addToQueue(track) },
            onAddToPlaylist = { trackForAddToPlaylist = track },
            onRemoveFromPlaylist = customPlaylistId?.let { plId ->
                { vm.removeTrackFromPlaylist(plId, track) }
            },
            onGoToArtist = {
                showNowPlaying = false
                openArtistOrPick(track.displayArtist)
            },
            onGoToAlbum = {
                showNowPlaying = false
                detailStack.add(DetailRoute.Album(track.displayAlbum))
            },
            onEditTags = {
                showNowPlaying = false
                detailStack.add(DetailRoute.TagEdit(track))
            },
            onRenameFile = { trackToRename = track },
            onMoveFile = { trackToMove = track },
            onDeleteFile = { trackToDelete = track },
        )
    }

    // Playlist overflow options sheet
    selectedPlaylistOptions?.let { pl ->
        PlaylistOptionsSheet(
            playlist = pl,
            onDismiss = { selectedPlaylistOptions = null },
            onRename = { playlistToRename = pl },
            onChangeCover = {
                playlistAwaitingCover = pl
                coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onDeleteCustom = if (pl.kind == PlaylistKind.CUSTOM) {
                { playlistToDelete = pl }
            } else null,
        )
    }

    // Add to custom playlist sheet
    trackForAddToPlaylist?.let { track ->
        AddToPlaylistSheet(
            track = track,
            customPlaylists = allPlaylists.filter { it.kind == PlaylistKind.CUSTOM },
            onDismiss = { trackForAddToPlaylist = null },
            onCreateNew = { showCreatePlaylistDialog = track },
            onSelectPlaylist = { pl -> vm.addTrackToPlaylist(pl, track) },
        )
    }

    // Move track to folder sheet
    trackToMove?.let { track ->
        MoveToFolderSheet(
            track = track,
            folders = allPlaylists.filter { it.kind == PlaylistKind.FOLDER },
            onDismiss = { trackToMove = null },
            onSelectFolder = { target -> vm.moveTrackToFolder(track, target) },
        )
    }

    // Dialogs
    if (showCreateEmptyPlaylist) {
        TextInputDialog(
            title = "Create playlist",
            initialValue = "",
            label = "Playlist name",
            confirmText = "Create",
            onDismiss = { showCreateEmptyPlaylist = false },
            onConfirm = { name ->
                showCreateEmptyPlaylist = false
                vm.createCustomPlaylist(name)
            },
        )
    }

    showCreatePlaylistDialog?.let { pendingTrack ->
        TextInputDialog(
            title = "Create playlist",
            initialValue = "",
            label = "Playlist name",
            confirmText = "Create",
            onDismiss = { showCreatePlaylistDialog = null },
            onConfirm = { name ->
                showCreatePlaylistDialog = null
                vm.createCustomPlaylist(name, pendingTrack)
            },
        )
    }

    playlistToRename?.let { pl ->
        TextInputDialog(
            title = if (pl.kind == PlaylistKind.FOLDER) "Rename display name" else "Rename playlist",
            initialValue = pl.name,
            label = "Name",
            onDismiss = { playlistToRename = null },
            onConfirm = { newName ->
                playlistToRename = null
                vm.renamePlaylist(pl.key, newName)
            },
        )
    }

    playlistToDelete?.let { pl ->
        ConfirmDeleteDialog(
            title = "Delete playlist",
            message = "Delete \"${pl.name}\"? Your audio files stay untouched on device storage.",
            onDismiss = { playlistToDelete = null },
            onConfirm = {
                playlistToDelete = null
                vm.deleteCustomPlaylist(pl.id)
                if (detailStack.lastOrNull() == DetailRoute.Playlist(pl.key)) {
                    detailStack.removeAt(detailStack.lastIndex)
                }
            },
        )
    }

    trackToRename?.let { track ->
        TextInputDialog(
            title = "Rename file",
            initialValue = track.fileName.substringBeforeLast('.'),
            label = "Filename",
            confirmText = "Rename",
            onDismiss = { trackToRename = null },
            onConfirm = { newName ->
                trackToRename = null
                vm.renameTrackFile(track, newName)
            },
        )
    }

    trackToDelete?.let { track ->
        ConfirmDeleteDialog(
            title = "Delete file",
            message = "Permanently delete \"${track.fileName}\" from device storage?",
            onDismiss = { trackToDelete = null },
            onConfirm = {
                trackToDelete = null
                vm.deleteTrackFile(track)
            },
        )
    }

    artistsToChoose?.let { artistList ->
        ChooseArtistSheet(
            artists = artistList,
            onDismiss = { artistsToChoose = null },
            onSelectArtist = { selected ->
                detailStack.add(DetailRoute.Artist(selected))
            },
        )
    }
    }
}

@Composable
private fun SpotifyBottomBar(
    currentTab: RootTab,
    onSelectTab: (RootTab) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceAround,
    ) {
        RootTab.entries.forEach { tab ->
            val selected = tab == currentTab
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectTab(tab) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                    tint = if (selected) SpotifyWhite else SpotifyMuted,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = if (selected) SpotifyWhite else SpotifyMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}
