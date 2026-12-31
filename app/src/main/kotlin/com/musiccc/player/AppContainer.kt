package com.musiccc.player

import android.content.Context
import com.musiccc.player.data.backup.BackupManager
import com.musiccc.player.data.db.MusicccDatabase
import com.musiccc.player.data.prefs.AppPreferences
import com.musiccc.player.data.repository.MusicRepository
import com.musiccc.player.data.scanner.FileManager
import com.musiccc.player.data.scanner.MusicScanner
import com.musiccc.player.data.tags.TagEditor
import com.musiccc.player.playback.PlayerController

class AppContainer(context: Context) {
    val database: MusicccDatabase = MusicccDatabase.getInstance(context)
    val preferences: AppPreferences = AppPreferences(context)
    val scanner: MusicScanner = MusicScanner(context, database, preferences)
    val fileManager: FileManager = FileManager(context, database)
    val tagEditor: TagEditor = TagEditor(context, database, scanner)
    val backupManager: BackupManager = BackupManager(context, database, preferences)
    val repository: MusicRepository = MusicRepository(database, scanner)
    val playerController: PlayerController = PlayerController(context, preferences)
}
