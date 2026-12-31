package com.musiccc.player.ui.main

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musiccc.player.MusicccApp
import com.musiccc.player.data.model.AlbumSummary
import com.musiccc.player.data.model.ArtistSummary
import com.musiccc.player.data.model.HomeFilter
import com.musiccc.player.data.model.LibraryFilter
import com.musiccc.player.data.model.LibrarySortOption
import com.musiccc.player.data.model.PlaylistSummary
import com.musiccc.player.data.model.ScanProgress
import com.musiccc.player.data.model.TagEditRequest
import com.musiccc.player.data.model.Track
import com.musiccc.player.data.prefs.UserSettings
import com.musiccc.player.playback.PlayerUiState
import com.musiccc.player.ui.components.QueueDropTarget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as MusicccApp).container
    private val repo = container.repository
    private val scanner = container.scanner
    private val prefs = container.preferences
    private val fileManager = container.fileManager
    private val tagEditor = container.tagEditor
    private val backupManager = container.backupManager
    val playerController = container.playerController

    val settings: StateFlow<UserSettings> = prefs.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UserSettings(),
    )

    val scanProgress: StateFlow<ScanProgress> = scanner.progress
    val playerState: StateFlow<PlayerUiState> = playerController.state

    val allTracks: StateFlow<List<Track>> = repo.allTracks.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val allPlaylists: StateFlow<List<PlaylistSummary>> = repo.allPlaylists.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recentlyPlayed: StateFlow<List<Track>> = repo.recentlyPlayedTracks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val mostPlayed: StateFlow<List<Track>> = repo.mostPlayedTracks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recentlyAdded: StateFlow<List<Track>> = repo.recentlyAddedTracks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val artists: StateFlow<List<ArtistSummary>> = repo.artists.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val albums: StateFlow<List<AlbumSummary>> = repo.albums.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recentSearches: StateFlow<List<String>> = repo.recentSearches.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _homeFilter = MutableStateFlow(HomeFilter.ALL)
    val homeFilter: StateFlow<HomeFilter> = _homeFilter.asStateFlow()

    private val _libraryFilter = MutableStateFlow(LibraryFilter.ALL)
    val libraryFilter: StateFlow<LibraryFilter> = _libraryFilter.asStateFlow()

    private val _librarySort = MutableStateFlow(LibrarySortOption.RECENT)
    val librarySort: StateFlow<LibrarySortOption> = _librarySort.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSavingTags = MutableStateFlow(false)
    val isSavingTags: StateFlow<Boolean> = _isSavingTags.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val messages = _messages.asSharedFlow()

    private var didAutoRescan = false

    init {
        viewModelScope.launch {
            allTracks.collect { tracks ->
                playerController.updateTrackCatalog(tracks)
            }
        }
        viewModelScope.launch {
            val s = prefs.getSettings()
            if (!didAutoRescan && s.autoRescanOnLaunch && !s.parentFolderUri.isNullOrBlank()) {
                didAutoRescan = true
                scanner.scanParentFolder(s.parentFolderUri)
            }
        }
    }

    fun observeTracksForPlaylist(key: String): Flow<List<Track>> = repo.observeTracksForPlaylist(key, includeSubfolders = true)

    fun setHomeFilter(filter: HomeFilter) { _homeFilter.value = filter }
    fun setLibraryFilter(filter: LibraryFilter) { _libraryFilter.value = filter }
    fun setLibrarySort(sort: LibrarySortOption) { _librarySort.value = sort }
    fun setSearchQuery(q: String) { _searchQuery.value = q }

    fun saveSearchQuery(q: String) {
        viewModelScope.launch { repo.saveSearchQuery(q) }
    }

    fun deleteSearchQuery(q: String) {
        viewModelScope.launch { repo.deleteSearchQuery(q) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { repo.clearSearchHistory() }
    }

    fun onParentFolderPicked(uri: Uri) {
        val context = getApplication<Application>()
        runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
        }.onFailure {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        val docId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull().orEmpty()
        val folderName = docId.substringAfterLast(':').substringAfterLast('/').ifBlank { "Music" }
        viewModelScope.launch {
            prefs.setParentFolder(uri.toString(), folderName)
            val result = scanner.scanParentFolder(uri.toString())
            result.onSuccess { count ->
                emitMessage("Scanned $count songs from $folderName")
            }.onFailure { err ->
                emitMessage(err.message ?: "Scan failed")
            }
        }
    }

    fun rescanLibrary() {
        viewModelScope.launch {
            val result = scanner.scanParentFolder()
            result.onSuccess { count ->
                emitMessage("Library updated: $count songs")
            }.onFailure { err ->
                emitMessage(err.message ?: "Choose a music folder first")
            }
        }
    }

    fun playTracks(tracks: List<Track>, startIndex: Int, contextKey: String, contextName: String, shuffle: Boolean = false) {
        playerController.playTracks(tracks, startIndex, contextKey, contextName, shuffle)
        if (contextKey.startsWith("folder:") || contextKey.startsWith("custom:")) {
            viewModelScope.launch { repo.markPlaylistOpened(contextKey) }
        }
    }

    fun markPlaylistOpened(playlistKey: String) {
        viewModelScope.launch { repo.markPlaylistOpened(playlistKey) }
    }

    fun toggleLike(trackId: String) {
        viewModelScope.launch {
            val liked = repo.toggleLike(trackId)
            emitMessage(if (liked) "Added to Liked Songs" else "Removed from Liked Songs")
        }
    }

    fun onTrackDragDropped(track: Track, target: QueueDropTarget) {
        when (target) {
            QueueDropTarget.PLAY_NEXT -> {
                playerController.playNext(track)
                emitMessage("Playing next: ${track.displayTitle}")
            }
            QueueDropTarget.ADD_TO_QUEUE -> {
                playerController.addToQueue(track)
                emitMessage("Added to queue: ${track.displayTitle}")
            }
            QueueDropTarget.NONE -> Unit
        }
    }

    fun playNext(track: Track) {
        playerController.playNext(track)
        emitMessage("Playing next: ${track.displayTitle}")
    }

    fun addToQueue(track: Track) {
        playerController.addToQueue(track)
        emitMessage("Added to queue: ${track.displayTitle}")
    }

    fun createCustomPlaylist(name: String, initialTrackToAdd: Track? = null) {
        viewModelScope.launch {
            val id = repo.createCustomPlaylist(name)
            if (initialTrackToAdd != null) {
                repo.addTrackToCustomPlaylist(id, initialTrackToAdd.id)
                emitMessage("Created \"$name\" and added song")
            } else {
                emitMessage("Created playlist \"$name\"")
            }
        }
    }

    fun renamePlaylist(playlistKey: String, newName: String) {
        viewModelScope.launch {
            repo.renamePlaylist(playlistKey, newName)
            emitMessage("Renamed to \"$newName\"")
        }
    }

    fun deleteCustomPlaylist(playlistId: String) {
        viewModelScope.launch {
            repo.deleteCustomPlaylist(playlistId)
            emitMessage("Playlist deleted")
        }
    }

    fun addTrackToPlaylist(playlist: PlaylistSummary, track: Track) {
        viewModelScope.launch {
            repo.addTrackToCustomPlaylist(playlist.id, track.id)
            emitMessage("Added to ${playlist.name}")
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, track: Track) {
        viewModelScope.launch {
            repo.removeTrackFromCustomPlaylist(playlistId, track.id)
            emitMessage("Removed from playlist")
        }
    }

    fun togglePinPlaylist(playlist: PlaylistSummary) {
        viewModelScope.launch {
            repo.togglePinPlaylist(playlist)
            emitMessage(if (playlist.isPinned) "Unpinned ${playlist.name}" else "Pinned ${playlist.name}")
        }
    }

    fun swapPlaylistOrder(first: PlaylistSummary, second: PlaylistSummary) {
        viewModelScope.launch { repo.swapPlaylistOrder(first, second) }
    }

    fun setPlaylistCover(playlist: PlaylistSummary, imageUri: Uri) {
        viewModelScope.launch {
            val ok = repo.setCustomPlaylistCover(playlist, imageUri)
            emitMessage(if (ok) "Updated playlist cover" else "Could not save cover image")
        }
    }

    fun saveTags(request: TagEditRequest, onDone: () -> Unit) {
        viewModelScope.launch {
            _isSavingTags.value = true
            val result = tagEditor.saveTags(request)
            _isSavingTags.value = false
            result.onSuccess { res ->
                emitMessage(res.message)
                onDone()
            }.onFailure { err ->
                emitMessage(err.message ?: "Failed to save tags")
            }
        }
    }

    fun renameTrackFile(track: Track, newName: String) {
        viewModelScope.launch {
            val result = fileManager.renameTrackFile(track, newName)
            result.onSuccess { emitMessage("Renamed file to ${it.fileName}") }
                .onFailure { emitMessage(it.message ?: "Could not rename file") }
        }
    }

    fun moveTrackToFolder(track: Track, targetFolderPath: String) {
        viewModelScope.launch {
            val result = fileManager.moveTrackToFolder(track, targetFolderPath)
            result.onSuccess {
                val destLabel = targetFolderPath.ifBlank { "root folder" }
                emitMessage("Moved to $destLabel")
            }
                .onFailure { emitMessage(it.message ?: "Could not move file") }
        }
    }

    fun deleteTrackFile(track: Track) {
        viewModelScope.launch {
            val result = fileManager.deleteTrackFile(track)
            result.onSuccess { emitMessage("Deleted ${track.displayTitle}") }
                .onFailure { emitMessage(it.message ?: "Could not delete file") }
        }
    }

    fun setAutoRescan(enabled: Boolean) { viewModelScope.launch { prefs.setAutoRescanOnLaunch(enabled) } }
    fun setHideShortClips(enabled: Boolean) { viewModelScope.launch { prefs.setHideShortClips(enabled) } }
    fun setMinDurationSec(sec: Int) { viewModelScope.launch { prefs.setMinDurationSec(sec) } }
    fun setCrossfadeSeconds(sec: Int) { viewModelScope.launch { prefs.setCrossfadeSeconds(sec) } }
    fun setDynamicTintEnabled(enabled: Boolean) { viewModelScope.launch { prefs.setDynamicTintEnabled(enabled) } }
    fun toggleLibraryGridView() {
        viewModelScope.launch { prefs.setLibraryGridView(!settings.value.libraryGridView) }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            backupManager.exportToUri(uri)
                .onSuccess { emitMessage(it) }
                .onFailure { emitMessage(it.message ?: "Backup export failed") }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            backupManager.importFromUri(uri)
                .onSuccess { emitMessage(it) }
                .onFailure { emitMessage(it.message ?: "Backup restore failed") }
        }
    }

    private fun emitMessage(text: String) {
        _messages.tryEmit(text)
    }
}
