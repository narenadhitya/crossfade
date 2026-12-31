import React from "react";
import {
  Heart,
  ListMusic,
  PanelRight,
  Pause,
  Play,
  Repeat,
  Repeat1,
  Shuffle,
  SkipBack,
  SkipForward,
  Volume1,
  Volume2,
  VolumeX,
} from "lucide-react";
import { TrackArtwork } from "./Artwork";
import { displayArtist, displayTitle, formatDuration, primaryArtist, trackArtistNames } from "../utils/format";
import type { AccentTheme, RepeatMode, RightPanelMode, Track } from "../types";

interface PlayerBarProps {
  currentTrack: Track | null;
  isPlaying: boolean;
  positionMs: number;
  durationMs: number;
  volume: number;
  muted: boolean;
  shuffleEnabled: boolean;
  repeatMode: RepeatMode;
  rightPanelMode: RightPanelMode;
  accentTheme: AccentTheme;
  onTogglePlay: () => void;
  onPrev: () => void;
  onNext: () => void;
  onSeek: (ms: number) => void;
  onVolumeChange: (v: number) => void;
  onToggleMute: () => void;
  onToggleShuffle: () => void;
  onCycleRepeat: () => void;
  onToggleLike: (trackId: string) => void;
  onToggleRightPanel: (mode: Exclude<RightPanelMode, "none">) => void;
  onOpenAlbum: (album: string, artist: string) => void;
  onOpenArtist: (artist: string) => void;
}

