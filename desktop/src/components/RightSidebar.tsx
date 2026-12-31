import React from "react";
import {
  ArrowDown,
  ArrowUp,
  ExternalLink,
  Heart,
  Pencil,
  Trash2,
  X,
} from "lucide-react";
import { TrackArtwork } from "./Artwork";
import {
  displayAlbum,
  displayArtist,
  displayTitle,
  formatDuration,
  formatFileSize,
  primaryArtist,
  trackArtistNames,
} from "../utils/format";
import type { RightPanelMode, Track } from "../types";

interface RightSidebarProps {
  mode: RightPanelMode;
  currentTrack: Track | null;
  queueTracks: Track[];
  currentQueueIndex: number;
  sourceLabel: string | null;
  onClose: () => void;
  onSwitchMode: (mode: Exclude<RightPanelMode, "none">) => void;
  onToggleLike: (trackId: string) => void;
  onEditTags: (track: Track) => void;
  onRevealFile: (filePath: string) => void;
  onPlayQueueIndex: (index: number) => void;
  onMoveQueueItem: (fromIndex: number, toIndex: number) => void;
  onRemoveQueueItem: (index: number) => void;
  onClearUpcoming: () => void;
  onOpenArtist: (artist: string) => void;
  onOpenAlbum: (album: string, artist: string) => void;
}

