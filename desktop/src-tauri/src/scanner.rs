use std::collections::{BTreeSet, HashMap};
use std::path::Path;

use lofty::file::{AudioFile, TaggedFileExt};
use lofty::picture::MimeType;
use lofty::probe::Probe;
use lofty::tag::Accessor;
use sha2::{Digest, Sha256};
use tauri::{AppHandle, Emitter};
use walkdir::WalkDir;

use crate::db::{now_ms, Database};
use crate::models::{FolderPlaylist, ScanProgress, ScanResult, Track};

pub fn compute_track_id(folder_path: &str, file_name: &str) -> String {
    let rel = if folder_path.is_empty() {
        file_name.to_string()
    } else {
        format!("{folder_path}/{file_name}")
    };
    let normalized = rel.trim().replace('\\', "/").trim_start_matches('/').to_lowercase();
    let mut hasher = Sha256::new();
    hasher.update(normalized.as_bytes());
    let digest = hasher.finalize();
    let hex_str = hex::encode(digest);
    hex_str[..32].to_string()
}

pub fn mime_to_ext(mime: Option<&MimeType>) -> &'static str {
    match mime {
        Some(MimeType::Png) => "png",
        Some(MimeType::Jpeg) => "jpg",
        Some(MimeType::Gif) => "gif",
        Some(MimeType::Bmp) => "bmp",
        Some(MimeType::Tiff) => "tiff",
        _ => "jpg",
    }
}

fn title_from_filename(file_name: &str) -> String {
    Path::new(file_name)
        .file_stem()
        .and_then(|s| s.to_str())
        .unwrap_or(file_name)
        .to_string()
}

fn emit_progress(
    app: &AppHandle,
    is_scanning: bool,
    scanned_count: usize,
    status_text: impl Into<String>,
    last_scan_error: Option<String>,
) {
    let payload = ScanProgress {
        is_scanning,
        scanned_count,
        status_text: status_text.into(),
        last_scan_error,
    };
    let _ = app.emit("scan-progress", payload);
}

fn collect_parent_folders(folder_path: &str, out: &mut BTreeSet<String>) {
    let mut current = folder_path.to_string();
    loop {
        if !out.insert(current.clone()) {
            break;
        }
        if current.is_empty() {
            break;
        }
        match current.rfind('/') {
            Some(idx) => current = current[..idx].to_string(),
            None => {
                out.insert(String::new());
                break;
            }
        }
    }
}