export const PlayerBar: React.FC<PlayerBarProps> = ({
  currentTrack,
  isPlaying,
  positionMs,
  durationMs,
  volume,
  muted,
  shuffleEnabled,
  repeatMode,
  rightPanelMode,
  accentTheme,
  onTogglePlay,
  onPrev,
  onNext,
  onSeek,
  onVolumeChange,
  onToggleMute,
  onToggleShuffle,
  onCycleRepeat,
  onToggleLike,
  onToggleRightPanel,
  onOpenAlbum,
  onOpenArtist,
}) => {
  const effectiveDuration = Math.max(
    durationMs || currentTrack?.durationMs || 0,
    1
  );
  const clampedPos = Math.min(Math.max(positionMs, 0), effectiveDuration);
  const seekPct = currentTrack ? (clampedPos / effectiveDuration) * 100 : 0;
  const displayVol = muted ? 0 : volume;
  const volPct = Math.round(displayVol * 100);

  const VolumeIcon = muted || volume <= 0.001
    ? VolumeX
    : volume < 0.5
      ? Volume1
      : Volume2;

  const isDiamond = accentTheme === "diamond";
  const seekTrackBg = isDiamond
    ? `linear-gradient(90deg, #f8faff 0%, #c2e0ef ${seekPct * 0.45}%, #d2d5ef ${seekPct * 0.8}%, #f9f6f4 ${seekPct}%, rgba(236,236,238,0.16) ${seekPct}%)`
    : `linear-gradient(90deg, var(--cf-accent) 0%, var(--cf-accent) ${seekPct}%, rgba(236,236,238,0.16) ${seekPct}%)`;
  const volTrackBg = `linear-gradient(90deg, var(--cf-accent) 0%, var(--cf-accent) ${volPct}%, rgba(236,236,238,0.16) ${volPct}%)`;

  return (
    <footer className="cf-player">
      {/* Left: Current track */}
      <div
        style={{
          display: "flex",
          alignItems: "center",
          gap: 12,
          minWidth: 0,
        }}
      >
        {currentTrack ? (
          <>
            <button
              type="button"
              onClick={() => onToggleRightPanel("nowPlaying")}
              style={{
                border: "none",
                background: "transparent",
                padding: 0,
                cursor: "pointer",
                flexShrink: 0,
                borderRadius: 6,
                overflow: "hidden",
              }}
              title="Open Now Playing panel"
            >
              <TrackArtwork
                artworkPath={currentTrack.artworkPath}
                fallbackSeed={displayTitle(currentTrack)}
                size={52}
                radius={6}
              />
            </button>
            <div style={{ minWidth: 0, flex: 1 }}>
              <div
                className="cf-truncate cf-link-text"
                style={{
                  fontSize: 13.5,
                  fontWeight: 600,
                  color: "var(--cf-text)",
                }}
                onClick={() => {
                  if (currentTrack.album) {
                    onOpenAlbum(currentTrack.album, primaryArtist(currentTrack));
                  } else {
                    onOpenArtist(primaryArtist(currentTrack));
                  }
                }}
                title={displayTitle(currentTrack)}
              >
                {displayTitle(currentTrack)}
              </div>
              <div
                className="cf-truncate"
                style={{
                  fontSize: 12,
                  color: "var(--cf-text-secondary)",
                  marginTop: 2,
                }}
                title={displayArtist(currentTrack)}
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
              title={currentTrack.isLiked ? "Remove from Liked Songs" : "Save to Liked Songs"}
              aria-label="Toggle like"
            >
              <Heart
                size={17}
                fill={currentTrack.isLiked ? "currentColor" : "none"}
              />
            </button>
          </>
        ) : (
          <div style={{ display: "flex", alignItems: "center", gap: 12 }}>
            <div
              style={{
                width: 52,
                height: 52,
                borderRadius: 6,
                background: "var(--cf-bg-card)",
                border: "1px solid var(--cf-border)",
              }}
            />
            <div style={{ color: "var(--cf-text-muted)", fontSize: 13 }}>
              Nothing playing
            </div>
          </div>
        )}
      </div>

      {/* Center: Transport + seek */}
      <div
        style={{
          display: "flex",
          flexDirection: "column",
          alignItems: "center",
          gap: 6,
          width: "100%",
        }}
      >
        <div style={{ display: "flex", alignItems: "center", gap: 14 }}>
          <button
            type="button"
            className={`cf-icon-btn ${shuffleEnabled ? "is-active" : ""}`}
            onClick={onToggleShuffle}
            title={shuffleEnabled ? "Disable shuffle" : "Enable shuffle"}
            aria-label="Toggle shuffle"
          >
            <Shuffle size={17} />
          </button>

          <button
            type="button"
            className="cf-icon-btn"
            onClick={onPrev}
            disabled={!currentTrack}
            title="Previous (Ctrl+Left)"
            aria-label="Previous track"
          >
            <SkipBack size={19} fill="currentColor" />
          </button>

          <button
            type="button"
            className="cf-accent-btn"
            onClick={onTogglePlay}
            disabled={!currentTrack}
            style={{ width: 38, height: 38, borderRadius: "50%" }}
            title={isPlaying ? "Pause (Space)" : "Play (Space)"}
            aria-label={isPlaying ? "Pause" : "Play"}
          >
            {isPlaying ? (
              <Pause size={18} fill="currentColor" />
            ) : (
              <Play size={18} fill="currentColor" style={{ marginLeft: 2 }} />
            )}
          </button>

          <button
            type="button"
            className="cf-icon-btn"
            onClick={onNext}
            disabled={!currentTrack}
            title="Next (Ctrl+Right)"
            aria-label="Next track"
          >
            <SkipForward size={19} fill="currentColor" />
          </button>

          <button
            type="button"
            className={`cf-icon-btn ${repeatMode !== "OFF" ? "is-active" : ""}`}
            onClick={onCycleRepeat}
            title={`Repeat: ${repeatMode}`}
            aria-label="Cycle repeat mode"
          >
            {repeatMode === "ONE" ? <Repeat1 size={17} /> : <Repeat size={17} />}
          </button>
        </div>

        <div
          style={{
            display: "flex",
            alignItems: "center",
            gap: 10,
            width: "100%",
          }}
        >
          <span
            style={{
              fontSize: 11,
              color: "var(--cf-text-muted)",
              minWidth: 38,
              textAlign: "right",
              fontVariantNumeric: "tabular-nums",
            }}
          >
            {currentTrack ? formatDuration(clampedPos) : "0:00"}
          </span>
          <input
            type="range"
            className="cf-range"
            min={0}
            max={effectiveDuration}
            value={currentTrack ? Math.round(clampedPos) : 0}
            disabled={!currentTrack}
            onChange={(e) => onSeek(Number(e.target.value))}
            style={{ background: seekTrackBg }}
            aria-label="Seek position"
          />
          <span
            style={{
              fontSize: 11,
              color: "var(--cf-text-muted)",
              minWidth: 38,
              fontVariantNumeric: "tabular-nums",
            }}
          >
            {currentTrack ? formatDuration(effectiveDuration) : "0:00"}
          </span>
        </div>
      </div>

      {/* Right: Panels & Volume */}
      <div
        style={{
          display: "flex",
          alignItems: "center",
          justifyContent: "flex-end",
          gap: 8,
        }}
      >
        <button
          type="button"
          className={`cf-icon-btn ${rightPanelMode === "nowPlaying" ? "is-active" : ""}`}
          onClick={() => onToggleRightPanel("nowPlaying")}
          title="Now Playing view"
          aria-label="Toggle Now Playing panel"
        >
          <PanelRight size={18} />
        </button>

        <button
          type="button"
          className={`cf-icon-btn ${rightPanelMode === "queue" ? "is-active" : ""}`}
          onClick={() => onToggleRightPanel("queue")}
          title="Queue"
          aria-label="Toggle Queue panel"
        >
          <ListMusic size={18} />
        </button>

        <button
          type="button"
          className="cf-icon-btn"
          onClick={onToggleMute}
          title={muted ? "Unmute (M)" : "Mute (M)"}
          aria-label={muted ? "Unmute" : "Mute"}
        >
          <VolumeIcon size={18} />
        </button>

        <input
          type="range"
          className="cf-range"
          min={0}
          max={1}
          step={0.01}
          value={displayVol}
          onChange={(e) => onVolumeChange(Number(e.target.value))}
          style={{ width: 96, background: volTrackBg }}
          aria-label="Volume"
        />
      </div>
    </footer>
  );
};
