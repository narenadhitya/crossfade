import React, { useMemo, useState } from "react";
import { FolderOpen, Play } from "lucide-react";
import { AlbumArtwork, ArtistArtwork, PlaylistArtwork, TrackArtwork } from "./Artwork";
import { displayArtist, displayTitle } from "../utils/format";
import type {
  AlbumSummary,
  ArtistSummary,
  HomeFilter,
  PlaybackHistoryEntry,
  PlaylistSummary,
  Route,
  Track,
} from "../types";

interface HomeViewProps {
  hasMusicFolder: boolean;
  tracks: Track[];
  playlists: PlaylistSummary[];
  artists: ArtistSummary[];
  albums: AlbumSummary[];
  history: PlaybackHistoryEntry[];
  dynamicTint: string | null;
  onChooseMusicFolder: () => void;
  onNavigate: (route: Route) => void;
  onPlayPlaylist: (key: string) => void;
  onPlayTrack: (track: Track, contextTracks: Track[], contextLabel: string) => void;
  onOpenPlaylistContextMenu: (
    e: React.MouseEvent,
    playlist: PlaylistSummary,
  ) => void;
}

const HOME_FILTERS: { id: HomeFilter; label: string }[] = [
  { id: "ALL", label: "All" },
  { id: "PLAYLISTS", label: "Playlists" },
  { id: "ARTISTS", label: "Artists" },
  { id: "RECENT", label: "Recent" },
];

