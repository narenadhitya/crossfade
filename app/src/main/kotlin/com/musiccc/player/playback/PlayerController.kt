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
    private var userInitiatedPlayback = false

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
        if (userInitiatedPlayback || mc.mediaItemCount > 0 || mc.isPlaying) return
        val saved = prefs.getSavedPlaybackState()
        if (saved.queue.isEmpty()) return

        // Re-check after suspending read in case the user started playback before restore finished.
        val currentMc = controller ?: return
        if (userInitiatedPlayback || currentMc.mediaItemCount > 0 || currentMc.isPlaying) return

        val restoredTracks = saved.queue.mapNotNull { trackLookup[it.trackId] }
        if (restoredTracks.isEmpty()) return

        val savedCurrentTrackId = saved.queue.getOrNull(saved.currentIndex)?.trackId
        val targetIndex = savedCurrentTrackId
            ?.let { id -> restoredTracks.indexOfFirst { it.id == id } }
            ?.takeIf { it >= 0 }
            ?: saved.currentIndex.coerceIn(0, restoredTracks.lastIndex)
        val targetTrack = restoredTracks[targetIndex]
        val safePositionMs = if (targetTrack.durationMs > 0L) {
            saved.positionMs.coerceIn(0L, targetTrack.durationMs)
        } else {
            saved.positionMs.coerceAtLeast(0L)
        }

        PlaybackStateBus.setContext(saved.playlistContextKey, saved.playlistContextName)
        currentMc.setMediaItems(restoredTracks.map { it.toMediaItem() }, targetIndex, safePositionMs)
        currentMc.shuffleModeEnabled = saved.shuffleEnabled
        currentMc.repeatMode = when (saved.repeatMode) {
            RepeatModeState.ALL -> Player.REPEAT_MODE_ALL
            RepeatModeState.ONE -> Player.REPEAT_MODE_ONE
            RepeatModeState.OFF -> Player.REPEAT_MODE_OFF
        }
        currentMc.prepare()
        currentMc.pause()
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

    private fun syncFromController(overrideIndex: Int? = null) {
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
        val isEmpty = queue.isEmpty()
        val idx = if (isEmpty) 0 else (overrideIndex ?: mc.currentMediaItemIndex).coerceIn(0, queue.lastIndex)
        val current = queue.getOrNull(idx)
        val repeat = when (mc.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeState.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeState.ONE
            else -> RepeatModeState.OFF
        }
        _state.update {
            it.copy(
                isConnected = true,
                isPlaying = if (isEmpty) false else mc.isPlaying,
                currentTrack = current,
                currentIndex = idx,
                queue = queue,
                positionMs = if (isEmpty) 0L else mc.currentPosition.coerceAtLeast(0L),
                durationMs = if (isEmpty) 0L else (mc.duration.takeIf { d -> d > 0L } ?: (current?.durationMs ?: 0L)),
                shuffleEnabled = mc.shuffleModeEnabled,
                repeatMode = repeat,
            )
        }
    }

    /**
     * Replaces the playback queue and starts playback.
     *
     * When [shuffle] is true, [tracks] are pre-shuffled into the visible queue order starting at
     * index 0 and `mc.shuffleModeEnabled` is set to `false` so next/previous navigation always
     * matches the displayed queue order deterministically.
     */
    fun playTracks(
        tracks: List<Track>,
        startIndex: Int = 0,
        contextKey: String,
        contextName: String,
        shuffle: Boolean = false,
    ) {
        val mc = controller ?: return
        if (tracks.isEmpty()) return
        userInitiatedPlayback = true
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
        if (mc.mediaItemCount == 0) return
        if (mc.isPlaying) {
            mc.pause()
        } else {
            if (mc.playbackState == Player.STATE_ENDED) {
                val restartIndex = if (mc.repeatMode == Player.REPEAT_MODE_ONE) {
                    mc.currentMediaItemIndex.coerceIn(0, mc.mediaItemCount - 1)
                } else {
                    0
                }
                mc.seekTo(restartIndex, 0L)
            }
            mc.play()
        }
        syncFromController()
    }

    fun seekTo(positionMs: Long) {
        val mc = controller ?: return
        if (mc.mediaItemCount == 0) return
        val dur = mc.duration
        val clamped = if (dur > 0L) positionMs.coerceIn(0L, dur) else positionMs.coerceAtLeast(0L)
        mc.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    fun skipToNext() {
        val mc = controller ?: return
        val count = mc.mediaItemCount
        if (count == 0) return
        when {
            mc.hasNextMediaItem() -> mc.seekToNextMediaItem()
            mc.repeatMode == Player.REPEAT_MODE_ALL -> mc.seekTo(0, 0L)
            mc.repeatMode == Player.REPEAT_MODE_ONE && count > 1 -> {
                val nextIdx = (mc.currentMediaItemIndex.coerceIn(0, count - 1) + 1) % count
                mc.seekTo(nextIdx, 0L)
            }
            else -> mc.seekTo(0, 0L)
        }
        syncFromController()
    }

    fun skipToPrevious() {
        val mc = controller ?: return
        val count = mc.mediaItemCount
        if (count == 0) return
        if (mc.currentPosition > 3500L) {
            mc.seekTo(0L)
        } else if (mc.hasPreviousMediaItem()) {
            mc.seekToPreviousMediaItem()
        } else if (mc.repeatMode == Player.REPEAT_MODE_ALL) {
            mc.seekTo((count - 1).coerceAtLeast(0), 0L)
        } else {
            mc.seekTo(0L)
        }
        syncFromController()
    }

    fun skipToQueueIndex(index: Int) {
        val mc = controller ?: return
        val count = mc.mediaItemCount
        if (count == 0 || index !in 0 until count) return
        userInitiatedPlayback = true
        mc.seekTo(index, 0L)
        mc.play()
        syncFromController()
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
            userInitiatedPlayback = true
            mc.addMediaItem(track.toMediaItem())
            syncFromController()
        }
    }

    fun playNext(track: Track) {
        val mc = controller ?: return
        if (mc.mediaItemCount == 0) {
            playTracks(listOf(track), 0, "queue", "Queue")
        } else {
            userInitiatedPlayback = true
            val targetIdx = (mc.currentMediaItemIndex.coerceAtLeast(0) + 1).coerceAtMost(mc.mediaItemCount)
            mc.addMediaItem(targetIdx, track.toMediaItem())
            syncFromController()
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val mc = controller ?: return
        val count = mc.mediaItemCount
        if (fromIndex !in 0 until count || toIndex !in 0 until count || fromIndex == toIndex) return
        val oldCurrent = mc.currentMediaItemIndex.coerceIn(0, (count - 1).coerceAtLeast(0))
        val expectedIndex = when {
            oldCurrent == fromIndex -> toIndex
            fromIndex < oldCurrent && toIndex >= oldCurrent -> oldCurrent - 1
            fromIndex > oldCurrent && toIndex <= oldCurrent -> oldCurrent + 1
            else -> oldCurrent
        }.coerceIn(0, count - 1)
        mc.moveMediaItem(fromIndex, toIndex)
        syncFromController(overrideIndex = expectedIndex)
    }

    fun removeQueueItem(index: Int) {
        val mc = controller ?: return
        val count = mc.mediaItemCount
        if (index !in 0 until count) return
        val oldCurrent = mc.currentMediaItemIndex.coerceIn(0, (count - 1).coerceAtLeast(0))
        val newCount = count - 1
        val expectedIndex = when {
            newCount <= 0 -> 0
            index < oldCurrent -> oldCurrent - 1
            else -> oldCurrent
        }.coerceIn(0, (newCount - 1).coerceAtLeast(0))
        mc.removeMediaItem(index)
        if (newCount == 0) {
            mc.stop()
            _state.update {
                it.copy(
                    isPlaying = false,
                    currentTrack = null,
                    currentIndex = 0,
                    queue = emptyList(),
                    positionMs = 0L,
                    durationMs = 0L,
                )
            }
        } else {
            syncFromController(overrideIndex = expectedIndex)
        }
    }

    fun clearUpcomingQueue() {
        val mc = controller ?: return
        val count = mc.mediaItemCount
        if (count == 0) return
        val currentIdx = mc.currentMediaItemIndex.coerceIn(0, count - 1)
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
