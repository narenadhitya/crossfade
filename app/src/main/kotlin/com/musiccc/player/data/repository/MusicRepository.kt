package com.musiccc.player.data.repository

import android.net.Uri
import com.musiccc.player.data.db.CustomPlaylistEntity
import com.musiccc.player.data.db.MusicccDatabase
import com.musiccc.player.data.db.PlaybackHistoryEntity
import com.musiccc.player.data.db.PlaylistTrackCrossRef
import com.musiccc.player.data.db.RecentSearchEntity
import com.musiccc.player.data.model.ALL_SONGS_PLAYLIST_KEY
import com.musiccc.player.data.model.AlbumSummary
import com.musiccc.player.data.model.ArtistSummary
import com.musiccc.player.data.model.LIKED_PLAYLIST_KEY
import com.musiccc.player.data.model.PlaylistKind
import com.musiccc.player.data.model.PlaylistSummary
import com.musiccc.player.data.model.Track
import com.musiccc.player.data.model.customPlaylistKey
import com.musiccc.player.data.model.folderPlaylistKey
import com.musiccc.player.data.scanner.MusicScanner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.UUID

class MusicRepository(
    private val database: MusicccDatabase,
    private val scanner: MusicScanner,
) {
    private val trackDao = database.trackDao()
    private val playlistDao = database.playlistDao()
    private val historyDao = database.historyDao()

    val allTracks: Flow<List<Track>> = trackDao.observeAll().map { list -> list.map { it.toModel() } }
    val likedTracks: Flow<List<Track>> = trackDao.observeLiked().map { list -> list.map { it.toModel() } }
    val mostPlayedTracks: Flow<List<Track>> = trackDao.observeMostPlayed(20).map { list -> list.map { it.toModel() } }
    val recentlyPlayedTracks: Flow<List<Track>> = trackDao.observeRecentlyPlayed(20).map { list -> list.map { it.toModel() } }
    val recentlyAddedTracks: Flow<List<Track>> = trackDao.observeRecentlyAdded(20).map { list -> list.map { it.toModel() } }
    val recentSearches: Flow<List<String>> = historyDao.observeRecentSearches().map { list -> list.map { it.query } }

    val allPlaylists: Flow<List<PlaylistSummary>> = combine(
        allTracks,
        playlistDao.observeFolderPlaylists(),
        playlistDao.observeCustomPlaylists(),
        playlistDao.observeAllCrossRefs(),
    ) { tracks, folders, customs, crossRefs ->
        val trackMap = tracks.associateBy { it.id }
        val result = mutableListOf<PlaylistSummary>()

        // Liked Songs special playlist
        val liked = tracks.filter { it.isLiked }
        result.add(
            PlaylistSummary(
                key = LIKED_PLAYLIST_KEY,
                id = LIKED_PLAYLIST_KEY,
                kind = PlaylistKind.LIKED,
                name = "Liked Songs",
                subtitle = "${liked.size} songs",
                trackCount = liked.size,
                totalDurationMs = liked.sumOf { it.durationMs },
                fallbackArtPaths = liked.mapNotNull { it.artworkPath }.distinct().take(4),
                description = "Your favorite local tracks",
            )
        )

        // All Songs special playlist
        if (tracks.isNotEmpty()) {
            result.add(
                PlaylistSummary(
                    key = ALL_SONGS_PLAYLIST_KEY,
                    id = ALL_SONGS_PLAYLIST_KEY,
                    kind = PlaylistKind.ALL_SONGS,
                    name = "All Songs",
                    subtitle = "${tracks.size} songs",
                    trackCount = tracks.size,
                    totalDurationMs = tracks.sumOf { it.durationMs },
                    fallbackArtPaths = tracks.mapNotNull { it.artworkPath }.distinct().take(4),
                    description = "Every song across your music folder",
                )
            )
        }

        // Folder playlists (including nested subfolders)
        val childFolderMap = folders.groupBy { it.parentFolderPath }
        for (folder in folders) {
            val directTracks = tracks.filter { it.folderPath == folder.folderPath }
            val recursiveTracks = tracks.filter {
                it.folderPath == folder.folderPath || it.folderPath.startsWith("${folder.folderPath}/")
            }
            val effectiveTracks = if (folder.folderPath.isEmpty()) directTracks else recursiveTracks
            val hasSubfolders = !childFolderMap[folder.folderPath].isNullOrEmpty()
            val artFallbacks = effectiveTracks.mapNotNull { it.artworkPath }.distinct().take(4)

            result.add(
                PlaylistSummary(
                    key = folderPlaylistKey(folder.folderPath),
                    id = folder.folderPath,
                    kind = PlaylistKind.FOLDER,
                    name = folder.displayName,
                    subtitle = buildString {
                        append("Folder")
                        if (folder.parentFolderPath != null) append(" • ${folder.parentFolderPath}")
                        append(" • ${effectiveTracks.size} songs")
                    },
                    folderPath = folder.folderPath,
                    parentFolderPath = folder.parentFolderPath,
                    coverArtPath = folder.coverArtPath,
                    fallbackArtPaths = artFallbacks,
                    trackCount = effectiveTracks.size,
                    totalDurationMs = effectiveTracks.sumOf { it.durationMs },
                    sortOrder = folder.sortOrder,
                    lastOpenedAt = folder.lastOpenedAt,
                    dateAdded = folder.dateAdded,
                    hasSubfolders = hasSubfolders,
                    hasCustomCover = folder.hasCustomCover,
                    description = if (folder.folderPath.isEmpty()) "Root music folder" else "Local folder: ${folder.folderPath}",
                )
            )
        }

        // Custom in-app playlists
        val refsByPlaylist = crossRefs.groupBy { it.playlistId }
        for (pl in customs) {
            val plTracks = refsByPlaylist[pl.id].orEmpty().mapNotNull { trackMap[it.trackId] }
            result.add(
                PlaylistSummary(
                    key = customPlaylistKey(pl.id),
                    id = pl.id,
                    kind = PlaylistKind.CUSTOM,
                    name = pl.name,
                    subtitle = "Playlist • ${plTracks.size} songs",
                    coverArtPath = pl.coverArtPath,
                    fallbackArtPaths = plTracks.mapNotNull { it.artworkPath }.distinct().take(4),
                    trackCount = plTracks.size,
                    totalDurationMs = plTracks.sumOf { it.durationMs },
                    sortOrder = pl.sortOrder,
                    lastOpenedAt = pl.lastOpenedAt,
                    dateAdded = pl.createdAt,
                    hasCustomCover = pl.coverArtPath != null,
                    description = pl.description,
                )
            )
        }

        result
    }

    val artists: Flow<List<ArtistSummary>> = allTracks.map { tracks ->
        val grouped = LinkedHashMap<String, MutableList<Pair<String, Track>>>()
        for (track in tracks) {
            for (artistName in track.artistNames) {
                val key = artistName.lowercase()
                grouped.getOrPut(key) { mutableListOf() }.add(artistName to track)
            }
        }
        grouped.values
            .map { entries ->
                // Prefer the most frequent capitalization when tags vary in case.
                val canonicalName = entries
                    .groupingBy { it.first }
                    .eachCount()
                    .maxByOrNull { it.value }
                    ?.key ?: entries.first().first
                val distinctTracks = entries.map { it.second }.distinctBy { it.id }
                ArtistSummary(
                    name = canonicalName,
                    trackCount = distinctTracks.size,
                    albumCount = distinctTracks.map { it.displayAlbum }.distinct().size,
                    totalDurationMs = distinctTracks.sumOf { it.durationMs },
                    artworkPath = distinctTracks.firstNotNullOfOrNull { it.artworkPath },
                    totalPlays = distinctTracks.sumOf { it.playCount },
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    val albums: Flow<List<AlbumSummary>> = allTracks.map { tracks ->
        tracks.groupBy { it.displayAlbum }
            .map { (name, list) ->
                val dominantArtist = list
                    .flatMap { it.artistNames }
                    .groupingBy { it }
                    .eachCount()
                    .maxByOrNull { it.value }
                    ?.key ?: "Unknown Artist"
                AlbumSummary(
                    name = name,
                    artist = dominantArtist,
                    year = list.maxOfOrNull { it.year } ?: 0,
                    trackCount = list.size,
                    totalDurationMs = list.sumOf { it.durationMs },
                    artworkPath = list.firstNotNullOfOrNull { it.artworkPath },
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    fun observeTracksForPlaylist(playlistKey: String, includeSubfolders: Boolean = true): Flow<List<Track>> {
        return when {
            playlistKey == LIKED_PLAYLIST_KEY -> likedTracks
            playlistKey == ALL_SONGS_PLAYLIST_KEY -> allTracks
            playlistKey.startsWith("custom:") -> {
                val id = playlistKey.removePrefix("custom:")
                playlistDao.observeTracksForCustomPlaylist(id).map { list -> list.map { it.toModel() } }
            }
            playlistKey.startsWith("folder:") -> {
                val folderPath = playlistKey.removePrefix("folder:")
                if (folderPath.isEmpty() || !includeSubfolders) {
                    trackDao.observeByFolder(folderPath).map { list -> list.map { it.toModel() } }
                } else {
                    trackDao.observeByFolderRecursive(folderPath, "$folderPath/%").map { list -> list.map { it.toModel() } }
                }
            }
            else -> allTracks
        }
    }

    suspend fun toggleLike(trackId: String): Boolean {
        val current = trackDao.getById(trackId) ?: return false
        val newLiked = !current.isLiked
        trackDao.setLiked(trackId, newLiked, if (newLiked) System.currentTimeMillis() else 0L)
        return newLiked
    }

    suspend fun recordPlay(trackId: String, playlistKey: String) {
        val now = System.currentTimeMillis()
        trackDao.incrementPlayCount(trackId, now)
        historyDao.insertPlaybackHistory(PlaybackHistoryEntity(trackId = trackId, playlistKey = playlistKey, playedAt = now))
        when {
            playlistKey.startsWith("folder:") -> playlistDao.markFolderOpened(playlistKey.removePrefix("folder:"), now)
            playlistKey.startsWith("custom:") -> playlistDao.markCustomPlaylistOpened(playlistKey.removePrefix("custom:"), now)
        }
    }

    suspend fun markPlaylistOpened(playlistKey: String) {
        val now = System.currentTimeMillis()
        when {
            playlistKey.startsWith("folder:") -> playlistDao.markFolderOpened(playlistKey.removePrefix("folder:"), now)
            playlistKey.startsWith("custom:") -> playlistDao.markCustomPlaylistOpened(playlistKey.removePrefix("custom:"), now)
        }
    }

    suspend fun createCustomPlaylist(name: String, description: String = ""): String {
        val id = UUID.randomUUID().toString()
        playlistDao.upsertCustomPlaylist(
            CustomPlaylistEntity(
                id = id,
                name = name.trim().ifBlank { "New Playlist" },
                description = description.trim(),
                createdAt = System.currentTimeMillis(),
            )
        )
        return id
    }

    suspend fun renamePlaylist(playlistKey: String, newName: String, newDescription: String = "") {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        when {
            playlistKey.startsWith("folder:") -> playlistDao.renameFolderPlaylist(playlistKey.removePrefix("folder:"), clean)
            playlistKey.startsWith("custom:") -> playlistDao.updateCustomPlaylistInfo(playlistKey.removePrefix("custom:"), clean, newDescription.trim())
        }
    }

    suspend fun deleteCustomPlaylist(customId: String) {
        playlistDao.clearPlaylistTracks(customId)
        playlistDao.deleteCustomPlaylist(customId)
    }

    suspend fun addTrackToCustomPlaylist(playlistId: String, trackId: String) {
        val maxPos = playlistDao.getMaxPosition(playlistId)
        playlistDao.addTrackToPlaylist(
            PlaylistTrackCrossRef(
                playlistId = playlistId,
                trackId = trackId,
                position = maxPos + 1,
                addedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun removeTrackFromCustomPlaylist(playlistId: String, trackId: String) {
        playlistDao.removeTrackFromPlaylist(playlistId, trackId)
    }

    suspend fun swapPlaylistOrder(first: PlaylistSummary, second: PlaylistSummary) {
        val orderA = if (first.sortOrder == second.sortOrder) first.sortOrder + 1 else second.sortOrder
        val orderB = first.sortOrder
        updateSortOrder(first, orderA)
        updateSortOrder(second, orderB)
    }

    private suspend fun updateSortOrder(summary: PlaylistSummary, order: Int) {
        when (summary.kind) {
            PlaylistKind.FOLDER -> playlistDao.updateFolderOrder(summary.id, order)
            PlaylistKind.CUSTOM -> playlistDao.updateCustomPlaylistOrder(summary.id, order)
            else -> Unit
        }
    }

    suspend fun setCustomPlaylistCover(summary: PlaylistSummary, imageUri: Uri): Boolean {
        val saved = scanner.saveCustomPlaylistCover(summary.key, imageUri) ?: return false
        when (summary.kind) {
            PlaylistKind.FOLDER -> playlistDao.updateFolderCover(summary.id, saved, true)
            PlaylistKind.CUSTOM -> playlistDao.updateCustomPlaylistCover(summary.id, saved)
            else -> return false
        }
        return true
    }

    suspend fun saveSearchQuery(query: String) {
        val q = query.trim()
        if (q.isNotEmpty()) historyDao.insertSearch(RecentSearchEntity(q, System.currentTimeMillis()))
    }

    suspend fun deleteSearchQuery(query: String) = historyDao.deleteSearch(query)
    suspend fun clearSearchHistory() = historyDao.clearSearches()
}