export const HomeView: React.FC<HomeViewProps> = ({
  hasMusicFolder,
  tracks,
  playlists,
  artists,
  albums,
  history,
  dynamicTint,
  onChooseMusicFolder,
  onNavigate,
  onPlayPlaylist,
  onPlayTrack,
  onOpenPlaylistContextMenu,
}) => {
  const [filter, setFilter] = useState<HomeFilter>("ALL");

  const quickPickPlaylists = useMemo(() => playlists.slice(0, 8), [playlists]);

  const recentlyPlayedTracks = useMemo(() => {
    const map = new Map<string, Track>();
    for (const t of tracks) map.set(t.id, t);
    const seen = new Set<string>();
    const result: Track[] = [];
    for (const entry of history) {
      if (seen.has(entry.trackId)) continue;
      const t = map.get(entry.trackId);
      if (t) {
        seen.add(entry.trackId);
        result.push(t);
        if (result.length >= 12) break;
      }
    }
    if (result.length === 0) {
      return [...tracks]
        .sort((a, b) => (b.lastPlayedAt || b.dateAdded) - (a.lastPlayedAt || a.dateAdded))
        .slice(0, 12);
    }
    return result;
  }, [tracks, history]);

  const greeting = useMemo(() => {
    const hr = new Date().getHours();
    if (hr < 12) return "Good morning";
    if (hr < 18) return "Good afternoon";
    return "Good evening";
  }, []);

  const showPlaylists = filter === "ALL" || filter === "PLAYLISTS";
  const showArtists = filter === "ALL" || filter === "ARTISTS";
  const showRecent = filter === "ALL" || filter === "RECENT";
  const showAlbums = filter === "ALL";

  return (
    <div
      className="cf-scroll"
      style={{
        flex: 1,
        padding: "20px 24px 32px",
        background: dynamicTint
          ? `radial-gradient(900px 320px at 18% 0%, ${dynamicTint}, transparent 72%), var(--cf-bg-base)`
          : "var(--cf-bg-base)",
      }}
    >
      {/* Header + Filter Chips */}
      <div style={{ display: "flex", flexDirection: "column", gap: 14, marginBottom: 22 }}>
        <h1
          style={{
            margin: 0,
            fontSize: 26,
            fontWeight: 700,
            letterSpacing: "-0.025em",
          }}
        >
          {greeting}
        </h1>

        <div style={{ display: "flex", alignItems: "center", gap: 8, flexWrap: "wrap" }}>
          {HOME_FILTERS.map((opt) => (
            <button
              key={opt.id}
              type="button"
              className={`cf-chip ${filter === opt.id ? "is-active" : ""}`}
              onClick={() => setFilter(opt.id)}
            >
              {opt.label}
            </button>
          ))}
        </div>
      </div>

      {/* Empty State */}
      {!hasMusicFolder && tracks.length === 0 ? (
        <div
          style={{
            maxWidth: 520,
            margin: "48px auto",
            padding: "36px 32px",
            borderRadius: 16,
            border: "1px solid var(--cf-border-strong)",
            background: "var(--cf-bg-card)",
            display: "flex",
            flexDirection: "column",
            alignItems: "center",
            textAlign: "center",
            gap: 14,
          }}
        >
          <div
            style={{
              width: 56,
              height: 56,
              borderRadius: 14,
              background: "var(--cf-accent-soft)",
              color: "var(--cf-accent)",
              display: "flex",
              alignItems: "center",
              justifyContent: "center",
            }}
          >
            <FolderOpen size={26} />
          </div>
          <h2 style={{ margin: 0, fontSize: 20, fontWeight: 700 }}>
            Add your local music folder
          </h2>
          <p
            style={{
              margin: 0,
              fontSize: 13.5,
              lineHeight: 1.55,
              color: "var(--cf-text-secondary)",
            }}
          >
            Choose a folder on your PC to build your Crossfade library. Subfolders
            automatically become playlists, and only local{" "}
            <strong style={{ color: "var(--cf-text)" }}>.m4a</strong> audio files
            are scanned offline.
          </p>
          <button
            type="button"
            className="cf-btn cf-btn-primary"
            style={{ height: 42, padding: "0 22px", marginTop: 4 }}
            onClick={onChooseMusicFolder}
          >
            <FolderOpen size={16} />
            <span>Choose Music Folder</span>
          </button>
        </div>
      ) : (
        <div style={{ display: "flex", flexDirection: "column", gap: 30 }}>
          {/* Quick-pick 2x4 grid */}
          {showPlaylists && quickPickPlaylists.length > 0 && (
            <section className="cf-quick-grid">
              {quickPickPlaylists.map((pl) => (
                <div
                  key={pl.key}
                  className="cf-quick-tile"
                  onClick={() => onNavigate({ page: "playlist", key: pl.key })}
                  onContextMenu={(e) => onOpenPlaylistContextMenu(e, pl)}
                  role="button"
                  tabIndex={0}
                  onKeyDown={(e) => {
                    if (e.key === "Enter" || e.key === " ") {
                      onNavigate({ page: "playlist", key: pl.key });
                    }
                  }}
                >
                  <PlaylistArtwork
                    playlist={pl}
                    size={58}
                    radius={0}
                  />
                  <div
                    className="cf-truncate"
                    style={{ flex: 1, fontSize: 13.5, fontWeight: 600 }}
                  >
                    {pl.name}
                  </div>
                  <button
                    type="button"
                    className="cf-accent-btn cf-hover-play"
                    style={{ width: 34, height: 34, borderRadius: "50%", flexShrink: 0 }}
                    onClick={(e) => {
                      e.stopPropagation();
                      onPlayPlaylist(pl.key);
                    }}
                    title={`Play ${pl.name}`}
                    aria-label={`Play ${pl.name}`}
                  >
                    <Play size={15} fill="currentColor" style={{ marginLeft: 1 }} />
                  </button>
                </div>
              ))}
            </section>
          )}

          {/* Recently Played */}
          {showRecent && recentlyPlayedTracks.length > 0 && (
            <section>
              <div style={{ fontSize: 19, fontWeight: 700, marginBottom: 14, letterSpacing: "-0.015em" }}>
                Recently Played
              </div>
              <div className="cf-shelf-grid">
                {recentlyPlayedTracks.map((track) => (
                  <div
                    key={track.id}
                    className="cf-shelf-card"
                    onClick={() => onPlayTrack(track, recentlyPlayedTracks, "Recently Played")}
                    role="button"
                    tabIndex={0}
                    onKeyDown={(e) => {
                      if (e.key === "Enter" || e.key === " ") {
                        onPlayTrack(track, recentlyPlayedTracks, "Recently Played");
                      }
                    }}
                  >
                    <div style={{ width: "100%", aspectRatio: "1 / 1", borderRadius: 8, overflow: "hidden" }}>
                      <TrackArtwork
                        artworkPath={track.artworkPath}
                        fallbackSeed={displayTitle(track)}
                        size="100%"
                        radius={8}
                      />
                    </div>
                    <button
                      type="button"
                      className="cf-accent-btn cf-hover-play"
                      style={{ width: 40, height: 40, borderRadius: "50%" }}
                      onClick={(e) => {
                        e.stopPropagation();
                        onPlayTrack(track, recentlyPlayedTracks, "Recently Played");
                      }}
                      aria-label={`Play ${displayTitle(track)}`}
                    >
                      <Play size={17} fill="currentColor" style={{ marginLeft: 2 }} />
                    </button>
                    <div style={{ minWidth: 0 }}>
                      <div className="cf-truncate" style={{ fontSize: 13.5, fontWeight: 600 }}>
                        {displayTitle(track)}
                      </div>
                      <div className="cf-truncate" style={{ fontSize: 12, color: "var(--cf-text-secondary)", marginTop: 2 }}>
                        {displayArtist(track)}
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            </section>
          )}

          {/* Your Playlists & Folders */}
          {showPlaylists && playlists.length > 0 && (
            <section>
              <div style={{ fontSize: 19, fontWeight: 700, marginBottom: 14, letterSpacing: "-0.015em" }}>
                Your Playlists &amp; Folders
              </div>
              <div className="cf-shelf-grid">
                {playlists.slice(0, 12).map((pl) => (
                  <div
                    key={pl.key}
                    className="cf-shelf-card"
                    onClick={() => onNavigate({ page: "playlist", key: pl.key })}
                    onContextMenu={(e) => onOpenPlaylistContextMenu(e, pl)}
                    role="button"
                    tabIndex={0}
                  >
                    <div style={{ width: "100%", aspectRatio: "1 / 1", borderRadius: 8, overflow: "hidden" }}>
                      <PlaylistArtwork
                        playlist={pl}
                        size="100%"
                        radius={8}
                      />
                    </div>
                    <button
                      type="button"
                      className="cf-accent-btn cf-hover-play"
                      style={{ width: 40, height: 40, borderRadius: "50%" }}
                      onClick={(e) => {
                        e.stopPropagation();
                        onPlayPlaylist(pl.key);
                      }}
                      aria-label={`Play ${pl.name}`}
                    >
                      <Play size={17} fill="currentColor" style={{ marginLeft: 2 }} />
                    </button>
                    <div style={{ minWidth: 0 }}>
                      <div className="cf-truncate" style={{ fontSize: 13.5, fontWeight: 600 }}>
                        {pl.name}
                      </div>
                      <div className="cf-truncate" style={{ fontSize: 12, color: "var(--cf-text-secondary)", marginTop: 2 }}>
                        {pl.subtitle}
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            </section>
          )}

          {/* Artists */}
          {showArtists && artists.length > 0 && (
            <section>
              <div style={{ fontSize: 19, fontWeight: 700, marginBottom: 14, letterSpacing: "-0.015em" }}>
                Artists
              </div>
              <div className="cf-shelf-grid">
                {artists.slice(0, 12).map((artist) => (
                  <button
                    key={artist.name}
                    type="button"
                    className="cf-shelf-card"
                    onClick={() => onNavigate({ page: "artist", name: artist.name })}
                  >
                    <div style={{ width: "100%", aspectRatio: "1 / 1", borderRadius: "50%", overflow: "hidden" }}>
                      <ArtistArtwork
                        artworkPath={artist.artworkPath}
                        artistName={artist.name}
                        size="100%"
                      />
                    </div>
                    <div style={{ minWidth: 0 }}>
                      <div className="cf-truncate" style={{ fontSize: 13.5, fontWeight: 600 }}>
                        {artist.name}
                      </div>
                      <div style={{ fontSize: 12, color: "var(--cf-text-secondary)", marginTop: 2 }}>
                        Artist • {artist.trackCount} {artist.trackCount === 1 ? "song" : "songs"}
                      </div>
                    </div>
                  </button>
                ))}
              </div>
            </section>
          )}

          {/* Albums */}
          {showAlbums && albums.length > 0 && (
            <section>
              <div style={{ fontSize: 19, fontWeight: 700, marginBottom: 14, letterSpacing: "-0.015em" }}>
                Albums
              </div>
              <div className="cf-shelf-grid">
                {albums.slice(0, 12).map((album) => (
                  <button
                    key={`${album.name}-${album.artist}`}
                    type="button"
                    className="cf-shelf-card"
                    onClick={() =>
                      onNavigate({
                        page: "album",
                        name: album.name,
                        artist: album.artist,
                      })
                    }
                  >
                    <div style={{ width: "100%", aspectRatio: "1 / 1", borderRadius: 8, overflow: "hidden" }}>
                      <AlbumArtwork
                        artworkPath={album.artworkPath}
                        albumName={album.name}
                        size="100%"
                        radius={8}
                      />
                    </div>
                    <div style={{ minWidth: 0 }}>
                      <div className="cf-truncate" style={{ fontSize: 13.5, fontWeight: 600 }}>
                        {album.name}
                      </div>
                      <div className="cf-truncate" style={{ fontSize: 12, color: "var(--cf-text-secondary)", marginTop: 2 }}>
                        {album.year > 0 ? `${album.year} • ` : ""}
                        {album.artist}
                      </div>
                    </div>
                  </button>
                ))}
              </div>
            </section>
          )}
        </div>
      )}
    </div>
  );
};
