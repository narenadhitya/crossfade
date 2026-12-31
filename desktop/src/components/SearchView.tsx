import React, { useMemo, useState } from "react";
import { Clock, Heart, Play, X } from "lucide-react";
import { AlbumArtwork, ArtistArtwork, PlaylistArtwork, TrackArtwork } from "./Artwork";
import {
  displayAlbum,
  displayArtist,
  displayTitle,
  formatDuration,
} from "../utils/format";
import type {
  AlbumSummary,
  ArtistSummary,
  PlaylistSummary,
  Route,
  SearchFilter,
  Track,
} from "../types";

interface SearchViewProps {
  query: string;
  recentSearches: string[];
  tracks: Track[];
  playlists: PlaylistSummary[];
  artists: ArtistSummary[];
  albums: AlbumSummary[];
  currentTrackId: string | null;
  onSelectRecentSearch: (q: string) => void;
  onRemoveRecentSearch: (q: string) => void;
  onClearRecentSearches: () => void;
  onSubmitSearch: (q: string) => void;
  onNavigate: (route: Route) => void;
  onPlayTrack: (track: Track, contextTracks: Track[], contextLabel: string) => void;
  onPlayPlaylist: (key: string) => void;
  onToggleLike: (trackId: string) => void;
}

const SEARCH_FILTERS: { id: SearchFilter; label: string }[] = [
  { id: "ALL", label: "All" },
  { id: "SONGS", label: "Songs" },
  { id: "PLAYLISTS", label: "Playlists" },
  { id: "ARTISTS", label: "Artists" },
  { id: "ALBUMS", label: "Albums" },
];

