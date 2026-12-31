package com.musiccc.player.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtistSplittingTest {
    @Test
    fun splitArtists_handlesCommonCollaborationDelimiters() {
        assertEquals(listOf("The Weeknd", "Daft Punk"), splitArtists("The Weeknd, Daft Punk"))
        assertEquals(listOf("A.R. Rahman", "Shreya Ghoshal"), splitArtists("A.R. Rahman; Shreya Ghoshal"))
        assertEquals(listOf("Drake", "Future"), splitArtists("Drake x Future"))
        assertEquals(listOf("Marshmello", "Bastille"), splitArtists("Marshmello × Bastille"))
        assertEquals(listOf("Anirudh Ravichander", "Jonita Gandhi"), splitArtists("Anirudh Ravichander & Jonita Gandhi"))
        assertEquals(listOf("Sid Sriram", "Shreya Ghoshal"), splitArtists("Sid Sriram feat. Shreya Ghoshal"))
        assertEquals(listOf("The Weeknd", "Kendrick Lamar"), splitArtists("The Weeknd ft. Kendrick Lamar"))
        assertEquals(listOf("Calvin Harris", "Dua Lipa"), splitArtists("Calvin Harris with Dua Lipa"))
        assertEquals(listOf("DJ Snake", "Lil Jon"), splitArtists("DJ Snake + Lil Jon"))
        assertEquals(listOf("Yuvan Shankar Raja", "Karthik"), splitArtists("Yuvan Shankar Raja/Karthik"))
        assertEquals(listOf("Pritam", "Arijit Singh"), splitArtists("Pritam / Arijit Singh"))
        assertEquals(listOf("Artist One", "Artist Two"), splitArtists("Artist One\u0000Artist Two"))
    }

    @Test
    fun splitArtists_handlesParentheticalFeatCredits() {
        assertEquals(
            listOf("Arijit Singh", "Shilpa Rao"),
            splitArtists("Arijit Singh (feat. Shilpa Rao)"),
        )
        assertEquals(
            listOf("Travis Scott", "Drake", "Swae Lee"),
            splitArtists("Travis Scott [ft. Drake, Swae Lee]"),
        )
    }

    @Test
    fun splitArtists_protectsWellKnownBandNames() {
        assertEquals(listOf("AC/DC"), splitArtists("AC/DC"))
        assertEquals(listOf("Tyler, The Creator"), splitArtists("Tyler, The Creator"))
        assertEquals(listOf("Tyler, The Creator", "Kali Uchis"), splitArtists("Tyler, The Creator, Kali Uchis"))
        assertEquals(listOf("Simon & Garfunkel"), splitArtists("Simon & Garfunkel"))
        assertEquals(listOf("Earth, Wind & Fire"), splitArtists("Earth, Wind & Fire"))
        assertEquals(listOf("Florence + The Machine"), splitArtists("Florence + The Machine"))
    }

    @Test
    fun splitArtists_deduplicatesCaseInsensitivelyAndHandlesBlank() {
        assertEquals(listOf("Drake"), splitArtists("Drake, drake"))
        assertEquals(listOf("Unknown Artist"), splitArtists(""))
        assertEquals(listOf("Unknown Artist"), splitArtists("   "))
    }

    @Test
    fun trackArtistNames_assignsCollabTrackToBothArtists() {
        val collab = Track(
            id = "t1",
            uri = "content://t1",
            fileName = "Starboy.mp3",
            folderPath = "Pop",
            title = "Starboy",
            artist = "The Weeknd, Daft Punk",
            album = "Starboy",
            trackNumber = 1,
            year = 2016,
            durationMs = 230_000L,
            dateAdded = 0L,
            fileSize = 0L,
            mimeType = "audio/mpeg",
            artworkPath = null,
            isLiked = false,
            likedAt = 0L,
            playCount = 0,
            lastPlayedAt = 0L,
        )
        assertTrue(collab.artistNames.any { it.equals("The Weeknd", ignoreCase = true) })
        assertTrue(collab.artistNames.any { it.equals("Daft Punk", ignoreCase = true) })
        assertEquals("The Weeknd", collab.primaryArtist)
    }
}
