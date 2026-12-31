package com.musiccc.player.data.backup

import android.content.Context
import android.net.Uri
import com.musiccc.player.data.db.CustomPlaylistEntity
import com.musiccc.player.data.db.MusicccDatabase
import com.musiccc.player.data.db.PlaylistTrackCrossRef
import com.musiccc.player.data.db.RecentSearchEntity
import com.musiccc.player.data.model.BackupCustomPlaylist
import com.musiccc.player.data.model.BackupFolderMeta
import com.musiccc.player.data.model.BackupLikedTrack
import com.musiccc.player.data.model.BackupPayload
import com.musiccc.player.data.model.BackupPlayStat
import com.musiccc.player.data.model.BackupSettings
import com.musiccc.player.data.prefs.AppPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class BackupManager(
    private val context: Context,
    private val database: MusicccDatabase,
    private val prefs: AppPreferences,
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun exportToUri(targetUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val s = prefs.getSettings()
            val tracks = database.trackDao().getAll()
            val folders = database.playlistDao().getFolderPlaylists()
            val customs = database.playlistDao().getCustomPlaylists()
            val searches = database.historyDao().getRecentSearches()

            val payload = BackupPayload(
                version = 1,
                exportedAt = System.currentTimeMillis(),
                settings = BackupSettings(
                    autoRescanOnLaunch = s.autoRescanOnLaunch,
                    hideShortClips = s.hideShortClips,
                    minDurationSec = s.minDurationSec,
                    crossfadeSeconds = s.crossfadeSeconds,
                    dynamicTintEnabled = s.dynamicTintEnabled,
                    libraryGridView = s.libraryGridView,
                ),
                likedTracks = tracks.filter { it.isLiked }.map {
                    BackupLikedTrack(
                        trackId = it.id,
                        relativePath = if (it.folderPath.isEmpty()) it.fileName else "${it.folderPath}/${it.fileName}",
                        likedAt = it.likedAt,
                    )
                },
                playStats = tracks.filter { it.playCount > 0 }.map {
                    BackupPlayStat(
                        trackId = it.id,
                        relativePath = if (it.folderPath.isEmpty()) it.fileName else "${it.folderPath}/${it.fileName}",
                        playCount = it.playCount,
                        lastPlayedAt = it.lastPlayedAt,
                    )
                },
                folderMetadata = folders.map {
                    BackupFolderMeta(
                        folderPath = it.folderPath,
                        displayName = it.displayName,
                        isPinned = it.isPinned,
                        pinOrder = it.pinOrder,
                        sortOrder = it.sortOrder,
                        lastOpenedAt = it.lastOpenedAt,
                    )
                },
                customPlaylists = customs.map { pl ->
                    val refs = database.playlistDao().getCrossRefsForPlaylist(pl.id)
                    BackupCustomPlaylist(
                        id = pl.id,
                        name = pl.name,
                        description = pl.description,
                        isPinned = pl.isPinned,
                        pinOrder = pl.pinOrder,
                        sortOrder = pl.sortOrder,
                        lastOpenedAt = pl.lastOpenedAt,
                        createdAt = pl.createdAt,
                        trackIds = refs.map { it.trackId },
                    )
                },
                recentSearches = searches.map { it.query },
            )

            val encoded = json.encodeToString(payload)
            context.contentResolver.openOutputStream(targetUri, "wt")?.use { out ->
                out.write(encoded.toByteArray(Charsets.UTF_8))
            } ?: return@withContext Result.failure(IllegalStateException("Could not open backup destination"))

            Result.success(
                "Exported ${payload.likedTracks.size} likes, ${payload.customPlaylists.size} playlists, ${payload.playStats.size} play stats"
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importFromUri(sourceUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val content = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                input.readBytes().toString(Charsets.UTF_8)
            } ?: return@withContext Result.failure(IllegalStateException("Could not read backup file"))

            val payload = json.decodeFromString<BackupPayload>(content)
            prefs.applyBackupSettings(payload.settings)

            val trackDao = database.trackDao()
            for (liked in payload.likedTracks) {
                trackDao.setLiked(liked.trackId, true, liked.likedAt)
            }
            for (stat in payload.playStats) {
                trackDao.restorePlayStat(stat.trackId, stat.playCount, stat.lastPlayedAt)
            }

            val playlistDao = database.playlistDao()
            for (folder in payload.folderMetadata) {
                if (playlistDao.getFolderPlaylist(folder.folderPath) != null) {
                    playlistDao.renameFolderPlaylist(folder.folderPath, folder.displayName)
                    playlistDao.updateFolderPin(folder.folderPath, folder.isPinned, folder.pinOrder)
                    playlistDao.updateFolderOrder(folder.folderPath, folder.sortOrder)
                }
            }
            for (pl in payload.customPlaylists) {
                playlistDao.upsertCustomPlaylist(
                    CustomPlaylistEntity(
                        id = pl.id,
                        name = pl.name,
                        description = pl.description,
                        isPinned = pl.isPinned,
                        pinOrder = pl.pinOrder,
                        sortOrder = pl.sortOrder,
                        lastOpenedAt = pl.lastOpenedAt,
                        createdAt = pl.createdAt,
                    )
                )
                playlistDao.clearPlaylistTracks(pl.id)
                pl.trackIds.forEachIndexed { idx, trackId ->
                    playlistDao.addTrackToPlaylist(
                        PlaylistTrackCrossRef(playlistId = pl.id, trackId = trackId, position = idx)
                    )
                }
            }

            val historyDao = database.historyDao()
            payload.recentSearches.reversed().forEachIndexed { idx, q ->
                historyDao.insertSearch(RecentSearchEntity(q, System.currentTimeMillis() + idx))
            }

            Result.success(
                "Restored ${payload.likedTracks.size} likes & ${payload.customPlaylists.size} playlists"
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