export const SearchView: React.FC<SearchViewProps> = ({
  query,
  recentSearches,
  tracks,
  playlists,
  artists,
  albums,
  currentTrackId,
  onSelectRecentSearch,
  onRemoveRecentSearch,
  onClearRecentSearches,
  onSubmitSearch,
  onNavigate,
  onPlayTrack,
  onPlayPlaylist,
  onToggleLike,
}) => {
  const [filter, setFilter] = useState<SearchFilter>("ALL");
  const needle = query.trim().toLowerCase();

  const matchingTracks = useMemo(() => {
    if (!needle) return [];
    return tracks.filter(
      (t) =>
        displayTitle(t).toLowerCase().includes(needle) ||
        displayArtist(t).toLowerCase().includes(needle) ||
        displayAlbum(t).toLowerCase().includes(needle) ||
        t.fileName.toLowerCase().includes(needle),
    );
  }, [tracks, needle]);

  const matchingPlaylists = useMemo(() => {
    if (!needle) return [];
    return playlists.filter((p) => p.name.toLowerCase().includes(needle));
  }, [playlists, needle]);

  const matchingArtists = useMemo(() => {
    if (!needle) return [];
    return artists.filter((a) => a.name.toLowerCase().includes(needle));
  }, [artists, needle]);

  const matchingAlbums = useMemo(() => {
    if (!needle) return [];
    return albums.filter(
      (a) =>
        a.name.toLowerCase().includes(needle) ||
        a.artist.toLowerCase().includes(needle),
    );
  }, [albums, needle]);

  const topResult = useMemo(() => {
    if (matchingTracks.length > 0) return { type: "track" as const, item: matchingTracks[0] };
    if (matchingArtists.length > 0) return { type: "artist" as const, item: matchingArtists[0] };
    if (matchingPlaylists.length > 0) return { type: "playlist" as const, item: matchingPlaylists[0] };
    if (matchingAlbums.length > 0) return { type: "album" as const, item: matchingAlbums[0] };
    return null;
  }, [matchingTracks, matchingArtists, matchingPlaylists, matchingAlbums]);

  if (!needle) {
    return (
      <div className="cf-scroll" style={{ flex: 1, padding: "20px 24px 32px" }}>
        <h1 style={{ margin: "0 0 18px", fontSize: 24, fontWeight: 700, letterSpacing: "-0.02em" }}>
          Search
        </h1>

        {recentSearches.length > 0 && (
          <section style={{ marginBottom: 28 }}>
            <div
              style={{
                display: "flex",
                alignItems: "center",
                justifyContent: "space-between",
                marginBottom: 10,
              }}
            >
              <span style={{ fontSize: 16, fontWeight: 700 }}>Recent searches</span>
              <button
                type="button"
                className="cf-btn cf-btn-ghost"
                style={{ height: 28, padding: "0 8px", fontSize: 12 }}
                onClick={onClearRecentSearches}
              >
                Clear all
              </button>
            </div>
            <div style={{ display: "flex", flexDirection: "column", gap: 2 }}>
              {recentSearches.map((item) => (
                <div
                  key={item}
                  className="cf-lib-item"
                  onClick={() => onSelectRecentSearch(item)}
                  role="button"
                  tabIndex={0}
                >
                  <Clock size={16} style={{ color: "var(--cf-text-muted)", flexShrink: 0 }} />
                  <span style={{ flex: 1, fontSize: 13.5 }}>{item}</span>
                  <button
                    type="button"
                    className="cf-icon-btn"
                    style={{ padding: 4 }}
                    onClick={(e) => {
                      e.stopPropagation();
                      onRemoveRecentSearch(item);
                    }}
                    aria-label={`Remove ${item}`}
                  >
                    <X size={14} />
                  </button>
                </div>
              ))}
            </div>
          </section>
        )}

        <section>
          <div style={{ fontSize: 16, fontWeight: 700, marginBottom: 12 }}>
            Browse library
          </div>
          <div className="cf-quick-grid">
            {playlists.slice(0, 8).map((pl) => (
              <button
                key={pl.key}
                type="button"
                className="cf-quick-tile"
                onClick={() => onNavigate({ page: "playlist", key: pl.key })}
              >
                <PlaylistArtwork playlist={pl} size={58} radius={0} />
                <div className="cf-truncate" style={{ fontSize: 13.5, fontWeight: 600 }}>
                  {pl.name}
                </div>
              </button>
            ))}
          </div>
        </section>
      </div>
    );
  }

  const totalMatches =
    matchingTracks.length +
    matchingPlaylists.length +
    matchingArtists.length +
    matchingAlbums.length;

  return (
    <div className="cf-scroll" style={{ flex: 1, padding: "18px 24px 32px" }}>
      <div style={{ display: "flex", alignItems: "center", gap: 8, marginBottom: 20, flexWrap: "wrap" }}>
        {SEARCH_FILTERS.map((opt) => (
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

      {totalMatches === 0 ? (
        <div
          style={{
            padding: "64px 20px",
            textAlign: "center",
            color: "var(--cf-text-muted)",
          }}
        >
          <div style={{ fontSize: 18, fontWeight: 600, color: "var(--cf-text)", marginBottom: 6 }}>
            No results for “{query}”
          </div>
          <div style={{ fontSize: 13.5 }}>
            Try checking the spelling or searching by artist, album, or filename.
          </div>
        </div>
      ) : (
        <div style={{ display: "flex", flexDirection: "column", gap: 28 }}>
          {/* All view: Top Result + Songs side by side */}
          {filter === "ALL" && topResult && (
            <div
              style={{
                display: "grid",
                gridTemplateColumns: "minmax(260px, 360px) minmax(0, 1fr)",
                gap: 20,
              }}
            >
              <div>
                <div style={{ fontSize: 18, fontWeight: 700, marginBottom: 12 }}>
                  Top result
                </div>
                <div
                  className="cf-shelf-card"
                  style={{ padding: 18, gap: 12 }}
                  onClick={() => {
                    onSubmitSearch(query);
                    if (topResult.type === "track") {
                      onPlayTrack(topResult.item, matchingTracks, `Search: ${query}`);
                    } else if (topResult.type === "artist") {
                      onNavigate({ page: "artist", name: topResult.item.name });
                    } else if (topResult.type === "playlist") {
                      onNavigate({ page: "playlist", key: topResult.item.key });
                    } else {
                      onNavigate({
                        page: "album",
                        name: topResult.item.name,
                        artist: topResult.item.artist,
                      });
                    }
                  }}
                >
                  {topResult.type === "track" && (
                    <>
                      <TrackArtwork
                        artworkPath={topResult.item.artworkPath}
                        fallbackSeed={displayTitle(topResult.item)}
                        size={92}
                        radius={8}
                      />
                      <div>
                        <div style={{ fontSize: 22, fontWeight: 700, letterSpacing: "-0.02em" }}>
                          {displayTitle(topResult.item)}
                        </div>
                        <div style={{ fontSize: 13, color: "var(--cf-text-secondary)", marginTop: 4 }}>
                          Song • {displayArtist(topResult.item)}
                        </div>
                      </div>
                    </>
                  )}
                  {topResult.type === "artist" && (
                    <>
                      <ArtistArtwork
                        artworkPath={topResult.item.artworkPath}
                        artistName={topResult.item.name}
                        size={92}
                      />
                      <div>
                        <div style={{ fontSize: 22, fontWeight: 700 }}>{topResult.item.name}</div>
                        <div style={{ fontSize: 13, color: "var(--cf-text-secondary)", marginTop: 4 }}>
                          Artist
                        </div>
                      </div>
                    </>
                  )}
                  {topResult.type === "playlist" && (
                    <>
                      <PlaylistArtwork
                        playlist={topResult.item}
                        size={92}
                        radius={8}
                      />
                      <div>
                        <div style={{ fontSize: 22, fontWeight: 700 }}>{topResult.item.name}</div>
                        <div style={{ fontSize: 13, color: "var(--cf-text-secondary)", marginTop: 4 }}>
                          {topResult.item.subtitle}
                        </div>
                      </div>
                    </>
                  )}
                  {topResult.type === "album" && (
                    <>
                      <AlbumArtwork
                        artworkPath={topResult.item.artworkPath}
                        albumName={topResult.item.name}
                        size={92}
                        radius={8}
                      />
                      <div>
                        <div style={{ fontSize: 22, fontWeight: 700 }}>{topResult.item.name}</div>
                        <div style={{ fontSize: 13, color: "var(--cf-text-secondary)", marginTop: 4 }}>
                          Album • {topResult.item.artist}
                        </div>
                      </div>
                    </>
                  )}
                  <button
                    type="button"
                    className="cf-accent-btn cf-hover-play"
                    style={{
                      position: "absolute",
                      right: 18,
                      bottom: 18,
                      width: 44,
                      height: 44,
                      borderRadius: "50%",
                    }}
                    onClick={(e) => {
                      e.stopPropagation();
                      onSubmitSearch(query);
                      if (topResult.type === "track") {
                        onPlayTrack(topResult.item, matchingTracks, `Search: ${query}`);
                      } else if (topResult.type === "playlist") {
                        onPlayPlaylist(topResult.item.key);
                      } else if (topResult.type === "artist") {
                        onNavigate({ page: "artist", name: topResult.item.name });
                      } else {
                        onNavigate({
                          page: "album",
                          name: topResult.item.name,
                          artist: topResult.item.artist,
                        });
                      }
                    }}
                    aria-label="Open or play top result"
                  >
                    <Play size={18} fill="currentColor" style={{ marginLeft: 2 }} />
                  </button>
                </div>
              </div>

              {matchingTracks.length > 0 && (
                <div>
                  <div style={{ fontSize: 18, fontWeight: 700, marginBottom: 12 }}>
                    Songs
                  </div>
                  <div style={{ display: "flex", flexDirection: "column", gap: 2 }}>
                    {matchingTracks.slice(0, 4).map((track) => {
                      const active = track.id === currentTrackId;
                      return (
                        <div
                          key={track.id}
                          className="cf-queue-row"
                          style={{ background: active ? "var(--cf-accent-soft)" : undefined }}
                          onClick={() => {
                            onSubmitSearch(query);
                            onPlayTrack(track, matchingTracks, `Search: ${query}`);
                          }}
                        >
                          <TrackArtwork
                        artworkPath={track.artworkPath}
                        fallbackSeed={displayTitle(track)}
                        size={42}
                        radius={6}
                      />
                          <div style={{ flex: 1, minWidth: 0 }}>
                            <div
                              className="cf-truncate"
                              style={{
                                fontSize: 13.5,
                                fontWeight: 500,
                                color: active ? "var(--cf-accent)" : "var(--cf-text)",
                              }}
                            >
                              {displayTitle(track)}
                            </div>
                            <div className="cf-truncate" style={{ fontSize: 12, color: "var(--cf-text-secondary)" }}>
                              {displayArtist(track)}
                            </div>
                          </div>
                          <button
                            type="button"
                            className={`cf-icon-btn ${track.isLiked ? "is-active" : ""}`}
                            onClick={(e) => {
                              e.stopPropagation();
                              onToggleLike(track.id);
                            }}
                            aria-label="Toggle like"
                          >
                            <Heart size={15} fill={track.isLiked ? "currentColor" : "none"} />
                          </button>
                          <span style={{ fontSize: 12, color: "var(--cf-text-muted)", minWidth: 38, textAlign: "right", fontVariantNumeric: "tabular-nums" }}>
                            {formatDuration(track.durationMs)}
                          </span>
                        </div>
                      );
                    })}
                  </div>
                </div>
              )}
            </div>
          )}

          {/* Full songs list when Songs filter selected */}
          {filter === "SONGS" && matchingTracks.length > 0 && (
            <section>
              <div style={{ display: "flex", flexDirection: "column", gap: 2 }}>
                {matchingTracks.map((track) => {
                  const active = track.id === currentTrackId;
                  return (
                    <div
                      key={track.id}
                      className="cf-queue-row"
                      style={{ background: active ? "var(--cf-accent-soft)" : undefined }}
                      onClick={() => {
                        onSubmitSearch(query);
                        onPlayTrack(track, matchingTracks, `Search: ${query}`);
                      }}
                    >
                      <TrackArtwork
                        artworkPath={track.artworkPath}
                        fallbackSeed={displayTitle(track)}
                        size={42}
                        radius={6}
                      />
                      <div style={{ flex: 1, minWidth: 0 }}>
                        <div
                          className="cf-truncate"
                          style={{
                            fontSize: 13.5,
                            fontWeight: 500,
                            color: active ? "var(--cf-accent)" : "var(--cf-text)",
                          }}
                        >
                          {displayTitle(track)}
                        </div>
                        <div className="cf-truncate" style={{ fontSize: 12, color: "var(--cf-text-secondary)" }}>
                          {displayArtist(track)} • {displayAlbum(track)}
                        </div>
                      </div>
                      <button
                        type="button"
                        className={`cf-icon-btn ${track.isLiked ? "is-active" : ""}`}
                        onClick={(e) => {
                          e.stopPropagation();
                          onToggleLike(track.id);
                        }}
                      >
                        <Heart size={15} fill={track.isLiked ? "currentColor" : "none"} />
                      </button>
                      <span style={{ fontSize: 12, color: "var(--cf-text-muted)", minWidth: 38, textAlign: "right", fontVariantNumeric: "tabular-nums" }}>
                        {formatDuration(track.durationMs)}
                      </span>
                    </div>
                  );
                })}
              </div>
            </section>
          )}

          {/* Playlists */}
          {(filter === "ALL" || filter === "PLAYLISTS") && matchingPlaylists.length > 0 && (
            <section>
              <div style={{ fontSize: 18, fontWeight: 700, marginBottom: 12 }}>
                Playlists &amp; Folders
              </div>
              <div className="cf-shelf-grid">
                {matchingPlaylists.map((pl) => (
                  <button
                    key={pl.key}
                    type="button"
                    className="cf-shelf-card"
                    onClick={() => {
                      onSubmitSearch(query);
                      onNavigate({ page: "playlist", key: pl.key });
                    }}
                  >
                    <div style={{ width: "100%", aspectRatio: "1 / 1", borderRadius: 8, overflow: "hidden" }}>
                      <PlaylistArtwork playlist={pl} size="100%" radius={8} />
                    </div>
                    <div style={{ minWidth: 0 }}>
                      <div className="cf-truncate" style={{ fontSize: 13.5, fontWeight: 600 }}>
                        {pl.name}
                      </div>
                      <div className="cf-truncate" style={{ fontSize: 12, color: "var(--cf-text-secondary)" }}>
                        {pl.subtitle}
                      </div>
                    </div>
                  </button>
                ))}
              </div>
            </section>
          )}

          {/* Artists */}
          {(filter === "ALL" || filter === "ARTISTS") && matchingArtists.length > 0 && (
            <section>
              <div style={{ fontSize: 18, fontWeight: 700, marginBottom: 12 }}>
                Artists
              </div>
              <div className="cf-shelf-grid">
                {matchingArtists.map((artist) => (
                  <button
                    key={artist.name}
                    type="button"
                    className="cf-shelf-card"
                    onClick={() => {
                      onSubmitSearch(query);
                      onNavigate({ page: "artist", name: artist.name });
                    }}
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
                      <div style={{ fontSize: 12, color: "var(--cf-text-secondary)" }}>
                        Artist
                      </div>
                    </div>
                  </button>
                ))}
              </div>
            </section>
          )}

          {/* Albums */}
          {(filter === "ALL" || filter === "ALBUMS") && matchingAlbums.length > 0 && (
            <section>
              <div style={{ fontSize: 18, fontWeight: 700, marginBottom: 12 }}>
                Albums
              </div>
              <div className="cf-shelf-grid">
                {matchingAlbums.map((album) => (
                  <button
                    key={`${album.name}-${album.artist}`}
                    type="button"
                    className="cf-shelf-card"
                    onClick={() => {
                      onSubmitSearch(query);
                      onNavigate({
                        page: "album",
                        name: album.name,
                        artist: album.artist,
                      });
                    }}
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
                      <div className="cf-truncate" style={{ fontSize: 12, color: "var(--cf-text-secondary)" }}>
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
