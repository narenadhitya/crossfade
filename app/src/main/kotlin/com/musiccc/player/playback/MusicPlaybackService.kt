package com.musiccc.player.playback

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.musiccc.player.MainActivity
import com.musiccc.player.CrossfadeApp
import com.musiccc.player.data.model.RepeatModeState
import com.musiccc.player.data.model.SavedQueueItem
import com.musiccc.player.data.model.SleepTimerState
import com.musiccc.player.data.prefs.SavedPlaybackState
import com.musiccc.player.data.repository.MusicRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class MusicPlaybackService : MediaSessionService() {
    companion object {
        const val ACTION_TOGGLE_SHUFFLE = "com.musiccc.player.ACTION_TOGGLE_SHUFFLE"
        const val ACTION_CYCLE_REPEAT = "com.musiccc.player.ACTION_CYCLE_REPEAT"
        const val ACTION_CANCEL_SLEEP_TIMER = "com.musiccc.player.ACTION_CANCEL_SLEEP_TIMER"
        private const val SLEEP_FADE_MS = 5000L
    }

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private lateinit var repository: MusicRepository
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    // Separate IO scope so final state persistence on destroy/task removal is not cancelled with serviceScope.
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var sleepTimerJob: Job? = null
    private var sleepEndOfTrack = false
    private var isSleepFading = false
    private var fadeMonitorJob: Job? = null
    private var fadeInJob: Job? = null
    private var persistJob: Job? = null
    private var isFadingIn = false
    private var pendingRecordTrackId: String? = null

    private val sessionCallback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                .buildUpon()
                .add(SessionCommand(ACTION_TOGGLE_SHUFFLE, Bundle.EMPTY))
                .add(SessionCommand(ACTION_CYCLE_REPEAT, Bundle.EMPTY))
                .add(SessionCommand(ACTION_CANCEL_SLEEP_TIMER, Bundle.EMPTY))
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            return when (customCommand.customAction) {
                ACTION_TOGGLE_SHUFFLE -> {
                    player.shuffleModeEnabled = !player.shuffleModeEnabled
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                ACTION_CYCLE_REPEAT -> {
                    player.repeatMode = when (player.repeatMode) {
                        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                        else -> Player.REPEAT_MODE_OFF
                    }
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                ACTION_CANCEL_SLEEP_TIMER -> {
                    PlaybackStateBus.cancelSleepTimer()
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                else -> super.onCustomCommand(session, controller, customCommand, args)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val app = application as CrossfadeApp
        val prefs = app.container.preferences
        repository = app.container.repository

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCallback(sessionCallback)
            .build()

        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (sleepEndOfTrack && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    sleepEndOfTrack = false
                    pendingRecordTrackId = null
                    cancelFadeIn(resetVolume = false)
                    updateSleepFading(false)
                    player.pause()
                    player.volume = 1f
                    PlaybackStateBus.sleepTimer.value = SleepTimerState()
                    persistCurrentState()
                    return
                }

                val trackId = mediaItem?.mediaId?.takeIf { it.isNotBlank() }
                if (trackId == null) {
                    pendingRecordTrackId = null
                } else {
                    val shouldRecordNow = when (reason) {
                        Player.MEDIA_ITEM_TRANSITION_REASON_AUTO,
                        Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT,
                        -> player.playWhenReady
                        Player.MEDIA_ITEM_TRANSITION_REASON_SEEK,
                        Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED,
                        -> player.isPlaying
                        else -> false
                    }
                    if (shouldRecordNow) {
                        pendingRecordTrackId = null
                        recordTrackPlay(trackId)
                    } else {
                        // Defer recording until playback actually starts (prevents cold-restore inflating playCount).
                        pendingRecordTrackId = trackId
                    }
                }

                // Apply smooth fade-in on automatic track transitions when crossfade is enabled and sleep fade is not active.
                if (PlaybackStateBus.crossfadeSeconds.value > 0 &&
                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO &&
                    !isSleepFading
                ) {
                    startFadeIn(PlaybackStateBus.crossfadeSeconds.value * 1000L)
                } else {
                    cancelFadeIn(resetVolume = !isSleepFading)
                }
                persistCurrentState()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    pendingRecordTrackId?.let { id ->
                        pendingRecordTrackId = null
                        recordTrackPlay(id)
                    }
                } else {
                    cancelFadeIn(resetVolume = false)
                    updateSleepFading(false)
                    player.volume = 1f
                    persistCurrentState()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_IDLE || playbackState == Player.STATE_ENDED) {
                    cancelFadeIn(resetVolume = false)
                    updateSleepFading(false)
                    player.volume = 1f
                }
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK ||
                    reason == Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT
                ) {
                    cancelFadeIn(resetVolume = !isSleepFading)
                }
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                persistCurrentState()
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                persistCurrentState()
            }

            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                persistCurrentState()
            }
        })

        // Observe settings crossfade duration
        serviceScope.launch {
            prefs.settings.collectLatest { settings ->
                PlaybackStateBus.updateCrossfadeSeconds(settings.crossfadeSeconds)
                if (settings.crossfadeSeconds <= 0) {
                    cancelFadeIn(resetVolume = !isSleepFading)
                }
            }
        }

        // Observe sleep timer commands from UI / custom session actions
        serviceScope.launch {
            PlaybackStateBus.sleepCommand.collectLatest { cmd ->
                when (cmd) {
                    is SleepTimerCommand.Duration -> startSleepCountdown(cmd.minutes)
                    is SleepTimerCommand.EndOfTrack -> {
                        cancelSleepTimerInternal(resetTimerState = false)
                        sleepEndOfTrack = true
                        PlaybackStateBus.sleepTimer.value = SleepTimerState(
                            active = true,
                            endOfTrack = true,
                            remainingMs = 0L,
                            label = "End of song",
                        )
                    }
                    is SleepTimerCommand.Cancel -> {
                        cancelSleepTimerInternal(resetTimerState = true)
                    }
                    null -> Unit
                }
            }
        }

        // Periodic crossfade volume envelope monitor (yields completely to fade-in and sleep fade-out)
        fadeMonitorJob = serviceScope.launch {
            while (isActive) {
                if (!isFadingIn && !isSleepFading) {
                    val crossfadeSec = PlaybackStateBus.crossfadeSeconds.value
                    if (crossfadeSec > 0 && player.isPlaying && player.hasNextMediaItem()) {
                        val dur = player.duration
                        val pos = player.currentPosition
                        val crossfadeMs = crossfadeSec * 1000L
                        if (dur > crossfadeMs * 2 && pos >= 0L) {
                            val remaining = dur - pos
                            if (remaining in 1..crossfadeMs) {
                                val ratio = (remaining.toFloat() / crossfadeMs.toFloat()).coerceIn(0f, 1f)
                                player.volume = ratio
                            } else if (player.volume < 1f) {
                                player.volume = 1f
                            }
                        } else if (player.volume < 1f) {
                            player.volume = 1f
                        }
                    } else if (player.volume < 1f) {
                        player.volume = 1f
                    }
                }
                delay(120L)
            }
        }

        // Periodic state persistence every 6s while playing
        persistJob = serviceScope.launch {
            while (isActive) {
                if (player.isPlaying) {
                    persistCurrentState()
                }
                delay(6000L)
            }
        }
    }

    private fun recordTrackPlay(trackId: String) {
        val contextKey = PlaybackStateBus.playlistContextKey.value
        PlaybackStateBus.notifyTrackStarted(trackId)
        ioScope.launch {
            repository.recordPlay(trackId, contextKey)
        }
    }

    private fun updateSleepFading(fading: Boolean) {
        isSleepFading = fading
        PlaybackStateBus.setSleepFading(fading)
    }

    private fun cancelFadeIn(resetVolume: Boolean) {
        fadeInJob?.cancel()
        fadeInJob = null
        isFadingIn = false
        if (resetVolume && ::player.isInitialized && !isSleepFading) {
            player.volume = 1f
        }
    }

    private fun cancelSleepTimerInternal(resetTimerState: Boolean) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        sleepEndOfTrack = false
        updateSleepFading(false)
        cancelFadeIn(resetVolume = false)
        if (::player.isInitialized) {
            player.volume = 1f
        }
        if (resetTimerState) {
            PlaybackStateBus.sleepTimer.value = SleepTimerState()
        }
    }

    private fun startFadeIn(durationMs: Long) {
        if (isSleepFading) return
        cancelFadeIn(resetVolume = false)
        val fadeMs = (durationMs / 2L).coerceIn(500L, 4000L)
        fadeInJob = serviceScope.launch {
            isFadingIn = true
            try {
                player.volume = 0.05f
                val steps = 20
                val stepDelay = (fadeMs / steps).coerceAtLeast(30L)
                for (i in 1..steps) {
                    if (!isActive || !player.isPlaying || isSleepFading) break
                    player.volume = (i.toFloat() / steps.toFloat()).coerceIn(0f, 1f)
                    delay(stepDelay)
                }
            } finally {
                isFadingIn = false
                fadeInJob = null
                if (!isSleepFading && ::player.isInitialized) {
                    player.volume = 1f
                }
            }
        }
    }

    private fun startSleepCountdown(minutes: Int) {
        cancelSleepTimerInternal(resetTimerState = false)
        val totalMs = minutes.coerceAtLeast(1) * 60_000L
        sleepTimerJob = serviceScope.launch {
            var remaining = totalMs
            var lastDisplayedSecond = -1L
            while (isActive && remaining > 0L) {
                val totalSeconds = (remaining + 999L) / 1000L
                if (totalSeconds != lastDisplayedSecond) {
                    lastDisplayedSecond = totalSeconds
                    val mins = totalSeconds / 60L
                    val secs = totalSeconds % 60L
                    PlaybackStateBus.sleepTimer.value = SleepTimerState(
                        active = true,
                        endOfTrack = false,
                        remainingMs = remaining,
                        label = if (mins > 0) "${mins}m ${secs}s" else "${secs}s",
                    )
                }

                // Gentle fade out in final 5 seconds without fighting crossfade monitor or fade-in.
                val stepMs = if (remaining <= SLEEP_FADE_MS) 250L else 1000L
                if (remaining <= SLEEP_FADE_MS && player.isPlaying) {
                    if (!isSleepFading) {
                        cancelFadeIn(resetVolume = false)
                        updateSleepFading(true)
                    }
                    player.volume = (remaining.toFloat() / SLEEP_FADE_MS.toFloat()).coerceIn(0.05f, 1f)
                } else if (isSleepFading) {
                    updateSleepFading(false)
                    player.volume = 1f
                }

                delay(stepMs)
                remaining = (remaining - stepMs).coerceAtLeast(0L)
            }

            if (isActive) {
                cancelFadeIn(resetVolume = false)
                updateSleepFading(false)
                player.pause()
                player.volume = 1f
                sleepTimerJob = null
                PlaybackStateBus.sleepTimer.value = SleepTimerState()
                persistCurrentState()
            }
        }
    }

    private fun persistCurrentState() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            serviceScope.launch(Dispatchers.Main.immediate) {
                persistCurrentState()
            }
            return
        }
        if (!::player.isInitialized) return
        val count = player.mediaItemCount
        if (count == 0) return

        val items = ArrayList<SavedQueueItem>(count)
        for (i in 0 until count) {
            val item = player.getMediaItemAt(i)
            val uri = item.localConfiguration?.uri?.toString().orEmpty()
            if (uri.isNotEmpty()) {
                items.add(SavedQueueItem(trackId = item.mediaId, uri = uri))
            }
        }
        if (items.isEmpty()) return

        val state = SavedPlaybackState(
            queue = items,
            currentIndex = player.currentMediaItemIndex.coerceIn(0, items.lastIndex),
            positionMs = player.currentPosition.coerceAtLeast(0L),
            shuffleEnabled = player.shuffleModeEnabled,
            repeatMode = when (player.repeatMode) {
                Player.REPEAT_MODE_ALL -> RepeatModeState.ALL
                Player.REPEAT_MODE_ONE -> RepeatModeState.ONE
                else -> RepeatModeState.OFF
            },
            playlistContextKey = PlaybackStateBus.playlistContextKey.value,
            playlistContextName = PlaybackStateBus.playlistContextName.value,
        )
        val prefs = (application as CrossfadeApp).container.preferences
        ioScope.launch {
            prefs.savePlaybackState(state)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        persistCurrentState()
        val shouldStop = !::player.isInitialized ||
            (!player.isPlaying && !player.playWhenReady) ||
            player.mediaItemCount == 0 ||
            player.playbackState == Player.STATE_IDLE ||
            player.playbackState == Player.STATE_ENDED
        if (shouldStop) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        persistCurrentState()
        cancelFadeIn(resetVolume = false)
        cancelSleepTimerInternal(resetTimerState = false)
        fadeMonitorJob?.cancel()
        persistJob?.cancel()
        serviceScope.cancel()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}
