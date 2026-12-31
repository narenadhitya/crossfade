package com.musiccc.player.data.scanner

import android.content.Context
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import com.musiccc.player.data.db.FolderPlaylistEntity
import com.musiccc.player.data.db.MusicccDatabase
import com.musiccc.player.data.db.TrackEntity
import com.musiccc.player.data.model.ScanProgress
import com.musiccc.player.data.prefs.AppPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale

private val AUDIO_EXTENSIONS = setOf(
    "mp3", "m4a", "aac", "flac", "wav", "ogg", "oga", "opus", "alac", "mka", "3gp", "webm", "wma"
)

private val COVER_FILENAMES = setOf(
    "cover.jpg", "cover.jpeg", "cover.png", "cover.webp",
    "folder.jpg", "folder.jpeg", "folder.png", "folder.webp",
    "albumart.jpg", "front.jpg", "front.png",
)

class MusicScanner(
    private val context: Context,
    private val database: MusicccDatabase,
    private val prefs: AppPreferences,
) {
    private val _progress = MutableStateFlow(ScanProgress())
    val progress: StateFlow<ScanProgress> = _progress.asStateFlow()

    private val artDir: File by lazy {
        File(context.filesDir, "art_cache").apply { mkdirs() }
    }

    private val coversDir: File by lazy {
        File(context.filesDir, "playlist_covers").apply { mkdirs() }
    }

    suspend fun scanParentFolder(treeUriString: String? = null): Result<Int> = withContext(Dispatchers.IO) {
        val settings = prefs.getSettings()
        val uriStr = treeUriString ?: settings.parentFolderUri
        if (uriStr.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("No music folder selected"))
        }

        _progress.value = ScanProgress(isScanning = true, scannedCount = 0, statusText = "Scanning folders...")

        try {
            val treeUri = Uri.parse(uriStr)
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val existingTracks = database.trackDao().getAll().associateBy { it.id }
            val existingFolders = database.playlistDao().getFolderPlaylists().associateBy { it.folderPath }

            val foundTracks = mutableListOf<TrackEntity>()
            val foundFolders = mutableMapOf<String, FolderPlaylistEntity>()
            val folderCoverCandidate = mutableMapOf<String, Uri>()
            val minDurationMs = if (settings.hideShortClips) settings.minDurationSec * 1000L else 0L

            data class DirEntry(
                val docId: String,
                val relativePath: String,
                val parentRelativePath: String?,
                val folderName: String,
                val lastModified: Long,
            )

            val queue = ArrayDeque<DirEntry>()
            val rootName = settings.parentFolderName ?: rootDocId.substringAfterLast(':').substringAfterLast('/')
            queue.add(DirEntry(rootDocId, "", null, rootName, System.currentTimeMillis()))

            val resolver = context.contentResolver
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            )

            var scanned = 0
            while (queue.isNotEmpty()) {
                val dir = queue.removeFirst()
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, dir.docId)
                val folderAudioCount = mutableListOf<String>()

                var cursor: Cursor? = null
                try {
                    cursor = resolver.query(childrenUri, projection, null, null, null)
                    while (cursor != null && cursor.moveToNext()) {
                        val childId = cursor.getString(0) ?: continue
                        val displayName = cursor.getString(1) ?: continue
                        val mimeType = cursor.getString(2) ?: ""
                        val fileSize = if (!cursor.isNull(3)) cursor.getLong(3) else 0L
                        val lastModified = if (!cursor.isNull(4)) cursor.getLong(4) else System.currentTimeMillis()

                        // Skip hidden files/folders
                        if (displayName.startsWith(".")) continue

                        if (mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
                            val subPath = if (dir.relativePath.isEmpty()) displayName else "${dir.relativePath}/$displayName"
                            val parentPath = if (dir.relativePath.isEmpty()) null else dir.relativePath
                            queue.add(
                                DirEntry(
                                    docId = childId,
                                    relativePath = subPath,
                                    parentRelativePath = parentPath,
                                    folderName = displayName,
                                    lastModified = lastModified,
                                )
                            )
                        } else {
                            val lower = displayName.lowercase(Locale.ROOT)
                            val ext = lower.substringAfterLast('.', "")
                            val childUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)

                            if (lower in COVER_FILENAMES && !folderCoverCandidate.containsKey(dir.relativePath)) {
                                folderCoverCandidate[dir.relativePath] = childUri
                                continue
                            }

                            val isAudio = mimeType.startsWith("audio/") || ext in AUDIO_EXTENSIONS
                            if (!isAudio) continue

                            val relativeFilePath = if (dir.relativePath.isEmpty()) displayName else "${dir.relativePath}/$displayName"
                            val trackId = stableId(relativeFilePath)
                            val existing = existingTracks[trackId]

                            // Reuse cached metadata if unchanged and file size matches
                            val track = if (existing != null && existing.fileSize == fileSize && existing.uri == childUri.toString()) {
                                if (minDurationMs > 0 && existing.durationMs in 1 until minDurationMs) {
                                    continue
                                }
                                existing
                            } else {
                                extractTrackMetadata(
                                    uri = childUri,
                                    trackId = trackId,
                                    fileName = displayName,
                                    folderPath = dir.relativePath,
                                    mimeType = mimeType.ifBlank { guessMimeType(ext) },
                                    fileSize = fileSize,
                                    lastModified = lastModified,
                                    existing = existing,
                                )
                            }

                            if (minDurationMs > 0 && track.durationMs in 1 until minDurationMs) {
                                continue
                            }

                            foundTracks.add(track)
                            folderAudioCount.add(trackId)
                            scanned++
                            if (scanned % 10 == 0) {
                                _progress.value = ScanProgress(
                                    isScanning = true,
                                    scannedCount = scanned,
                                    statusText = "Found $scanned songs...",
                                )
                            }
                        }
                    }
                } catch (_: Exception) {
                    // Continue scanning sibling folders if one folder fails
                } finally {
                    cursor?.close()
                }

                // Register subfolder (and root folder if it directly has songs)
                if (dir.relativePath.isNotEmpty() || folderAudioCount.isNotEmpty()) {
                    val existingFolder = existingFolders[dir.relativePath]
                    val folderDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, dir.docId).toString()
                    val coverPath = when {
                        existingFolder?.hasCustomCover == true && existingFolder.coverArtPath != null -> existingFolder.coverArtPath
                        else -> folderCoverCandidate[dir.relativePath]?.let { coverUri ->
                            cacheFolderCover(dir.relativePath, coverUri)
                        } ?: existingFolder?.coverArtPath
                    }
                    foundFolders[dir.relativePath] = FolderPlaylistEntity(
                        folderPath = dir.relativePath,
                        parentFolderPath = dir.parentRelativePath,
                        folderName = dir.folderName,
                        folderUri = folderDocUri,
                        displayName = existingFolder?.displayName?.ifBlank { dir.folderName } ?: dir.folderName,
                        coverArtPath = coverPath,
                        hasCustomCover = existingFolder?.hasCustomCover ?: false,
                        isPinned = existingFolder?.isPinned ?: false,
                        pinOrder = existingFolder?.pinOrder ?: 0,
                        sortOrder = existingFolder?.sortOrder ?: 0,
                        lastOpenedAt = existingFolder?.lastOpenedAt ?: 0L,
                        dateAdded = existingFolder?.dateAdded ?: dir.lastModified,
                    )
                }
            }

            // Ensure ancestor folders of non-empty nested folders exist even if they hold only subfolders
            val allFolderPaths = foundFolders.keys.toList()
            val nonEmptyPaths = foundTracks.map { it.folderPath }.toSet()
            val keepFolders = mutableSetOf<String>()
            for (path in nonEmptyPaths) {
                keepFolders.add(path)
                var current: String? = path
                while (!current.isNullOrEmpty()) {
                    val parent = foundFolders[current]?.parentFolderPath
                    if (parent != null) keepFolders.add(parent)
                    current = parent
                }
            }
            val finalFolders = foundFolders.filterKeys { it in keepFolders || it in allFolderPaths && foundFolders[it]?.isPinned == true }.values.toList()

            if (foundTracks.isEmpty()) {
                database.trackDao().deleteAll()
            } else {
                database.trackDao().upsertAll(foundTracks)
                database.trackDao().deleteNotIn(foundTracks.map { it.id })
            }

            if (finalFolders.isEmpty()) {
                database.playlistDao().deleteAllFolders()
            } else {
                database.playlistDao().upsertFolderPlaylists(finalFolders)
                database.playlistDao().deleteFoldersNotIn(finalFolders.map { it.folderPath })
            }

            _progress.value = ScanProgress(
                isScanning = false,
                scannedCount = foundTracks.size,
                statusText = "${foundTracks.size} songs in ${finalFolders.size} folders",
            )
            Result.success(foundTracks.size)
        } catch (e: Exception) {
            _progress.value = ScanProgress(
                isScanning = false,
                scannedCount = 0,
                statusText = "Scan failed",
                lastScanError = e.message ?: "Could not scan folder",
            )
            Result.failure(e)
        }
    }

    private fun extractTrackMetadata(
        uri: Uri,
        trackId: String,
        fileName: String,
        folderPath: String,
        mimeType: String,
        fileSize: Long,
        lastModified: Long,
        existing: TrackEntity?,
    ): TrackEntity {
        val fallbackTitle = fileName.substringBeforeLast('.')
        var title = fallbackTitle
        var artist = ""
        var album = ""
        var trackNumber = 0
        var year = 0
        var durationMs = 0L
        var artPath: String? = existing?.artworkPath

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.trim()?.takeIf { it.isNotEmpty() } ?: fallbackTitle
            artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.trim().orEmpty()
            album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.trim().orEmpty()
            trackNumber = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                ?.substringBefore('/')?.trim()?.toIntOrNull() ?: 0
            year = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)
                ?.take(4)?.toIntOrNull() ?: 0
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L

            if (existing?.hasCustomCover != true) {
                val embeddedArt = retriever.embeddedPicture
                if (embeddedArt != null && embeddedArt.isNotEmpty()) {
                    artPath = saveArtworkBytes(trackId, embeddedArt)
                }
            }
        } catch (_: Exception) {
            // Fall back to filename metadata
        } finally {
            runCatching { retriever.release() }
        }

        // Preserve user tag overrides if present
        return TrackEntity(
            id = trackId,
            uri = uri.toString(),
            fileName = fileName,
            folderPath = folderPath,
            title = if (existing?.hasTagOverride == true) existing.title else title,
            artist = if (existing?.hasTagOverride == true) existing.artist else artist,
            album = if (existing?.hasTagOverride == true) existing.album else album,
            trackNumber = if (existing?.hasTagOverride == true) existing.trackNumber else trackNumber,
            year = if (existing?.hasTagOverride == true) existing.year else year,
            durationMs = durationMs,
            dateAdded = existing?.dateAdded ?: lastModified,
            fileSize = fileSize,
            mimeType = mimeType,
            artworkPath = if (existing?.hasCustomCover == true) existing.artworkPath else artPath,
            hasCustomCover = existing?.hasCustomCover ?: false,
            hasTagOverride = existing?.hasTagOverride ?: false,
            isLiked = existing?.isLiked ?: false,
            likedAt = existing?.likedAt ?: 0L,
            playCount = existing?.playCount ?: 0,
            lastPlayedAt = existing?.lastPlayedAt ?: 0L,
        )
    }

    fun saveArtworkBytes(trackId: String, bytes: ByteArray): String? {
        return try {
            val outFile = File(artDir, "$trackId.jpg")
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val maxDim = 640
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
            if (bitmap != null) {
                FileOutputStream(outFile).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 86, fos)
                }
                bitmap.recycle()
                outFile.absolutePath
            } else {
                outFile.writeBytes(bytes)
                outFile.absolutePath
            }
        } catch (_: Exception) {
            null
        }
    }

    fun saveCustomPlaylistCover(playlistKey: String, sourceUri: Uri): String? {
        return try {
            val safeKey = stableId(playlistKey)
            val outFile = File(coversDir, "cover_$safeKey.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                val raw = input.readBytes()
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 800 || bounds.outHeight / sample > 800) {
                    sample *= 2
                }
                val bitmap = BitmapFactory.decodeByteArray(raw, 0, raw.size, BitmapFactory.Options().apply { inSampleSize = sample })
                if (bitmap != null) {
                    FileOutputStream(outFile).use { fos ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 88, fos)
                    }
                    bitmap.recycle()
                    outFile.absolutePath
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun cacheFolderCover(folderPath: String, coverUri: Uri): String? {
        val safeKey = stableId("folder:$folderPath")
        val outFile = File(coversDir, "folder_$safeKey.jpg")
        if (outFile.exists() && outFile.length() > 0L) return outFile.absolutePath
        return saveCustomPlaylistCover("folder_auto:$folderPath", coverUri)
    }

    private fun guessMimeType(ext: String): String = when (ext.lowercase(Locale.ROOT)) {
        "mp3" -> "audio/mpeg"
        "m4a", "alac" -> "audio/mp4"
        "aac" -> "audio/aac"
        "flac" -> "audio/flac"
        "wav" -> "audio/wav"
        "ogg", "oga" -> "audio/ogg"
        "opus" -> "audio/opus"
        "mka" -> "audio/x-matroska"
        else -> "audio/*"
    }

    companion object {
        fun stableId(input: String): String {
            val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }.take(24)
        }
    }
}
