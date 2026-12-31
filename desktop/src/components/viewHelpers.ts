import {
  ALL_SONGS_KEY,
  LIKED_KEY,
  customKey,
  folderKey,
  type AlbumSummary,
  type ArtistSummary,
  type CustomPlaylist,
  type FolderPlaylist,
  type LibrarySortOption,
  type PlaylistSummary,
  type Track,
  type TrackSortOption,
  type UserSettings,
} from "../types";
import { displayAlbum, displayArtist, displayTitle, trackArtistNames } from "../utils/format";

export function filterVisibleTracks(
  tracks: Track[],
  settings: Pick<UserSettings, "hideShortClips" | "minDurationSec">,
): Track[] {
  if (!settings.hideShortClips || settings.minDurationSec <= 0) {
    return tracks;
  }
  const minMs = settings.minDurationSec * 1000;
  return tracks.filter((t) => t.durationMs >= minMs);
}

function collectFallbackArts(tracks: Track[], max = 4): string[] {
  const seen = new Set<string>();
  const arts: string[] = [];
  for (const t of tracks) {
    if (t.artworkPath && !seen.has(t.artworkPath)) {
      seen.add(t.artworkPath);
      arts.push(t.artworkPath);
      if (arts.length >= max) break;
    }
  }
  return arts;
}

function sumDuration(tracks: Track[]): number {
  let total = 0;
  for (const t of tracks) total += t.durationMs || 0;
  return total;
}

function maxDateAdded(tracks: Track[]): number {
  let latest = 0;
  for (const t of tracks) {
    if (t.dateAdded > latest) latest = t.dateAdded;
  }
  return latest;
}

export function buildPlaylistSummaries(
  tracks: Track[],
  folders: FolderPlaylist[],
  customPlaylists: CustomPlaylist[],
): PlaylistSummary[] {
  const trackMap = new Map<string, Track>();
  const tracksByFolder = new Map<string, Track[]>();
  const childFoldersByParent = new Map<string, FolderPlaylist[]>();

  for (const t of tracks) {
    trackMap.set(t.id, t);
    const list = tracksByFolder.get(t.folderPath);
    if (list) list.push(t);
    else tracksByFolder.set(t.folderPath, [t]);
  }

  for (const f of folders) {
    if (f.parentFolderPath) {
      const list = childFoldersByParent.get(f.parentFolderPath);
      if (list) list.push(f);
      else childFoldersByParent.set(f.parentFolderPath, [f]);
    }
  }

  const likedTracks = tracks.filter((t) => t.isLiked);
  const likedSummary: PlaylistSummary = {
    key: LIKED_KEY,
    id: LIKED_KEY,
    kind: "LIKED",
    name: "Liked Songs",
    subtitle: `Playlist • ${likedTracks.length} ${likedTracks.length === 1 ? "song" : "songs"}`,
    fallbackArtPaths: collectFallbackArts(likedTracks),
    trackCount: likedTracks.length,
    totalDurationMs: sumDuration(likedTracks),
    isPinned: true,
    pinOrder: -2,
    sortOrder: -2,
    lastOpenedAt: Number.MAX_SAFE_INTEGER - 1,
    dateAdded: maxDateAdded(likedTracks),
  };

  const allSummary: PlaylistSummary = {
    key: ALL_SONGS_KEY,
    id: ALL_SONGS_KEY,
    kind: "ALL_SONGS",
    name: "All Songs",
    subtitle: `Library • ${tracks.length} ${tracks.length === 1 ? "song" : "songs"}`,
    fallbackArtPaths: collectFallbackArts(tracks),
    trackCount: tracks.length,
    totalDurationMs: sumDuration(tracks),
    isPinned: true,
    pinOrder: -1,
    sortOrder: -1,
    lastOpenedAt: Number.MAX_SAFE_INTEGER - 2,
    dateAdded: maxDateAdded(tracks),
  };

  const customSummaries: PlaylistSummary[] = customPlaylists.map((pl) => {
    const plTracks: Track[] = [];
    for (const id of pl.trackIds) {
      const t = trackMap.get(id);
      if (t) plTracks.push(t);
    }
    return {
      key: customKey(pl.id),
      id: pl.id,
      kind: "CUSTOM",
      name: pl.name,
      subtitle: `Playlist • ${plTracks.length} ${plTracks.length === 1 ? "song" : "songs"}`,
      coverArtPath: pl.coverArtPath,
      fallbackArtPaths: collectFallbackArts(plTracks),
      trackCount: plTracks.length,
      totalDurationMs: sumDuration(plTracks),
      isPinned: pl.isPinned,
      pinOrder: pl.pinOrder,
      sortOrder: pl.sortOrder,
      lastOpenedAt: pl.lastOpenedAt,
      dateAdded: pl.createdAt,
      description: pl.description,
    };
  });

  // Compute direct + nested tracks for each folder
  const folderSubtreeTracks = (folderPath: string, visited = new Set<string>()): Track[] => {
    if (visited.has(folderPath)) return [];
    visited.add(folderPath);
    const direct = tracksByFolder.get(folderPath) ?? [];
    const children = childFoldersByParent.get(folderPath) ?? [];
    if (children.length === 0) return direct;
    const combined = [...direct];
    for (const child of children) {
      combined.push(...folderSubtreeTracks(child.folderPath, visited));
    }
    return combined;
  };

  const folderSummaries: PlaylistSummary[] = folders.map((f) => {
    const directTracks = tracksByFolder.get(f.folderPath) ?? [];
    const allFolderTracks = folderSubtreeTracks(f.folderPath);
    const hasSubfolders = (childFoldersByParent.get(f.folderPath)?.length ?? 0) > 0;
    const displayTracks = directTracks.length > 0 ? directTracks : allFolderTracks;
    return {
      key: folderKey(f.folderPath),
      id: f.folderPath,
      kind: "FOLDER",
      name: f.displayName,
      subtitle: `Folder • ${allFolderTracks.length} ${allFolderTracks.length === 1 ? "song" : "songs"}`,
      folderPath: f.folderPath,
      parentFolderPath: f.parentFolderPath,
      coverArtPath: f.coverArtPath,
      fallbackArtPaths: collectFallbackArts(displayTracks),
      trackCount: allFolderTracks.length,
      totalDurationMs: sumDuration(allFolderTracks),
      isPinned: f.isPinned,
      pinOrder: f.pinOrder,
      sortOrder: f.sortOrder,
      lastOpenedAt: f.lastOpenedAt,
      dateAdded: maxDateAdded(allFolderTracks),
      hasSubfolders,
      hasCustomCover: f.hasCustomCover,
    };
  });

  return [likedSummary, allSummary, ...customSummaries, ...folderSummaries];
}

