import React, { useMemo, useRef, useState } from "react";
import {
  ArrowUpDown,
  FolderOpen,
  LayoutGrid,
  List,
  PanelLeftClose,
  Pin,
  Plus,
  Search,
  X,
} from "lucide-react";
import { LibraryIcon } from "./Icons";
import { AlbumArtwork, ArtistArtwork, PlaylistArtwork } from "./Artwork";
import { sortPlaylists } from "./viewHelpers";
import type {
  AlbumSummary,
  ArtistSummary,
  ContextMenuItem,
  LibraryFilter,
  LibrarySortOption,
  PlaylistSummary,
  Route,
} from "../types";

interface LibrarySidebarProps {
  playlists: PlaylistSummary[];
  artists: ArtistSummary[];
  albums: AlbumSummary[];
  route: Route;
  playingContextKey: string;
  isPlaying: boolean;
  width: number;
  collapsed: boolean;
  gridView: boolean;
  onWidthChange: (w: number) => void;
  onWidthCommit: (w: number) => void;
  onToggleCollapse: () => void;
  onToggleGridView: () => void;
  onNavigate: (route: Route) => void;
  onCreatePlaylist: () => void;
  onChooseMusicFolder: () => void;
  onOpenPlaylistContextMenu: (
    e: React.MouseEvent,
    playlist: PlaylistSummary,
  ) => void;
  onOpenMenu: (x: number, y: number, items: ContextMenuItem[]) => void;
}

const FILTER_OPTIONS: { id: LibraryFilter; label: string }[] = [
  { id: "ALL", label: "All" },
  { id: "PLAYLISTS", label: "Playlists" },
  { id: "FOLDERS", label: "Folders" },
  { id: "ARTISTS", label: "Artists" },
  { id: "ALBUMS", label: "Albums" },
];

const SORT_LABELS: Record<LibrarySortOption, string> = {
  RECENT: "Recents",
  PINNED_CUSTOM: "Custom order",
  NAME_ASC: "Alphabetical",
  MOST_SONGS: "Most songs",
  RECENTLY_ADDED: "Recently added",
};

