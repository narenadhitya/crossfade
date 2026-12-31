use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct Track {
    pub id: String,
    pub path: String,
    pub file_name: String,
    pub folder_path: String,
    pub title: String,
    pub artist: String,
    pub album: String,
    pub track_number: i32,
    pub year: i32,
    pub duration_ms: i64,
    pub date_added: i64,
    pub file_size: i64,
    pub mime_type: String,
    pub artwork_path: Option<String>,
    pub has_custom_cover: bool,
    pub has_tag_override: bool,
    pub is_liked: bool,
    pub liked_at: i64,
    pub play_count: i32,
    pub last_played_at: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct FolderPlaylist {
    pub folder_path: String,
    pub parent_folder_path: Option<String>,
    pub folder_name: String,
    pub display_name: String,
    pub cover_art_path: Option<String>,
    pub has_custom_cover: bool,
    pub is_pinned: bool,
    pub pin_order: i32,
    pub sort_order: i32,
    pub last_opened_at: i64,
    pub date_added: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct CustomPlaylist {
    pub id: String,
    pub name: String,
    pub description: String,
    pub cover_art_path: Option<String>,
    pub is_pinned: bool,
    pub pin_order: i32,
    pub sort_order: i32,
    pub last_opened_at: i64,
    pub created_at: i64,
    pub track_ids: Vec<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct PlaybackHistoryEntry {
    pub id: i64,
    pub track_id: String,
    pub playlist_key: String,
    pub played_at: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase", default)]
pub struct UserSettings {
    pub parent_folder_path: Option<String>,
    pub parent_folder_name: Option<String>,
    pub auto_rescan_on_launch: bool,
    pub hide_short_clips: bool,
    pub min_duration_sec: i32,
    pub crossfade_seconds: i32,
    pub dynamic_tint_enabled: bool,
    pub library_grid_view: bool,
    pub accent_theme: String,
    pub close_to_tray: bool,
    pub volume: f64,
}

impl Default for UserSettings {
    fn default() -> Self {
        Self {
            parent_folder_path: None,
            parent_folder_name: None,
            auto_rescan_on_launch: true,
            hide_short_clips: true,
            min_duration_sec: 15,
            crossfade_seconds: 0,
            dynamic_tint_enabled: true,
            library_grid_view: false,
            accent_theme: "emerald".to_string(),
            close_to_tray: true,
            volume: 0.85,
        }
    }
}

fn deserialize_double_option<'de, T, D>(deserializer: D) -> Result<Option<Option<T>>, D::Error>
where
    T: Deserialize<'de>,
    D: serde::Deserializer<'de>,
{
    Option::<T>::deserialize(deserializer).map(Some)
}

#[derive(Debug, Clone, Default, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct SettingsPatch {
    #[serde(default, deserialize_with = "deserialize_double_option")]
    pub parent_folder_path: Option<Option<String>>,
    #[serde(default, deserialize_with = "deserialize_double_option")]
    pub parent_folder_name: Option<Option<String>>,
    pub auto_rescan_on_launch: Option<bool>,
    pub hide_short_clips: Option<bool>,
    pub min_duration_sec: Option<i32>,
    pub crossfade_seconds: Option<i32>,
    pub dynamic_tint_enabled: Option<bool>,
    pub library_grid_view: Option<bool>,
    pub accent_theme: Option<String>,
    pub close_to_tray: Option<bool>,
    pub volume: Option<f64>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase", default)]
pub struct SavedPlaybackState {
    pub queue_ids: Vec<String>,
    pub current_index: i32,
    pub position_ms: i64,
    pub shuffle_enabled: bool,
    pub repeat_mode: String,
    pub playlist_context_key: String,
    pub playlist_context_name: String,
}

impl Default for SavedPlaybackState {
    fn default() -> Self {
        Self {
            queue_ids: Vec::new(),
            current_index: -1,
            position_ms: 0,
            shuffle_enabled: false,
            repeat_mode: "OFF".to_string(),
            playlist_context_key: String::new(),
            playlist_context_name: String::new(),
        }
    }
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct LibrarySnapshot {
    pub tracks: Vec<Track>,
    pub folders: Vec<FolderPlaylist>,
    pub custom_playlists: Vec<CustomPlaylist>,
    pub recent_searches: Vec<String>,
    pub recent_history: Vec<PlaybackHistoryEntry>,
    pub settings: UserSettings,
    pub playback_state: SavedPlaybackState,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct ScanProgress {
    pub is_scanning: bool,
    pub scanned_count: usize,
    pub status_text: String,
    pub last_scan_error: Option<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct ScanResult {
    pub scanned_count: usize,
    pub added_count: usize,
    pub removed_count: usize,
    pub error: Option<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct TagEditInput {
    pub track_id: String,
    pub title: String,
    pub artist: String,
    pub album: String,
    pub track_number: i32,
    pub year: i32,
    pub new_cover_path: Option<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct CustomPlaylistPatch {
    pub name: Option<String>,
    pub description: Option<String>,
    pub is_pinned: Option<bool>,
    pub pin_order: Option<i32>,
    pub sort_order: Option<i32>,
    pub last_opened_at: Option<i64>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct FolderMetaPatch {
    pub display_name: Option<String>,
    pub is_pinned: Option<bool>,
    pub pin_order: Option<i32>,
    pub sort_order: Option<i32>,
    pub last_opened_at: Option<i64>,
}

// =========================================================================
// Backup structs matching Android BackupManager.kt (v1) field-for-field
// =========================================================================

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct BackupPayload {
    pub version: i32,
    pub exported_at: i64,
    #[serde(default)]
    pub settings: BackupSettings,
    #[serde(default)]
    pub liked_tracks: Vec<BackupLikedTrack>,
    #[serde(default)]
    pub play_stats: Vec<BackupPlayStat>,
    #[serde(default)]
    pub folder_metadata: Vec<BackupFolderMeta>,
    #[serde(default)]
    pub custom_playlists: Vec<BackupCustomPlaylist>,
    #[serde(default)]
    pub recent_searches: Vec<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase", default)]
pub struct BackupSettings {
    pub auto_rescan_on_launch: bool,
    pub hide_short_clips: bool,
    pub min_duration_sec: i32,
    pub crossfade_seconds: i32,
    pub dynamic_tint_enabled: bool,
    pub library_grid_view: bool,
}

impl Default for BackupSettings {
    fn default() -> Self {
        Self {
            auto_rescan_on_launch: true,
            hide_short_clips: true,
            min_duration_sec: 15,
            crossfade_seconds: 0,
            dynamic_tint_enabled: true,
            library_grid_view: false,
        }
    }
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct BackupLikedTrack {
    pub track_id: String,
    pub relative_path: String,
    pub liked_at: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct BackupPlayStat {
    pub track_id: String,
    pub relative_path: String,
    pub play_count: i32,
    pub last_played_at: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct BackupFolderMeta {
    pub folder_path: String,
    pub display_name: String,
    pub is_pinned: bool,
    pub pin_order: i32,
    pub sort_order: i32,
    pub last_opened_at: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct BackupCustomPlaylist {
    pub id: String,
    pub name: String,
    pub description: String,
    pub is_pinned: bool,
    pub pin_order: i32,
    pub sort_order: i32,
    pub last_opened_at: i64,
    pub created_at: i64,
    #[serde(default)]
    pub track_ids: Vec<String>,
}
