import React, { useEffect, useMemo, useRef, useState } from "react";
import {
  ArrowUpDown,
  Clock,
  FolderOpen,
  Heart,
  MoreHorizontal,
  Pause,
  Pin,
  Play,
  Search,
  Shuffle,
  X,
} from "lucide-react";
import { AlbumArtwork, ArtistArtwork, PlaylistArtwork, TrackArtwork } from "./Artwork";
import { extractArtworkTint } from "../utils/color";
import { toAssetUrl } from "../api";
import {
  displayAlbum,
  displayArtist,
  displayTitle,
  formatDuration,
  formatRelativeTime,
  formatTotalDurationHuman,
} from "../utils/format";
import { sortTracks } from "./viewHelpers";
import type {
  ContextMenuItem,
  FolderPlaylist,
  PlaylistSummary,
  Route,
  Track,
  TrackSortOption,
} from "../types";

interface DetailViewProps {
  kind: "playlist" | "album" | "artist";
  playlist?: PlaylistSummary;
  subfolders?: FolderPlaylist[];
  albumMeta?: { name: string; artist: string; year: number; artworkPath: string | null };
  artistMeta?: { name: string; artworkPath: string | null; totalPlays: number; albumCount: number };
  tracks: Track[];
  currentTrackId: string | null;
  isPlaying: boolean;
  dynamicTintEnabled: boolean;
  onPlayTrack: (track: Track, contextTracks: Track[], contextLabel: string) => void;
  onTogglePlayPause: () => void;
  onPlayAll: (tracks: Track[], shuffle: boolean, contextLabel: string) => void;
  onToggleLike: (trackId: string) => void;
  onNavigate: (route: Route) => void;
  onOpenPlaylistContextMenu?: (e: React.MouseEvent, playlist: PlaylistSummary) => void;
  onOpenTrackContextMenu: (
    e: React.MouseEvent,
    track: Track,
    playlistContext?: PlaylistSummary,
  ) => void;
  onOpenMenu: (x: number, y: number, items: ContextMenuItem[]) => void;
}

const SORT_LABELS: Record<TrackSortOption, string> = {
  CUSTOM: "Custom order",
  TITLE_ASC: "Title (A–Z)",
  TITLE_DESC: "Title (Z–A)",
  ARTIST: "Artist",
  ALBUM: "Album",
  DURATION_ASC: "Shortest first",
  DURATION_DESC: "Longest first",
  DATE_ADDED_NEW: "Recently added",
  FILENAME: "Filename",
};

