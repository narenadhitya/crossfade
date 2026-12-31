package com.musiccc.player.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.musiccc.player.data.model.BackupSettings
import com.musiccc.player.data.model.RepeatModeState
import com.musiccc.player.data.model.SavedQueueItem
import com.musiccc.player.ui.theme.AccentTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "musiccc_prefs")

data class UserSettings(
    val parentFolderUri: String? = null,
    val parentFolderName: String? = null,
    val autoRescanOnLaunch: Boolean = true,
    val hideShortClips: Boolean = true,
    val minDurationSec: Int = 30,
    val crossfadeSeconds: Int = 0,
    val dynamicTintEnabled: Boolean = true,
    val libraryGridView: Boolean = false,
    val accentTheme: AccentTheme = AccentTheme.GREEN,
)

data class SavedPlaybackState(
    val queue: List<SavedQueueItem> = emptyList(),
    val currentIndex: Int = 0,
    val positionMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.OFF,
    val playlistContextKey: String = "",
    val playlistContextName: String = "",
)

class AppPreferences(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val PARENT_FOLDER_URI = stringPreferencesKey("parent_folder_uri")
        val PARENT_FOLDER_NAME = stringPreferencesKey("parent_folder_name")
        val AUTO_RESCAN = booleanPreferencesKey("auto_rescan_on_launch")
        val HIDE_SHORT_CLIPS = booleanPreferencesKey("hide_short_clips")
        val MIN_DURATION_SEC = intPreferencesKey("min_duration_sec")
        val CROSSFADE_SECONDS = intPreferencesKey("crossfade_seconds")
        val DYNAMIC_TINT = booleanPreferencesKey("dynamic_tint_enabled")
        val LIBRARY_GRID_VIEW = booleanPreferencesKey("library_grid_view")
        val ACCENT_THEME = stringPreferencesKey("accent_theme")

        val SAVED_QUEUE = stringPreferencesKey("saved_queue_json")
        val SAVED_INDEX = intPreferencesKey("saved_queue_index")
        val SAVED_POSITION_MS = longPreferencesKey("saved_position_ms")
        val SAVED_SHUFFLE = booleanPreferencesKey("saved_shuffle")
        val SAVED_REPEAT = stringPreferencesKey("saved_repeat")
        val SAVED_CONTEXT_KEY = stringPreferencesKey("saved_context_key")
        val SAVED_CONTEXT_NAME = stringPreferencesKey("saved_context_name")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            parentFolderUri = prefs[Keys.PARENT_FOLDER_URI],
            parentFolderName = prefs[Keys.PARENT_FOLDER_NAME],
            autoRescanOnLaunch = prefs[Keys.AUTO_RESCAN] ?: true,
            hideShortClips = prefs[Keys.HIDE_SHORT_CLIPS] ?: true,
            minDurationSec = prefs[Keys.MIN_DURATION_SEC] ?: 30,
            crossfadeSeconds = prefs[Keys.CROSSFADE_SECONDS] ?: 0,
            dynamicTintEnabled = prefs[Keys.DYNAMIC_TINT] ?: true,
            libraryGridView = prefs[Keys.LIBRARY_GRID_VIEW] ?: false,
            accentTheme = AccentTheme.fromId(prefs[Keys.ACCENT_THEME]),
        )
    }

    suspend fun getSettings(): UserSettings = settings.first()

    suspend fun setParentFolder(uri: String?, name: String?) {
        context.dataStore.edit { prefs ->
            if (uri == null) prefs.remove(Keys.PARENT_FOLDER_URI) else prefs[Keys.PARENT_FOLDER_URI] = uri
            if (name == null) prefs.remove(Keys.PARENT_FOLDER_NAME) else prefs[Keys.PARENT_FOLDER_NAME] = name
        }
    }

    suspend fun setAutoRescanOnLaunch(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_RESCAN] = enabled }
    }

    suspend fun setHideShortClips(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_SHORT_CLIPS] = enabled }
    }

    suspend fun setMinDurationSec(sec: Int) {
        context.dataStore.edit { it[Keys.MIN_DURATION_SEC] = sec.coerceIn(0, 180) }
    }

    suspend fun setCrossfadeSeconds(sec: Int) {
        context.dataStore.edit { it[Keys.CROSSFADE_SECONDS] = sec.coerceIn(0, 12) }
    }

    suspend fun setDynamicTintEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_TINT] = enabled }
    }

    suspend fun setLibraryGridView(grid: Boolean) {
        context.dataStore.edit { it[Keys.LIBRARY_GRID_VIEW] = grid }
    }

    suspend fun setAccentTheme(theme: AccentTheme) {
        context.dataStore.edit { it[Keys.ACCENT_THEME] = theme.id }
    }

    suspend fun applyBackupSettings(s: BackupSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_RESCAN] = s.autoRescanOnLaunch
            prefs[Keys.HIDE_SHORT_CLIPS] = s.hideShortClips
            prefs[Keys.MIN_DURATION_SEC] = s.minDurationSec.coerceIn(0, 180)
            prefs[Keys.CROSSFADE_SECONDS] = s.crossfadeSeconds.coerceIn(0, 12)
            prefs[Keys.DYNAMIC_TINT] = s.dynamicTintEnabled
            prefs[Keys.LIBRARY_GRID_VIEW] = s.libraryGridView
        }
    }

    suspend fun savePlaybackState(state: SavedPlaybackState) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SAVED_QUEUE] = json.encodeToString(state.queue)
            prefs[Keys.SAVED_INDEX] = state.currentIndex
            prefs[Keys.SAVED_POSITION_MS] = state.positionMs
            prefs[Keys.SAVED_SHUFFLE] = state.shuffleEnabled
            prefs[Keys.SAVED_REPEAT] = state.repeatMode.name
            prefs[Keys.SAVED_CONTEXT_KEY] = state.playlistContextKey
            prefs[Keys.SAVED_CONTEXT_NAME] = state.playlistContextName
        }
    }

    suspend fun getSavedPlaybackState(): SavedPlaybackState {
        val prefs = context.dataStore.data.first()
        val queueJson = prefs[Keys.SAVED_QUEUE]
        val queue = if (queueJson.isNullOrBlank()) {
            emptyList()
        } else {
            runCatching { json.decodeFromString<List<SavedQueueItem>>(queueJson) }.getOrDefault(emptyList())
        }
        val repeat = prefs[Keys.SAVED_REPEAT]?.let { name ->
            runCatching { RepeatModeState.valueOf(name) }.getOrNull()
        } ?: RepeatModeState.OFF
        return SavedPlaybackState(
            queue = queue,
            currentIndex = prefs[Keys.SAVED_INDEX] ?: 0,
            positionMs = prefs[Keys.SAVED_POSITION_MS] ?: 0L,
            shuffleEnabled = prefs[Keys.SAVED_SHUFFLE] ?: false,
            repeatMode = repeat,
            playlistContextKey = prefs[Keys.SAVED_CONTEXT_KEY] ?: "",
            playlistContextName = prefs[Keys.SAVED_CONTEXT_NAME] ?: "",
        )
    }
}
