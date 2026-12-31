use std::io::Cursor;
use std::path::Path;

use lofty::config::WriteOptions;
use lofty::file::TaggedFileExt;
use lofty::picture::{Picture, PictureType};
use lofty::probe::Probe;
use lofty::tag::{Accessor, Tag, TagExt};

use crate::db::Database;
use crate::models::{TagEditInput, Track};

pub fn copy_image_to_cache(
    source_path: &Path,
    artwork_dir: &Path,
    stem: &str,
) -> Result<String, String> {
    std::fs::create_dir_all(artwork_dir)
        .map_err(|e| format!("Failed to create artwork cache directory: {e}"))?;
    let ext = source_path
        .extension()
        .and_then(|e| e.to_str())
        .map(|e| e.to_lowercase())
        .filter(|e| matches!(e.as_str(), "jpg" | "jpeg" | "png" | "webp" | "gif" | "bmp"))
        .unwrap_or_else(|| "jpg".to_string());
    let dest = artwork_dir.join(format!("{stem}.{ext}"));
    std::fs::copy(source_path, &dest)
        .map_err(|e| format!("Failed to copy cover image to cache: {e}"))?;
    Ok(dest.to_string_lossy().to_string())
}

pub fn update_track_tags(
    db: &Database,
    artwork_dir: &Path,
    input: TagEditInput,
) -> Result<Track, String> {
    let track = db
        .get_track(&input.track_id)?
        .ok_or_else(|| format!("Track not found: {}", input.track_id))?;

    let track_path = Path::new(&track.path);
    if !track_path.exists() {
        return Err(format!("Audio file not found on disk: {}", track.path));
    }

    let mut new_cached_cover: Option<String> = None;
    let cover_bytes: Option<Vec<u8>> = if let Some(ref cover_src) = input.new_cover_path {
        let trimmed = cover_src.trim();
        if !trimmed.is_empty() {
            let src_path = Path::new(trimmed);
            let bytes = std::fs::read(src_path)
                .map_err(|e| format!("Failed to read selected cover image: {e}"))?;
            let stem = format!("{}_custom_{}", track.id, crate::db::now_ms());
            let cached = copy_image_to_cache(src_path, artwork_dir, &stem)?;
            new_cached_cover = Some(cached);
            Some(bytes)
        } else {
            None
        }
    } else {
        None
    };

    let cover_changed = new_cached_cover.is_some();

    // Always persist user's override in SQLite first
    let updated_track = db.update_track_tags_in_db(
        &track.id,
        input.title.trim(),
        input.artist.trim(),
        input.album.trim(),
        input.track_number.max(0),
        input.year.max(0),
        new_cached_cover.as_deref(),
        cover_changed,
    )?;

    // Attempt to write tags directly to the MP4/M4A file
    let write_res: Result<(), String> = (|| {
        let mut tagged_file = Probe::open(track_path)
            .map_err(|e| format!("Failed to open audio file for tagging: {e}"))?
            .read()
            .map_err(|e| format!("Failed to read audio tags: {e}"))?;

        let tag_type = tagged_file.primary_tag_type();
        let tag = match tagged_file.primary_tag_mut() {
            Some(t) => t,
            None => {
                tagged_file.insert_tag(Tag::new(tag_type));
                tagged_file
                    .primary_tag_mut()
                    .ok_or_else(|| "Could not initialize tag container".to_string())?
            }
        };

        let title = input.title.trim();
        if title.is_empty() {
            tag.remove_title();
        } else {
            tag.set_title(title.to_string());
        }

        let artist = input.artist.trim();
        if artist.is_empty() {
            tag.remove_artist();
        } else {
            tag.set_artist(artist.to_string());
        }

        let album = input.album.trim();
        if album.is_empty() {
            tag.remove_album();
        } else {
            tag.set_album(album.to_string());
        }

        if input.track_number > 0 {
            tag.set_track(input.track_number as u32);
        } else {
            tag.remove_track();
        }

        if input.year > 0 {
            tag.set_year(input.year as u32);
        } else {
            tag.remove_year();
        }

        if let Some(bytes) = cover_bytes {
            let mut cursor = Cursor::new(bytes);
            let mut pic = Picture::from_reader(&mut cursor)
                .map_err(|e| format!("Unsupported or invalid cover image: {e}"))?;
            pic.set_pic_type(PictureType::CoverFront);
            tag.remove_picture_type(PictureType::CoverFront);
            tag.push_picture(pic);
        }

        tag.save_to_path(track_path, WriteOptions::default())
            .map_err(|e| format!("Failed to write tags to file (may be read-only or in use): {e}"))?;

        Ok(())
    })();

    if let Err(err) = write_res {
        return Err(format!("Saved in library, but could not write file tags: {err}"));
    }

    Ok(updated_track)
}
