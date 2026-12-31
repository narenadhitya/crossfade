package com.musiccc.player.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TrackEntity::class,
        FolderPlaylistEntity::class,
        CustomPlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        RecentSearchEntity::class,
        PlaybackHistoryEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class MusicccDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun historyDao(): HistoryDao

    companion object {
        @Volatile
        private var INSTANCE: MusicccDatabase? = null

        fun getInstance(context: Context): MusicccDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MusicccDatabase::class.java,
                    "musiccc.db",
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
            }
        }
    }
}
