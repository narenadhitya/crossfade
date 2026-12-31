mod backup;
mod db;
mod models;
mod scanner;
mod tags;
mod tray;

use std::path::{Path, PathBuf};
use std::sync::atomic::{AtomicBool, Ordering};
use std::sync::mpsc::sync_channel;

use tauri::{AppHandle, Manager, WindowEvent};
use tauri_plugin_dialog::DialogExt;

use crate::db::Database;
use crate::models::{
    CustomPlaylist, CustomPlaylistPatch, FolderMetaPatch, FolderPlaylist, LibrarySnapshot,
    SavedPlaybackState, ScanResult, SettingsPatch, TagEditInput, Track, UserSettings,
};

pub struct AppState {
    pub db: Database,
    pub artwork_dir: PathBuf,
    pub is_quitting: AtomicBool,
}

fn allow_dir_in_scope(app: &AppHandle, dir: &Path) {
    if dir.exists() {
        let _ = app.asset_protocol_scope().allow_directory(dir, true);
    }
}

fn allow_file_in_scope(app: &AppHandle, file: &Path) {
    if file.exists() {
        let _ = app.asset_protocol_scope().allow_file(file);
    }
}

fn folder_name_from_path(path: &Path) -> String {
    path.file_name()
        .and_then(|s| s.to_str())
        .filter(|s| !s.trim().is_empty())
        .map(|s| s.to_string())
        .unwrap_or_else(|| path.to_string_lossy().to_string())
}

// =========================================================================
// Library & Settings Commands
// =========================================================================

#[tauri::command]
fn get_library_snapshot(state: tauri::State<'_, AppState>) -> Result<LibrarySnapshot, String> {
    state.db.get_snapshot()
}

#[tauri::command]
async fn pick_music_folder(
    app: AppHandle,
    state: tauri::State<'_, AppState>,
) -> Result<Option<String>, String> {
    let app_for_dialog = app.clone();
    let chosen: Option<PathBuf> = tauri::async_runtime::spawn_blocking(move || {
        let (tx, rx) = sync_channel(1);
        app_for_dialog
            .dialog()
            .file()
            .set_title("Select Music Folder")
            .pick_folder(move |folder| {
                let path = folder.and_then(|f| f.into_path().ok());
                let _ = tx.send(path);
            });
        rx.recv().ok().flatten()
    })
    .await
    .map_err(|e| format!("Dialog task failed: {e}"))?;

    if let Some(ref path) = chosen {
        allow_dir_in_scope(&app, path);
        let path_str = path.to_string_lossy().to_string();
        let name = folder_name_from_path(path);
        state.db.update_settings(SettingsPatch {
            parent_folder_path: Some(Some(path_str.clone())),
            parent_folder_name: Some(Some(name)),
            ..Default::default()
        })?;
        Ok(Some(path_str))
    } else {
        Ok(None)
    }
}

#[tauri::command]
async fn scan_library(app: AppHandle) -> Result<ScanResult, String> {
    let app_clone = app.clone();
    tauri::async_runtime::spawn_blocking(move || {
        let state = app_clone.state::<AppState>();
        if let Ok(settings) = state.db.get_settings() {
            if let Some(ref root) = settings.parent_folder_path {
                allow_dir_in_scope(&app_clone, Path::new(root));
            }
        }
        allow_dir_in_scope(&app_clone, &state.artwork_dir);
        scanner::scan_music_folder(&app_clone, &state.db, &state.artwork_dir)
    })
    .await
    .map_err(|e| format!("Scan task failed: {e}"))?
}

#[tauri::command]
fn update_settings(
    app: AppHandle,
    state: tauri::State<'_, AppState>,
    patch: SettingsPatch,
) -> Result<UserSettings, String> {
    let updated = state.db.update_settings(patch)?;
    if let Some(ref root) = updated.parent_folder_path {
        allow_dir_in_scope(&app, Path::new(root));
    }
    Ok(updated)
}

#[tauri::command]
fn save_playback_state(
    state: tauri::State<'_, AppState>,
    playback_state: SavedPlaybackState,
) -> Result<(), String> {
    state.db.save_playback_state(playback_state)
}

// =========================================================================
// Track Interaction & Stats Commands
// =========================================================================

#[tauri::command]
fn toggle_like(state: tauri::State<'_, AppState>, track_id: String) -> Result<Track, String> {
    state.db.toggle_like(&track_id)
}

