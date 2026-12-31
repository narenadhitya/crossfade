package com.musiccc.player.data.model

import com.musiccc.player.data.scanner.MusicScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ModelsTest {
    @Test
    fun formatDuration_handlesMinutesAndHours() {
        assertEquals("0:00", formatDuration(0L))
        assertEquals("0:05", formatDuration(5_000L))
        assertEquals("3:42", formatDuration(222_000L))
        assertEquals("1:05:09", formatDuration(3_909_000L))
    }

    @Test
    fun formatTotalDurationHuman_formatsCompactly() {
        assertEquals("0 min", formatTotalDurationHuman(0L))
        assertEquals("1 min", formatTotalDurationHuman(20_000L))
        assertEquals("45 min", formatTotalDurationHuman(45 * 60_000L))
        assertEquals("2h", formatTotalDurationHuman(120 * 60_000L))
        assertEquals("4h 29m", formatTotalDurationHuman((4 * 60 + 29) * 60_000L))
    }

    @Test
    fun stableId_isDeterministicAndDistinct() {
        val a1 = MusicScanner.stableId("Chill/track1.mp3")
        val a2 = MusicScanner.stableId("Chill/track1.mp3")
        val b = MusicScanner.stableId("Workout/track1.mp3")
        assertEquals(a1, a2)
        assertNotEquals(a1, b)
        assertEquals(24, a1.length)
    }

    @Test
    fun trackDisplayFallbacks_useFilenameAndDefaults() {
        val track = Track(
            id = "id1",
            uri = "content://test",
            fileName = "MySong.flac",
            folderPath = "Chill",
            title = "",
            artist = "",
            album = "",
            trackNumber = 0,
            year = 0,
            durationMs = 180_000L,
            dateAdded = 0L,
            fileSize = 0L,
            mimeType = "audio/flac",
            artworkPath = null,
            isLiked = false,
            likedAt = 0L,
            playCount = 0,
            lastPlayedAt = 0L,
        )
        assertEquals("MySong", track.displayTitle)
        assertEquals("Unknown Artist", track.displayArtist)
        assertEquals("Unknown Album", track.displayAlbum)
    }
}
