package com.musiccc.player.data.scanner

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.room.withTransaction
import com.musiccc.player.data.db.MusicccDatabase
import com.musiccc.player.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException

class FileManager(
    private val context: Context,
    private val database: MusicccDatabase,
) {
    private val artDir: File by lazy {
        File(context.filesDir, "art_cache")
    }

    suspend fun deleteTrackFile(track: Track): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val existing = database.trackDao().getById(track.id)
            val targetUriStr = existing?.uri ?: track.uri
            val uri = Uri.parse(targetUriStr)
            val deleted = DocumentsContract.deleteDocument(context.contentResolver, uri)
            if (!deleted) {
                return@withContext Result.failure(
                    IllegalStateException("Could not delete \"${track.fileName}\". Android denied the request.")
                )
            }
            database.withTransaction {
                database.playlistDao().removeTrackFromAllPlaylists(track.id)
                database.trackDao().deleteById(track.id)
            }
            // Remove cached track artwork inside app storage if present
            existing?.artworkPath?.let { path ->
                val artFile = File(path)
                if (artFile.parentFile == artDir && artFile.exists()) {
                    runCatching { artFile.delete() }
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(toFriendlyError(e, "delete"))
        }
    }

    suspend fun renameTrackFile(track: Track, newBaseName: String): Result<Track> = withContext(Dispatchers.IO) {
        try {
            val existing = database.trackDao().getById(track.id)
                ?: return@withContext Result.failure(IllegalStateException("Song not found in library. Try rescanning."))

            val sanitized = newBaseName
                .trim()
                .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_")
                .trimEnd('.', ' ')

            if (sanitized.isBlank() || sanitized == "." || sanitized == "..") {
                return@withContext Result.failure(IllegalArgumentException("Please enter a valid file name"))
            }
            if (sanitized.startsWith(".")) {
                return@withContext Result.failure(
                    IllegalArgumentException("File name cannot start with a dot (hidden files are skipped)")
                )
            }

            val ext = if (existing.fileName.contains('.')) {
                existing.fileName.substringAfterLast('.', "")
            } else {
                ""
            }
            val newFileName = if (ext.isNotEmpty() && !sanitized.endsWith(".$ext", ignoreCase = true)) {
                "$sanitized.$ext"
            } else {
                sanitized
            }

            if (newFileName == existing.fileName) {
                return@withContext Result.success(existing.toModel())
            }

            val oldUri = Uri.parse(existing.uri)
            val renamedUri = DocumentsContract.renameDocument(context.contentResolver, oldUri, newFileName)
                ?: return@withContext Result.failure(
                    IllegalStateException("Could not rename \"${existing.fileName}\". The name may already exist.")
                )

            val actualFileName = queryDisplayName(renamedUri) ?: newFileName
            // Preserve existing.id so likes, custom playlists, play counts, tags, and artwork stay intact
            val updated = existing.copy(
                uri = renamedUri.toString(),
                fileName = actualFileName,
            )
            database.trackDao().upsert(updated)
            Result.success(updated.toModel())
        } catch (e: Exception) {
            Result.failure(toFriendlyError(e, "rename"))
        }
    }

    suspend fun moveTrackToFolder(track: Track, targetFolderPath: String): Result<Track> = withContext(Dispatchers.IO) {
        try {
            val existing = database.trackDao().getById(track.id)
                ?: return@withContext Result.failure(IllegalStateException("Song not found in library. Try rescanning."))

            val normalizedSource = normalizeFolderPath(existing.folderPath)
            val normalizedTarget = normalizeFolderPath(targetFolderPath)

            if (normalizedTarget == normalizedSource) {
                return@withContext Result.failure(IllegalArgumentException("Song is already in this folder"))
            }

            val targetFolder = database.playlistDao().getFolderPlaylist(normalizedTarget)
                ?: return@withContext Result.failure(IllegalStateException("Target folder not found. Try rescanning your library."))
            val sourceFolder = database.playlistDao().getFolderPlaylist(normalizedSource)
                ?: return@withContext Result.failure(IllegalStateException("Source folder not found. Try rescanning your library."))

            if (sourceFolder.folderUri == targetFolder.folderUri) {
                return@withContext Result.failure(IllegalArgumentException("Song is already in this folder"))
            }

            val fileUri = Uri.parse(existing.uri)
            val sourceParentUri = Uri.parse(sourceFolder.folderUri)
            val targetParentUri = Uri.parse(targetFolder.folderUri)

            val movedUri = DocumentsContract.moveDocument(
                context.contentResolver,
                fileUri,
                sourceParentUri,
                targetParentUri,
            ) ?: return@withContext Result.failure(
                IllegalStateException("Could not move \"${existing.fileName}\" to the selected folder.")
            )

            val actualFileName = queryDisplayName(movedUri) ?: existing.fileName
            // Keep existing.id consistent so likes, custom playlists, play counts, tags, and artwork are not orphaned;
            // MusicScanner also matches tracks by URI on future rescans.
            val updated = existing.copy(
                uri = movedUri.toString(),
                folderPath = normalizedTarget,
                fileName = actualFileName,
            )
            database.trackDao().upsert(updated)
            Result.success(updated.toModel())
        } catch (e: Exception) {
            Result.failure(toFriendlyError(e, "move"))
        }
    }

    private fun normalizeFolderPath(path: String): String {
        return path.trim().replace('\\', '/').trim('/')
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst() && !cursor.isNull(0)) {
                    cursor.getString(0)?.takeIf { it.isNotBlank() }
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    private fun toFriendlyError(e: Exception, action: String): Exception {
        val message = when (e) {
            is SecurityException -> "Permission denied. Re-select your music folder in Settings to allow file changes."
            is FileNotFoundException -> "This file could not be found on your device. Try rescanning your library."
            is UnsupportedOperationException -> "Your phone's storage provider does not allow you to $action this file."
            is IllegalArgumentException -> e.message?.takeIf { it.isNotBlank() } ?: "Could not $action file: invalid location or name."
            is IllegalStateException -> e.message?.takeIf { it.isNotBlank() } ?: "Could not $action file."
            else -> "Could not $action file (${e.message ?: e.javaClass.simpleName})."
        }
        return IllegalStateException(message, e)
    }
}