#[tauri::command]
fn record_play(
    state: tauri::State<'_, AppState>,
    track_id: String,
    playlist_key: Option<String>,
) -> Result<Track, String> {
    state
        .db
        .record_play(&track_id, playlist_key.as_deref().unwrap_or(""))
}

#[tauri::command]
async fn update_track_tags(
    app: AppHandle,
    input: TagEditInput,
) -> Result<Track, String> {
    let app_clone = app.clone();
    let updated = tauri::async_runtime::spawn_blocking(move || {
        let state = app_clone.state::<AppState>();
        tags::update_track_tags(&state.db, &state.artwork_dir, input)
    })
    .await
    .map_err(|e| format!("Tag edit task failed: {e}"))??;

    if let Some(ref art) = updated.artwork_path {
        allow_file_in_scope(&app, Path::new(art));
    }
    Ok(updated)
}

#[tauri::command]
fn delete_track_from_disk(
    state: tauri::State<'_, AppState>,
    track_id: String,
) -> Result<(), String> {
    let track = state
        .db
        .get_track(&track_id)?
        .ok_or_else(|| format!("Track not found: {track_id}"))?;

    let audio_path = Path::new(&track.path);
    if audio_path.exists() {
        std::fs::remove_file(audio_path)
            .map_err(|e| format!("Failed to delete file from disk: {e}"))?;
    }

    if let Some(ref art) = track.artwork_path {
        let art_path = Path::new(art);
        if art_path.exists() && art_path.starts_with(&state.artwork_dir) {
            let _ = std::fs::remove_file(art_path);
        }
    }

    state.db.delete_track(&track_id)
}

#[tauri::command]
fn reveal_in_explorer(path: String) -> Result<(), String> {
    let target = Path::new(&path);
    if !target.exists() {
        return Err(format!("Path does not exist: {path}"));
    }

    #[cfg(target_os = "windows")]
    {
        use std::os::windows::process::CommandExt;
        std::process::Command::new("explorer.exe")
            .raw_arg(format!("/select,\"{}\"", path.replace('"', "")))
            .spawn()
            .map_err(|e| format!("Failed to open Explorer: {e}"))?;
        return Ok(());
    }

    #[cfg(target_os = "macos")]
    {
        std::process::Command::new("open")
            .arg("-R")
            .arg(&path)
            .spawn()
            .map_err(|e| format!("Failed to reveal in Finder: {e}"))?;
        return Ok(());
    }

    #[cfg(all(unix, not(target_os = "macos")))]
    {
        let parent = target.parent().unwrap_or(target);
        std::process::Command::new("xdg-open")
            .arg(parent)
            .spawn()
            .map_err(|e| format!("Failed to open file manager: {e}"))?;
        return Ok(());
    }
}

// =========================================================================
// Custom Playlist Commands
// =========================================================================

#[tauri::command]
fn create_custom_playlist(
    state: tauri::State<'_, AppState>,
    name: String,
    description: Option<String>,
) -> Result<CustomPlaylist, String> {
    let trimmed = name.trim();
    if trimmed.is_empty() {
        return Err("Playlist name cannot be empty".to_string());
    }
    state
        .db
        .create_custom_playlist(trimmed, description.as_deref().unwrap_or(""))
}

#[tauri::command]
fn update_custom_playlist(
    state: tauri::State<'_, AppState>,
    id: String,
    patch: CustomPlaylistPatch,
) -> Result<CustomPlaylist, String> {
    state.db.update_custom_playlist(&id, patch)
}

#[tauri::command]
fn delete_custom_playlist(state: tauri::State<'_, AppState>, id: String) -> Result<(), String> {
    state.db.delete_custom_playlist(&id)
}

#[tauri::command]
fn set_custom_playlist_cover(
    app: AppHandle,
    state: tauri::State<'_, AppState>,
    id: String,
    image_path: Option<String>,
) -> Result<CustomPlaylist, String> {
    let cached = match image_path.as_deref().map(str::trim).filter(|s| !s.is_empty()) {
        Some(src) => {
            let stem = format!("playlist_{id}_{}", db::now_ms());
            let dest = tags::copy_image_to_cache(Path::new(src), &state.artwork_dir, &stem)?;
            allow_file_in_scope(&app, Path::new(&dest));
            Some(dest)
        }
        None => None,
    };
    state.db.set_custom_playlist_cover(&id, cached.as_deref())
}

