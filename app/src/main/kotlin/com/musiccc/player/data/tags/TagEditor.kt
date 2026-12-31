package com.musiccc.player.data.tags

import android.content.Context
import android.net.Uri
import com.musiccc.player.data.db.MusicccDatabase
import com.musiccc.player.data.model.TagEditRequest
import com.musiccc.player.data.scanner.MusicScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import org.jaudiotagger.tag.images.ArtworkFactory
import java.io.File

data class TagSaveResult(
    val writtenToFile: Boolean,
    val message: String,
)

class TagEditor(
    private val context: Context,
    private val database: MusicccDatabase,
    private val scanner: MusicScanner,
) {
    suspend fun saveTags(request: TagEditRequest): Result<TagSaveResult> = withContext(Dispatchers.IO) {
        val existing = database.trackDao().getById(request.trackId)
            ?: return@withContext Result.failure(IllegalStateException("Song not found"))

        var newArtPath = existing.artworkPath
        var hasCustomCover = existing.hasCustomCover
        if (request.newCoverBytes != null && request.newCoverBytes.isNotEmpty()) {
            newArtPath = scanner.saveArtworkBytes(request.trackId, request.newCoverBytes)
            hasCustomCover = newArtPath != null
        }

        // Always update the local database immediately so UI updates right away
        database.trackDao().updateTags(
            trackId = request.trackId,
            title = request.title.trim().ifBlank { existing.fileName.substringBeforeLast('.') },
            artist = request.artist.trim(),
            album = request.album.trim(),
            trackNumber = request.trackNumber.coerceAtLeast(0),
            year = request.year.coerceAtLeast(0),
            artworkPath = newArtPath,
            hasCustomCover = hasCustomCover,
        )

        // Best-effort write directly into the audio file via temp copy + SAF overwrite
        val ext = existing.fileName.substringAfterLast('.', "mp3").lowercase()
        val tempFile = File(context.cacheDir, "tag_edit_${existing.id}.$ext")
        return@withContext try {
            val uri = Uri.parse(existing.uri)
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Cannot read file stream")
            input.use { src ->
                tempFile.outputStream().use { dst -> src.copyTo(dst) }
            }

            val audioFile = AudioFileIO.read(tempFile)
            val tag = audioFile.tagOrCreateAndSetDefault
            tag.setField(FieldKey.TITLE, request.title.trim())
            tag.setField(FieldKey.ARTIST, request.artist.trim())
            tag.setField(FieldKey.ALBUM, request.album.trim())
            if (request.trackNumber > 0) {
                tag.setField(FieldKey.TRACK, request.trackNumber.toString())
            }
            if (request.year > 0) {
                tag.setField(FieldKey.YEAR, request.year.toString())
            }
            if (request.newCoverBytes != null && request.newCoverBytes.isNotEmpty()) {
                val coverTemp = File(context.cacheDir, "cover_edit_${existing.id}.jpg")
                try {
                    coverTemp.writeBytes(request.newCoverBytes)
                    val artwork = ArtworkFactory.createArtworkFromFile(coverTemp)
                    tag.deleteArtworkField()
                    tag.setField(artwork)
                } finally {
                    coverTemp.delete()
                }
            }
            audioFile.commit()

            val output = context.contentResolver.openOutputStream(uri, "wt")
                ?: throw IllegalStateException("Cannot write file stream")
            output.use { dst ->
                tempFile.inputStream().use { src -> src.copyTo(dst) }
            }

            Result.success(TagSaveResult(writtenToFile = true, message = "Saved tags to file & library"))
        } catch (e: Exception) {
            Result.success(
                TagSaveResult(
                    writtenToFile = false,
                    message = "Updated in library (file write skipped: ${e.javaClass.simpleName})",
                )
            )
        } finally {
            tempFile.delete()
        }
    }
}