export const DetailView: React.FC<DetailViewProps> = ({
  kind,
  playlist,
  subfolders = [],
  albumMeta,
  artistMeta,
  tracks,
  currentTrackId,
  isPlaying,
  dynamicTintEnabled,
  onPlayTrack,
  onTogglePlayPause,
  onPlayAll,
  onToggleLike,
  onNavigate,
  onOpenPlaylistContextMenu,
  onOpenTrackContextMenu,
  onOpenMenu,
}) => {
  const [filterQuery, setFilterQuery] = useState("");
  const [sortOption, setSortOption] = useState<TrackSortOption>("CUSTOM");
  const [headerTint, setHeaderTint] = useState<string | null>(null);
  const sortBtnRef = useRef<HTMLButtonElement>(null);

  const title =
    kind === "playlist"
      ? playlist?.name || "Playlist"
      : kind === "album"
        ? albumMeta?.name || "Album"
        : artistMeta?.name || "Artist";

  const artworkSourcePath =
    kind === "playlist"
      ? playlist?.coverArtPath || playlist?.fallbackArtPaths?.[0] || null
      : kind === "album"
        ? albumMeta?.artworkPath || tracks.find((t) => t.artworkPath)?.artworkPath || null
        : artistMeta?.artworkPath || tracks.find((t) => t.artworkPath)?.artworkPath || null;

  useEffect(() => {
    setFilterQuery("");
    setSortOption("CUSTOM");
  }, [kind, playlist?.key, albumMeta?.name, artistMeta?.name]);

  useEffect(() => {
    let cancelled = false;
    if (!dynamicTintEnabled || !artworkSourcePath) {
      setHeaderTint(null);
      return;
    }
    const url = toAssetUrl(artworkSourcePath);
    if (!url) {
      setHeaderTint(null);
      return;
    }
    extractArtworkTint(url).then((tint) => {
      if (!cancelled) setHeaderTint(tint);
    });
    return () => {
      cancelled = true;
    };
  }, [dynamicTintEnabled, artworkSourcePath]);

  const totalDurationMs = useMemo(
    () => tracks.reduce((sum, t) => sum + (t.durationMs || 0), 0),
    [tracks],
  );

  const visibleTracks = useMemo(() => {
    const q = filterQuery.trim().toLowerCase();
    const filtered = q
      ? tracks.filter(
          (t) =>
            displayTitle(t).toLowerCase().includes(q) ||
            displayArtist(t).toLowerCase().includes(q) ||
            displayAlbum(t).toLowerCase().includes(q) ||
            t.fileName.toLowerCase().includes(q),
        )
      : tracks;
    return sortTracks(filtered, sortOption);
  }, [tracks, filterQuery, sortOption]);

  const isContextPlaying = useMemo(() => {
    if (!currentTrackId || !isPlaying) return false;
    return tracks.some((t) => t.id === currentTrackId);
  }, [tracks, currentTrackId, isPlaying]);

  const handleOpenSortMenu = () => {
    const rect = sortBtnRef.current?.getBoundingClientRect();
    const x = rect ? rect.right - 190 : 300;
    const y = rect ? rect.bottom + 6 : 260;
    onOpenMenu(
      Math.max(12, x),
      y,
      (Object.keys(SORT_LABELS) as TrackSortOption[]).map((opt) => ({
        id: `tsort-${opt}`,
        label: `${sortOption === opt ? "✓ " : ""}${SORT_LABELS[opt]}`,
        onClick: () => setSortOption(opt),
      })),
    );
  };

  const badgeLabel =
    kind === "playlist"
      ? playlist?.kind === "FOLDER"
        ? "Folder Playlist"
        : playlist?.kind === "LIKED"
          ? "Smart Playlist"
          : playlist?.kind === "ALL_SONGS"
            ? "Library"
            : "Playlist"
      : kind === "album"
        ? "Album"
        : "Artist";

  return (
    <div className="cf-scroll" style={{ flex: 1, display: "flex", flexDirection: "column" }}>
      {/* Hero Header */}
      <div
        style={{
          padding: "28px 28px 22px",
          background: headerTint
            ? `linear-gradient(180deg, ${headerTint} 0%, rgba(19,19,21,0) 100%)`
            : "linear-gradient(180deg, rgba(255,255,255,0.04) 0%, rgba(19,19,21,0) 100%)",
          display: "flex",
          alignItems: "flex-end",
          gap: 22,
          flexWrap: "wrap",
        }}
      >
        <div
          style={{
            width: 184,
            height: 184,
            borderRadius: kind === "artist" ? "50%" : 12,
            overflow: "hidden",
            flexShrink: 0,
            boxShadow: "0 16px 40px rgba(0, 0, 0, 0.45)",
            background: "var(--cf-bg-elevated)",
            display: "flex",
            alignItems: "center",
            justifyContent: "center",
          }}
        >
          {kind === "playlist" && playlist ? (
            <PlaylistArtwork playlist={playlist} size={184} radius={12} />
          ) : kind === "artist" ? (
            <ArtistArtwork
              artworkPath={artworkSourcePath}
              artistName={title}
              size={184}
            />
          ) : (
            <AlbumArtwork
              artworkPath={artworkSourcePath}
              albumName={title}
              size={184}
              radius={12}
            />
          )}
        </div>

        <div style={{ minWidth: 0, flex: 1 }}>
          <div
            style={{
              display: "inline-flex",
              alignItems: "center",
              gap: 6,
              fontSize: 12,
              fontWeight: 600,
              color: "var(--cf-text-secondary)",
              marginBottom: 8,
            }}
          >
            <span>{badgeLabel}</span>
            {kind === "playlist" &&
              playlist?.isPinned &&
              playlist.kind !== "LIKED" &&
              playlist.kind !== "ALL_SONGS" && (
                <Pin size={12} style={{ color: "var(--cf-accent)" }} />
              )}
          </div>

          <h1
            style={{
              margin: 0,
              fontSize: "clamp(28px, 4vw, 46px)",
              fontWeight: 800,
              letterSpacing: "-0.03em",
              lineHeight: 1.08,
            }}
          >
            {title}
          </h1>

          {kind === "playlist" && playlist?.description && (
            <p
              style={{
                margin: "8px 0 0",
                fontSize: 13.5,
                color: "var(--cf-text-secondary)",
                maxWidth: 640,
              }}
            >
              {playlist.description}
            </p>
          )}

          <div
            style={{
              marginTop: 10,
              fontSize: 13,
              color: "var(--cf-text-secondary)",
              display: "flex",
              alignItems: "center",
              gap: 6,
              flexWrap: "wrap",
            }}
          >
            {kind === "album" && albumMeta && (
              <>
                <span
                  className="cf-link-text"
                  style={{ color: "var(--cf-text)", fontWeight: 600 }}
                  onClick={() => onNavigate({ page: "artist", name: albumMeta.artist })}
                >
                  {albumMeta.artist}
                </span>
                {albumMeta.year > 0 && <span>• {albumMeta.year}</span>}
                <span>•</span>
              </>
            )}
            {kind === "artist" && artistMeta && (
              <>
                <span>
                  {artistMeta.albumCount}{" "}
                  {artistMeta.albumCount === 1 ? "album" : "albums"}
                </span>
                <span>•</span>
                <span>{artistMeta.totalPlays} plays</span>
                <span>•</span>
              </>
            )}
            <span>
              {tracks.length} {tracks.length === 1 ? "song" : "songs"}
            </span>
            {totalDurationMs > 0 && (
              <>
                <span>•</span>
                <span>{formatTotalDurationHuman(totalDurationMs)}</span>
              </>
            )}
          </div>
        </div>
      </div>

      {/* Action Row */}
      <div
        style={{
          display: "flex",
          alignItems: "center",
          justifyContent: "space-between",
          padding: "4px 28px 18px",
          gap: 12,
          flexWrap: "wrap",
        }}
      >
        <div style={{ display: "flex", alignItems: "center", gap: 12 }}>
          <button
            type="button"
            className="cf-accent-btn"
            style={{ width: 52, height: 52, borderRadius: "50%" }}
            disabled={visibleTracks.length === 0}
            onClick={() => {
              if (isContextPlaying) {
                onTogglePlayPause();
              } else {
                onPlayAll(visibleTracks, false, title);
              }
            }}
            aria-label={isContextPlaying ? "Pause" : "Play"}
            title={isContextPlaying ? "Pause" : "Play"}
          >
            {isContextPlaying ? (
              <Pause size={24} fill="currentColor" />
            ) : (
              <Play size={24} fill="currentColor" style={{ marginLeft: 3 }} />
            )}
          </button>

          <button
            type="button"
            className="cf-btn"
            disabled={visibleTracks.length === 0}
            onClick={() => onPlayAll(visibleTracks, true, title)}
          >
            <Shuffle size={15} />
            <span>Shuffle</span>
          </button>

          {kind === "playlist" && playlist && onOpenPlaylistContextMenu && (
            <button
              type="button"
              className="cf-icon-btn"
              onClick={(e) => onOpenPlaylistContextMenu(e, playlist)}
              title="More options"
              aria-label="Playlist options"
            >
              <MoreHorizontal size={22} />
            </button>
          )}
        </div>

        <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
          <div style={{ position: "relative", width: 200 }}>
            <Search
              size={14}
              style={{
                position: "absolute",
                left: 10,
                top: "50%",
                transform: "translateY(-50%)",
                color: "var(--cf-text-muted)",
                pointerEvents: "none",
              }}
            />
            <input
              className="cf-input"
              style={{ height: 32, paddingLeft: 30, paddingRight: 28, fontSize: 12.5 }}
              value={filterQuery}
              onChange={(e) => setFilterQuery(e.target.value)}
              placeholder="Filter songs..."
            />
            {filterQuery && (
              <button
                type="button"
                className="cf-icon-btn"
                style={{ position: "absolute", right: 2, top: 2, padding: 4 }}
                onClick={() => setFilterQuery("")}
                aria-label="Clear filter"
              >
                <X size={13} />
              </button>
            )}
          </div>

          <button
            ref={sortBtnRef}
            type="button"
            className="cf-btn"
            style={{ height: 32, padding: "0 12px", fontSize: 12.5 }}
            onClick={handleOpenSortMenu}
          >
            <ArrowUpDown size={13} />
            <span>{SORT_LABELS[sortOption]}</span>
          </button>
        </div>
      </div>

      {/* Subfolder cards for folder playlists */}
      {kind === "playlist" && subfolders.length > 0 && (
        <div style={{ padding: "0 28px 18px" }}>
          <div style={{ fontSize: 12.5, fontWeight: 600, color: "var(--cf-text-secondary)", marginBottom: 10 }}>
            Subfolders
          </div>
          <div style={{ display: "flex", gap: 10, flexWrap: "wrap" }}>
            {subfolders.map((sub) => (
              <button
                key={sub.folderPath}
                type="button"
                className="cf-btn"
                style={{ height: 38, borderRadius: 10, padding: "0 14px" }}
                onClick={() =>
                  onNavigate({
                    page: "playlist",
                    key: `folder:${sub.folderPath}`,
                  })
                }
              >
                <FolderOpen size={15} style={{ color: "var(--cf-accent)" }} />
                <span>{sub.displayName}</span>
              </button>
            ))}
          </div>
        </div>
      )}

      {/* Track Table */}
      <div style={{ padding: "0 16px 32px", flex: 1 }}>
        {visibleTracks.length === 0 ? (
          <div
            style={{
              padding: "48px 20px",
              textAlign: "center",
              fontSize: 13.5,
              color: "var(--cf-text-muted)",
            }}
          >
            {filterQuery
              ? `No songs match “${filterQuery}”.`
              : "No songs in this view yet."}
          </div>
        ) : (
          <>
            <div className="cf-track-header">
              <div style={{ textAlign: "center" }}>#</div>
              <div>Title</div>
              <div className="cf-track-col-album">Album</div>
              <div className="cf-track-col-meta">Added</div>
              <div />
              <div style={{ display: "flex", justifyContent: "flex-end" }}>
                <Clock size={14} />
              </div>
              <div />
            </div>

            <div style={{ marginTop: 4 }}>
              {visibleTracks.map((track, idx) => {
                const isCurrent = track.id === currentTrackId;
                return (
                  <div
                    key={track.id}
                    className={`cf-track-row ${isCurrent ? "is-playing" : ""}`}
                    onClick={() => onPlayTrack(track, visibleTracks, title)}
                    onContextMenu={(e) => onOpenTrackContextMenu(e, track, playlist)}
                  >
                    <div
                      style={{
                        display: "flex",
                        alignItems: "center",
                        justifyContent: "center",
                        fontVariantNumeric: "tabular-nums",
                        fontSize: 13,
                        color: isCurrent ? "var(--cf-accent)" : "var(--cf-text-muted)",
                      }}
                    >
                      <span className="cf-row-index">
                        {isCurrent ? (
                          <span className={`cf-eq ${!isPlaying ? "is-paused" : ""}`}>
                            <span />
                            <span />
                            <span />
                          </span>
                        ) : (
                          idx + 1
                        )}
                      </span>
                      <span className="cf-row-play-icon" style={{ color: "var(--cf-text)" }}>
                        {isCurrent && isPlaying ? (
                          <Pause size={14} fill="currentColor" />
                        ) : (
                          <Play size={14} fill="currentColor" />
                        )}
                      </span>
                    </div>

                    <div style={{ display: "flex", alignItems: "center", gap: 11, minWidth: 0 }}>
                      <TrackArtwork
                        artworkPath={track.artworkPath}
                        fallbackSeed={displayTitle(track)}
                        size={38}
                        radius={5}
                      />
                      <div style={{ minWidth: 0 }}>
                        <div
                          className="cf-truncate"
                          style={{
                            fontSize: 13.5,
                            fontWeight: 500,
                            color: isCurrent ? "var(--cf-accent)" : "var(--cf-text)",
                          }}
                        >
                          {displayTitle(track)}
                        </div>
                        <div
                          className="cf-truncate cf-link-text"
                          style={{ fontSize: 12, color: "var(--cf-text-secondary)" }}
                          onClick={(e) => {
                            e.stopPropagation();
                            onNavigate({ page: "artist", name: displayArtist(track) });
                          }}
                        >
                          {displayArtist(track)}
                        </div>
                      </div>
                    </div>

                    <div
                      className="cf-track-col-album cf-truncate cf-link-text"
                      style={{ fontSize: 13 }}
                      onClick={(e) => {
                        e.stopPropagation();
                        onNavigate({
                          page: "album",
                          name: displayAlbum(track),
                          artist: displayArtist(track),
                        });
                      }}
                    >
                      {displayAlbum(track)}
                    </div>

                    <div className="cf-track-col-meta cf-truncate" style={{ fontSize: 12.5 }}>
                      {formatRelativeTime(track.dateAdded)}
                    </div>

                    <div className={`cf-row-actions ${track.isLiked ? "is-liked" : ""}`}>
                      <button
                        type="button"
                        className={`cf-icon-btn ${track.isLiked ? "is-active" : ""}`}
                        onClick={(e) => {
                          e.stopPropagation();
                          onToggleLike(track.id);
                        }}
                        aria-label="Toggle like"
                      >
                        <Heart
                          size={15}
                          fill={track.isLiked ? "currentColor" : "none"}
                        />
                      </button>
                    </div>

                    <div
                      style={{
                        textAlign: "right",
                        fontSize: 12.5,
                        fontVariantNumeric: "tabular-nums",
                      }}
                    >
                      {formatDuration(track.durationMs)}
                    </div>

                    <div className="cf-row-actions">
                      <button
                        type="button"
                        className="cf-icon-btn"
                        onClick={(e) => {
                          e.stopPropagation();
                          onOpenTrackContextMenu(e, track, playlist);
                        }}
                        aria-label="Track options"
                      >
                        <MoreHorizontal size={16} />
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          </>
        )}
      </div>
    </div>
  );
};