pub fn scan_music_folder(
    app: &AppHandle,
    db: &Database,
    artwork_dir: &Path,
) -> Result<ScanResult, String> {
    let settings = db.get_settings()?;
    let Some(root_str) = settings.parent_folder_path.clone() else {
        let msg = "No music folder selected.".to_string();
        emit_progress(app, false, 0, msg.clone(), Some(msg.clone()));
        return Ok(ScanResult {
            scanned_count: 0,
            added_count: 0,
            removed_count: 0,
            error: Some(msg),
        });
    };

    let root = Path::new(&root_str);
    if !root.exists() || !root.is_dir() {
        let msg = format!("Music folder not found: {root_str}");
        emit_progress(app, false, 0, msg.clone(), Some(msg.clone()));
        return Ok(ScanResult {
            scanned_count: 0,
            added_count: 0,
            removed_count: 0,
            error: Some(msg),
        });
    }

    std::fs::create_dir_all(artwork_dir)
        .map_err(|e| format!("Failed to create artwork cache directory: {e}"))?;

    let existing_tracks: HashMap<String, Track> = db
        .get_all_tracks()?
        .into_iter()
        .map(|t| (t.id.clone(), t))
        .collect();
    let existing_folders: HashMap<String, FolderPlaylist> = db
        .get_all_folders()?
        .into_iter()
        .map(|f| (f.folder_path.clone(), f))
        .collect();

    emit_progress(app, true, 0, "Scanning music folder...", None);

    let root_display_name = settings
        .parent_folder_name
        .clone()
        .filter(|s| !s.trim().is_empty())
        .or_else(|| {
            root.file_name()
                .and_then(|n| n.to_str())
                .map(|s| s.to_string())
        })
        .unwrap_or_else(|| "Library".to_string());

    let min_duration_ms = if settings.hide_short_clips {
        (settings.min_duration_sec.max(0) as i64) * 1000
    } else {
        0
    };

    let now = now_ms();
    let mut found_tracks: Vec<Track> = Vec::new();
    let mut folder_paths: BTreeSet<String> = BTreeSet::new();
    let mut folder_first_art: HashMap<String, String> = HashMap::new();
    let mut scanned_count: usize = 0;

    for entry in WalkDir::new(root).follow_links(false).into_iter().filter_map(|e| e.ok()) {
        if !entry.file_type().is_file() {
            continue;
        }
        let path = entry.path();
        let is_m4a = path
            .extension()
            .and_then(|e| e.to_str())
            .map(|e| e.eq_ignore_ascii_case("m4a"))
            .unwrap_or(false);
        if !is_m4a {
            continue;
        }

        let rel = match path.strip_prefix(root) {
            Ok(r) => r,
            Err(_) => continue,
        };
        let file_name = match rel.file_name().and_then(|s| s.to_str()) {
            Some(name) => name.to_string(),
            None => continue,
        };
        let folder_path = rel
            .parent()
            .map(|p| p.to_string_lossy().replace('\\', "/").trim_matches('/').to_string())
            .unwrap_or_default();

        let id = compute_track_id(&folder_path, &file_name);
        let existing = existing_tracks.get(&id);

        let file_size = entry.metadata().map(|m| m.len() as i64).unwrap_or(0);

        let mut title = title_from_filename(&file_name);
        let mut artist = String::new();
        let mut album = String::new();
        let mut track_number: i32 = 0;
        let mut year: i32 = 0;
        let mut duration_ms: i64 = existing.map(|t| t.duration_ms).unwrap_or(0);
        let mut artwork_path: Option<String> = existing.and_then(|t| t.artwork_path.clone());
        let has_custom_cover = existing.map(|t| t.has_custom_cover).unwrap_or(false);
        let has_tag_override = existing.map(|t| t.has_tag_override).unwrap_or(false);

        if let Ok(probe) = Probe::open(path) {
            if let Ok(tagged_file) = probe.read() {
                let d = tagged_file.properties().duration().as_millis() as i64;
                if d > 0 {
                    duration_ms = d;
                }
                if let Some(tag) = tagged_file.primary_tag().or_else(|| tagged_file.first_tag()) {
                    if !has_tag_override {
                        if let Some(v) = tag.title() {
                            let s = v.trim();
                            if !s.is_empty() {
                                title = s.to_string();
                            }
                        }
                        if let Some(v) = tag.artist() {
                            artist = v.trim().to_string();
                        }
                        if let Some(v) = tag.album() {
                            album = v.trim().to_string();
                        }
                        track_number = tag.track().unwrap_or(0) as i32;
                        year = tag.year().unwrap_or(0) as i32;
                    }

                    let keep_existing_art = has_custom_cover
                        && artwork_path
                            .as_deref()
                            .map(|p| Path::new(p).exists())
                            .unwrap_or(false);
                    let already_cached = artwork_path
                        .as_deref()
                        .map(|p| Path::new(p).exists())
                        .unwrap_or(false);

                    if !keep_existing_art && !already_cached {
                        if let Some(pic) = tag.pictures().first() {
                            let ext = mime_to_ext(pic.mime_type());
                            let art_file = artwork_dir.join(format!("{id}.{ext}"));
                            if std::fs::write(&art_file, pic.data()).is_ok() {
                                artwork_path = Some(art_file.to_string_lossy().to_string());
                            }
                        }
                    }
                }
            }
        }

        if let Some(ex) = existing {
            if has_tag_override {
                title = ex.title.clone();
                artist = ex.artist.clone();
                album = ex.album.clone();
                track_number = ex.track_number;
                year = ex.year;
            }
        }

        if settings.hide_short_clips
            && existing.is_none()
            && duration_ms > 0
            && duration_ms < min_duration_ms
        {
            continue;
        }

        collect_parent_folders(&folder_path, &mut folder_paths);
        if let Some(ref art) = artwork_path {
            folder_first_art
                .entry(folder_path.clone())
                .or_insert_with(|| art.clone());
        }

        let track = Track {
            id,
            path: path.to_string_lossy().to_string(),
            file_name,
            folder_path,
            title,
            artist,
            album,
            track_number,
            year,
            duration_ms,
            date_added: existing.map(|t| t.date_added).unwrap_or(now),
            file_size,
            mime_type: "audio/mp4".to_string(),
            artwork_path,
            has_custom_cover,
            has_tag_override,
            is_liked: existing.map(|t| t.is_liked).unwrap_or(false),
            liked_at: existing.map(|t| t.liked_at).unwrap_or(0),
            play_count: existing.map(|t| t.play_count).unwrap_or(0),
            last_played_at: existing.map(|t| t.last_played_at).unwrap_or(0),
        };
        found_tracks.push(track);
        scanned_count += 1;

        if scanned_count % 25 == 0 {
            emit_progress(
                app,
                true,
                scanned_count,
                format!("Scanning... ({scanned_count} tracks)"),
                None,
            );
        }
    }

    // Build folder_playlists while preserving metadata and picking fallback covers
    let mut folders: Vec<FolderPlaylist> = Vec::with_capacity(folder_paths.len());
    for fp in &folder_paths {
        let existing = existing_folders.get(fp);
        let (parent_folder_path, folder_name) = if fp.is_empty() {
            (None, root_display_name.clone())
        } else {
            match fp.rfind('/') {
                Some(idx) => (Some(fp[..idx].to_string()), fp[idx + 1..].to_string()),
                None => (Some(String::new()), fp.clone()),
            }
        };

        let has_custom_cover = existing.map(|f| f.has_custom_cover).unwrap_or(false);
        let cover_art_path = if has_custom_cover {
            existing
                .and_then(|f| f.cover_art_path.clone())
                .filter(|p| Path::new(p).exists())
        } else {
            folder_first_art.get(fp).cloned().or_else(|| {
                // Fall back to a nested subfolder's artwork
                folder_first_art
                    .iter()
                    .find(|(k, _)| {
                        if fp.is_empty() {
                            true
                        } else {
                            k.starts_with(&format!("{fp}/"))
                        }
                    })
                    .map(|(_, v)| v.clone())
            })
        };

        folders.push(FolderPlaylist {
            folder_path: fp.clone(),
            parent_folder_path,
            display_name: existing
                .map(|f| f.display_name.clone())
                .filter(|s| !s.trim().is_empty())
                .unwrap_or_else(|| folder_name.clone()),
            folder_name,
            cover_art_path,
            has_custom_cover,
            is_pinned: existing.map(|f| f.is_pinned).unwrap_or(false),
            pin_order: existing.map(|f| f.pin_order).unwrap_or(0),
            sort_order: existing.map(|f| f.sort_order).unwrap_or(0),
            last_opened_at: existing.map(|f| f.last_opened_at).unwrap_or(0),
            date_added: existing.map(|f| f.date_added).unwrap_or(now),
        });
    }

    let (added_count, removed_count) = db.apply_scan_results(&found_tracks, &folders)?;

    emit_progress(
        app,
        false,
        scanned_count,
        format!("Scanned {scanned_count} tracks (+{added_count} / -{removed_count})"),
        None,
    );

    Ok(ScanResult {
        scanned_count,
        added_count,
        removed_count,
        error: None,
    })
}