export function getTracksForPlaylistKey(
  key: string,
  tracks: Track[],
  folders: FolderPlaylist[],
  customPlaylists: CustomPlaylist[],
  includeSubfolders = false,
): Track[] {
  if (key === LIKED_KEY) {
    return [...tracks]
      .filter((t) => t.isLiked)
      .sort((a, b) => (b.likedAt || 0) - (a.likedAt || 0));
  }
  if (key === ALL_SONGS_KEY) {
    return tracks;
  }
  if (key.startsWith("custom:")) {
    const id = key.slice("custom:".length);
    const pl = customPlaylists.find((p) => p.id === id);
    if (!pl) return [];
    const map = new Map<string, Track>();
    for (const t of tracks) map.set(t.id, t);
    const result: Track[] = [];
    for (const tid of pl.trackIds) {
      const t = map.get(tid);
      if (t) result.push(t);
    }
    return result;
  }
  if (key.startsWith("folder:")) {
    const path = key.slice("folder:".length);
    if (!includeSubfolders) {
      return tracks.filter((t) => t.folderPath === path);
    }
    const allowed = new Set<string>([path]);
    let changed = true;
    while (changed) {
      changed = false;
      for (const f of folders) {
        if (f.parentFolderPath && allowed.has(f.parentFolderPath) && !allowed.has(f.folderPath)) {
          allowed.add(f.folderPath);
          changed = true;
        }
      }
    }
    return tracks.filter((t) => allowed.has(t.folderPath));
  }
  return [];
}

export function buildArtistSummaries(tracks: Track[]): ArtistSummary[] {
  const map = new Map<
    string,
    {
      nameCounts: Map<string, number>;
      trackIds: Set<string>;
      albums: Set<string>;
      totalDurationMs: number;
      artworkPath: string | null;
      totalPlays: number;
    }
  >();

  for (const t of tracks) {
    for (const rawName of trackArtistNames(t)) {
      const key = rawName.toLowerCase();
      let entry = map.get(key);
      if (!entry) {
        entry = {
          nameCounts: new Map(),
          trackIds: new Set(),
          albums: new Set(),
          totalDurationMs: 0,
          artworkPath: null,
          totalPlays: 0,
        };
        map.set(key, entry);
      }
      entry.nameCounts.set(rawName, (entry.nameCounts.get(rawName) ?? 0) + 1);
      if (!entry.trackIds.has(t.id)) {
        entry.trackIds.add(t.id);
        entry.totalDurationMs += t.durationMs || 0;
        entry.totalPlays += t.playCount || 0;
        if (t.album?.trim()) entry.albums.add(t.album.trim().toLowerCase());
        if (!entry.artworkPath && t.artworkPath) entry.artworkPath = t.artworkPath;
      }
    }
  }

  return Array.from(map.values())
    .map((e) => {
      let canonicalName = "Unknown Artist";
      let bestCount = -1;
      e.nameCounts.forEach((count, name) => {
        if (count > bestCount) {
          bestCount = count;
          canonicalName = name;
        }
      });
      return {
        name: canonicalName,
        trackCount: e.trackIds.size,
        albumCount: e.albums.size,
        totalDurationMs: e.totalDurationMs,
        artworkPath: e.artworkPath,
        totalPlays: e.totalPlays,
      };
    })
    .sort((a, b) => a.name.localeCompare(b.name));
}

