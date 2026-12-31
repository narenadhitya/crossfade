use std::collections::{HashMap, HashSet};
use std::path::Path;
use std::sync::Mutex;
use std::time::{SystemTime, UNIX_EPOCH};

use rusqlite::{params, Connection, OptionalExtension, Row};

use crate::models::{
    BackupSettings, CustomPlaylist, CustomPlaylistPatch, FolderMetaPatch, FolderPlaylist,
    LibrarySnapshot, PlaybackHistoryEntry, SavedPlaybackState, SettingsPatch, Track, UserSettings,
};

const KV_SETTINGS: &str = "settings";
const KV_PLAYBACK_STATE: &str = "playback_state";

pub fn now_ms() -> i64 {
    SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map(|d| d.as_millis() as i64)
        .unwrap_or(0)
}

pub struct Database {
    conn: Mutex<Connection>,
}

impl Database {
    pub fn open(db_path: &Path) -> Result<Self, String> {
        if let Some(parent) = db_path.parent() {
            std::fs::create_dir_all(parent)
                .map_err(|e| format!("Failed to create database directory: {e}"))?;
        }
        let conn = Connection::open(db_path)
            .map_err(|e| format!("Failed to open SQLite database: {e}"))?;
        let db = Self {
            conn: Mutex::new(conn),
        };
        db.init_schema()?;
        Ok(db)
    }