export const RightSidebar: React.FC<RightSidebarProps> = ({
  mode,
  currentTrack,
  queueTracks,
  currentQueueIndex,
  sourceLabel,
  onClose,
  onSwitchMode,
  onToggleLike,
  onEditTags,
  onRevealFile,
  onPlayQueueIndex,
  onMoveQueueItem,
  onRemoveQueueItem,
  onClearUpcoming,
  onOpenArtist,
  onOpenAlbum,
}) => {
  if (mode === "none") return null;

  const upcomingItems = queueTracks
    .map((track, idx) => ({ track, idx }))
    .filter(({ idx }) => idx > currentQueueIndex);

  const nextTrack = upcomingItems.length > 0 ? upcomingItems[0].track : null;

  return (
    <aside className="cf-panel" style={{ width: 320, flexShrink: 0 }}>
      <div
        style={{
          display: "flex",
          alignItems: "center",
          justifyContent: "space-between",
          padding: "12px 14px 10px",
          borderBottom: "1px solid var(--cf-border)",
          gap: 8,
        }}
      >
        <div
          className="cf-truncate"
          style={{ fontSize: 14, fontWeight: 600, color: "var(--cf-text)" }}
        >
          {mode === "queue" ? "Queue" : sourceLabel || "Now Playing"}
        </div>

        <div style={{ display: "flex", alignItems: "center", gap: 4 }}>
          {mode === "queue" && upcomingItems.length > 0 && (
            <button
              type="button"
              className="cf-btn cf-btn-ghost"
              style={{ height: 26, padding: "0 8px", fontSize: 11.5 }}
              onClick={onClearUpcoming}
            >
              Clear
            </button>
          )}
          <button
            type="button"
            className="cf-icon-btn"
            onClick={onClose}
            aria-label="Close side panel"
            title="Close"
          >
            <X size={17} />
          </button>
        </div>
      </div>

      {mode === "nowPlaying" ? (
        <div
          className="cf-scroll"
          style={{ flex: 1, padding: 14, display: "flex", flexDirection: "column", gap: 16 }}
        >
          {currentTrack ? (
            <>
              <div
                style={{
                  width: "100%",
                  aspectRatio: "1 / 1",
                  borderRadius: 10,
                  overflow: "hidden",
                  border: "1px solid var(--cf-border)",
                }}
              >
                <TrackArtwork
                  artworkPath={currentTrack.artworkPath}
                  fallbackSeed={displayTitle(currentTrack)}
                  size="100%"
                  radius={10}
                />
              </div>

              <div
                style={{
                  display: "flex",
                  alignItems: "flex-start",
                  justifyContent: "space-between",
                  gap: 10,
                }}
              >
                <div style={{ minWidth: 0, flex: 1 }}>
                  <div
                    className="cf-link-text"
                    style={{
                      fontSize: 19,
                      fontWeight: 700,
                      letterSpacing: "-0.02em",
                      lineHeight: 1.25,
                      color: "var(--cf-text)",
                    }}
                    onClick={() => {
                      if (currentTrack.album) {
                        onOpenAlbum(currentTrack.album, primaryArtist(currentTrack));
                      } else {
                        onOpenArtist(primaryArtist(currentTrack));
                      }
                    }}
                  >
                    {displayTitle(currentTrack)}
                  </div>
                  <div
                    style={{
                      fontSize: 13.5,
                      color: "var(--cf-text-secondary)",
                      marginTop: 4,
                    }}
                  >
                    {trackArtistNames(currentTrack).map((name, idx) => (
                      <React.Fragment key={`${name}-${idx}`}>
                        {idx > 0 && ", "}
                        <span
                          className="cf-link-text"
                          onClick={() => onOpenArtist(name)}
                        >
                          {name}
                        </span>
                      </React.Fragment>
                    ))}
                  </div>
                </div>
                <button
                  type="button"
                  className={`cf-icon-btn ${currentTrack.isLiked ? "is-active" : ""}`}
                  onClick={() => onToggleLike(currentTrack.id)}
                  title={currentTrack.isLiked ? "Unlike" : "Like"}
                >
                  <Heart
                    size={19}
                    fill={currentTrack.isLiked ? "currentColor" : "none"}
                  />
                </button>
              </div>

              {/* File & Track Info card (NO lyrics) */}
              <div
                style={{
                  background: "var(--cf-bg-card)",
                  border: "1px solid var(--cf-border)",
                  borderRadius: 10,
                  padding: 14,
                  display: "flex",
                  flexDirection: "column",
                  gap: 10,
                }}
              >
                <div
                  style={{
                    fontSize: 12.5,
                    fontWeight: 600,
                    color: "var(--cf-text)",
                  }}
                >
                  File &amp; Track Info
                </div>

                <div style={{ display: "grid", gridTemplateColumns: "82px 1fr", gap: "7px 10px", fontSize: 12.5 }}>
                  <span style={{ color: "var(--cf-text-muted)" }}>Album</span>
                  <span className="cf-truncate" style={{ color: "var(--cf-text)" }}>
                    {displayAlbum(currentTrack)}
                  </span>

                  <span style={{ color: "var(--cf-text-muted)" }}>Year</span>
                  <span style={{ color: "var(--cf-text)" }}>
                    {currentTrack.year > 0 ? currentTrack.year : "—"}
                  </span>

                  <span style={{ color: "var(--cf-text-muted)" }}>Format</span>
                  <span style={{ color: "var(--cf-text)" }}>
                    {currentTrack.fileName.split(".").pop()?.toUpperCase() || "M4A"}
                  </span>

                  <span style={{ color: "var(--cf-text-muted)" }}>Size</span>
                  <span style={{ color: "var(--cf-text)" }}>
                    {formatFileSize(currentTrack.fileSize)}
                  </span>

                  <span style={{ color: "var(--cf-text-muted)" }}>Duration</span>
                  <span style={{ color: "var(--cf-text)", fontVariantNumeric: "tabular-nums" }}>
                    {formatDuration(currentTrack.durationMs)}
                  </span>

                  <span style={{ color: "var(--cf-text-muted)" }}>Plays</span>
                  <span style={{ color: "var(--cf-text)" }}>
                    {currentTrack.playCount || 0}
                  </span>

                  <span style={{ color: "var(--cf-text-muted)" }}>Folder</span>
                  <span
                    className="cf-truncate"
                    style={{ color: "var(--cf-text-secondary)" }}
                    title={currentTrack.folderPath}
                  >
                    {currentTrack.folderPath.split(/[\\/]/).filter(Boolean).pop() ||
                      currentTrack.folderPath}
                  </span>
                </div>

                <div style={{ display: "flex", gap: 8, marginTop: 4 }}>
                  <button
                    type="button"
                    className="cf-btn"
                    style={{ flex: 1, height: 32, padding: "0 10px", fontSize: 12, justifyContent: "center" }}
                    onClick={() => onEditTags(currentTrack)}
                  >
                    <Pencil size={13} />
                    <span>Edit tags</span>
                  </button>
                  <button
                    type="button"
                    className="cf-btn"
                    style={{ flex: 1, height: 32, padding: "0 10px", fontSize: 12, justifyContent: "center" }}
                    onClick={() => onRevealFile(currentTrack.path)}
                  >
                    <ExternalLink size={13} />
                    <span>Explorer</span>
                  </button>
                </div>
              </div>

              {/* Next in Queue preview */}
              <div
                style={{
                  background: "var(--cf-bg-card)",
                  border: "1px solid var(--cf-border)",
                  borderRadius: 10,
                  padding: 12,
                  display: "flex",
                  flexDirection: "column",
                  gap: 10,
                }}
              >
                <div
                  style={{
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "space-between",
                  }}
                >
                  <span style={{ fontSize: 12.5, fontWeight: 600 }}>
                    Next in queue
                  </span>
                  <button
                    type="button"
                    className="cf-btn cf-btn-ghost"
                    style={{ height: 24, padding: "0 6px", fontSize: 11.5 }}
                    onClick={() => onSwitchMode("queue")}
                  >
                    Open queue
                  </button>
                </div>

                {nextTrack ? (
                  <button
                    type="button"
                    className="cf-queue-row"
                    style={{ width: "100%", border: "none", background: "transparent", textAlign: "left", padding: 4 }}
                    onClick={() => onPlayQueueIndex(upcomingItems[0].idx)}
                  >
                    <TrackArtwork
                      artworkPath={nextTrack.artworkPath}
                      fallbackSeed={displayTitle(nextTrack)}
                      size={42}
                      radius={6}
                    />
                    <div style={{ flex: 1, minWidth: 0 }}>
                      <div
                        className="cf-truncate"
                        style={{ fontSize: 13, fontWeight: 500, color: "var(--cf-text)" }}
                      >
                        {displayTitle(nextTrack)}
                      </div>
                      <div
                        className="cf-truncate"
                        style={{ fontSize: 12, color: "var(--cf-text-secondary)" }}
                      >
                        {displayArtist(nextTrack)}
                      </div>
                    </div>
                  </button>
                ) : (
                  <div style={{ fontSize: 12.5, color: "var(--cf-text-muted)" }}>
                    Queue ends after this song.
                  </div>
                )}
              </div>
            </>
          ) : (
            <div
              style={{
                flex: 1,
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                textAlign: "center",
                color: "var(--cf-text-muted)",
                fontSize: 13,
                padding: 20,
              }}
            >
              Play any song to inspect its details and artwork here.
            </div>
          )}
        </div>
      ) : (
        <div
          className="cf-scroll"
          style={{ flex: 1, padding: "12px 10px 16px", display: "flex", flexDirection: "column", gap: 16 }}
        >
          {/* Now Playing section */}
          <div>
            <div
              style={{
                fontSize: 12,
                fontWeight: 600,
                color: "var(--cf-text-secondary)",
                padding: "0 8px 6px",
              }}
            >
              Now playing
            </div>
            {currentTrack ? (
              <div
                className="cf-queue-row"
                style={{ background: "var(--cf-accent-soft)" }}
              >
                <TrackArtwork
                  artworkPath={currentTrack.artworkPath}
                  fallbackSeed={displayTitle(currentTrack)}
                  size={44}
                  radius={6}
                />
                <div style={{ flex: 1, minWidth: 0 }}>
                  <div
                    className="cf-truncate"
                    style={{
                      fontSize: 13.5,
                      fontWeight: 600,
                      color: "var(--cf-accent)",
                    }}
                  >
                    {displayTitle(currentTrack)}
                  </div>
                  <div
                    className="cf-truncate"
                    style={{ fontSize: 12, color: "var(--cf-text-secondary)" }}
                  >
                    {displayArtist(currentTrack)}
                  </div>
                </div>
                <span
                  style={{
                    fontSize: 11.5,
                    color: "var(--cf-text-muted)",
                    fontVariantNumeric: "tabular-nums",
                  }}
                >
                  {formatDuration(currentTrack.durationMs)}
                </span>
              </div>
            ) : (
              <div style={{ fontSize: 12.5, color: "var(--cf-text-muted)", padding: "4px 8px" }}>
                Nothing currently playing.
              </div>
            )}
          </div>

          {/* Upcoming section */}
          <div>
            <div
              style={{
                fontSize: 12,
                fontWeight: 600,
                color: "var(--cf-text-secondary)",
                padding: "0 8px 6px",
              }}
            >
              Next from: {sourceLabel || "Queue"} ({upcomingItems.length})
            </div>

            {upcomingItems.length === 0 ? (
              <div style={{ fontSize: 12.5, color: "var(--cf-text-muted)", padding: "6px 8px" }}>
                No upcoming tracks queued.
              </div>
            ) : (
              upcomingItems.map(({ track, idx }, pos) => (
                <div
                  key={`${track.id}-${idx}`}
                  className="cf-queue-row"
                  onClick={() => onPlayQueueIndex(idx)}
                  title="Click to play now"
                >
                  <TrackArtwork
                    artworkPath={track.artworkPath}
                    fallbackSeed={displayTitle(track)}
                    size={40}
                    radius={6}
                  />
                  <div style={{ flex: 1, minWidth: 0 }}>
                    <div
                      className="cf-truncate"
                      style={{ fontSize: 13, fontWeight: 500, color: "var(--cf-text)" }}
                    >
                      {displayTitle(track)}
                    </div>
                    <div
                      className="cf-truncate"
                      style={{ fontSize: 11.5, color: "var(--cf-text-secondary)" }}
                    >
                      {displayArtist(track)}
                    </div>
                  </div>

                  <span
                    className="cf-queue-duration"
                    style={{
                      fontSize: 11.5,
                      color: "var(--cf-text-muted)",
                      fontVariantNumeric: "tabular-nums",
                    }}
                  >
                    {formatDuration(track.durationMs)}
                  </span>

                  <div
                    className="cf-queue-controls"
                    onClick={(e) => e.stopPropagation()}
                  >
                    <button
                      type="button"
                      className="cf-icon-btn"
                      style={{ padding: 4 }}
                      disabled={pos === 0}
                      onClick={() => onMoveQueueItem(idx, idx - 1)}
                      title="Move up"
                    >
                      <ArrowUp size={13} />
                    </button>
                    <button
                      type="button"
                      className="cf-icon-btn"
                      style={{ padding: 4 }}
                      disabled={pos === upcomingItems.length - 1}
                      onClick={() => onMoveQueueItem(idx, idx + 1)}
                      title="Move down"
                    >
                      <ArrowDown size={13} />
                    </button>
                    <button
                      type="button"
                      className="cf-icon-btn"
                      style={{ padding: 4 }}
                      onClick={() => onRemoveQueueItem(idx)}
                      title="Remove from queue"
                    >
                      <Trash2 size={13} />
                    </button>
                  </div>
                </div>
              ))
            )}
          </div>
        </div>
      )}
    </aside>
  );
};