export const LibrarySidebar: React.FC<LibrarySidebarProps> = ({
  playlists,
  artists,
  albums,
  route,
  playingContextKey,
  isPlaying,
  width,
  collapsed,
  gridView,
  onWidthChange,
  onWidthCommit,
  onToggleCollapse,
  onToggleGridView,
  onNavigate,
  onCreatePlaylist,
  onChooseMusicFolder,
  onOpenPlaylistContextMenu,
  onOpenMenu,
}) => {
  const [filter, setFilter] = useState<LibraryFilter>("ALL");
  const [sort, setSort] = useState<LibrarySortOption>("RECENT");
  const [searchOpen, setSearchOpen] = useState(false);
  const [query, setQuery] = useState("");
  const [isDragging, setIsDragging] = useState(false);
  const plusBtnRef = useRef<HTMLButtonElement>(null);
  const sortBtnRef = useRef<HTMLButtonElement>(null);

  const normalizedQuery = query.trim().toLowerCase();

  const filteredPlaylists = useMemo(() => {
    const byKind = playlists.filter((p) => {
      if (filter === "PLAYLISTS") {
        return p.kind === "LIKED" || p.kind === "ALL_SONGS" || p.kind === "CUSTOM";
      }
      if (filter === "FOLDERS") {
        return p.kind === "FOLDER";
      }
      if (filter === "ALL") return true;
      return false;
    });
    const searched = normalizedQuery
      ? byKind.filter((p) => p.name.toLowerCase().includes(normalizedQuery))
      : byKind;
    return sortPlaylists(searched, sort);
  }, [playlists, filter, normalizedQuery, sort]);

  const filteredArtists = useMemo(() => {
    if (filter !== "ARTISTS") return [];
    const list = normalizedQuery
      ? artists.filter((a) => a.name.toLowerCase().includes(normalizedQuery))
      : artists;
    return list;
  }, [artists, filter, normalizedQuery]);

  const filteredAlbums = useMemo(() => {
    if (filter !== "ALBUMS") return [];
    const list = normalizedQuery
      ? albums.filter(
          (a) =>
            a.name.toLowerCase().includes(normalizedQuery) ||
            a.artist.toLowerCase().includes(normalizedQuery),
        )
      : albums;
    return list;
  }, [albums, filter, normalizedQuery]);

  const handleOpenPlusMenu = () => {
    const rect = plusBtnRef.current?.getBoundingClientRect();
    const x = rect ? rect.left : 20;
    const y = rect ? rect.bottom + 6 : 100;
    onOpenMenu(x, y, [
      {
        id: "new-playlist",
        label: "New playlist",
        onClick: onCreatePlaylist,
      },
      {
        id: "choose-folder",
        label: "Choose music folder",
        onClick: onChooseMusicFolder,
      },
    ]);
  };

  const handleOpenSortMenu = () => {
    const rect = sortBtnRef.current?.getBoundingClientRect();
    const x = rect ? rect.left : 120;
    const y = rect ? rect.bottom + 6 : 140;
    onOpenMenu(
      x,
      y,
      (Object.keys(SORT_LABELS) as LibrarySortOption[]).map((opt) => ({
        id: `sort-${opt}`,
        label: `${sort === opt ? "✓ " : ""}${SORT_LABELS[opt]}`,
        onClick: () => setSort(opt),
      })),
    );
  };

  const handleStartResize = (e: React.MouseEvent) => {
    e.preventDefault();
    const startX = e.clientX;
    const startW = width;
    let latestW = startW;
    setIsDragging(true);

    const onMove = (moveEvent: MouseEvent) => {
      const next = Math.min(420, Math.max(240, startW + (moveEvent.clientX - startX)));
      latestW = next;
      onWidthChange(next);
    };

    const onUp = () => {
      setIsDragging(false);
      window.removeEventListener("mousemove", onMove);
      window.removeEventListener("mouseup", onUp);
      onWidthCommit(latestW);
    };

    window.addEventListener("mousemove", onMove);
    window.addEventListener("mouseup", onUp);
  };

  const panelWidth = collapsed ? 72 : width;

  return (
    <>
      <aside
        className="cf-panel"
        style={{ width: panelWidth, flexShrink: 0, transition: isDragging ? "none" : "width 180ms var(--cf-ease)" }}
      >
        <div
          className="cf-sidebar-header"
          style={{ justifyContent: collapsed ? "center" : "space-between" }}
        >
          <button
            type="button"
            className="cf-sidebar-title-btn"
            onClick={onToggleCollapse}
            title={collapsed ? "Expand Your Library" : "Collapse Your Library"}
          >
            <LibraryIcon size={21} filled={!collapsed} />
            {!collapsed && <span>Your Library</span>}
          </button>

          {!collapsed && (
            <div style={{ display: "flex", alignItems: "center", gap: 2 }}>
              <button
                ref={plusBtnRef}
                type="button"
                className="cf-icon-btn"
                onClick={handleOpenPlusMenu}
                title="Create playlist or choose folder"
                aria-label="Add to library"
              >
                <Plus size={18} />
              </button>
              <button
                type="button"
                className="cf-icon-btn"
                onClick={onToggleCollapse}
                title="Collapse sidebar"
                aria-label="Collapse sidebar"
              >
                <PanelLeftClose size={17} />
              </button>
            </div>
          )}
        </div>

        {!collapsed && (
          <>
            <div
              style={{
                display: "flex",
                alignItems: "center",
                gap: 6,
                padding: "2px 12px 8px",
                overflowX: "auto",
                scrollbarWidth: "none",
              }}
            >
              {FILTER_OPTIONS.map((opt) => (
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

            <div
              style={{
                display: "flex",
                alignItems: "center",
                justifyContent: "space-between",
                padding: "0 10px 6px",
                gap: 4,
              }}
            >
              {searchOpen ? (
                <div style={{ position: "relative", flex: 1 }}>
                  <input
                    className="cf-input"
                    style={{ height: 30, fontSize: 12.5, paddingLeft: 10, paddingRight: 28 }}
                    value={query}
                    onChange={(e) => setQuery(e.target.value)}
                    placeholder="Filter library..."
                    autoFocus
                  />
                  <button
                    type="button"
                    className="cf-icon-btn"
                    style={{ position: "absolute", right: 2, top: 2, padding: 4 }}
                    onClick={() => {
                      setQuery("");
                      setSearchOpen(false);
                    }}
                    aria-label="Close library filter"
                  >
                    <X size={13} />
                  </button>
                </div>
              ) : (
                <button
                  type="button"
                  className="cf-icon-btn"
                  onClick={() => setSearchOpen(true)}
                  title="Search in Your Library"
                  aria-label="Search in library"
                >
                  <Search size={15} />
                </button>
              )}

              <div style={{ display: "flex", alignItems: "center", gap: 2 }}>
                <button
                  ref={sortBtnRef}
                  type="button"
                  className="cf-btn cf-btn-ghost"
                  style={{ height: 28, padding: "0 8px", fontSize: 12, gap: 5 }}
                  onClick={handleOpenSortMenu}
                  title="Sort library"
                >
                  <ArrowUpDown size={13} />
                  <span>{SORT_LABELS[sort]}</span>
                </button>
                <button
                  type="button"
                  className="cf-icon-btn"
                  onClick={onToggleGridView}
                  title={gridView ? "Switch to list view" : "Switch to grid view"}
                  aria-label="Toggle library view mode"
                >
                  {gridView ? <List size={15} /> : <LayoutGrid size={15} />}
                </button>
              </div>
            </div>
          </>
        )}

        <div
          className="cf-scroll"
          style={{ flex: 1, padding: collapsed ? "4px 8px 12px" : gridView ? 0 : "0 8px 12px" }}
        >
          {/* Playlists & Folders */}
          {(filter === "ALL" || filter === "PLAYLISTS" || filter === "FOLDERS") && (
            <>
              {!collapsed && gridView ? (
                <div className="cf-lib-grid">
                  {filteredPlaylists.map((pl) => {
                    const isViewing = route.page === "playlist" && route.key === pl.key;
                    const isPlayingSource = playingContextKey === pl.key;
                    const active = isViewing || isPlayingSource;
                    return (
                      <button
                        key={pl.key}
                        type="button"
                        className={`cf-lib-grid-card ${isViewing ? "is-active" : ""} ${isPlayingSource ? "is-playing" : ""}`}
                        onClick={() => onNavigate({ page: "playlist", key: pl.key })}
                        onContextMenu={(e) => onOpenPlaylistContextMenu(e, pl)}
                        title={pl.name}
                      >
                        <PlaylistArtwork
                          playlist={pl}
                          size={96}
                          radius={8}
                        />
                        <div style={{ width: "100%", minWidth: 0 }}>
                          <div
                            className="cf-truncate"
                            style={{
                              fontSize: 12.5,
                              fontWeight: 500,
                              color: active ? "var(--cf-accent)" : "var(--cf-text)",
                            }}
                          >
                            {pl.name}
                          </div>
                          <div
                            className="cf-truncate"
                            style={{ fontSize: 11, color: "var(--cf-text-muted)", marginTop: 1 }}
                          >
                            {pl.isPinned && pl.kind !== "LIKED" && pl.kind !== "ALL_SONGS" ? "Pinned • " : ""}
                            {pl.trackCount} {pl.trackCount === 1 ? "song" : "songs"}
                          </div>
                        </div>
                      </button>
                    );
                  })}
                </div>
              ) : (
                filteredPlaylists.map((pl) => {
                  const isViewing = route.page === "playlist" && route.key === pl.key;
                  const isPlayingSource = playingContextKey === pl.key;
                  const active = isViewing || isPlayingSource;
                  const showPin = pl.isPinned && pl.kind !== "LIKED" && pl.kind !== "ALL_SONGS";
                  return (
                    <button
                      key={pl.key}
                      type="button"
                      className={`cf-lib-item ${isViewing ? "is-active" : ""} ${isPlayingSource ? "is-playing" : ""}`}
                      style={{ justifyContent: collapsed ? "center" : "flex-start" }}
                      onClick={() => onNavigate({ page: "playlist", key: pl.key })}
                      onContextMenu={(e) => onOpenPlaylistContextMenu(e, pl)}
                      title={collapsed ? `${pl.name} (${pl.trackCount})` : pl.name}
                    >
                      <PlaylistArtwork
                        playlist={pl}
                        size={collapsed ? 44 : 46}
                        radius={6}
                      />
                      {!collapsed && (
                        <div style={{ flex: 1, minWidth: 0 }}>
                          <div
                            className="cf-truncate"
                            style={{
                              fontSize: 13.5,
                              fontWeight: 500,
                              color: active ? "var(--cf-accent)" : "var(--cf-text)",
                            }}
                          >
                            {pl.name}
                          </div>
                          <div
                            style={{
                              display: "flex",
                              alignItems: "center",
                              gap: 5,
                              fontSize: 12,
                              color: "var(--cf-text-muted)",
                              marginTop: 2,
                            }}
                          >
                            {showPin && (
                              <Pin
                                size={11}
                                style={{ color: "var(--cf-accent)", flexShrink: 0 }}
                              />
                            )}
                            <span className="cf-truncate">{pl.subtitle}</span>
                          </div>
                        </div>
                      )}
                      {!collapsed && isPlayingSource && (
                        <span
                          className={`cf-eq ${!isPlaying ? "is-paused" : ""}`}
                          aria-label={isPlaying ? "Playing" : "Paused"}
                        >
                          <span />
                          <span />
                          <span />
                        </span>
                      )}
                    </button>
                  );
                })
              )}

              {filteredPlaylists.length === 0 && !collapsed && (
                <div
                  style={{
                    padding: "20px 12px",
                    textAlign: "center",
                    fontSize: 12.5,
                    color: "var(--cf-text-muted)",
                  }}
                >
                  {filter === "FOLDERS" ? (
                    <button
                      type="button"
                      className="cf-btn"
                      style={{ margin: "0 auto" }}
                      onClick={onChooseMusicFolder}
                    >
                      <FolderOpen size={14} /> Choose Folder
                    </button>
                  ) : (
                    "No matching items"
                  )}
                </div>
              )}
            </>
          )}

          {/* Artists */}
          {filter === "ARTISTS" &&
            filteredArtists.map((artist) => {
              const isViewing =
                route.page === "artist" && route.name === artist.name;
              const isPlayingSource =
                playingContextKey === `artist:${artist.name.toLowerCase()}`;
              const active = isViewing || isPlayingSource;
              return (
                <button
                  key={artist.name}
                  type="button"
                  className={`cf-lib-item ${isViewing ? "is-active" : ""} ${isPlayingSource ? "is-playing" : ""}`}
                  style={{ justifyContent: collapsed ? "center" : "flex-start" }}
                  onClick={() => onNavigate({ page: "artist", name: artist.name })}
                  title={artist.name}
                >
                  <ArtistArtwork
                    artworkPath={artist.artworkPath}
                    artistName={artist.name}
                    size={44}
                  />
                  {!collapsed && (
                    <div style={{ flex: 1, minWidth: 0 }}>
                      <div
                        className="cf-truncate"
                        style={{
                          fontSize: 13.5,
                          fontWeight: 500,
                          color: active ? "var(--cf-accent)" : "var(--cf-text)",
                        }}
                      >
                        {artist.name}
                      </div>
                      <div style={{ fontSize: 12, color: "var(--cf-text-muted)", marginTop: 2 }}>
                        Artist • {artist.trackCount}{" "}
                        {artist.trackCount === 1 ? "song" : "songs"}
                      </div>
                    </div>
                  )}
                  {!collapsed && isPlayingSource && (
                    <span
                      className={`cf-eq ${!isPlaying ? "is-paused" : ""}`}
                      aria-label={isPlaying ? "Playing" : "Paused"}
                    >
                      <span />
                      <span />
                      <span />
                    </span>
                  )}
                </button>
              );
            })}

          {/* Albums */}
          {filter === "ALBUMS" &&
            filteredAlbums.map((album) => {
              const isViewing =
                route.page === "album" &&
                route.name === album.name &&
                route.artist === album.artist;
              const isPlayingSource =
                playingContextKey ===
                `album:${album.name.toLowerCase()}::${album.artist.toLowerCase()}`;
              const active = isViewing || isPlayingSource;
              return (
                <button
                  key={`${album.name}-${album.artist}`}
                  type="button"
                  className={`cf-lib-item ${isViewing ? "is-active" : ""} ${isPlayingSource ? "is-playing" : ""}`}
                  style={{ justifyContent: collapsed ? "center" : "flex-start" }}
                  onClick={() =>
                    onNavigate({
                      page: "album",
                      name: album.name,
                      artist: album.artist,
                    })
                  }
                  title={album.name}
                >
                  <AlbumArtwork
                    artworkPath={album.artworkPath}
                    albumName={album.name}
                    size={44}
                    radius={6}
                  />
                  {!collapsed && (
                    <div style={{ flex: 1, minWidth: 0 }}>
                      <div
                        className="cf-truncate"
                        style={{
                          fontSize: 13.5,
                          fontWeight: 500,
                          color: active ? "var(--cf-accent)" : "var(--cf-text)",
                        }}
                      >
                        {album.name}
                      </div>
                      <div
                        className="cf-truncate"
                        style={{ fontSize: 12, color: "var(--cf-text-muted)", marginTop: 2 }}
                      >
                        Album • {album.artist}
                      </div>
                    </div>
                  )}
                  {!collapsed && isPlayingSource && (
                    <span
                      className={`cf-eq ${!isPlaying ? "is-paused" : ""}`}
                      aria-label={isPlaying ? "Playing" : "Paused"}
                    >
                      <span />
                      <span />
                      <span />
                    </span>
                  )}
                </button>
              );
            })}
        </div>
      </aside>

      {!collapsed && (
        <div
          className={`cf-resize-handle ${isDragging ? "is-dragging" : ""}`}
          onMouseDown={handleStartResize}
          title="Drag to resize library sidebar"
        />
      )}
    </>
  );
};