#[tauri::command]
fn add_track_to_playlist(
    state: tauri::State<'_, AppState>,
    playlist_id: String,
    track_id: String,
) -> Result<Vec<String>, String> {
    state.db.add_track_to_playlist(&playlist_id, &track_id)
}

#[tauri::command]
fn remove_track_from_playlist(
    state: tauri::State<'_, AppState>,
    playlist_id: String,
    track_id: String,
) -> Result<Vec<String>, String> {
    state
        .db
        .remove_track_from_playlist(&playlist_id, &track_id)
}

#[tauri::command]
fn reorder_playlist_tracks(
    state: tauri::State<'_, AppState>,
    playlist_id: String,
    track_ids: Vec<String>,
) -> Result<Vec<String>, String> {
    state.db.reorder_playlist_tracks(&playlist_id, &track_ids)
}

// =========================================================================
// Folder Metadata Commands
// =========================================================================

#[tauri::command]
fn update_folder_meta(
    state: tauri::State<'_, AppState>,
    folder_path: String,
    patch: FolderMetaPatch,
) -> Result<FolderPlaylist, String> {
    state.db.update_folder_meta(&folder_path, patch)
}

#[tauri::command]
fn set_folder_cover(
    app: AppHandle,
    state: tauri::State<'_, AppState>,
    folder_path: String,
    image_path: Option<String>,
) -> Result<FolderPlaylist, String> {
    let (cached, has_custom) = match image_path.as_deref().map(str::trim).filter(|s| !s.is_empty())
    {
        Some(src) => {
            let safe_key = scanner::compute_track_id(&folder_path, "__folder_cover__");
            let stem = format!("folder_{safe_key}_{}", db::now_ms());
            let dest = tags::copy_image_to_cache(Path::new(src), &state.artwork_dir, &stem)?;
            allow_file_in_scope(&app, Path::new(&dest));
            (Some(dest), true)
        }
        None => (None, false),
    };
    state
        .db
        .set_folder_cover(&folder_path, cached.as_deref(), has_custom)
}

// =========================================================================
// Search History Commands
// =========================================================================

#[tauri::command]
fn add_recent_search(
    state: tauri::State<'_, AppState>,
    query: String,
) -> Result<Vec<String>, String> {
    state.db.add_recent_search(&query)
}

#[tauri::command]
fn remove_recent_search(
    state: tauri::State<'_, AppState>,
    query: String,
) -> Result<Vec<String>, String> {
    state.db.remove_recent_search(&query)
}

#[tauri::command]
fn clear_recent_searches(state: tauri::State<'_, AppState>) -> Result<(), String> {
    state.db.clear_recent_searches()
}

// =========================================================================
// File Picker & Backup Commands
// =========================================================================

#[tauri::command]
async fn pick_image_file(app: AppHandle) -> Result<Option<String>, String> {
    let app_for_dialog = app.clone();
    let chosen: Option<PathBuf> = tauri::async_runtime::spawn_blocking(move || {
        let (tx, rx) = sync_channel(1);
        app_for_dialog
            .dialog()
            .file()
            .set_title("Select Cover Image")
            .add_filter("Images", &["png", "jpg", "jpeg", "webp", "gif", "bmp"])
            .pick_file(move |file| {
                let path = file.and_then(|f| f.into_path().ok());
                let _ = tx.send(path);
            });
        rx.recv().ok().flatten()
    })
    .await
    .map_err(|e| format!("Image dialog task failed: {e}"))?;

    if let Some(ref path) = chosen {
        allow_file_in_scope(&app, path);
        Ok(Some(path.to_string_lossy().to_string()))
    } else {
        Ok(None)
    }
}

#[tauri::command]
async fn export_backup(app: AppHandle) -> Result<Option<String>, String> {
    let app_for_dialog = app.clone();
    let chosen: Option<PathBuf> = tauri::async_runtime::spawn_blocking(move || {
        let (tx, rx) = sync_channel(1);
        app_for_dialog
            .dialog()
            .file()
            .set_title("Export Crossfade Backup")
            .set_file_name("crossfade-backup.json")
            .add_filter("Crossfade Backup (JSON)", &["json"])
            .save_file(move |file| {
                let path = file.and_then(|f| f.into_path().ok());
                let _ = tx.send(path);
            });
        rx.recv().ok().flatten()
    })
    .await
    .map_err(|e| format!("Export dialog task failed: {e}"))?;

    let Some(target) = chosen else {
        return Ok(None);
    };

    let app_clone = app.clone();
    let summary = tauri::async_runtime::spawn_blocking(move || {
        let state = app_clone.state::<AppState>();
        backup::export_backup_to_path(&state.db, &target)
    })
    .await
    .map_err(|e| format!("Export task failed: {e}"))??;

    Ok(Some(summary))
}