export function buildAlbumSummaries(tracks: Track[]): AlbumSummary[] {
  const map = new Map<
    string,
    {
      name: string;
      artistCounts: Map<string, number>;
      year: number;
      trackCount: number;
      totalDurationMs: number;
      artworkPath: string | null;
    }
  >();

  for (const t of tracks) {
    const albumName = displayAlbum(t);
    const key = albumName.toLowerCase();
    let entry = map.get(key);
    if (!entry) {
      entry = {
        name: albumName,
        artistCounts: new Map(),
        year: t.year || 0,
        trackCount: 0,
        totalDurationMs: 0,
        artworkPath: t.artworkPath,
      };
      map.set(key, entry);
    }
    entry.trackCount += 1;
    entry.totalDurationMs += t.durationMs || 0;
    for (const artistName of trackArtistNames(t)) {
      entry.artistCounts.set(artistName, (entry.artistCounts.get(artistName) ?? 0) + 1);
    }
    if (!entry.artworkPath && t.artworkPath) entry.artworkPath = t.artworkPath;
    if (t.year > 0 && (entry.year === 0 || t.year < entry.year)) entry.year = t.year;
  }

  return Array.from(map.values())
    .map((e) => {
      let dominantArtist = "Unknown Artist";
      let bestCount = -1;
      e.artistCounts.forEach((count, name) => {
        if (count > bestCount) {
          bestCount = count;
          dominantArtist = name;
        }
      });
      return {
        name: e.name,
        artist: dominantArtist,
        year: e.year,
        trackCount: e.trackCount,
        totalDurationMs: e.totalDurationMs,
        artworkPath: e.artworkPath,
      };
    })
    .sort((a, b) => a.name.localeCompare(b.name));
}

export function sortPlaylists(
  items: PlaylistSummary[],
  sort: LibrarySortOption,
): PlaylistSummary[] {
  return [...items].sort((a, b) => {
    // Liked Songs and All Songs stay at top
    const rank = (p: PlaylistSummary) =>
      p.kind === "LIKED" ? 0 : p.kind === "ALL_SONGS" ? 1 : p.isPinned ? 2 : 3;
    const ra = rank(a);
    const rb = rank(b);
    if (ra !== rb) return ra - rb;

    if (ra === 2 && rb === 2 && sort === "PINNED_CUSTOM") {
      return (a.pinOrder ?? 0) - (b.pinOrder ?? 0);
    }

    switch (sort) {
      case "NAME_ASC":
        return a.name.localeCompare(b.name);
      case "MOST_SONGS":
        return b.trackCount - a.trackCount || a.name.localeCompare(b.name);
      case "RECENTLY_ADDED":
        return b.dateAdded - a.dateAdded || a.name.localeCompare(b.name);
      case "PINNED_CUSTOM":
        return a.sortOrder - b.sortOrder || a.name.localeCompare(b.name);
      case "RECENT":
      default:
        return b.lastOpenedAt - a.lastOpenedAt || a.name.localeCompare(b.name);
    }
  });
}

export function sortTracks(tracks: Track[], sort: TrackSortOption): Track[] {
  if (sort === "CUSTOM") return tracks;
  const copy = [...tracks];
  copy.sort((a, b) => {
    switch (sort) {
      case "TITLE_ASC":
        return displayTitle(a).localeCompare(displayTitle(b));
      case "TITLE_DESC":
        return displayTitle(b).localeCompare(displayTitle(a));
      case "ARTIST":
        return (
          displayArtist(a).localeCompare(displayArtist(b)) ||
          displayTitle(a).localeCompare(displayTitle(b))
        );
      case "ALBUM":
        return (
          displayAlbum(a).localeCompare(displayAlbum(b)) ||
          (a.trackNumber || 0) - (b.trackNumber || 0) ||
          displayTitle(a).localeCompare(displayTitle(b))
        );
      case "DURATION_ASC":
        return a.durationMs - b.durationMs;
      case "DURATION_DESC":
        return b.durationMs - a.durationMs;
      case "DATE_ADDED_NEW":
        return b.dateAdded - a.dateAdded;
      case "FILENAME":
        return a.fileName.localeCompare(b.fileName);
      default:
        return 0;
    }
  });
  return copy;
}

export function shuffleIds(ids: string[], keepFirstId?: string): string[] {
  const arr = [...ids];
  if (keepFirstId) {
    const idx = arr.indexOf(keepFirstId);
    if (idx !== -1) arr.splice(idx, 1);
  }
  for (let i = arr.length - 1; i > 0; i -= 1) {
    const j = Math.floor(Math.random() * (i + 1));
    const tmp = arr[i];
    arr[i] = arr[j];
    arr[j] = tmp;
  }
  if (keepFirstId) {
    arr.unshift(keepFirstId);
  }
  return arr;
}
