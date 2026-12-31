use std::collections::HashMap;
use std::path::Path;

use crate::db::{now_ms, Database};
use crate::models::{
    BackupCustomPlaylist, BackupFolderMeta, BackupLikedTrack, BackupPayload, BackupPlayStat,
    BackupSettings, CustomPlaylist,
};

pub const SUPPORTED_BACKUP_VERSION: i32 = 1;

fn relative_path_of(folder_path: &str, file_name: &str) -> String {
    if folder_path.is_empty() {
        file_name.to_string()
    } else {
        format!("{folder_path}/{file_name}")
    }
}

fn normalize_relative_path(path: &str) -> String {
    path.trim()
        .replace('\\', "/")
        .trim_start_matches('/')
        .to_lowercase()
}

fn decode_and_validate(raw_json: &str) -> Result<BackupPayload, String> {
    if raw_json.trim().is_empty() {
        return Err("Backup file is empty".to_string());
    }
    let payload: BackupPayload = serde_json::from_str(raw_json)
        .map_err(|e| format!("Backup file is corrupt or not a valid Crossfade backup: {e}"))?;
    if payload.version < 1 || payload.version > SUPPORTED_BACKUP_VERSION {
        return Err(format!(
            "Unsupported backup version: v{} (supported: v{SUPPORTED_BACKUP_VERSION})",
            payload.version
        ));
    }
    Ok(payload)
}

pub fn export_backup_to_path(db: &Database, target_path: &Path) -> Result<String, String> {
    let settings = db.get_settings()?;
    let tracks = db.get_all_tracks()?;
    let folders = db.get_all_folders()?;
    let customs = db.get_all_custom_playlists()?;
    let searches = db.get_recent_searches()?;

    let payload = BackupPayload {
        version: SUPPORTED_BACKUP_VERSION,
        exported_at: now_ms(),
        settings: BackupSettings {
            auto_rescan_on_launch: settings.auto_rescan_on_launch,
            hide_short_clips: settings.hide_short_clips,
            min_duration_sec: settings.min_duration_sec,
            crossfade_seconds: settings.crossfade_seconds,
            dynamic_tint_enabled: settings.dynamic_tint_enabled,
            library_grid_view: settings.library_grid_view,
        },
        liked_tracks: tracks
            .iter()
            .filter(|t| t.is_liked)
            .map(|t| BackupLikedTrack {
                track_id: t.id.clone(),
                relative_path: relative_path_of(&t.folder_path, &t.file_name),
                liked_at: t.liked_at,
            })
            .collect(),
        play_stats: tracks
            .iter()
            .filter(|t| t.play_count > 0)
            .map(|t| BackupPlayStat {
                track_id: t.id.clone(),
                relative_path: relative_path_of(&t.folder_path, &t.file_name),
                play_count: t.play_count,
                last_played_at: t.last_played_at,
            })
            .collect(),
        folder_metadata: folders
            .iter()
            .map(|f| BackupFolderMeta {
                folder_path: f.folder_path.clone(),
                display_name: f.display_name.clone(),
                is_pinned: f.is_pinned,
                pin_order: f.pin_order,
                sort_order: f.sort_order,
                last_opened_at: f.last_opened_at,
            })
            .collect(),
        custom_playlists: customs
            .iter()
            .map(|pl| BackupCustomPlaylist {
                id: pl.id.clone(),
                name: pl.name.clone(),
                description: pl.description.clone(),
                is_pinned: pl.is_pinned,
                pin_order: pl.pin_order,
                sort_order: pl.sort_order,
                last_opened_at: pl.last_opened_at,
                created_at: pl.created_at,
                track_ids: pl.track_ids.clone(),
            })
            .collect(),
        recent_searches: searches,
    };

    let encoded = serde_json::to_string_pretty(&payload)
        .map_err(|e| format!("Failed to serialize backup payload: {e}"))?;
    std::fs::write(target_path, encoded.as_bytes())
        .map_err(|e| format!("Failed to write backup file: {e}"))?;

    Ok(format!(
        "Exported {} likes, {} playlists, {} play stats",
        payload.liked_tracks.len(),
        payload.custom_playlists.len(),
        payload.play_stats.len()
    ))
}

pub fn import_backup_from_path(db: &Database, source_path: &Path) -> Result<String, String> {
    let content = std::fs::read_to_string(source_path)
        .map_err(|e| format!("Could not read backup file: {e}"))?;
    let payload = decode_and_validate(&content)?;

    db.apply_backup_settings(&payload.settings)?;

    let existing_tracks = db.get_all_tracks()?;
    let tracks_by_id: HashMap<String, String> = existing_tracks
        .iter()
        .map(|t| (t.id.clone(), t.id.clone()))
        .collect();
    let tracks_by_path: HashMap<String, String> = existing_tracks
        .iter()
        .map(|t| {
            (
                normalize_relative_path(&relative_path_of(&t.folder_path, &t.file_name)),
                t.id.clone(),
            )
        })
        .collect();

    let mut matched_likes = 0usize;
    let mut path_fallback_likes = 0usize;
    for liked in &payload.liked_tracks {
        if let Some(id) = tracks_by_id.get(&liked.track_id) {
            db.set_liked(id, true, liked.liked_at)?;
            matched_likes += 1;
        } else if let Some(id) = tracks_by_path.get(&normalize_relative_path(&liked.relative_path)) {
            db.set_liked(id, true, liked.liked_at)?;
            matched_likes += 1;
            path_fallback_likes += 1;
        }
    }

    let mut matched_stats = 0usize;
    for stat in &payload.play_stats {
        let resolved = tracks_by_id
            .get(&stat.track_id)
            .or_else(|| tracks_by_path.get(&normalize_relative_path(&stat.relative_path)));
        if let Some(id) = resolved {
            db.restore_play_stat(id, stat.play_count, stat.last_played_at)?;
            matched_stats += 1;
        }
    }

    for folder in &payload.folder_metadata {
        db.apply_backup_folder_meta(
            &folder.folder_path,
            &folder.display_name,
            folder.is_pinned,
            folder.pin_order,
            folder.sort_order,
            folder.last_opened_at,
        )?;
    }

    for pl in &payload.custom_playlists {
        db.upsert_custom_playlist_from_backup(&CustomPlaylist {
            id: pl.id.clone(),
            name: pl.name.clone(),
            description: pl.description.clone(),
            cover_art_path: None,
            is_pinned: pl.is_pinned,
            pin_order: pl.pin_order,
            sort_order: pl.sort_order,
            last_opened_at: pl.last_opened_at,
            created_at: pl.created_at,
            track_ids: pl.track_ids.clone(),
        })?;
    }

    let base_ts = now_ms();
    for (idx, q) in payload.recent_searches.iter().rev().enumerate() {
        db.add_recent_search_at(q, base_ts + idx as i64)?;
    }

    let fallback_suffix = if path_fallback_likes > 0 {
        format!(" ({path_fallback_likes} matched by path)")
    } else {
        String::new()
    };

    Ok(format!(
        "Restored {}/{} likes, {}/{} play stats & {} playlists{}",
        matched_likes,
        payload.liked_tracks.len(),
        matched_stats,
        payload.play_stats.len(),
        payload.custom_playlists.len(),
        fallback_suffix
    ))
}
