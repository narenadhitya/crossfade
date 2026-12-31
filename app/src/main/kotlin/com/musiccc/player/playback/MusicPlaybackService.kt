package com.musiccc.player.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.musiccc.player.MainActivity
import com.musiccc.player.MusicccApp
import com.musiccc.player.data.model.RepeatModeState
import com.musiccc.player.data.model.SavedQueueItem
import com.musiccc.player.data.model.SleepTimerState
import com.musiccc.player.data.prefs.SavedPlaybackState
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
    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var sleepTimerJob: Job? = null
    private var sleepEndOfTrack = false
    private var fadeMonitorJob: Job? = null
    private var persistJob: Job? = null
    private var isFadingIn = false

    override fun onCreate() {
        super.onCreate()
        val app = application as MusicccApp
        val prefs = app.container.preferences
        val repo = app.container.repository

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
            .build()

        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (sleepEndOfTrack && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    sleepEndOfTrack = false
                    player.pause()
                    player.volume = 1f
                    PlaybackStateBus.sleepTimer.value = SleepTimerState()
                    persistCurrentState()
                    return
                }
                mediaItem?.mediaId?.takeIf { it.isNotBlank() }?.let { id ->
                    PlaybackStateBus.notifyTrackStarted(id)
                    serviceScope.launch(Dispatchers.IO) {
                        repo.recordPlay(id, PlaybackStateBus.playlistContextKey.value)
                    }
                }
                // Apply smooth fade-in on automatic or manual track transitions when crossfade is enabled
                if (PlaybackStateBus.crossfadeSeconds.value > 0 && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    startFadeIn(PlaybackStateBus.crossfadeSeconds.value * 1000L)
                } else {
                    player.volume = 1f
                }
                persistCurrentState()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (!isPlaying) {
                    persistCurrentState()
                }
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                persistCurrentState()
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                persistCurrentState()
            }

            override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
                persistCurrentState()
            }
        })

        // Observe settings crossfade duration
        serviceScope.launch {
            prefs.settings.collectLatest { settings ->
                PlaybackStateBus.updateCrossfadeSeconds(settings.crossfadeSeconds)
            }
        }

        // Observe sleep timer commands from UI
        serviceScope.launch {
            PlaybackStateBus.sleepCommand.collectLatest { cmd ->
                when (cmd) {
                    is SleepTimerCommand.Duration -> startSleepCountdown(cmd.minutes)
                    is SleepTimerCommand.EndOfTrack -> {
                        sleepTimerJob?.cancel()
                        sleepEndOfTrack = true
                        PlaybackStateBus.sleepTimer.value = SleepTimerState(
                            active = true,
                            endOfTrack = true,
                            remainingMs = 0L,
                            label = "End of song",
                        )
                    }
                    is SleepTimerCommand.Cancel -> {
                        sleepTimerJob?.cancel()
                        sleepEndOfTrack = false
                        player.volume = 1f
                        PlaybackStateBus.sleepTimer.value = SleepTimerState()
                    }
                    null -> Unit
                }
            }
        }

        // Periodic crossfade volume envelope monitor
        fadeMonitorJob = serviceScope.launch {
            while (isActive) {
                val crossfadeSec = PlaybackStateBus.crossfadeSeconds.value
                if (crossfadeSec > 0 && player.isPlaying && !isFadingIn && player.hasNextMediaItem()) {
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
                    }
                } else if (!isFadingIn && player.volume < 1f) {
                    player.volume = 1f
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

    private fun startFadeIn(durationMs: Long) {
        val fadeMs = (durationMs / 2L).coerceIn(500L, 4000L)
        serviceScope.launch {
            isFadingIn = true
            player.volume = 0.05f
            val steps = 20
            val stepDelay = (fadeMs / steps).coerceAtLeast(30L)
            for (i in 1..steps) {
                if (!player.isPlaying) break
                player.volume = (i.toFloat() / steps.toFloat()).coerceIn(0f, 1f)
                delay(stepDelay)
            }
            player.volume = 1f
            isFadingIn = false
        }
    }

    private fun startSleepCountdown(minutes: Int) {
        sleepTimerJob?.cancel()
        sleepEndOfTrack = false
        val totalMs = minutes * 60_000L
        sleepTimerJob = serviceScope.launch {
            var remaining = totalMs
            while (remaining > 0L) {
                val mins = (remaining / 60_000L)
                val secs = (remaining % 60_000L) / 1000L
                PlaybackStateBus.sleepTimer.value = SleepTimerState(
                    active = true,
                    endOfTrack = false,
                    remainingMs = remaining,
                    label = if (mins > 0) "${mins}m ${secs}s" else "${secs}s",
                )
                // Gentle fade out in final 5 seconds
                if (remaining <= 5000L && player.isPlaying) {
                    player.volume = (remaining.toFloat() / 5000f).coerceIn(0.05f, 1f)
                }
                delay(1000L)
                remaining -= 1000L
            }
            player.pause()
            player.volume = 1f
            PlaybackStateBus.sleepTimer.value = SleepTimerState()
            persistCurrentState()
        }
    }

    private fun persistCurrentState() {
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
        val state = SavedPlaybackState(
            queue = items,
            currentIndex = player.currentMediaItemIndex.coerceAtLeast(0),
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
        val prefs = (application as MusicccApp).container.preferences
        serviceScope.launch(Dispatchers.IO) {
            prefs.savePlaybackState(state)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        persistCurrentState()
        if (!player.playWhenReady || player.mediaItemCount == 0 || player.playbackState == Player.STATE_ENDED) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        persistCurrentState()
        sleepTimerJob?.cancel()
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
