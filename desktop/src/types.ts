export type RepeatMode = "OFF" | "ALL" | "ONE";
export type AccentTheme = "emerald" | "green" | "diamond";

export type HomeFilter = "ALL" | "PLAYLISTS" | "ARTISTS" | "RECENT" | "ALBUMS";
export type LibraryFilter = "ALL" | "FOLDERS" | "PLAYLISTS" | "ARTISTS" | "ALBUMS";
export type LibrarySortOption =
  | "RECENT"
  | "PINNED_CUSTOM"
  | "NAME_ASC"
  | "MOST_SONGS"
  | "RECENTLY_ADDED";

export type TrackSortOption =
  | "CUSTOM"
  | "TITLE_ASC"
  | "TITLE_DESC"
  | "ARTIST"
  | "ALBUM"
  | "DURATION_ASC"
  | "DURATION_DESC"
  | "DATE_ADDED_NEW"
  | "FILENAME";

export type SearchFilter = "ALL" | "SONGS" | "PLAYLISTS" | "ARTISTS" | "ALBUMS";
export type PlaylistKind = "LIKED" | "ALL_SONGS" | "FOLDER" | "CUSTOM";
export type RightPanelMode = "none" | "nowPlaying" | "queue";
export type TrayAction = "toggle-play" | "next" | "prev";

export interface Track {
  id: string;
  path: string;
  fileName: string;
  folderPath: string;
  title: string;
  artist: string;
  album: string;
  trackNumber: number;
  year: number;
  durationMs: number;
  dateAdded: number;
  fileSize: number;
  mimeType: string;
  artworkPath: string | null;
  hasCustomCover: boolean;
  hasTagOverride: boolean;
  isLiked: boolean;
  likedAt: number;
  playCount: number;
  lastPlayedAt: number;
}

export interface FolderPlaylist {
  folderPath: string;
  parentFolderPath: string | null;
  folderName: string;
  displayName: string;
  coverArtPath: string | null;
  hasCustomCover: boolean;
  isPinned: boolean;
  pinOrder: number;
  sortOrder: number;
  lastOpenedAt: number;
  dateAdded: number;
}

export interface CustomPlaylist {
  id: string;
  name: string;
  description: string;
  coverArtPath: string | null;
  isPinned: boolean;
  pinOrder: number;
  sortOrder: number;
  lastOpenedAt: number;
  createdAt: number;
  trackIds: string[];
}

export interface PlaybackHistoryEntry {
  id: number;
  trackId: string;
  playlistKey: string;
  playedAt: number;
}

export interface UserSettings {
  parentFolderPath: string | null;
  parentFolderName: string | null;
  autoRescanOnLaunch: boolean;
  hideShortClips: boolean;
  minDurationSec: number;
  crossfadeSeconds: number;
  dynamicTintEnabled: boolean;
  libraryGridView: boolean;
  accentTheme: AccentTheme;
  closeToTray: boolean;
  volume: number;
}

export type SettingsPatch = {
  parentFolderPath?: string | null;
  parentFolderName?: string | null;
  autoRescanOnLaunch?: boolean;
  hideShortClips?: boolean;
  minDurationSec?: number;
  crossfadeSeconds?: number;
  dynamicTintEnabled?: boolean;
  libraryGridView?: boolean;
  accentTheme?: AccentTheme;
  closeToTray?: boolean;
  volume?: number;
};

export interface SavedPlaybackState {
  queueIds: string[];
  currentIndex: number;
  positionMs: number;
  shuffleEnabled: boolean;
  repeatMode: RepeatMode;
  playlistContextKey: string;
  playlistContextName: string;
}

export interface LibrarySnapshot {
  tracks: Track[];
  folders: FolderPlaylist[];
  customPlaylists: CustomPlaylist[];
  recentSearches: string[];
  recentHistory: PlaybackHistoryEntry[];
  settings: UserSettings;
  playbackState: SavedPlaybackState;
}

export interface ScanProgress {
  isScanning: boolean;
  scannedCount: number;
  statusText: string;
  lastScanError: string | null;
}

export interface ScanResult {
  scannedCount: number;
  addedCount: number;
  removedCount: number;
  error: string | null;
}

export interface TagEditInput {
  trackId: string;
  title: string;
  artist: string;
  album: string;
  trackNumber: number;
  year: number;
  newCoverPath?: string | null;
}

export interface CustomPlaylistPatch {
  name?: string;
  description?: string;
  isPinned?: boolean;
  pinOrder?: number;
  sortOrder?: number;
  lastOpenedAt?: number;
}

export interface FolderMetaPatch {
  displayName?: string;
  isPinned?: boolean;
  pinOrder?: number;
  sortOrder?: number;
  lastOpenedAt?: number;
}

export interface PlaylistSummary {
  key: string;
  id: string;
  kind: PlaylistKind;
  name: string;
  subtitle: string;
  folderPath?: string | null;
  parentFolderPath?: string | null;
  coverArtPath?: string | null;
  fallbackArtPaths: string[];
  trackCount: number;
  totalDurationMs: number;
  isPinned?: boolean;
  pinOrder?: number;
  sortOrder: number;
  lastOpenedAt: number;
  dateAdded: number;
  hasSubfolders?: boolean;
  hasCustomCover?: boolean;
  description?: string;
}

export interface ArtistSummary {
  name: string;
  trackCount: number;
  albumCount: number;
  totalDurationMs: number;
  artworkPath: string | null;
  totalPlays: number;
}

export interface AlbumSummary {
  name: string;
  artist: string;
  year: number;
  trackCount: number;
  totalDurationMs: number;
  artworkPath: string | null;
}

export type Route =
  | { page: "home" }
  | { page: "search" }
  | { page: "playlist"; key: string }
  | { page: "album"; name: string; artist: string }
  | { page: "artist"; name: string }
  | { page: "settings" };

export interface ContextMenuItem {
  id: string;
  label: string;
  icon?: string;
  danger?: boolean;
  disabled?: boolean;
  dividerBefore?: boolean;
  onClick: () => void;
}

export const LIKED_KEY = "liked";
export const ALL_SONGS_KEY = "all";

export function folderKey(path: string): string {
  return `folder:${path}`;
}

export function customKey(id: string): string {
  return `custom:${id}`;
}
