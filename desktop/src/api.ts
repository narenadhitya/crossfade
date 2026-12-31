import { convertFileSrc, invoke } from "@tauri-apps/api/core";
import { listen, type UnlistenFn } from "@tauri-apps/api/event";
import type {
  CustomPlaylist,
  CustomPlaylistPatch,
  FolderMetaPatch,
  FolderPlaylist,
  LibrarySnapshot,
  SavedPlaybackState,
  ScanProgress,
  ScanResult,
  SettingsPatch,
  TagEditInput,
  Track,
  TrayAction,
  UserSettings,
} from "./types";

const isTauriEnv = (): boolean =>
  typeof window !== "undefined" &&
  ("__TAURI_INTERNALS__" in window || "__TAURI__" in window);

/**
 * Converts a local filesystem path into a URL loadable by the WebView asset protocol.
 * Returns HTTP/data/blob/asset URLs unchanged, and null for empty values.
 */
export function toAssetUrl(path: string | null | undefined): string | null {
  if (!path) return null;
  const trimmed = path.trim();
  if (!trimmed) return null;
  if (
    trimmed.startsWith("http://") ||
    trimmed.startsWith("https://") ||
    trimmed.startsWith("asset://") ||
    trimmed.startsWith("data:") ||
    trimmed.startsWith("blob:")
  ) {
    return trimmed;
  }
  if (!isTauriEnv()) {
    return null;
  }
  try {
    return convertFileSrc(trimmed);
  } catch {
    return null;
  }
}

// Library & scanning
export async function getLibrarySnapshot(): Promise<LibrarySnapshot> {
  return invoke<LibrarySnapshot>("get_library_snapshot");
}

export async function pickMusicFolder(): Promise<string | null> {
  return invoke<string | null>("pick_music_folder");
}

export async function scanLibrary(): Promise<ScanResult> {
  return invoke<ScanResult>("scan_library");
}

// Settings & playback persistence
export async function updateSettings(patch: SettingsPatch): Promise<UserSettings> {
  return invoke<UserSettings>("update_settings", { patch });
}

export async function savePlaybackState(
  playbackState: SavedPlaybackState,
): Promise<void> {
  return invoke<void>("save_playback_state", { playbackState });
}

// Track actions
export async function toggleLike(trackId: string): Promise<Track> {
  return invoke<Track>("toggle_like", { trackId });
}

export async function recordPlay(
  trackId: string,
  playlistKey?: string,
): Promise<Track> {
  return invoke<Track>("record_play", {
    trackId,
    playlistKey: playlistKey ?? null,
  });
}

// Custom playlists
export async function createCustomPlaylist(
  name: string,
  description?: string,
): Promise<CustomPlaylist> {
  return invoke<CustomPlaylist>("create_custom_playlist", {
    name,
    description: description ?? null,
  });
}

export async function updateCustomPlaylist(
  id: string,
  patch: CustomPlaylistPatch,
): Promise<CustomPlaylist> {
  return invoke<CustomPlaylist>("update_custom_playlist", { id, patch });
}

export async function deleteCustomPlaylist(id: string): Promise<void> {
  return invoke<void>("delete_custom_playlist", { id });
}

export async function setCustomPlaylistCover(
  id: string,
  imagePath: string | null,
): Promise<CustomPlaylist> {
  return invoke<CustomPlaylist>("set_custom_playlist_cover", { id, imagePath });
}

export async function addTrackToPlaylist(
  playlistId: string,
  trackId: string,
): Promise<string[]> {
  return invoke<string[]>("add_track_to_playlist", { playlistId, trackId });
}

export async function removeTrackFromPlaylist(
  playlistId: string,
  trackId: string,
): Promise<string[]> {
  return invoke<string[]>("remove_track_from_playlist", { playlistId, trackId });
}

export async function reorderPlaylistTracks(
  playlistId: string,
  trackIds: string[],
): Promise<string[]> {
  return invoke<string[]>("reorder_playlist_tracks", { playlistId, trackIds });
}

// Folder playlists
export async function updateFolderMeta(
  folderPath: string,
  patch: FolderMetaPatch,
): Promise<FolderPlaylist> {
  return invoke<FolderPlaylist>("update_folder_meta", { folderPath, patch });
}

export async function setFolderCover(
  folderPath: string,
  imagePath: string | null,
): Promise<FolderPlaylist> {
  return invoke<FolderPlaylist>("set_folder_cover", { folderPath, imagePath });
}

// Recent searches
export async function addRecentSearch(query: string): Promise<string[]> {
  return invoke<string[]>("add_recent_search", { query });
}

export async function removeRecentSearch(query: string): Promise<string[]> {
  return invoke<string[]>("remove_recent_search", { query });
}

export async function clearRecentSearches(): Promise<void> {
  return invoke<void>("clear_recent_searches");
}

// Files, tags, backup
export async function pickImageFile(): Promise<string | null> {
  return invoke<string | null>("pick_image_file");
}

export async function updateTrackTags(input: TagEditInput): Promise<Track> {
  return invoke<Track>("update_track_tags", { input });
}

export async function exportBackup(): Promise<string | null> {
  return invoke<string | null>("export_backup");
}

export async function importBackup(): Promise<string | null> {
  return invoke<string | null>("import_backup");
}

export async function deleteTrackFromDisk(trackId: string): Promise<void> {
  return invoke<void>("delete_track_from_disk", { trackId });
}

export async function revealInExplorer(path: string): Promise<void> {
  return invoke<void>("reveal_in_explorer", { path });
}

// Event listeners
export async function onScanProgress(
  handler: (progress: ScanProgress) => void,
): Promise<UnlistenFn> {
  if (!isTauriEnv()) {
    return () => {};
  }
  return listen<ScanProgress>("scan-progress", (event) => {
    handler(event.payload);
  });
}

export async function onTrayAction(
  handler: (action: TrayAction) => void,
): Promise<UnlistenFn> {
  if (!isTauriEnv()) {
    return () => {};
  }
  return listen<TrayAction>("tray-action", (event) => {
    handler(event.payload);
  });
}
