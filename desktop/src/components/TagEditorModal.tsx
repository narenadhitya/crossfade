import React, { useState } from "react";
import { Upload, X } from "lucide-react";
import { pickImageFile, toAssetUrl } from "../api";
import { TrackArtwork } from "./Artwork";
import type { TagEditInput, Track } from "../types";

interface TagEditorModalProps {
  track: Track;
  onClose: () => void;
  onSave: (input: TagEditInput) => Promise<void>;
}

export const TagEditorModal: React.FC<TagEditorModalProps> = ({
  track,
  onClose,
  onSave,
}) => {
  const [title, setTitle] = useState(track.title || "");
  const [artist, setArtist] = useState(track.artist || "");
  const [album, setAlbum] = useState(track.album || "");
  const [trackNumber, setTrackNumber] = useState(
    track.trackNumber ? String(track.trackNumber) : ""
  );
  const [year, setYear] = useState(track.year ? String(track.year) : "");
  const [newCoverPath, setNewCoverPath] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handlePickCover = async () => {
    try {
      const picked = await pickImageFile();
      if (picked) {
        setNewCoverPath(picked);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to pick image");
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setError(null);
    try {
      const parsedNum = trackNumber.trim() ? parseInt(trackNumber.trim(), 10) : 0;
      const parsedYear = year.trim() ? parseInt(year.trim(), 10) : 0;
      await onSave({
        trackId: track.id,
        title: title.trim(),
        artist: artist.trim(),
        album: album.trim(),
        trackNumber: Number.isFinite(parsedNum) && parsedNum >= 0 ? parsedNum : 0,
        year: Number.isFinite(parsedYear) && parsedYear >= 0 ? parsedYear : 0,
        newCoverPath,
      });
      onClose();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to save tags");
      setSaving(false);
    }
  };

  const previewUrl = newCoverPath ? toAssetUrl(newCoverPath) : null;

  return (
    <div className="cf-modal-backdrop" onClick={onClose}>
      <form
        className="cf-modal"
        style={{ maxWidth: 520 }}
        onClick={(e) => e.stopPropagation()}
        onSubmit={handleSubmit}
      >
        <div className="cf-modal-header">
          <div style={{ minWidth: 0 }}>
            <h2 style={{ margin: 0, fontSize: 16, fontWeight: 600 }}>
              Edit Track Info
            </h2>
            <div
              className="cf-truncate"
              style={{ fontSize: 12, color: "var(--cf-text-muted)", marginTop: 2 }}
            >
              {track.fileName}
            </div>
          </div>
          <button
            type="button"
            className="cf-icon-btn"
            onClick={onClose}
            aria-label="Close"
          >
            <X size={18} />
          </button>
        </div>

        <div className="cf-modal-body">
          <div style={{ display: "flex", gap: 16, alignItems: "center" }}>
            <div
              style={{
                width: 96,
                height: 96,
                borderRadius: 10,
                overflow: "hidden",
                flexShrink: 0,
                border: "1px solid var(--cf-border-strong)",
              }}
            >
              {previewUrl ? (
                <img
                  src={previewUrl}
                  alt="Cover preview"
                  style={{ width: "100%", height: "100%", objectFit: "cover" }}
                />
              ) : (
                <TrackArtwork
                  artworkPath={track.artworkPath}
                  fallbackSeed={track.title || track.fileName}
                  size={96}
                  radius={10}
                />
              )}
            </div>

            <div style={{ display: "flex", flexDirection: "column", gap: 8 }}>
              <button
                type="button"
                className="cf-btn"
                onClick={handlePickCover}
              >
                <Upload size={15} />
                <span>Choose Cover Image</span>
              </button>
              {newCoverPath && (
                <button
                  type="button"
                  className="cf-btn cf-btn-ghost"
                  style={{ height: 28, padding: "0 8px", width: "fit-content", fontSize: 12 }}
                  onClick={() => setNewCoverPath(null)}
                >
                  Revert selected image
                </button>
              )}
              <span style={{ fontSize: 11.5, color: "var(--cf-text-muted)" }}>
                Overrides are saved in Crossfade’s library database.
              </span>
            </div>
          </div>

          <label style={{ display: "flex", flexDirection: "column", gap: 6 }}>
            <span style={{ fontSize: 12.5, color: "var(--cf-text-secondary)" }}>
              Title
            </span>
            <input
              className="cf-input"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="Track title"
            />
          </label>

          <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 12 }}>
            <label style={{ display: "flex", flexDirection: "column", gap: 6 }}>
              <span style={{ fontSize: 12.5, color: "var(--cf-text-secondary)" }}>
                Artist
              </span>
              <input
                className="cf-input"
                value={artist}
                onChange={(e) => setArtist(e.target.value)}
                placeholder="Artist name"
              />
            </label>

            <label style={{ display: "flex", flexDirection: "column", gap: 6 }}>
              <span style={{ fontSize: 12.5, color: "var(--cf-text-secondary)" }}>
                Album
              </span>
              <input
                className="cf-input"
                value={album}
                onChange={(e) => setAlbum(e.target.value)}
                placeholder="Album name"
              />
            </label>
          </div>

          <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 12 }}>
            <label style={{ display: "flex", flexDirection: "column", gap: 6 }}>
              <span style={{ fontSize: 12.5, color: "var(--cf-text-secondary)" }}>
                Track #
              </span>
              <input
                className="cf-input"
                type="number"
                min={0}
                value={trackNumber}
                onChange={(e) => setTrackNumber(e.target.value)}
                placeholder="1"
              />
            </label>

            <label style={{ display: "flex", flexDirection: "column", gap: 6 }}>
              <span style={{ fontSize: 12.5, color: "var(--cf-text-secondary)" }}>
                Year
              </span>
              <input
                className="cf-input"
                type="number"
                min={1900}
                max={2100}
                value={year}
                onChange={(e) => setYear(e.target.value)}
                placeholder="2025"
              />
            </label>
          </div>

          {error && (
            <div style={{ fontSize: 12.5, color: "var(--cf-error)" }}>{error}</div>
          )}
        </div>

        <div className="cf-modal-footer">
          <button
            type="button"
            className="cf-btn cf-btn-ghost"
            onClick={onClose}
            disabled={saving}
          >
            Cancel
          </button>
          <button
            type="submit"
            className="cf-btn cf-btn-primary"
            disabled={saving}
          >
            {saving ? "Saving..." : "Save Changes"}
          </button>
        </div>
      </form>
    </div>
  );
};
