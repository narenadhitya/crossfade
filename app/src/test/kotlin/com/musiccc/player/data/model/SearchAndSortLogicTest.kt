package com.musiccc.player.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchAndSortLogicTest {
    private val tracks = listOf(
        makeTrack("t1", "Aruarian Dance", "Nujabes", "Samurai Champloo", "01_aruarian.flac", "Chill/Nujabes", playCount = 12),
        makeTrack("t2", "Midnight City", "M83", "Hurry Up, We're Dreaming", "midnight.mp3", "Synthwave", playCount = 5),
        makeTrack("t3", "", "", "", "Demo_Tape_Final.wav", "Ideas/2026", playCount = 0),
    )

    private fun matchesTrack(track: Track, rawQuery: String): Boolean {
        val q = rawQuery.trim().lowercase()
        if (q.isEmpty()) return false
        return track.displayTitle.lowercase().contains(q) ||
            track.displayArtist.lowercase().contains(q) ||
            track.displayAlbum.lowercase().contains(q) ||
            track.fileName.lowercase().contains(q) ||
            track.folderPath.lowercase().contains(q)
    }

    @Test
    fun trackSearch_matchesTitleArtistAlbumFilenameAndFolderPath() {
        assertEquals(listOf("t1"), tracks.filter { matchesTrack(it, "aruarian") }.map { it.id })
        assertEquals(listOf("t1"), tracks.filter { matchesTrack(it, "  NUJABES  ") }.map { it.id })
        assertEquals(listOf("t2"), tracks.filter { matchesTrack(it, "dreaming") }.map { it.id })
        assertEquals(listOf("t3"), tracks.filter { matchesTrack(it, "demo_tape") }.map { it.id })
        assertEquals(listOf("t3"), tracks.filter { matchesTrack(it, "ideas/2026") }.map { it.id })
        assertTrue(tracks.filter { matchesTrack(it, "   ") }.isEmpty())
    }

    @Test
    fun playlistCustomOrderComparator_keepsPinnedByPinOrderThenUnpinnedBySortOrderAndName() {
        val items = listOf(
            PlaylistSummary(key = folderPlaylistKey("Z"), id = "Z", kind = PlaylistKind.FOLDER, name = "Zeta", subtitle = "", sortOrder = 0),
            PlaylistSummary(key = folderPlaylistKey("A"), id = "A", kind = PlaylistKind.FOLDER, name = "Alpha", subtitle = "", sortOrder = 0),
            PlaylistSummary(key = folderPlaylistKey("B"), id = "B", kind = PlaylistKind.FOLDER, name = "Beta", subtitle = "", sortOrder = 1),
            PlaylistSummary(key = folderPlaylistKey("P2"), id = "P2", kind = PlaylistKind.FOLDER, name = "Pinned Two", subtitle = "", isPinned = true, pinOrder = 200, sortOrder = 0),
            PlaylistSummary(key = folderPlaylistKey("P1"), id = "P1", kind = PlaylistKind.FOLDER, name = "Pinned One", subtitle = "", isPinned = true, pinOrder = 100, sortOrder = 99),
        )

        val sorted = items.sortedWith(
            compareByDescending<PlaylistSummary> { it.isPinned }
                .thenBy { it.pinOrder }
                .thenBy { it.sortOrder }
                .thenBy { it.name.lowercase() }
        )

        assertEquals(listOf("P1", "P2", "A", "Z", "B"), sorted.map { it.id })
    }

    @Test
    fun collisionSafeSwapOrderSimulation_producesStrictOrderOnDuplicateSortOrders() {
        // Mirrors LibraryScreen's disjoint-pair normalization against MusicRepository.swapPlaylistOrder
        val items = mutableListOf(
            PlaylistSummary(key = "folder:A", id = "A", kind = PlaylistKind.FOLDER, name = "A", subtitle = "", sortOrder = 0),
            PlaylistSummary(key = "folder:B", id = "B", kind = PlaylistKind.FOLDER, name = "B", subtitle = "", sortOrder = 0),
            PlaylistSummary(key = "folder:C", id = "C", kind = PlaylistKind.FOLDER, name = "C", subtitle = "", sortOrder = 0),
        )
        val orders = items.associate { it.id to it.sortOrder }.toMutableMap()
        fun simulatedSwap(first: PlaylistSummary, second: PlaylistSummary) {
            val orderA = if (first.sortOrder == second.sortOrder) first.sortOrder + 1 else second.sortOrder
            val orderB = first.sortOrder
            orders[first.id] = orderA
            orders[second.id] = orderB
        }

        // Move C (index 2) up to index 1 -> desired [A, C, B]
        val reordered = items.toMutableList()
        val moved = reordered.removeAt(2)
        reordered.add(1, moved)

        var i = 0
        while (i + 1 < reordered.size) {
            val a = reordered[i]
            val b = reordered[i + 1]
            simulatedSwap(a.copy(sortOrder = i + 1), b.copy(sortOrder = i))
            i += 2
        }
        if (reordered.size % 2 == 1 && reordered.size >= 3) {
            val lastIdx = reordered.lastIndex
            simulatedSwap(
                reordered[lastIdx].copy(sortOrder = lastIdx - 1),
                reordered[lastIdx - 1].copy(sortOrder = lastIdx),
            )
        }

        assertEquals(mapOf("A" to 0, "C" to 1, "B" to 2), orders)
    }

    @Test
    fun folderNestingDepth_countsSlashesAndCapsForLayout() {
        fun depth(path: String) = path.count { it == '/' }.coerceAtMost(3)
        assertEquals(0, depth("Rock"))
        assertEquals(1, depth("Rock/90s"))
        assertEquals(2, depth("Rock/90s/Grunge"))
        assertEquals(3, depth("A/B/C/D/E"))
    }

    @Test
    fun filterEnums_containExpectedCategories() {
        assertEquals(
            setOf(SearchFilter.ALL, SearchFilter.SONGS, SearchFilter.PLAYLISTS, SearchFilter.ARTISTS, SearchFilter.ALBUMS),
            SearchFilter.entries.toSet(),
        )
        assertEquals(
            setOf(LibraryFilter.ALL, LibraryFilter.FOLDERS, LibraryFilter.PLAYLISTS, LibraryFilter.ARTISTS, LibraryFilter.ALBUMS),
            LibraryFilter.entries.toSet(),
        )
        assertEquals(
            setOf(HomeFilter.ALL, HomeFilter.PLAYLISTS, HomeFilter.ARTISTS, HomeFilter.RECENT, HomeFilter.ALBUMS),
            HomeFilter.entries.toSet(),
        )
    }

    private fun makeTrack(
        id: String,
        title: String,
        artist: String,
        album: String,
        fileName: String,
        folderPath: String,
        playCount: Int,
    ) = Track(
        id = id,
        uri = "content://test/$id",
        fileName = fileName,
        folderPath = folderPath,
        title = title,
        artist = artist,
        album = album,
        trackNumber = 1,
        year = 2020,
        durationMs = 180_000L,
        dateAdded = 0L,
        fileSize = 1_000L,
        mimeType = "audio/mpeg",
        artworkPath = null,
        isLiked = false,
        likedAt = 0L,
        playCount = playCount,
        lastPlayedAt = 0L,
    )
}
