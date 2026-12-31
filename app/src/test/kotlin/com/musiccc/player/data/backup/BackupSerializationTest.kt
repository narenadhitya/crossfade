package com.musiccc.player.data.backup

import com.musiccc.player.data.model.BackupCustomPlaylist
import com.musiccc.player.data.model.BackupFolderMeta
import com.musiccc.player.data.model.BackupLikedTrack
import com.musiccc.player.data.model.BackupPayload
import com.musiccc.player.data.model.BackupPlayStat
import com.musiccc.player.data.model.BackupSettings
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupSerializationTest {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    @Test
    fun backupPayload_roundTripPreservesAllFields() {
        val original = BackupPayload(
            version = BackupManager.SUPPORTED_BACKUP_VERSION,
            exportedAt = 1_700_000_000_000L,
            settings = BackupSettings(
                autoRescanOnLaunch = false,
                hideShortClips = true,
                minDurationSec = 45,
                crossfadeSeconds = 6,
                dynamicTintEnabled = false,
                libraryGridView = true,
            ),
            likedTracks = listOf(
                BackupLikedTrack(trackId = "id-1", relativePath = "Chill/90s/track.flac", likedAt = 1_700_000_010_000L)
            ),
            playStats = listOf(
                BackupPlayStat(trackId = "id-2", relativePath = "Workout/run.mp3", playCount = 12, lastPlayedAt = 1_700_000_020_000L)
            ),
            folderMetadata = listOf(
                BackupFolderMeta(
                    folderPath = "Chill/90s",
                    displayName = "Late Night 90s",
                    isPinned = true,
                    pinOrder = 5,
                    sortOrder = 2,
                    lastOpenedAt = 1_700_000_030_000L,
                )
            ),
            customPlaylists = listOf(
                BackupCustomPlaylist(
                    id = "custom-uuid-1",
                    name = "Roadtrip",
                    description = "Windows down",
                    isPinned = false,
                    pinOrder = 0,
                    sortOrder = 1,
                    lastOpenedAt = 1_700_000_040_000L,
                    createdAt = 1_699_000_000_000L,
                    trackIds = listOf("id-1", "id-2"),
                )
            ),
            recentSearches = listOf("nujabes", "chill"),
        )

        val encoded = BackupManager.encodePayload(original)
        val decoded = BackupManager.decodeAndValidate(encoded).getOrThrow()

        assertEquals(original, decoded)
    }

    @Test
    fun backupPayload_ignoreUnknownKeysSupportsForwardCompatibility() {
        val futureJson = """
            {
              "version": 1,
              "exportedAt": 1700000000000,
              "futureTopLevelField": "hello",
              "settings": {
                "autoRescanOnLaunch": true,
                "hideShortClips": false,
                "minDurationSec": 15,
                "crossfadeSeconds": 3,
                "dynamicTintEnabled": true,
                "libraryGridView": false,
                "futureTheme": "oled"
              },
              "likedTracks": [
                { "trackId": "a", "relativePath": "Rock/song.mp3", "likedAt": 123, "extra": 99 }
              ],
              "playStats": [],
              "folderMetadata": [],
              "customPlaylists": [],
              "recentSearches": ["rock"]
            }
        """.trimIndent()

        val decoded = json.decodeFromString<BackupPayload>(futureJson)
        val validated = BackupManager.decodeAndValidate(futureJson).getOrThrow()

        assertEquals(decoded, validated)
        assertEquals(1, validated.version)
        assertEquals(false, validated.settings.hideShortClips)
        assertEquals(15, validated.settings.minDurationSec)
        assertEquals(1, validated.likedTracks.size)
    }

    @Test
    fun decodeAndValidate_rejectsUnsupportedVersionsAndCorruptInputs() {
        val emptyResult = BackupManager.decodeAndValidate("   ")
        assertTrue(emptyResult.isFailure)
        assertTrue(emptyResult.exceptionOrNull()?.message?.contains("empty", ignoreCase = true) == true)

        val corruptResult = BackupManager.decodeAndValidate("{ not valid json")
        assertTrue(corruptResult.isFailure)
        assertTrue(corruptResult.exceptionOrNull()?.message?.contains("corrupt", ignoreCase = true) == true)

        val v0Json = jsonWithVersion(0)
        val v0Result = BackupManager.decodeAndValidate(v0Json)
        assertTrue(v0Result.isFailure)
        assertTrue(v0Result.exceptionOrNull()?.message?.contains("Unsupported backup version", ignoreCase = true) == true)

        val v2Json = jsonWithVersion(2)
        val v2Result = BackupManager.decodeAndValidate(v2Json)
        assertTrue(v2Result.isFailure)
        assertTrue(v2Result.exceptionOrNull()?.message?.contains("v2") == true)

        val negJson = jsonWithVersion(-3)
        val negResult = BackupManager.decodeAndValidate(negJson)
        assertTrue(negResult.isFailure)
    }

    @Test
    fun relativePathHelpers_normalizeSlashesAndCase() {
        assertEquals("track.mp3", BackupManager.relativePathOf("", "track.mp3"))
        assertEquals("Chill/90s/track.mp3", BackupManager.relativePathOf("Chill/90s", "track.mp3"))
        assertEquals("chill/90s/track.mp3", BackupManager.normalizeRelativePath("/Chill\\90s\\track.mp3"))
        assertEquals("chill/90s/track.mp3", BackupManager.normalizeRelativePath("  Chill/90s/TRACK.MP3  "))
    }

    private fun jsonWithVersion(version: Int): String = """
        {
          "version": $version,
          "exportedAt": 1700000000000,
          "settings": {},
          "likedTracks": [],
          "playStats": [],
          "folderMetadata": [],
          "customPlaylists": [],
          "recentSearches": []
        }
    """.trimIndent()
}
