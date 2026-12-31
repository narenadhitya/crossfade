package com.musiccc.player.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks ORDER BY title COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks")
    suspend fun getAll(): List<TrackEntity>

    @Query("SELECT * FROM tracks WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TrackEntity?

    @Query("SELECT * FROM tracks WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<TrackEntity?>

    @Query("SELECT * FROM tracks WHERE isLiked = 1 ORDER BY likedAt DESC")
    fun observeLiked(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE isLiked = 1 ORDER BY likedAt DESC")
    suspend fun getLiked(): List<TrackEntity>

    @Query("SELECT * FROM tracks WHERE folderPath = :folderPath ORDER BY trackNumber ASC, title COLLATE NOCASE ASC")
    fun observeByFolder(folderPath: String): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE folderPath = :folderPath OR folderPath LIKE :folderPrefix ORDER BY folderPath ASC, trackNumber ASC, title COLLATE NOCASE ASC")
    fun observeByFolderRecursive(folderPath: String, folderPrefix: String): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE playCount > 0 ORDER BY playCount DESC, lastPlayedAt DESC LIMIT :limit")
    fun observeMostPlayed(limit: Int = 20): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT :limit")
    fun observeRecentlyPlayed(limit: Int = 20): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks ORDER BY dateAdded DESC LIMIT :limit")
    fun observeRecentlyAdded(limit: Int = 20): Flow<List<TrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tracks: List<TrackEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(track: TrackEntity)

    @Update
    suspend fun update(track: TrackEntity)

    @Query("UPDATE tracks SET isLiked = :liked, likedAt = :likedAt WHERE id = :trackId")
    suspend fun setLiked(trackId: String, liked: Boolean, likedAt: Long)

    @Query("UPDATE tracks SET playCount = playCount + 1, lastPlayedAt = :playedAt WHERE id = :trackId")
    suspend fun incrementPlayCount(trackId: String, playedAt: Long)

    @Query("UPDATE tracks SET playCount = :playCount, lastPlayedAt = :lastPlayedAt WHERE id = :trackId")
    suspend fun restorePlayStat(trackId: String, playCount: Int, lastPlayedAt: Long)

    @Query("UPDATE tracks SET title = :title, artist = :artist, album = :album, trackNumber = :trackNumber, year = :year, artworkPath = :artworkPath, hasCustomCover = :hasCustomCover, hasTagOverride = 1 WHERE id = :trackId")
    suspend fun updateTags(
        trackId: String,
        title: String,
        artist: String,
        album: String,
        trackNumber: Int,
        year: Int,
        artworkPath: String?,
        hasCustomCover: Boolean,
    )

    @Query("DELETE FROM tracks WHERE id = :trackId")
    suspend fun deleteById(trackId: String)

    @Query("DELETE FROM tracks WHERE id NOT IN (:keepIds)")
    suspend fun deleteNotIn(keepIds: List<String>)

    @Query("DELETE FROM tracks")
    suspend fun deleteAll()
}

@Dao
interface PlaylistDao {
    // Folder playlists
    @Query("SELECT * FROM folder_playlists ORDER BY isPinned DESC, pinOrder ASC, sortOrder ASC, displayName COLLATE NOCASE ASC")
    fun observeFolderPlaylists(): Flow<List<FolderPlaylistEntity>>

    @Query("SELECT * FROM folder_playlists")
    suspend fun getFolderPlaylists(): List<FolderPlaylistEntity>

    @Query("SELECT * FROM folder_playlists WHERE folderPath = :folderPath LIMIT 1")
    suspend fun getFolderPlaylist(folderPath: String): FolderPlaylistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolderPlaylists(items: List<FolderPlaylistEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolderPlaylist(item: FolderPlaylistEntity)

    @Query("UPDATE folder_playlists SET displayName = :displayName WHERE folderPath = :folderPath")
    suspend fun renameFolderPlaylist(folderPath: String, displayName: String)

    @Query("UPDATE folder_playlists SET coverArtPath = :coverPath, hasCustomCover = :custom WHERE folderPath = :folderPath")
    suspend fun updateFolderCover(folderPath: String, coverPath: String?, custom: Boolean)

    @Query("UPDATE folder_playlists SET isPinned = :pinned, pinOrder = :pinOrder WHERE folderPath = :folderPath")
    suspend fun updateFolderPin(folderPath: String, pinned: Boolean, pinOrder: Int)

    @Query("UPDATE folder_playlists SET sortOrder = :sortOrder WHERE folderPath = :folderPath")
    suspend fun updateFolderOrder(folderPath: String, sortOrder: Int)

    @Query("UPDATE folder_playlists SET lastOpenedAt = :timestamp WHERE folderPath = :folderPath")
    suspend fun markFolderOpened(folderPath: String, timestamp: Long)

    @Query("DELETE FROM folder_playlists WHERE folderPath NOT IN (:keepPaths)")
    suspend fun deleteFoldersNotIn(keepPaths: List<String>)

    @Query("DELETE FROM folder_playlists")
    suspend fun deleteAllFolders()

    // Custom playlists
    @Query("SELECT * FROM custom_playlists ORDER BY isPinned DESC, pinOrder ASC, sortOrder ASC, name COLLATE NOCASE ASC")
    fun observeCustomPlaylists(): Flow<List<CustomPlaylistEntity>>

    @Query("SELECT * FROM custom_playlists")
    suspend fun getCustomPlaylists(): List<CustomPlaylistEntity>

    @Query("SELECT * FROM custom_playlists WHERE id = :id LIMIT 1")
    suspend fun getCustomPlaylist(id: String): CustomPlaylistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomPlaylist(item: CustomPlaylistEntity)

    @Query("UPDATE custom_playlists SET name = :name, description = :description WHERE id = :id")
    suspend fun updateCustomPlaylistInfo(id: String, name: String, description: String)

    @Query("UPDATE custom_playlists SET coverArtPath = :coverPath WHERE id = :id")
    suspend fun updateCustomPlaylistCover(id: String, coverPath: String?)

    @Query("UPDATE custom_playlists SET isPinned = :pinned, pinOrder = :pinOrder WHERE id = :id")
    suspend fun updateCustomPlaylistPin(id: String, pinned: Boolean, pinOrder: Int)

    @Query("UPDATE custom_playlists SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun updateCustomPlaylistOrder(id: String, sortOrder: Int)

    @Query("UPDATE custom_playlists SET lastOpenedAt = :timestamp WHERE id = :id")
    suspend fun markCustomPlaylistOpened(id: String, timestamp: Long)

    @Query("DELETE FROM custom_playlists WHERE id = :id")
    suspend fun deleteCustomPlaylist(id: String)

    // Cross references
    @Query("SELECT * FROM playlist_tracks ORDER BY playlistId ASC, position ASC")
    fun observeAllCrossRefs(): Flow<List<PlaylistTrackCrossRef>>

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC")
    suspend fun getCrossRefsForPlaylist(playlistId: String): List<PlaylistTrackCrossRef>

    @Query(
        """
        SELECT t.* FROM tracks t
        INNER JOIN playlist_tracks pt ON t.id = pt.trackId
        WHERE pt.playlistId = :playlistId
        ORDER BY pt.position ASC
        """
    )
    fun observeTracksForCustomPlaylist(playlistId: String): Flow<List<TrackEntity>>

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun getMaxPosition(playlistId: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTrackToPlaylist(ref: PlaylistTrackCrossRef)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clearPlaylistTracks(playlistId: String)

    @Query("DELETE FROM playlist_tracks WHERE trackId = :trackId")
    suspend fun removeTrackFromAllPlaylists(trackId: String)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM recent_searches ORDER BY timestamp DESC LIMIT 12")
    fun observeRecentSearches(): Flow<List<RecentSearchEntity>>

    @Query("SELECT * FROM recent_searches ORDER BY timestamp DESC LIMIT 12")
    suspend fun getRecentSearches(): List<RecentSearchEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearch(entry: RecentSearchEntity)

    @Query("DELETE FROM recent_searches WHERE query = :query")
    suspend fun deleteSearch(query: String)

    @Query("DELETE FROM recent_searches")
    suspend fun clearSearches()

    @Insert
    suspend fun insertPlaybackHistory(entry: PlaybackHistoryEntity)

    @Query("SELECT * FROM playback_history ORDER BY playedAt DESC LIMIT 50")
    fun observeRecentPlayback(): Flow<List<PlaybackHistoryEntity>>
}
