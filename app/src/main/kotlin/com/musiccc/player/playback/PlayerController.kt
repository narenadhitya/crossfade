package com.musiccc.player.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.musiccc.player.data.model.RepeatModeState
import com.musiccc.player.data.model.SleepTimerState
import com.musiccc.player.data.model.Track
import com.musiccc.player.data.prefs.AppPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class PlayerUiState(
    val isConnected: Boolean = false,
    val isPlaying: Boolean = false,
    val currentTrack: Track? = null,
    val currentIndex: Int = 0,
    val queue: List<Track> = emptyList(),
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.OFF,
    val playlistContextKey: String = "",
    val playlistContextName: String = "",
    val sleepTimer: SleepTimerState = SleepTimerState(),
)

class PlayerController(
    private val context: Context,
    private val prefs: AppPreferences,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private var trackLookup: Map<String, Track> = emptyMap()
    private var hasRestoredState = false

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    init {
        scope.launch {
            PlaybackStateBus.sleepTimer.collectLatest { timer ->
                _state.update { it.copy(sleepTimer = timer) }
            }
        }
        scope.launch {
            PlaybackStateBus.playlistContextKey.collectLatest { key ->
                _state.update { it.copy(playlistContextKey = key) }
            }
        }
        scope.launch {
            PlaybackStateBus.playlistContextName.collectLatest { name ->
                _state.update { it.copy(playlistContextName = name) }
            }
        }
    }

    fun updateTrackCatalog(tracks: List<Track>) {
        trackLookup = tracks.associateBy { it.id }
        syncFromController()
        if (!hasRestoredState && controller != null && tracks.isNotEmpty()) {
            hasRestoredState = true
            scope.launch { restoreSavedStateIfEmpty() }
        }
    }

    fun connect() {
        if (controller != null) return
        scope.launch {
            try {
                val token = SessionToken(context, ComponentName(context, MusicPlaybackService::class.java))
                val mc = MediaController.Builder(context, token).buildAsync().await()
                controller = mc
                mc.addListener(object : Player.Listener {
                    override fun onEvents(player: Player, events: Player.Events) {
                        syncFromController()
                    }
                })
                _state.update { it.copy(isConnected = true) }
                syncFromController()
                if (!hasRestoredState && trackLookup.isNotEmpty()) {
                    hasRestoredState = true
                    restoreSavedStateIfEmpty()
                }
                startProgressLoop()
            } catch (_: Exception) {
                // Will retry on next activity resume
            }
        }
    }

    private suspend fun restoreSavedStateIfEmpty() {
        val mc = controller ?: return
        if (mc.mediaItemCount > 0) return
        val saved = prefs.getSavedPlaybackState()
        if (saved.queue.isEmpty()) return

        val restoredTracks = saved.queue.mapNotNull { trackLookup[it.trackId] }
        if (restoredTracks.isEmpty()) return

        PlaybackStateBus.setContext(saved.playlistContextKey, saved.playlistContextName)
        mc.setMediaItems(restoredTracks.map { it.toMediaItem() }, saved.currentIndex.coerceIn(0, restoredTracks.lastIndex), saved.positionMs)
        mc.shuffleModeEnabled = saved.shuffleEnabled
        mc.repeatMode = when (saved.repeatMode) {
            RepeatModeState.ALL -> Player.REPEAT_MODE_ALL
            RepeatModeState.ONE -> Player.REPEAT_MODE_ONE
            RepeatModeState.OFF -> Player.REPEAT_MODE_OFF
        }
        mc.prepare()
        mc.pause()
        syncFromController()
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val mc = controller
                if (mc != null && mc.isPlaying) {
                    _state.update {
                        it.copy(
                            positionMs = mc.currentPosition.coerceAtLeast(0L),
                            durationMs = mc.duration.coerceAtLeast(it.currentTrack?.durationMs ?: 0L),
                        )
                    }
                }
                delay(300L)
            }
        }
    }

    private fun syncFromController() {
        val mc = controller ?: return
        val count = mc.mediaItemCount
        val queue = ArrayList<Track>(count)
        for (i in 0 until count) {
            val item = mc.getMediaItemAt(i)
            val fromCatalog = trackLookup[item.mediaId]
            if (fromCatalog != null) {
                queue.add(fromCatalog)
            } else {
                queue.add(item.toFallbackTrack())
            }
        }
        val idx = mc.currentMediaItemIndex.coerceIn(0, (queue.size - 1).coerceAtLeast(0))
        val current = queue.getOrNull(idx)
        val repeat = when (mc.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeState.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeState.ONE
            else -> RepeatModeState.OFF
        }
        _state.update {
            it.copy(
                isConnected = true,
                isPlaying = mc.isPlaying,
                currentTrack = current,
                currentIndex = idx,
                queue = queue,
                positionMs = mc.currentPosition.coerceAtLeast(0L),
                durationMs = mc.duration.takeIf { d -> d > 0L } ?: (current?.durationMs ?: 0L),
                shuffleEnabled = mc.shuffleModeEnabled,
                repeatMode = repeat,
            )
        }
    }

    fun playTracks(
        tracks: List<Track>,
        startIndex: Int = 0,
        contextKey: String,
        contextName: String,
        shuffle: Boolean = false,
    ) {
        val mc = controller ?: return
        if (tracks.isEmpty()) return
        PlaybackStateBus.setContext(contextKey, contextName)
        val ordered = if (shuffle) {
            tracks.shuffled()
        } else {
            tracks
        }
        val index = if (shuffle) 0 else startIndex.coerceIn(0, ordered.lastIndex)
        mc.shuffleModeEnabled = false
        mc.setMediaItems(ordered.map { it.toMediaItem() }, index, 0L)
        mc.prepare()
        mc.play()
        syncFromController()
    }

    fun playPause() {
        val mc = controller ?: return
        if (mc.isPlaying) {
            mc.pause()
        } else {
            if (mc.playbackState == Player.STATE_ENDED) {
                mc.seekTo(0L)
            }
            mc.play()
        }
        syncFromController()
    }

    fun seekTo(positionMs: Long) {
        val mc = controller ?: return
        mc.seekTo(positionMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun skipToNext() {
        val mc = controller ?: return
        if (mc.hasNextMediaItem()) {
            mc.seekToNextMediaItem()
        } else if (mc.mediaItemCount > 0) {
            mc.seekTo(0, 0L)
        }
        syncFromController()
    }

    fun skipToPrevious() {
        val mc = controller ?: return
        if (mc.currentPosition > 3500L) {
            mc.seekTo(0L)
        } else if (mc.hasPreviousMediaItem()) {
            mc.seekToPreviousMediaItem()
        } else {
            mc.seekTo(0L)
        }
        syncFromController()
    }

    fun skipToQueueIndex(index: Int) {
        val mc = controller ?: return
        if (index in 0 until mc.mediaItemCount) {
            mc.seekTo(index, 0L)
            mc.play()
            syncFromController()
        }
    }

    fun toggleShuffle() {
        val mc = controller ?: return
        mc.shuffleModeEnabled = !mc.shuffleModeEnabled
        syncFromController()
    }

    fun cycleRepeatMode() {
        val mc = controller ?: return
        mc.repeatMode = when (mc.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        syncFromController()
    }

    fun addToQueue(track: Track) {
        val mc = controller ?: return
        if (mc.mediaItemCount == 0) {
            playTracks(listOf(track), 0, "queue", "Queue")
        } else {
            mc.addMediaItem(track.toMediaItem())
            syncFromController()
        }
    }

    fun playNext(track: Track) {
        val mc = controller ?: return
        if (mc.mediaItemCount == 0) {
            playTracks(listOf(track), 0, "queue", "Queue")
        } else {
            val targetIdx = (mc.currentMediaItemIndex + 1).coerceAtMost(mc.mediaItemCount)
            mc.addMediaItem(targetIdx, track.toMediaItem())
            syncFromController()
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val mc = controller ?: return
        if (fromIndex in 0 until mc.mediaItemCount && toIndex in 0 until mc.mediaItemCount && fromIndex != toIndex) {
            mc.moveMediaItem(fromIndex, toIndex)
            syncFromController()
        }
    }

    fun removeQueueItem(index: Int) {
        val mc = controller ?: return
        if (index in 0 until mc.mediaItemCount) {
            mc.removeMediaItem(index)
            syncFromController()
        }
    }

    fun clearUpcomingQueue() {
        val mc = controller ?: return
        val currentIdx = mc.currentMediaItemIndex
        val count = mc.mediaItemCount
        if (currentIdx + 1 < count) {
            mc.removeMediaItems(currentIdx + 1, count)
            syncFromController()
        }
    }

    fun setSleepTimerMinutes(minutes: Int) = PlaybackStateBus.requestSleepTimer(minutes)
    fun setSleepTimerEndOfTrack() = PlaybackStateBus.requestSleepEndOfTrack()
    fun cancelSleepTimer() = PlaybackStateBus.cancelSleepTimer()

    private fun Track.toMediaItem(): MediaItem {
        val artUri = artworkPath?.let { path ->
            val f = File(path)
            if (f.exists()) Uri.fromFile(f) else null
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(displayTitle)
            .setArtist(displayArtist)
            .setAlbumTitle(displayAlbum)
            .setArtworkUri(artUri)
            .setExtras(
                Bundle().apply {
                    putString("trackId", id)
                    putString("folderPath", folderPath)
                    putLong("durationMs", durationMs)
                }
            )
            .build()
        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(Uri.parse(uri))
            .setMediaMetadata(metadata)
            .build()
    }

    private fun MediaItem.toFallbackTrack(): Track = Track(
        id = mediaId,
        uri = localConfiguration?.uri?.toString().orEmpty(),
        fileName = mediaMetadata.title?.toString().orEmpty(),
        folderPath = mediaMetadata.extras?.getString("folderPath").orEmpty(),
        title = mediaMetadata.title?.toString().orEmpty(),
        artist = mediaMetadata.artist?.toString().orEmpty(),
        album = mediaMetadata.albumTitle?.toString().orEmpty(),
        trackNumber = 0,
        year = 0,
        durationMs = mediaMetadata.extras?.getLong("durationMs") ?: 0L,
        dateAdded = 0L,
        fileSize = 0L,
        mimeType = "audio/*",
        artworkPath = mediaMetadata.artworkUri?.path,
        isLiked = false,
        likedAt = 0L,
        playCount = 0,
        lastPlayedAt = 0L,
    )
}
