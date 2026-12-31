package com.musiccc.player.data.scanner

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.musiccc.player.data.db.MusicccDatabase
import com.musiccc.player.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class FileManager(
    private val context: Context,
    private val database: MusicccDatabase,
) {
    suspend fun deleteTrackFile(track: Track): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val uri = Uri.parse(track.uri)
            val deleted = DocumentsContract.deleteDocument(context.contentResolver, uri)
            if (!deleted) {
                return@withContext Result.failure(IllegalStateException("Android denied file deletion"))
            }
            database.playlistDao().removeTrackFromAllPlaylists(track.id)
            database.trackDao().deleteById(track.id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun renameTrackFile(track: Track, newBaseName: String): Result<Track> = withContext(Dispatchers.IO) {
        try {
            val sanitized = newBaseName.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_")
            if (sanitized.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Name cannot be empty"))
            }
            val ext = track.fileName.substringAfterLast('.', "")
            val newFileName = if (ext.isNotEmpty() && !sanitized.endsWith(".$ext", ignoreCase = true)) {
                "$sanitized.$ext"
            } else {
                sanitized
            }
            val oldUri = Uri.parse(track.uri)
            val renamedUri = DocumentsContract.renameDocument(context.contentResolver, oldUri, newFileName)
                ?: return@withContext Result.failure(IllegalStateException("Could not rename file"))

            val existing = database.trackDao().getById(track.id)
                ?: return@withContext Result.failure(IllegalStateException("Track missing in database"))
            val updated = existing.copy(
                uri = renamedUri.toString(),
                fileName = newFileName,
            )
            database.trackDao().upsert(updated)
            Result.success(updated.toModel())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun moveTrackToFolder(track: Track, targetFolderPath: String): Result<Track> = withContext(Dispatchers.IO) {
        try {
            val targetFolder = database.playlistDao().getFolderPlaylist(targetFolderPath)
                ?: return@withContext Result.failure(IllegalStateException("Target folder not found"))
            val sourceFolder = database.playlistDao().getFolderPlaylist(track.folderPath)
                ?: return@withContext Result.failure(IllegalStateException("Source folder not found"))

            val fileUri = Uri.parse(track.uri)
            val sourceParentUri = Uri.parse(sourceFolder.folderUri)
            val targetParentUri = Uri.parse(targetFolder.folderUri)

            val movedUri = DocumentsContract.moveDocument(
                context.contentResolver,
                fileUri,
                sourceParentUri,
                targetParentUri,
            ) ?: return@withContext Result.failure(IllegalStateException("Could not move file"))

            val existing = database.trackDao().getById(track.id)
                ?: return@withContext Result.failure(IllegalStateException("Track missing in database"))
            val updated = existing.copy(
                uri = movedUri.toString(),
                folderPath = targetFolderPath,
            )
            database.trackDao().upsert(updated)
            Result.success(updated.toModel())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
