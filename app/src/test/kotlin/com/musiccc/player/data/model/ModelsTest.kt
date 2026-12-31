package com.musiccc.player.data.model

import com.musiccc.player.data.scanner.MusicScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {
    @Test
    fun formatDuration_handlesNegativeZeroSecondsMinutesAndHours() {
        assertEquals("0:00", formatDuration(-1L))
        assertEquals("0:00", formatDuration(-60_000L))
        assertEquals("0:00", formatDuration(0L))
        assertEquals("0:00", formatDuration(999L))
        assertEquals("0:05", formatDuration(5_000L))
        assertEquals("0:59", formatDuration(59_000L))
        assertEquals("1:00", formatDuration(60_000L))
        assertEquals("3:42", formatDuration(222_000L))
        assertEquals("1:00:00", formatDuration(3_600_000L))
        assertEquals("1:05:09", formatDuration(3_909_000L))
        assertEquals("12:34:56", formatDuration((12 * 3600 + 34 * 60 + 56) * 1_000L))
    }

    @Test
    fun formatTotalDurationHuman_handlesEdgeCasesAndRounding() {
        assertEquals("0 min", formatTotalDurationHuman(-5_000L))
        assertEquals("0 min", formatTotalDurationHuman(0L))
        assertEquals("1 min", formatTotalDurationHuman(1L))
        assertEquals("1 min", formatTotalDurationHuman(20_000L))
        assertEquals("1 min", formatTotalDurationHuman(59_999L))
        assertEquals("1 min", formatTotalDurationHuman(60_000L))
        assertEquals("45 min", formatTotalDurationHuman(45 * 60_000L))
        assertEquals("59 min", formatTotalDurationHuman(59 * 60_000L))
        assertEquals("1h", formatTotalDurationHuman(60 * 60_000L))
        assertEquals("2h", formatTotalDurationHuman(120 * 60_000L))
        assertEquals("4h 29m", formatTotalDurationHuman((4 * 60 + 29) * 60_000L))
        assertEquals("10h 1m", formatTotalDurationHuman((10 * 60 + 1) * 60_000L))
    }

    @Test
    fun playlistKeyHelpers_andConstants_matchExpectedFormat() {
        assertEquals("liked", LIKED_PLAYLIST_KEY)
        assertEquals("all", ALL_SONGS_PLAYLIST_KEY)
        assertEquals("folder:Chill/90s", folderPlaylistKey("Chill/90s"))
        assertEquals("folder:", folderPlaylistKey(""))
        assertEquals("custom:abc-123", customPlaylistKey("abc-123"))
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
        val blank = sampleTrack(fileName = "MySong.flac", title = "", artist = "", album = "")
        assertEquals("MySong", blank.displayTitle)
        assertEquals("Unknown Artist", blank.displayArtist)
        assertEquals("Unknown Album", blank.displayAlbum)

        val whitespace = sampleTrack(fileName = "song.v2.final.mp3", title = "   ", artist = " ", album = "\t")
        assertEquals("song.v2.final", whitespace.displayTitle)
        assertEquals("Unknown Artist", whitespace.displayArtist)
        assertEquals("Unknown Album", whitespace.displayAlbum)

        val noExt = sampleTrack(fileName = "AudioTrack", title = "", artist = "Artist", album = "Album")
        assertEquals("AudioTrack", noExt.displayTitle)
        assertEquals("Artist", noExt.displayArtist)
        assertEquals("Album", noExt.displayAlbum)
    }

    @Test
    fun tagEditRequest_equalsAndHashCodeCompareCoverBytesByContent() {
        val req1 = TagEditRequest("t1", "Title", "Artist", "Album", 1, 2024, byteArrayOf(1, 2, 3), "image/jpeg")
        val req2 = TagEditRequest("t1", "Title", "Artist", "Album", 1, 2024, byteArrayOf(1, 2, 3), "image/jpeg")
        val req3 = TagEditRequest("t1", "Title", "Artist", "Album", 1, 2024, byteArrayOf(1, 2, 4), "image/jpeg")
        assertEquals(req1, req2)
        assertEquals(req1.hashCode(), req2.hashCode())
        assertNotEquals(req1, req3)
    }

    @Test
    fun trackAndLibrarySortEnums_areCompleteWithUniqueNonBlankLabels() {
        val trackExpected = setOf(
            TrackSortOption.CUSTOM,
            TrackSortOption.TITLE_ASC,
            TrackSortOption.TITLE_DESC,
            TrackSortOption.ARTIST,
            TrackSortOption.ALBUM,
            TrackSortOption.DURATION_ASC,
            TrackSortOption.DURATION_DESC,
            TrackSortOption.DATE_ADDED_NEW,
            TrackSortOption.FILENAME,
        )
        assertEquals(trackExpected, TrackSortOption.entries.toSet())
        assertTrue(TrackSortOption.entries.all { it.label.isNotBlank() })
        assertEquals(TrackSortOption.entries.size, TrackSortOption.entries.map { it.label }.distinct().size)

        val libraryExpected = setOf(
            LibrarySortOption.RECENT,
            LibrarySortOption.PINNED_CUSTOM,
            LibrarySortOption.NAME_ASC,
            LibrarySortOption.MOST_SONGS,
            LibrarySortOption.RECENTLY_ADDED,
        )
        assertEquals(libraryExpected, LibrarySortOption.entries.toSet())
        assertTrue(LibrarySortOption.entries.all { it.label.isNotBlank() })
        assertEquals(LibrarySortOption.entries.size, LibrarySortOption.entries.map { it.label }.distinct().size)
    }

    private fun sampleTrack(
        fileName: String,
        title: String,
        artist: String,
        album: String,
    ) = Track(
        id = "id1",
        uri = "content://test",
        fileName = fileName,
        folderPath = "Chill",
        title = title,
        artist = artist,
        album = album,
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
}
