package com.musiccc.player.playback

import com.musiccc.player.data.model.SleepTimerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

/**
 * In-process bridge for metadata & features that Media3 Session doesn't natively carry
 * (sleep timer countdown, playing playlist context key/name, track-play record trigger).
 */
object PlaybackStateBus {
    val sleepTimer = MutableStateFlow(SleepTimerState())
    val playlistContextKey = MutableStateFlow("")
    val playlistContextName = MutableStateFlow("")

    private val commandToken = AtomicLong(0L)

    private val _sleepCommand = MutableStateFlow<SleepTimerCommand?>(null)
    val sleepCommand = _sleepCommand.asStateFlow()

    private val _isSleepFading = MutableStateFlow(false)
    val isSleepFading = _isSleepFading.asStateFlow()

    private val _crossfadeSeconds = MutableStateFlow(0)
    val crossfadeSeconds = _crossfadeSeconds.asStateFlow()

    private val _lastRecordedTrackId = MutableStateFlow<Pair<String, Long>?>(null)
    val lastRecordedTrackId = _lastRecordedTrackId.asStateFlow()

    fun setContext(key: String, name: String) {
        playlistContextKey.value = key
        playlistContextName.value = name
    }

    fun requestSleepTimer(minutes: Int) {
        _sleepCommand.value = SleepTimerCommand.Duration(minutes.coerceAtLeast(1), nextToken())
    }

    fun requestSleepEndOfTrack() {
        _sleepCommand.value = SleepTimerCommand.EndOfTrack(nextToken())
    }

    fun cancelSleepTimer() {
        _sleepCommand.value = SleepTimerCommand.Cancel(nextToken())
    }

    fun setSleepFading(fading: Boolean) {
        _isSleepFading.value = fading
    }

    fun updateCrossfadeSeconds(seconds: Int) {
        _crossfadeSeconds.value = seconds.coerceIn(0, 12)
    }

    fun notifyTrackStarted(trackId: String) {
        _lastRecordedTrackId.value = trackId to System.currentTimeMillis()
    }

    private fun nextToken(): Long = commandToken.incrementAndGet()
}

sealed interface SleepTimerCommand {
    data class Duration(val minutes: Int, val token: Long) : SleepTimerCommand
    data class EndOfTrack(val token: Long) : SleepTimerCommand
    data class Cancel(val token: Long) : SleepTimerCommand
}
