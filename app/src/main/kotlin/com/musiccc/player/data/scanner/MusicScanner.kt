package com.musiccc.player.data.scanner

import android.content.Context
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import androidx.room.withTransaction
import com.musiccc.player.data.db.FolderPlaylistEntity
import com.musiccc.player.data.db.MusicccDatabase
import com.musiccc.player.data.db.TrackEntity
import com.musiccc.player.data.model.ScanProgress
import com.musiccc.player.data.prefs.AppPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

private val AUDIO_EXTENSIONS = setOf(
    "mp3", "m4a", "aac", "flac", "wav", "ogg", "oga", "opus", "alac", "mka", "3gp", "webm", "wma"
)

private val COVER_FILENAMES = setOf(
    "cover.jpg", "cover.jpeg", "cover.png", "cover.webp",
    "folder.jpg", "folder.jpeg", "folder.png", "folder.webp",
    "albumart.jpg", "front.jpg", "front.png",
)

private val IGNORED_FOLDER_NAMES = setOf(
    "android",
    "\$recycle.bin",
    "system volume information",
)

private const val METADATA_CONCURRENCY = 4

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

        _progress.value = ScanProgress(isScanning = true, scannedCount = 0, statusText = "Scanning folder...")

        try {
            val treeUri = Uri.parse(uriStr)
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val existingTracks = database.trackDao().getAll()
            val existingById = existingTracks.associateBy { it.id }
            val existingByUri = existingTracks.associateBy { it.uri }
            val existingFolders = database.playlistDao().getFolderPlaylists().associateBy { it.folderPath }
            val minDurationMs = if (settings.hideShortClips) settings.minDurationSec * 1000L else 0L

            data class DirEntry(
                val docId: String,
                val relativePath: String,
                val parentRelativePath: String?,
                val folderName: String,
                val lastModified: Long,
            )

            data class PendingAudio(
                val uri: Uri,
                val trackId: String,
                val fileName: String,
                val folderPath: String,
                val mimeType: String,
                val fileSize: Long,
                val lastModified: Long,
                val existing: TrackEntity?,
            )

            val queue = ArrayDeque<DirEntry>()
            val visitedDocIds = mutableSetOf<String>()
            val discoveredDirs = mutableListOf<DirEntry>()
            val folderCoverCandidate = mutableMapOf<String, Uri>()
            val reusedTracks = mutableListOf<TrackEntity>()
            val pendingExtractions = mutableListOf<PendingAudio>()
            val claimedExistingIds = mutableSetOf<String>()
            val seenUris = mutableSetOf<String>()

            val rootName = settings.parentFolderName?.takeIf { it.isNotBlank() }
                ?: rootDocId.substringAfterLast(':').substringAfterLast('/').ifBlank { "Music" }
            queue.add(DirEntry(rootDocId, "", null, rootName, System.currentTimeMillis()))
            visitedDocIds.add(rootDocId)

            val resolver = context.contentResolver
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            )

            // Phase 1: Strictly traverse only inside the chosen parent SAF tree URI
            while (queue.isNotEmpty()) {
                val dir = queue.removeFirst()
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, dir.docId)
                var cursor: Cursor? = null
                var querySucceeded = false
                try {
                    cursor = resolver.query(childrenUri, projection, null, null, null)
                    if (cursor == null) {
                        if (dir.relativePath.isEmpty()) {
                            throw IllegalStateException("Could not access the selected folder. Please re-select it in Settings.")
                        }
                        continue
                    }
                    querySucceeded = true
                    while (cursor.moveToNext()) {
                        val childId = cursor.getString(0) ?: continue
                        val displayName = cursor.getString(1) ?: continue
                        val mimeType = cursor.getString(2) ?: ""
                        val fileSize = if (!cursor.isNull(3)) cursor.getLong(3).coerceAtLeast(0L) else 0L
                        val lastModified = if (!cursor.isNull(4)) cursor.getLong(4) else System.currentTimeMillis()

                        // Skip hidden files/folders (dotfiles, .thumbnails, .trash, etc.)
                        if (displayName.startsWith(".")) continue

                        if (mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (shouldSkipFolder(displayName)) continue
                            if (!visitedDocIds.add(childId)) continue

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
                            val childUriStr = childUri.toString()

                            if (lower in COVER_FILENAMES && !folderCoverCandidate.containsKey(dir.relativePath)) {
                                folderCoverCandidate[dir.relativePath] = childUri
                                continue
                            }

                            val isAudio = mimeType.startsWith("audio/") || ext in AUDIO_EXTENSIONS
                            if (!isAudio) continue
                            if (!seenUris.add(childUriStr)) continue

                            val relativeFilePath = if (dir.relativePath.isEmpty()) displayName else "${dir.relativePath}/$displayName"
                            val computedId = stableId(relativeFilePath)

                            // Match by path-based ID first, or fall back to URI so moved/renamed files keep user data
                            val existing = when {
                                computedId in existingById && computedId !in claimedExistingIds -> existingById[computedId]
                                childUriStr in existingByUri -> existingByUri[childUriStr]?.takeIf { it.id !in claimedExistingIds }
                                else -> null
                            }
                            val trackId = existing?.id ?: computedId
                            if (existing != null) claimedExistingIds.add(existing.id)

                            val artworkIntact = existing == null ||
                                existing.artworkPath == null ||
                                existing.hasCustomCover ||
                                File(existing.artworkPath).exists()
                            val canReuse = existing != null &&
                                existing.uri == childUriStr &&
                                existing.fileSize == fileSize &&
                                fileSize > 0L &&
                                existing.durationMs > 0L &&
                                artworkIntact

                            if (canReuse && existing != null) {
                                if (minDurationMs > 0L && existing.durationMs in 1L until minDurationMs) {
                                    continue
                                }
                                // Keep folderPath and fileName synced if an external tool moved/renamed while keeping URI
                                reusedTracks.add(
                                    if (existing.folderPath == dir.relativePath && existing.fileName == displayName) {
                                        existing
                                    } else {
                                        existing.copy(
                                            fileName = displayName,
                                            folderPath = dir.relativePath,
                                            uri = childUriStr,
                                        )
                                    }
                                )
                            } else {
                                pendingExtractions.add(
                                    PendingAudio(
                                        uri = childUri,
                                        trackId = trackId,
                                        fileName = displayName,
                                        folderPath = dir.relativePath,
                                        mimeType = mimeType.ifBlank { guessMimeType(ext) },
                                        fileSize = fileSize,
                                        lastModified = lastModified,
                                        existing = existing,
                                    )
                                )
                            }
                        }
                    }
                } catch (se: SecurityException) {
                    if (dir.relativePath.isEmpty()) throw se
                    // Skip unreadable subfolder if sibling folders are still accessible
                } catch (e: Exception) {
                    if (dir.relativePath.isEmpty()) throw e
                    // Continue scanning sibling folders if one subfolder fails
                } finally {
                    cursor?.close()
                }

                if (querySucceeded) {
                    discoveredDirs.add(dir)
                }
            }

            // Phase 2: Extract metadata for new/changed files in parallel with bounded concurrency
            val totalToInspect = reusedTracks.size + pendingExtractions.size
            val completedCounter = AtomicInteger(reusedTracks.size)
            _progress.value = ScanProgress(
                isScanning = true,
                scannedCount = reusedTracks.size,
                statusText = if (pendingExtractions.isEmpty()) {
                    "Checking $totalToInspect songs..."
                } else {
                    "Reading metadata (${pendingExtractions.size} new/changed)..."
                },
            )

            val extractedTracks = if (pendingExtractions.isEmpty()) {
                emptyList()
            } else {
                val semaphore = Semaphore(METADATA_CONCURRENCY)
                coroutineScope {
                    pendingExtractions.map { pending ->
                        async(Dispatchers.IO) {
                            semaphore.withPermit {
                                val track = extractTrackMetadata(
                                    uri = pending.uri,
                                    trackId = pending.trackId,
                                    fileName = pending.fileName,
                                    folderPath = pending.folderPath,
                                    mimeType = pending.mimeType,
                                    fileSize = pending.fileSize,
                                    lastModified = pending.lastModified,
                                    existing = pending.existing,
                                )
                                val done = completedCounter.incrementAndGet()
                                if (done % 5 == 0 || done == totalToInspect) {
                                    _progress.value = ScanProgress(
                                        isScanning = true,
                                        scannedCount = done,
                                        statusText = "Scanned $done of $totalToInspect songs...",
                                    )
                                }
                                track
                            }
                        }
                    }.awaitAll()
                }
            }

            // Deduplicate and filter invalid/short durations consistently
            val dedupedTracks = (reusedTracks + extractedTracks)
                .map { track ->
                    if (track.durationMs < 0L) track.copy(durationMs = 0L) else track
                }
                .filter { track ->
                    minDurationMs <= 0L || track.durationMs !in 1L until minDurationMs
                }
                .distinctBy { it.id }

            // Build folder playlist entries from discovered directories
            val nonEmptyPaths = dedupedTracks.map { it.folderPath }.toSet()
            val foundFolders = mutableMapOf<String, FolderPlaylistEntity>()
            for (dir in discoveredDirs) {
                if (dir.relativePath.isNotEmpty() || dir.relativePath in nonEmptyPaths) {
                    val existingFolder = existingFolders[dir.relativePath]
                    val folderDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, dir.docId).toString()
                    val coverPath = when {
                        existingFolder?.hasCustomCover == true && existingFolder.coverArtPath != null -> existingFolder.coverArtPath
                        else -> folderCoverCandidate[dir.relativePath]?.let { coverUri ->
                            cacheFolderCover(dir.relativePath, coverUri)
                        } ?: existingFolder?.coverArtPath?.takeIf { File(it).exists() }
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
            val finalFolders = foundFolders.filterKeys { path ->
                path in keepFolders || foundFolders[path]?.isPinned == true
            }.values.toList()

            database.withTransaction {
                if (dedupedTracks.isEmpty()) {
                    database.trackDao().deleteAll()
                } else {
                    database.trackDao().upsertAll(dedupedTracks)
                    database.trackDao().deleteNotIn(dedupedTracks.map { it.id })
                }

                if (finalFolders.isEmpty()) {
                    database.playlistDao().deleteAllFolders()
                } else {
                    database.playlistDao().upsertFolderPlaylists(finalFolders)
                    database.playlistDao().deleteFoldersNotIn(finalFolders.map { it.folderPath })
                }
            }

            // Clean up orphaned artwork cache files only after DB commit succeeds
            cleanupOrphanedArtwork(dedupedTracks)

            val folderLabel = if (finalFolders.size == 1) "1 folder" else "${finalFolders.size} folders"
            val songLabel = if (dedupedTracks.size == 1) "1 song" else "${dedupedTracks.size} songs"
            _progress.value = ScanProgress(
                isScanning = false,
                scannedCount = dedupedTracks.size,
                statusText = "$songLabel in $folderLabel",
            )
            Result.success(dedupedTracks.size)
        } catch (se: SecurityException) {
            val message = "Folder permission lost. Please re-select your music folder."
            _progress.value = ScanProgress(
                isScanning = false,
                scannedCount = 0,
                statusText = "Permission needed",
                lastScanError = message,
            )
            Result.failure(SecurityException(message, se))
        } catch (e: Exception) {
            val message = e.message?.takeIf { it.isNotBlank() } ?: "Could not scan folder"
            _progress.value = ScanProgress(
                isScanning = false,
                scannedCount = 0,
                statusText = "Scan failed",
                lastScanError = message,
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
        var title = if (existing != null && existing.title.isNotBlank()) existing.title else fallbackTitle
        var artist = existing?.artist.orEmpty()
        var album = existing?.album.orEmpty()
        var trackNumber = existing?.trackNumber ?: 0
        var year = existing?.year ?: 0
        var durationMs = existing?.durationMs?.coerceAtLeast(0L) ?: 0L
        var artPath: String? = existing?.artworkPath?.takeIf { existing.hasCustomCover || File(it).exists() }

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.trim()?.takeIf { it.isNotEmpty() } ?: fallbackTitle
            artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.trim().orEmpty()
            album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.trim().orEmpty()
            trackNumber = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                ?.substringBefore('/')?.trim()?.toIntOrNull() ?: 0).coerceAtLeast(0)
            year = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)
                ?.take(4)?.toIntOrNull() ?: 0).coerceAtLeast(0)
            val parsedDuration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
            if (parsedDuration != null && parsedDuration > 0L) {
                durationMs = parsedDuration
            } else if (existing == null || existing.fileSize != fileSize) {
                durationMs = 0L
            }

            if (existing?.hasCustomCover != true) {
                val embeddedArt = retriever.embeddedPicture
                if (embeddedArt != null && embeddedArt.isNotEmpty()) {
                    artPath = saveArtworkBytes(trackId, embeddedArt) ?: artPath
                } else if (existing != null && existing.fileSize != fileSize) {
                    // File changed and no longer has embedded art
                    artPath = null
                }
            }
        } catch (_: Exception) {
            // Fall back to existing metadata (if available) or filename metadata
        } finally {
            runCatching { retriever.release() }
        }

        // Always preserve user tag overrides, custom covers, likes, and play stats
        val preserveTags = existing?.hasTagOverride == true
        val preserveCustomCover = existing?.hasCustomCover == true
        return TrackEntity(
            id = trackId,
            uri = uri.toString(),
            fileName = fileName,
            folderPath = folderPath,
            title = if (preserveTags) existing!!.title else title,
            artist = if (preserveTags) existing!!.artist else artist,
            album = if (preserveTags) existing!!.album else album,
            trackNumber = if (preserveTags) existing!!.trackNumber else trackNumber,
            year = if (preserveTags) existing!!.year else year,
            durationMs = durationMs.coerceAtLeast(0L),
            dateAdded = existing?.dateAdded ?: lastModified,
            fileSize = fileSize.coerceAtLeast(0L),
            mimeType = mimeType,
            artworkPath = if (preserveCustomCover) existing!!.artworkPath else artPath,
            hasCustomCover = preserveCustomCover,
            hasTagOverride = preserveTags,
            isLiked = existing?.isLiked ?: false,
            likedAt = existing?.likedAt ?: 0L,
            playCount = existing?.playCount ?: 0,
            lastPlayedAt = existing?.lastPlayedAt ?: 0L,
        )
    }

    fun saveArtworkBytes(trackId: String, bytes: ByteArray): String? {
        if (bytes.isEmpty()) return null
        val outFile = File(artDir, "$trackId.jpg")
        val tempFile = File(artDir, "$trackId.jpg.tmp")
        return try {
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
                try {
                    FileOutputStream(tempFile).use { fos ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 86, fos)
                    }
                } finally {
                    bitmap.recycle()
                }
            } else {
                tempFile.writeBytes(bytes)
            }
            if (!tempFile.renameTo(outFile)) {
                tempFile.copyTo(outFile, overwrite = true)
                tempFile.delete()
            }
            outFile.absolutePath
        } catch (_: Exception) {
            tempFile.delete()
            null
        }
    }

    fun saveCustomPlaylistCover(playlistKey: String, sourceUri: Uri): String? {
        return try {
            val safeKey = stableId(playlistKey)
            val outFile = File(coversDir, "cover_$safeKey.jpg")
            val tempFile = File(coversDir, "cover_$safeKey.jpg.tmp")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                val raw = input.readBytes()
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 800 || bounds.outHeight / sample > 800) {
                    sample *= 2
                }
                val bitmap = BitmapFactory.decodeByteArray(
                    raw,
                    0,
                    raw.size,
                    BitmapFactory.Options().apply { inSampleSize = sample },
                )
                if (bitmap != null) {
                    try {
                        FileOutputStream(tempFile).use { fos ->
                            bitmap.compress(Bitmap.CompressFormat.JPEG, 88, fos)
                        }
                    } finally {
                        bitmap.recycle()
                    }
                    if (!tempFile.renameTo(outFile)) {
                        tempFile.copyTo(outFile, overwrite = true)
                        tempFile.delete()
                    }
                    outFile.absolutePath
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun getCacheSizeBytes(): Long {
        return artDir.listFiles()
            ?.filter { it.isFile }
            ?.sumOf { it.length() }
            ?: 0L
    }

    suspend fun clearArtworkCache(preserveCustomCovers: Boolean = true): Long = withContext(Dispatchers.IO) {
        val protectedNames = if (preserveCustomCovers) {
            database.trackDao().getAll()
                .filter { it.hasCustomCover }
                .mapNotNull { it.artworkPath?.let { path -> File(path).name } }
                .toSet()
        } else {
            emptySet()
        }
        var freedBytes = 0L
        artDir.listFiles()?.forEach { file ->
            if (file.isFile && file.name !in protectedNames) {
                val len = file.length()
                if (runCatching { file.delete() }.getOrDefault(false)) {
                    freedBytes += len
                }
            }
        }
        freedBytes
    }

    private fun cleanupOrphanedArtwork(activeTracks: List<TrackEntity>) {
        val validArtNames = buildSet {
            for (track in activeTracks) {
                add("${track.id}.jpg")
                track.artworkPath?.let { add(File(it).name) }
            }
        }
        artDir.listFiles()?.forEach { file ->
            if (file.isFile && file.name !in validArtNames) {
                runCatching { file.delete() }
            }
        }
    }

    private fun shouldSkipFolder(displayName: String): Boolean {
        if (displayName.startsWith(".")) return true
        return displayName.lowercase(Locale.ROOT) in IGNORED_FOLDER_NAMES
    }

    private fun cacheFolderCover(folderPath: String, coverUri: Uri): String? {
        val cacheKey = "folder_auto:$folderPath"
        val outFile = File(coversDir, "cover_${stableId(cacheKey)}.jpg")
        if (outFile.exists() && outFile.length() > 0L) return outFile.absolutePath
        return saveCustomPlaylistCover(cacheKey, coverUri)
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
        "3gp" -> "audio/3gpp"
        "webm" -> "audio/webm"
        "wma" -> "audio/x-ms-wma"
        else -> "audio/*"
    }

    companion object {
        fun stableId(input: String): String {
            val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }.take(24)
        }
    }
}
