package com.musiccc.player.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.musiccc.player.data.model.Track

@Entity(
    tableName = "tracks",
    indices = [
        Index(value = ["folderPath"]),
        Index(value = ["artist"]),
        Index(value = ["album"]),
        Index(value = ["isLiked"]),
    ],
)
data class TrackEntity(
    @PrimaryKey val id: String,
    val uri: String,
    val fileName: String,
    val folderPath: String, // e.g., "" for root, "Chill" or "Workout/Heavy"
    val title: String,
    val artist: String,
    val album: String,
    val trackNumber: Int,
    val year: Int,
    val durationMs: Long,
    val dateAdded: Long,
    val fileSize: Long,
    val mimeType: String,
    val artworkPath: String?,
    val hasCustomCover: Boolean = false,
    val hasTagOverride: Boolean = false,
    val isLiked: Boolean = false,
    val likedAt: Long = 0L,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L,
) {
    fun toModel(): Track = Track(
        id = id,
        uri = uri,
        fileName = fileName,
        folderPath = folderPath,
        title = title,
        artist = artist,
        album = album,
        trackNumber = trackNumber,
        year = year,
        durationMs = durationMs,
        dateAdded = dateAdded,
        fileSize = fileSize,
        mimeType = mimeType,
        artworkPath = artworkPath,
        isLiked = isLiked,
        likedAt = likedAt,
        playCount = playCount,
        lastPlayedAt = lastPlayedAt,
    )
}

@Entity(tableName = "folder_playlists")
data class FolderPlaylistEntity(
    @PrimaryKey val folderPath: String, // relative path from parent root
    val parentFolderPath: String?,
    val folderName: String,
    val folderUri: String,
    val displayName: String,
    val coverArtPath: String?,
    val hasCustomCover: Boolean = false,
    val isPinned: Boolean = false,
    val pinOrder: Int = 0,
    val sortOrder: Int = 0,
    val lastOpenedAt: Long = 0L,
    val dateAdded: Long = 0L,
)

@Entity(tableName = "custom_playlists")
data class CustomPlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val coverArtPath: String? = null,
    val isPinned: Boolean = false,
    val pinOrder: Int = 0,
    val sortOrder: Int = 0,
    val lastOpenedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"],
    indices = [Index(value = ["trackId"])],
)
data class PlaylistTrackCrossRef(
    val playlistId: String,
    val trackId: String,
    val position: Int,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "recent_searches")
data class RecentSearchEntity(
    @PrimaryKey val query: String,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "playback_history",
    indices = [Index(value = ["playedAt"]), Index(value = ["trackId"])],
)
data class PlaybackHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackId: String,
    val playlistKey: String,
    val playedAt: Long = System.currentTimeMillis(),
)