    fn init_schema(&self) -> Result<(), String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        conn.execute_batch(
            "
            PRAGMA journal_mode = WAL;
            PRAGMA synchronous = NORMAL;
            PRAGMA foreign_keys = OFF;

            CREATE TABLE IF NOT EXISTS tracks (
                id TEXT PRIMARY KEY,
                path TEXT NOT NULL,
                file_name TEXT NOT NULL,
                folder_path TEXT NOT NULL,
                title TEXT NOT NULL,
                artist TEXT NOT NULL,
                album TEXT NOT NULL,
                track_number INTEGER NOT NULL DEFAULT 0,
                year INTEGER NOT NULL DEFAULT 0,
                duration_ms INTEGER NOT NULL DEFAULT 0,
                date_added INTEGER NOT NULL DEFAULT 0,
                file_size INTEGER NOT NULL DEFAULT 0,
                mime_type TEXT NOT NULL DEFAULT 'audio/mp4',
                artwork_path TEXT,
                has_custom_cover INTEGER NOT NULL DEFAULT 0,
                has_tag_override INTEGER NOT NULL DEFAULT 0,
                is_liked INTEGER NOT NULL DEFAULT 0,
                liked_at INTEGER NOT NULL DEFAULT 0,
                play_count INTEGER NOT NULL DEFAULT 0,
                last_played_at INTEGER NOT NULL DEFAULT 0
            );

            CREATE INDEX IF NOT EXISTS idx_tracks_folder ON tracks(folder_path);

            CREATE TABLE IF NOT EXISTS folder_playlists (
                folder_path TEXT PRIMARY KEY,
                parent_folder_path TEXT,
                folder_name TEXT NOT NULL,
                display_name TEXT NOT NULL,
                cover_art_path TEXT,
                has_custom_cover INTEGER NOT NULL DEFAULT 0,
                is_pinned INTEGER NOT NULL DEFAULT 0,
                pin_order INTEGER NOT NULL DEFAULT 0,
                sort_order INTEGER NOT NULL DEFAULT 0,
                last_opened_at INTEGER NOT NULL DEFAULT 0,
                date_added INTEGER NOT NULL DEFAULT 0
            );

            CREATE TABLE IF NOT EXISTS custom_playlists (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                cover_art_path TEXT,
                is_pinned INTEGER NOT NULL DEFAULT 0,
                pin_order INTEGER NOT NULL DEFAULT 0,
                sort_order INTEGER NOT NULL DEFAULT 0,
                last_opened_at INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL DEFAULT 0
            );

            CREATE TABLE IF NOT EXISTS playlist_tracks (
                playlist_id TEXT NOT NULL,
                track_id TEXT NOT NULL,
                position INTEGER NOT NULL,
                PRIMARY KEY (playlist_id, track_id)
            );

            CREATE INDEX IF NOT EXISTS idx_playlist_tracks_playlist ON playlist_tracks(playlist_id, position);

            CREATE TABLE IF NOT EXISTS recent_searches (
                query TEXT PRIMARY KEY,
                timestamp INTEGER NOT NULL
            );

            CREATE TABLE IF NOT EXISTS playback_history (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                track_id TEXT NOT NULL,
                playlist_key TEXT NOT NULL DEFAULT '',
                played_at INTEGER NOT NULL
            );

            CREATE INDEX IF NOT EXISTS idx_playback_history_time ON playback_history(played_at DESC);

            CREATE TABLE IF NOT EXISTS kv_store (
                key TEXT PRIMARY KEY,
                value TEXT NOT NULL
            );
            ",
        )
        .map_err(|e| format!("Failed to initialize database schema: {e}"))?;
        Ok(())
    }

    fn row_to_track(row: &Row<'_>) -> rusqlite::Result<Track> {
        Ok(Track {
            id: row.get(0)?,
            path: row.get(1)?,
            file_name: row.get(2)?,
            folder_path: row.get(3)?,
            title: row.get(4)?,
            artist: row.get(5)?,
            album: row.get(6)?,
            track_number: row.get(7)?,
            year: row.get(8)?,
            duration_ms: row.get(9)?,
            date_added: row.get(10)?,
            file_size: row.get(11)?,
            mime_type: row.get(12)?,
            artwork_path: row.get(13)?,
            has_custom_cover: row.get::<_, i64>(14)? != 0,
            has_tag_override: row.get::<_, i64>(15)? != 0,
            is_liked: row.get::<_, i64>(16)? != 0,
            liked_at: row.get(17)?,
            play_count: row.get(18)?,
            last_played_at: row.get(19)?,
        })
    }

    fn row_to_folder(row: &Row<'_>) -> rusqlite::Result<FolderPlaylist> {
        Ok(FolderPlaylist {
            folder_path: row.get(0)?,
            parent_folder_path: row.get(1)?,
            folder_name: row.get(2)?,
            display_name: row.get(3)?,
            cover_art_path: row.get(4)?,
            has_custom_cover: row.get::<_, i64>(5)? != 0,
            is_pinned: row.get::<_, i64>(6)? != 0,
            pin_order: row.get(7)?,
            sort_order: row.get(8)?,
            last_opened_at: row.get(9)?,
            date_added: row.get(10)?,
        })
    }

    fn row_to_custom_playlist_base(row: &Row<'_>) -> rusqlite::Result<CustomPlaylist> {
        Ok(CustomPlaylist {
            id: row.get(0)?,
            name: row.get(1)?,
            description: row.get(2)?,
            cover_art_path: row.get(3)?,
            is_pinned: row.get::<_, i64>(4)? != 0,
            pin_order: row.get(5)?,
            sort_order: row.get(6)?,
            last_opened_at: row.get(7)?,
            created_at: row.get(8)?,
            track_ids: Vec::new(),
        })
    }

    const TRACK_SELECT: &'static str =
        "SELECT id, path, file_name, folder_path, title, artist, album, track_number, year, \
         duration_ms, date_added, file_size, mime_type, artwork_path, has_custom_cover, \
         has_tag_override, is_liked, liked_at, play_count, last_played_at FROM tracks";

    const FOLDER_SELECT: &'static str =
        "SELECT folder_path, parent_folder_path, folder_name, display_name, cover_art_path, \
         has_custom_cover, is_pinned, pin_order, sort_order, last_opened_at, date_added \
         FROM folder_playlists";

    const CUSTOM_PLAYLIST_SELECT: &'static str =
        "SELECT id, name, description, cover_art_path, is_pinned, pin_order, sort_order, \
         last_opened_at, created_at FROM custom_playlists";

    pub fn get_snapshot(&self) -> Result<LibrarySnapshot, String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;

        let tracks = Self::query_tracks(&conn)?;
        let folders = Self::query_folders(&conn)?;
        let custom_playlists = Self::query_custom_playlists(&conn)?;
        let recent_searches = Self::query_recent_searches(&conn)?;
        let recent_history = Self::query_recent_history(&conn, 100)?;
        let settings = Self::read_kv_json::<UserSettings>(&conn, KV_SETTINGS)?.unwrap_or_default();
        let playback_state =
            Self::read_kv_json::<SavedPlaybackState>(&conn, KV_PLAYBACK_STATE)?.unwrap_or_default();

        Ok(LibrarySnapshot {
            tracks,
            folders,
            custom_playlists,
            recent_searches,
            recent_history,
            settings,
            playback_state,
        })
    }

    fn query_tracks(conn: &Connection) -> Result<Vec<Track>, String> {
        let mut stmt = conn
            .prepare(&format!(
                "{} ORDER BY LOWER(title) ASC, LOWER(file_name) ASC",
                Self::TRACK_SELECT
            ))
            .map_err(|e| e.to_string())?;
        let rows = stmt
            .query_map([], Self::row_to_track)
            .map_err(|e| e.to_string())?;
        rows.collect::<Result<Vec<_>, _>>()
            .map_err(|e| e.to_string())
    }

    fn query_folders(conn: &Connection) -> Result<Vec<FolderPlaylist>, String> {
        let mut stmt = conn
            .prepare(&format!(
                "{} ORDER BY is_pinned DESC, pin_order ASC, sort_order ASC, LOWER(display_name) ASC",
                Self::FOLDER_SELECT
            ))
            .map_err(|e| e.to_string())?;
        let rows = stmt
            .query_map([], Self::row_to_folder)
            .map_err(|e| e.to_string())?;
        rows.collect::<Result<Vec<_>, _>>()
            .map_err(|e| e.to_string())
    }

    fn query_custom_playlists(conn: &Connection) -> Result<Vec<CustomPlaylist>, String> {
        let mut stmt = conn
            .prepare(&format!(
                "{} ORDER BY is_pinned DESC, pin_order ASC, sort_order ASC, created_at DESC",
                Self::CUSTOM_PLAYLIST_SELECT
            ))
            .map_err(|e| e.to_string())?;
        let mut playlists = stmt
            .query_map([], Self::row_to_custom_playlist_base)
            .map_err(|e| e.to_string())?
            .collect::<Result<Vec<_>, _>>()
            .map_err(|e| e.to_string())?;

        let mut track_stmt = conn
            .prepare("SELECT playlist_id, track_id FROM playlist_tracks ORDER BY playlist_id, position ASC")
            .map_err(|e| e.to_string())?;
        let mut tracks_map: HashMap<String, Vec<String>> = HashMap::new();
        let pairs = track_stmt
            .query_map([], |r| Ok((r.get::<_, String>(0)?, r.get::<_, String>(1)?)))
            .map_err(|e| e.to_string())?;
        for pair in pairs {
            let (pid, tid) = pair.map_err(|e| e.to_string())?;
            tracks_map.entry(pid).or_default().push(tid);
        }

        for pl in &mut playlists {
            if let Some(ids) = tracks_map.remove(&pl.id) {
                pl.track_ids = ids;
            }
        }
        Ok(playlists)
    }

    fn query_recent_searches(conn: &Connection) -> Result<Vec<String>, String> {
        let mut stmt = conn
            .prepare("SELECT query FROM recent_searches ORDER BY timestamp DESC LIMIT 20")
            .map_err(|e| e.to_string())?;
        let rows = stmt
            .query_map([], |r| r.get::<_, String>(0))
            .map_err(|e| e.to_string())?;
        rows.collect::<Result<Vec<_>, _>>()
            .map_err(|e| e.to_string())
    }

    fn query_recent_history(
        conn: &Connection,
        limit: usize,
    ) -> Result<Vec<PlaybackHistoryEntry>, String> {
        let mut stmt = conn
            .prepare(
                "SELECT id, track_id, playlist_key, played_at FROM playback_history ORDER BY played_at DESC LIMIT ?1",
            )
            .map_err(|e| e.to_string())?;
        let rows = stmt
            .query_map(params![limit as i64], |r| {
                Ok(PlaybackHistoryEntry {
                    id: r.get(0)?,
                    track_id: r.get(1)?,
                    playlist_key: r.get(2)?,
                    played_at: r.get(3)?,
                })
            })
            .map_err(|e| e.to_string())?;
        rows.collect::<Result<Vec<_>, _>>()
            .map_err(|e| e.to_string())
    }

    fn read_kv_json<T: for<'de> serde::Deserialize<'de>>(
        conn: &Connection,
        key: &str,
    ) -> Result<Option<T>, String> {
        let raw: Option<String> = conn
            .query_row(
                "SELECT value FROM kv_store WHERE key = ?1",
                params![key],
                |r| r.get(0),
            )
            .optional()
            .map_err(|e| e.to_string())?;
        match raw {
            Some(s) => serde_json::from_str::<T>(&s)
                .map(Some)
                .map_err(|e| format!("Failed to deserialize kv '{key}': {e}")),
            None => Ok(None),
        }
    }

    fn write_kv_json<T: serde::Serialize>(
        conn: &Connection,
        key: &str,
        val: &T,
    ) -> Result<(), String> {
        let json = serde_json::to_string(val).map_err(|e| e.to_string())?;
        conn.execute(
            "INSERT INTO kv_store (key, value) VALUES (?1, ?2)
             ON CONFLICT(key) DO UPDATE SET value = excluded.value",
            params![key, json],
        )
        .map_err(|e| e.to_string())?;
        Ok(())
    }

    pub fn get_settings(&self) -> Result<UserSettings, String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        Ok(Self::read_kv_json::<UserSettings>(&conn, KV_SETTINGS)?.unwrap_or_default())
    }

    pub fn update_settings(&self, patch: SettingsPatch) -> Result<UserSettings, String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        let mut s = Self::read_kv_json::<UserSettings>(&conn, KV_SETTINGS)?.unwrap_or_default();

        if let Some(v) = patch.parent_folder_path {
            s.parent_folder_path = v;
        }
        if let Some(v) = patch.parent_folder_name {
            s.parent_folder_name = v;
        }
        if let Some(v) = patch.auto_rescan_on_launch {
            s.auto_rescan_on_launch = v;
        }
        if let Some(v) = patch.hide_short_clips {
            s.hide_short_clips = v;
        }
        if let Some(v) = patch.min_duration_sec {
            s.min_duration_sec = v.clamp(0, 600);
        }
        if let Some(v) = patch.crossfade_seconds {
            s.crossfade_seconds = v.clamp(0, 12);
        }
        if let Some(v) = patch.dynamic_tint_enabled {
            s.dynamic_tint_enabled = v;
        }
        if let Some(v) = patch.library_grid_view {
            s.library_grid_view = v;
        }
        if let Some(v) = patch.accent_theme {
            s.accent_theme = v;
        }
        if let Some(v) = patch.close_to_tray {
            s.close_to_tray = v;
        }
        if let Some(v) = patch.volume {
            s.volume = v.clamp(0.0, 1.0);
        }

        Self::write_kv_json(&conn, KV_SETTINGS, &s)?;
        Ok(s)
    }

    pub fn apply_backup_settings(&self, bs: &BackupSettings) -> Result<(), String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        let mut s = Self::read_kv_json::<UserSettings>(&conn, KV_SETTINGS)?.unwrap_or_default();
        s.auto_rescan_on_launch = bs.auto_rescan_on_launch;
        s.hide_short_clips = bs.hide_short_clips;
        s.min_duration_sec = bs.min_duration_sec.clamp(0, 600);
        s.crossfade_seconds = bs.crossfade_seconds.clamp(0, 12);
        s.dynamic_tint_enabled = bs.dynamic_tint_enabled;
        s.library_grid_view = bs.library_grid_view;
        Self::write_kv_json(&conn, KV_SETTINGS, &s)
    }

    pub fn save_playback_state(&self, state: SavedPlaybackState) -> Result<(), String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        Self::write_kv_json(&conn, KV_PLAYBACK_STATE, &state)
    }

    pub fn get_all_tracks(&self) -> Result<Vec<Track>, String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        Self::query_tracks(&conn)
    }

    pub fn get_track(&self, track_id: &str) -> Result<Option<Track>, String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        conn.query_row(
            &format!("{} WHERE id = ?1", Self::TRACK_SELECT),
            params![track_id],
            Self::row_to_track,
        )
        .optional()
        .map_err(|e| e.to_string())
    }

    pub fn get_all_folders(&self) -> Result<Vec<FolderPlaylist>, String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        Self::query_folders(&conn)
    }

    pub fn get_all_custom_playlists(&self) -> Result<Vec<CustomPlaylist>, String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        Self::query_custom_playlists(&conn)
    }

    pub fn get_recent_searches(&self) -> Result<Vec<String>, String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        Self::query_recent_searches(&conn)
    }

    pub fn apply_scan_results(
        &self,
        tracks: &[Track],
        folders: &[FolderPlaylist],
    ) -> Result<(usize, usize), String> {
        let mut conn = self.conn.lock().map_err(|e| e.to_string())?;
        let tx = conn.transaction().map_err(|e| e.to_string())?;

        let existing_ids: HashSet<String> = {
            let mut stmt = tx
                .prepare("SELECT id FROM tracks")
                .map_err(|e| e.to_string())?;
            let rows = stmt
                .query_map([], |r| r.get::<_, String>(0))
                .map_err(|e| e.to_string())?;
            rows.collect::<Result<HashSet<_>, _>>()
                .map_err(|e| e.to_string())?
        };

        let incoming_ids: HashSet<String> = tracks.iter().map(|t| t.id.clone()).collect();
        let added_count = incoming_ids.difference(&existing_ids).count();
        let removed_ids: Vec<String> = existing_ids.difference(&incoming_ids).cloned().collect();
        let removed_count = removed_ids.len();

        for rid in &removed_ids {
            tx.execute("DELETE FROM tracks WHERE id = ?1", params![rid])
                .map_err(|e| e.to_string())?;
            tx.execute("DELETE FROM playlist_tracks WHERE track_id = ?1", params![rid])
                .map_err(|e| e.to_string())?;
        }

        {
            let mut stmt = tx
                .prepare(
                    "INSERT INTO tracks (
                        id, path, file_name, folder_path, title, artist, album,
                        track_number, year, duration_ms, date_added, file_size,
                        mime_type, artwork_path, has_custom_cover, has_tag_override,
                        is_liked, liked_at, play_count, last_played_at
                    ) VALUES (
                        ?1, ?2, ?3, ?4, ?5, ?6, ?7,
                        ?8, ?9, ?10, ?11, ?12,
                        ?13, ?14, ?15, ?16,
                        ?17, ?18, ?19, ?20
                    )
                    ON CONFLICT(id) DO UPDATE SET
                        path = excluded.path,
                        file_name = excluded.file_name,
                        folder_path = excluded.folder_path,
                        title = excluded.title,
                        artist = excluded.artist,
                        album = excluded.album,
                        track_number = excluded.track_number,
                        year = excluded.year,
                        duration_ms = excluded.duration_ms,
                        file_size = excluded.file_size,
                        mime_type = excluded.mime_type,
                        artwork_path = excluded.artwork_path,
                        has_custom_cover = excluded.has_custom_cover,
                        has_tag_override = excluded.has_tag_override",
                )
                .map_err(|e| e.to_string())?;

            for t in tracks {
                stmt.execute(params![
                    t.id,
                    t.path,
                    t.file_name,
                    t.folder_path,
                    t.title,
                    t.artist,
                    t.album,
                    t.track_number,
                    t.year,
                    t.duration_ms,
                    t.date_added,
                    t.file_size,
                    t.mime_type,
                    t.artwork_path,
                    t.has_custom_cover as i64,
                    t.has_tag_override as i64,
                    t.is_liked as i64,
                    t.liked_at,
                    t.play_count,
                    t.last_played_at,
                ])
                .map_err(|e| e.to_string())?;
            }
        }

        let existing_folders: HashSet<String> = {
            let mut stmt = tx
                .prepare("SELECT folder_path FROM folder_playlists")
                .map_err(|e| e.to_string())?;
            let rows = stmt
                .query_map([], |r| r.get::<_, String>(0))
                .map_err(|e| e.to_string())?;
            rows.collect::<Result<HashSet<_>, _>>()
                .map_err(|e| e.to_string())?
        };
        let incoming_folders: HashSet<String> =
            folders.iter().map(|f| f.folder_path.clone()).collect();
        for rf in existing_folders.difference(&incoming_folders) {
            tx.execute(
                "DELETE FROM folder_playlists WHERE folder_path = ?1",
                params![rf],
            )
            .map_err(|e| e.to_string())?;
        }

        {
            let mut stmt = tx
                .prepare(
                    "INSERT INTO folder_playlists (
                        folder_path, parent_folder_path, folder_name, display_name,
                        cover_art_path, has_custom_cover, is_pinned, pin_order,
                        sort_order, last_opened_at, date_added
                    ) VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11)
                    ON CONFLICT(folder_path) DO UPDATE SET
                        parent_folder_path = excluded.parent_folder_path,
                        folder_name = excluded.folder_name,
                        display_name = excluded.display_name,
                        cover_art_path = excluded.cover_art_path,
                        has_custom_cover = excluded.has_custom_cover",
                )
                .map_err(|e| e.to_string())?;

            for f in folders {
                stmt.execute(params![
                    f.folder_path,
                    f.parent_folder_path,
                    f.folder_name,
                    f.display_name,
                    f.cover_art_path,
                    f.has_custom_cover as i64,
                    f.is_pinned as i64,
                    f.pin_order,
                    f.sort_order,
                    f.last_opened_at,
                    f.date_added,
                ])
                .map_err(|e| e.to_string())?;
            }
        }

        tx.commit().map_err(|e| e.to_string())?;
        Ok((added_count, removed_count))
    }

    pub fn toggle_like(&self, track_id: &str) -> Result<Track, String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        let current: bool = conn
            .query_row(
                "SELECT is_liked FROM tracks WHERE id = ?1",
                params![track_id],
                |r| Ok(r.get::<_, i64>(0)? != 0),
            )
            .optional()
            .map_err(|e| e.to_string())?
            .ok_or_else(|| format!("Track not found: {track_id}"))?;

        let new_liked = !current;
        let liked_at = if new_liked { now_ms() } else { 0 };
        conn.execute(
            "UPDATE tracks SET is_liked = ?1, liked_at = ?2 WHERE id = ?3",
            params![new_liked as i64, liked_at, track_id],
        )
        .map_err(|e| e.to_string())?;

        conn.query_row(
            &format!("{} WHERE id = ?1", Self::TRACK_SELECT),
            params![track_id],
            Self::row_to_track,
        )
        .map_err(|e| e.to_string())
    }

    pub fn set_liked(&self, track_id: &str, is_liked: bool, liked_at: i64) -> Result<(), String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        conn.execute(
            "UPDATE tracks SET is_liked = ?1, liked_at = ?2 WHERE id = ?3",
            params![is_liked as i64, liked_at, track_id],
        )
        .map_err(|e| e.to_string())?;
        Ok(())
    }

    pub fn restore_play_stat(
        &self,
        track_id: &str,
        play_count: i32,
        last_played_at: i64,
    ) -> Result<(), String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        conn.execute(
            "UPDATE tracks SET play_count = ?1, last_played_at = ?2 WHERE id = ?3",
            params![play_count, last_played_at, track_id],
        )
        .map_err(|e| e.to_string())?;
        Ok(())
    }

    pub fn record_play(&self, track_id: &str, playlist_key: &str) -> Result<Track, String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        let now = now_ms();
        let changed = conn
            .execute(
                "UPDATE tracks SET play_count = play_count + 1, last_played_at = ?1 WHERE id = ?2",
                params![now, track_id],
            )
            .map_err(|e| e.to_string())?;
        if changed == 0 {
            return Err(format!("Track not found: {track_id}"));
        }

        conn.execute(
            "INSERT INTO playback_history (track_id, playlist_key, played_at) VALUES (?1, ?2, ?3)",
            params![track_id, playlist_key, now],
        )
        .map_err(|e| e.to_string())?;

        conn.execute(
            "DELETE FROM playback_history WHERE id NOT IN (SELECT id FROM playback_history ORDER BY played_at DESC LIMIT 500)",
            [],
        )
        .map_err(|e| e.to_string())?;

        conn.query_row(
            &format!("{} WHERE id = ?1", Self::TRACK_SELECT),
            params![track_id],
            Self::row_to_track,
        )
        .map_err(|e| e.to_string())
    }

    pub fn update_track_tags_in_db(
        &self,
        track_id: &str,
        title: &str,
        artist: &str,
        album: &str,
        track_number: i32,
        year: i32,
        artwork_path: Option<&str>,
        cover_changed: bool,
    ) -> Result<Track, String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        if cover_changed {
            conn.execute(
                "UPDATE tracks SET title = ?1, artist = ?2, album = ?3, track_number = ?4, year = ?5,
                 artwork_path = ?6, has_custom_cover = 1, has_tag_override = 1 WHERE id = ?7",
                params![
                    title,
                    artist,
                    album,
                    track_number,
                    year,
                    artwork_path,
                    track_id
                ],
            )
            .map_err(|e| e.to_string())?;
        } else {
            conn.execute(
                "UPDATE tracks SET title = ?1, artist = ?2, album = ?3, track_number = ?4, year = ?5,
                 has_tag_override = 1 WHERE id = ?6",
                params![title, artist, album, track_number, year, track_id],
            )
            .map_err(|e| e.to_string())?;
        }
        conn.query_row(
            &format!("{} WHERE id = ?1", Self::TRACK_SELECT),
            params![track_id],
            Self::row_to_track,
        )
        .map_err(|e| e.to_string())
    }

    pub fn delete_track(&self, track_id: &str) -> Result<(), String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        conn.execute("DELETE FROM tracks WHERE id = ?1", params![track_id])
            .map_err(|e| e.to_string())?;
        conn.execute(
            "DELETE FROM playlist_tracks WHERE track_id = ?1",
            params![track_id],
        )
        .map_err(|e| e.to_string())?;
        conn.execute(
            "DELETE FROM playback_history WHERE track_id = ?1",
            params![track_id],
        )
        .map_err(|e| e.to_string())?;
        Ok(())
    }

    pub fn create_custom_playlist(
        &self,
        name: &str,
        description: &str,
    ) -> Result<CustomPlaylist, String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        let id = uuid::Uuid::new_v4().to_string();
        let now = now_ms();
        let next_sort: i32 = conn
            .query_row(
                "SELECT COALESCE(MAX(sort_order), -1) + 1 FROM custom_playlists",
                [],
                |r| r.get(0),
            )
            .unwrap_or(0);

        conn.execute(
            "INSERT INTO custom_playlists (id, name, description, cover_art_path, is_pinned, pin_order, sort_order, last_opened_at, created_at)
             VALUES (?1, ?2, ?3, NULL, 0, 0, ?4, 0, ?5)",
            params![id, name.trim(), description.trim(), next_sort, now],
        )
        .map_err(|e| e.to_string())?;

        Ok(CustomPlaylist {
            id,
            name: name.trim().to_string(),
            description: description.trim().to_string(),
            cover_art_path: None,
            is_pinned: false,
            pin_order: 0,
            sort_order: next_sort,
            last_opened_at: 0,
            created_at: now,
            track_ids: Vec::new(),
        })
    }

    pub fn update_custom_playlist(
        &self,
        id: &str,
        patch: CustomPlaylistPatch,
    ) -> Result<CustomPlaylist, String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        let mut pl = conn
            .query_row(
                &format!("{} WHERE id = ?1", Self::CUSTOM_PLAYLIST_SELECT),
                params![id],
                Self::row_to_custom_playlist_base,
            )
            .optional()
            .map_err(|e| e.to_string())?
            .ok_or_else(|| format!("Playlist not found: {id}"))?;

        if let Some(name) = patch.name {
            pl.name = name;
        }
        if let Some(desc) = patch.description {
            pl.description = desc;
        }
        if let Some(pinned) = patch.is_pinned {
            pl.is_pinned = pinned;
        }
        if let Some(pin_order) = patch.pin_order {
            pl.pin_order = pin_order;
        }
        if let Some(sort_order) = patch.sort_order {
            pl.sort_order = sort_order;
        }
        if let Some(last_opened_at) = patch.last_opened_at {
            pl.last_opened_at = last_opened_at;
        }

        conn.execute(
            "UPDATE custom_playlists SET name = ?1, description = ?2, is_pinned = ?3,
             pin_order = ?4, sort_order = ?5, last_opened_at = ?6 WHERE id = ?7",
            params![
                pl.name,
                pl.description,
                pl.is_pinned as i64,
                pl.pin_order,
                pl.sort_order,
                pl.last_opened_at,
                pl.id
            ],
        )
        .map_err(|e| e.to_string())?;

        pl.track_ids = Self::get_playlist_track_ids_conn(&conn, &pl.id)?;
        Ok(pl)
    }

    pub fn upsert_custom_playlist_from_backup(
        &self,
        pl: &CustomPlaylist,
    ) -> Result<(), String> {
        let mut conn = self.conn.lock().map_err(|e| e.to_string())?;
        let tx = conn.transaction().map_err(|e| e.to_string())?;
        tx.execute(
            "INSERT INTO custom_playlists (id, name, description, cover_art_path, is_pinned, pin_order, sort_order, last_opened_at, created_at)
             VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9)
             ON CONFLICT(id) DO UPDATE SET
                name = excluded.name,
                description = excluded.description,
                is_pinned = excluded.is_pinned,
                pin_order = excluded.pin_order,
                sort_order = excluded.sort_order,
                last_opened_at = excluded.last_opened_at,
                created_at = excluded.created_at",
            params![
                pl.id,
                pl.name,
                pl.description,
                pl.cover_art_path,
                pl.is_pinned as i64,
                pl.pin_order,
                pl.sort_order,
                pl.last_opened_at,
                pl.created_at,
            ],
        )
        .map_err(|e| e.to_string())?;

        tx.execute(
            "DELETE FROM playlist_tracks WHERE playlist_id = ?1",
            params![pl.id],
        )
        .map_err(|e| e.to_string())?;

        for (idx, tid) in pl.track_ids.iter().enumerate() {
            tx.execute(
                "INSERT OR IGNORE INTO playlist_tracks (playlist_id, track_id, position) VALUES (?1, ?2, ?3)",
                params![pl.id, tid, idx as i64],
            )
            .map_err(|e| e.to_string())?;
        }

        tx.commit().map_err(|e| e.to_string())?;
        Ok(())
    }

    pub fn set_custom_playlist_cover(
        &self,
        id: &str,
        cover_path: Option<&str>,
    ) -> Result<CustomPlaylist, String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        let changed = conn
            .execute(
                "UPDATE custom_playlists SET cover_art_path = ?1 WHERE id = ?2",
                params![cover_path, id],
            )
            .map_err(|e| e.to_string())?;
        if changed == 0 {
            return Err(format!("Playlist not found: {id}"));
        }
        let mut pl = conn
            .query_row(
                &format!("{} WHERE id = ?1", Self::CUSTOM_PLAYLIST_SELECT),
                params![id],
                Self::row_to_custom_playlist_base,
            )
            .map_err(|e| e.to_string())?;
        pl.track_ids = Self::get_playlist_track_ids_conn(&conn, id)?;
        Ok(pl)
    }

    pub fn delete_custom_playlist(&self, id: &str) -> Result<(), String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        conn.execute(
            "DELETE FROM playlist_tracks WHERE playlist_id = ?1",
            params![id],
        )
        .map_err(|e| e.to_string())?;
        conn.execute("DELETE FROM custom_playlists WHERE id = ?1", params![id])
            .map_err(|e| e.to_string())?;
        Ok(())
    }

    fn get_playlist_track_ids_conn(
        conn: &Connection,
        playlist_id: &str,
    ) -> Result<Vec<String>, String> {
        let mut stmt = conn
            .prepare(
                "SELECT track_id FROM playlist_tracks WHERE playlist_id = ?1 ORDER BY position ASC",
            )
            .map_err(|e| e.to_string())?;
        let rows = stmt
            .query_map(params![playlist_id], |r| r.get::<_, String>(0))
            .map_err(|e| e.to_string())?;
        rows.collect::<Result<Vec<_>, _>>()
            .map_err(|e| e.to_string())
    }

    pub fn add_track_to_playlist(&self, playlist_id: &str, track_id: &str) -> Result<Vec<String>, String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        let next_pos: i64 = conn
            .query_row(
                "SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_tracks WHERE playlist_id = ?1",
                params![playlist_id],
                |r| r.get(0),
            )
            .unwrap_or(0);
        conn.execute(
            "INSERT OR IGNORE INTO playlist_tracks (playlist_id, track_id, position) VALUES (?1, ?2, ?3)",
            params![playlist_id, track_id, next_pos],
        )
        .map_err(|e| e.to_string())?;
        Self::get_playlist_track_ids_conn(&conn, playlist_id)
    }

    pub fn remove_track_from_playlist(
        &self,
        playlist_id: &str,
        track_id: &str,
    ) -> Result<Vec<String>, String> {
        let mut conn = self.conn.lock().map_err(|e| e.to_string())?;
        let tx = conn.transaction().map_err(|e| e.to_string())?;
        tx.execute(
            "DELETE FROM playlist_tracks WHERE playlist_id = ?1 AND track_id = ?2",
            params![playlist_id, track_id],
        )
        .map_err(|e| e.to_string())?;
        let remaining = Self::get_playlist_track_ids_conn(&tx, playlist_id)?;
        for (idx, tid) in remaining.iter().enumerate() {
            tx.execute(
                "UPDATE playlist_tracks SET position = ?1 WHERE playlist_id = ?2 AND track_id = ?3",
                params![idx as i64, playlist_id, tid],
            )
            .map_err(|e| e.to_string())?;
        }
        tx.commit().map_err(|e| e.to_string())?;
        Ok(remaining)
    }

    pub fn reorder_playlist_tracks(
        &self,
        playlist_id: &str,
        ordered_track_ids: &[String],
    ) -> Result<Vec<String>, String> {
        let mut conn = self.conn.lock().map_err(|e| e.to_string())?;
        let tx = conn.transaction().map_err(|e| e.to_string())?;
        tx.execute(
            "DELETE FROM playlist_tracks WHERE playlist_id = ?1",
            params![playlist_id],
        )
        .map_err(|e| e.to_string())?;
        for (idx, tid) in ordered_track_ids.iter().enumerate() {
            tx.execute(
                "INSERT OR IGNORE INTO playlist_tracks (playlist_id, track_id, position) VALUES (?1, ?2, ?3)",
                params![playlist_id, tid, idx as i64],
            )
            .map_err(|e| e.to_string())?;
        }
        let result = Self::get_playlist_track_ids_conn(&tx, playlist_id)?;
        tx.commit().map_err(|e| e.to_string())?;
        Ok(result)
    }

    pub fn update_folder_meta(
        &self,
        folder_path: &str,
        patch: FolderMetaPatch,
    ) -> Result<FolderPlaylist, String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        let mut f = conn
            .query_row(
                &format!("{} WHERE folder_path = ?1", Self::FOLDER_SELECT),
                params![folder_path],
                Self::row_to_folder,
            )
            .optional()
            .map_err(|e| e.to_string())?
            .ok_or_else(|| format!("Folder not found: {folder_path}"))?;

        if let Some(name) = patch.display_name {
            f.display_name = name;
        }
        if let Some(pinned) = patch.is_pinned {
            f.is_pinned = pinned;
        }
        if let Some(pin_order) = patch.pin_order {
            f.pin_order = pin_order;
        }
        if let Some(sort_order) = patch.sort_order {
            f.sort_order = sort_order;
        }
        if let Some(last_opened_at) = patch.last_opened_at {
            f.last_opened_at = last_opened_at;
        }

        conn.execute(
            "UPDATE folder_playlists SET display_name = ?1, is_pinned = ?2, pin_order = ?3,
             sort_order = ?4, last_opened_at = ?5 WHERE folder_path = ?6",
            params![
                f.display_name,
                f.is_pinned as i64,
                f.pin_order,
                f.sort_order,
                f.last_opened_at,
                f.folder_path
            ],
        )
        .map_err(|e| e.to_string())?;

        Ok(f)
    }

    pub fn apply_backup_folder_meta(
        &self,
        folder_path: &str,
        display_name: &str,
        is_pinned: bool,
        pin_order: i32,
        sort_order: i32,
        last_opened_at: i64,
    ) -> Result<(), String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        conn.execute(
            "UPDATE folder_playlists SET display_name = ?1, is_pinned = ?2, pin_order = ?3,
             sort_order = ?4, last_opened_at = ?5 WHERE folder_path = ?6",
            params![
                display_name,
                is_pinned as i64,
                pin_order,
                sort_order,
                last_opened_at,
                folder_path
            ],
        )
        .map_err(|e| e.to_string())?;
        Ok(())
    }

    pub fn set_folder_cover(
        &self,
        folder_path: &str,
        cover_path: Option<&str>,
        has_custom_cover: bool,
    ) -> Result<FolderPlaylist, String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        let changed = conn
            .execute(
                "UPDATE folder_playlists SET cover_art_path = ?1, has_custom_cover = ?2 WHERE folder_path = ?3",
                params![cover_path, has_custom_cover as i64, folder_path],
            )
            .map_err(|e| e.to_string())?;
        if changed == 0 {
            return Err(format!("Folder not found: {folder_path}"));
        }
        conn.query_row(
            &format!("{} WHERE folder_path = ?1", Self::FOLDER_SELECT),
            params![folder_path],
            Self::row_to_folder,
        )
        .map_err(|e| e.to_string())
    }

    pub fn add_recent_search(&self, query: &str) -> Result<Vec<String>, String> {
        self.add_recent_search_at(query, now_ms())
    }

    pub fn add_recent_search_at(&self, query: &str, timestamp: i64) -> Result<Vec<String>, String> {
        let trimmed = query.trim();
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        if !trimmed.is_empty() {
            conn.execute(
                "INSERT INTO recent_searches (query, timestamp) VALUES (?1, ?2)
                 ON CONFLICT(query) DO UPDATE SET timestamp = excluded.timestamp",
                params![trimmed, timestamp],
            )
            .map_err(|e| e.to_string())?;
            conn.execute(
                "DELETE FROM recent_searches WHERE query NOT IN (SELECT query FROM recent_searches ORDER BY timestamp DESC LIMIT 20)",
                [],
            )
            .map_err(|e| e.to_string())?;
        }
        Self::query_recent_searches(&conn)
    }

    pub fn remove_recent_search(&self, query: &str) -> Result<Vec<String>, String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        conn.execute("DELETE FROM recent_searches WHERE query = ?1", params![query])
            .map_err(|e| e.to_string())?;
        Self::query_recent_searches(&conn)
    }

    pub fn clear_recent_searches(&self) -> Result<(), String> {
        let conn = self.conn.lock().map_err(|e| e.to_string())?;
        conn.execute("DELETE FROM recent_searches", [])
            .map_err(|e| e.to_string())?;
        Ok(())
    }
}