#[tauri::command]
async fn import_backup(app: AppHandle) -> Result<Option<String>, String> {
    let app_for_dialog = app.clone();
    let chosen: Option<PathBuf> = tauri::async_runtime::spawn_blocking(move || {
        let (tx, rx) = sync_channel(1);
        app_for_dialog
            .dialog()
            .file()
            .set_title("Import Crossfade Backup")
            .add_filter("Crossfade Backup (JSON)", &["json"])
            .pick_file(move |file| {
                let path = file.and_then(|f| f.into_path().ok());
                let _ = tx.send(path);
            });
        rx.recv().ok().flatten()
    })
    .await
    .map_err(|e| format!("Import dialog task failed: {e}"))?;

    let Some(source) = chosen else {
        return Ok(None);
    };

    let app_clone = app.clone();
    let summary = tauri::async_runtime::spawn_blocking(move || {
        let state = app_clone.state::<AppState>();
        backup::import_backup_from_path(&state.db, &source)
    })
    .await
    .map_err(|e| format!("Import task failed: {e}"))??;

    Ok(Some(summary))
}

// =========================================================================
// App Entrypoint
// =========================================================================

#[cfg_attr(mobile, tauri::mobile_entry_point)]
pub fn run() {
    tauri::Builder::default()
        .plugin(tauri_plugin_dialog::init())
        .plugin(tauri_plugin_single_instance::init(|app, _args, _cwd| {
            tray::show_main_window(app);
        }))
        .setup(|app| {
            let app_data_dir = app
                .path()
                .app_data_dir()
                .expect("Failed to resolve app data directory");
            let artwork_dir = app_data_dir.join("artwork");
            let db_path = app_data_dir.join("crossfade.db");

            std::fs::create_dir_all(&artwork_dir)
                .expect("Failed to create artwork cache directory");

            let db = Database::open(&db_path).expect("Failed to initialize SQLite database");

            // Authorize asset protocol for cached artwork & saved music library root
            allow_dir_in_scope(app.handle(), &artwork_dir);
            if let Ok(settings) = db.get_settings() {
                if let Some(ref root) = settings.parent_folder_path {
                    allow_dir_in_scope(app.handle(), Path::new(root));
                }
            }

            app.manage(AppState {
                db,
                artwork_dir,
                is_quitting: AtomicBool::new(false),
            });

            if let Err(err) = tray::setup_tray(app.handle()) {
                eprintln!("Failed to initialize system tray: {err}");
            }

            Ok(())
        })
        .on_window_event(|window, event| {
            if let WindowEvent::CloseRequested { api, .. } = event {
                let app = window.app_handle();
                if let Some(state) = app.try_state::<AppState>() {
                    if state.is_quitting.load(Ordering::SeqCst) {
                        return;
                    }
                    let close_to_tray = state
                        .db
                        .get_settings()
                        .map(|s| s.close_to_tray)
                        .unwrap_or(true);
                    if close_to_tray {
                        api.prevent_close();
                        let _ = window.hide();
                    }
                }
            }
        })
        .invoke_handler(tauri::generate_handler![
            get_library_snapshot,
            pick_music_folder,
            scan_library,
            update_settings,
            save_playback_state,
            toggle_like,
            record_play,
            create_custom_playlist,
            update_custom_playlist,
            delete_custom_playlist,
            set_custom_playlist_cover,
            add_track_to_playlist,
            remove_track_from_playlist,
            reorder_playlist_tracks,
            update_folder_meta,
            set_folder_cover,
            add_recent_search,
            remove_recent_search,
            clear_recent_searches,
            pick_image_file,
            update_track_tags,
            export_backup,
            import_backup,
            delete_track_from_disk,
            reveal_in_explorer,
        ])
        .run(tauri::generate_context!())
        .expect("error while running Crossfade Desktop");
}
