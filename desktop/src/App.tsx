import React, { useCallback, useEffect, useMemo, useRef, useState } from "react";
import {
  addRecentSearch,
  addTrackToPlaylist,
  clearRecentSearches,
  createCustomPlaylist,
  deleteCustomPlaylist,
  deleteTrackFromDisk,
  exportBackup,
  getLibrarySnapshot,
  importBackup,
  onScanProgress,
  onTrayAction,
  pickImageFile,
  pickMusicFolder,
  recordPlay,
  removeRecentSearch,
  removeTrackFromPlaylist,
  revealInExplorer,
  savePlaybackState,
  scanLibrary,
  setCustomPlaylistCover,
  setFolderCover,
  toAssetUrl,
  toggleLike,
  updateCustomPlaylist,
  updateFolderMeta,
  updateSettings,
  updateTrackTags,
} from "./api";
import { playerEngine } from "./audio/playerEngine";
import { extractArtworkTint } from "./utils/color";
import { displayAlbum, displayArtist, displayTitle, trackArtistNames } from "./utils/format";
import { TopBar } from "./components/TopBar";
import { LibrarySidebar } from "./components/LibrarySidebar";
import { RightSidebar } from "./components/RightSidebar";
import { PlayerBar } from "./components/PlayerBar";
import { HomeView } from "./components/HomeView";
import { DetailView } from "./components/DetailView";
import { SearchView } from "./components/SearchView";
import { SettingsView } from "./components/SettingsView";
import { TagEditorModal } from "./components/TagEditorModal";
import {
  AddToPlaylistModal,
  ConfirmModal,
  ContextMenu,
  PlaylistModal,
  ToastContainer,
  type ToastItem,
} from "./components/Modals";
import {
  buildAlbumSummaries,
  buildArtistSummaries,
  buildPlaylistSummaries,
  filterVisibleTracks,
  getTracksForPlaylistKey,
  shuffleIds,
} from "./components/viewHelpers";
import {
  type ContextMenuItem,
  type CustomPlaylist,
  type FolderPlaylist,
  type PlaybackHistoryEntry,
  type PlaylistSummary,
  type RepeatMode,
  type RightPanelMode,
  type Route,
  type ScanProgress,
  type SettingsPatch,
  type TagEditInput,
  type Track,
  type UserSettings,
} from "./types";

const DEFAULT_SETTINGS: UserSettings = {
  parentFolderPath: null,
  parentFolderName: null,
  autoRescanOnLaunch: true,
  hideShortClips: false,
  minDurationSec: 30,
  crossfadeSeconds: 0,
  dynamicTintEnabled: true,
  libraryGridView: false,
  accentTheme: "green",
  closeToTray: true,
  volume: 0.8,
};

const DEFAULT_SCAN: ScanProgress = {
  isScanning: false,
  scannedCount: 0,
  statusText: "",
  lastScanError: null,
};

type ActiveModal =
  | { type: "createPlaylist"; initialTrackId?: string }
  | { type: "renamePlaylist"; playlist: CustomPlaylist }
  | { type: "renameFolder"; folder: FolderPlaylist }
  | { type: "deletePlaylist"; playlist: PlaylistSummary }
  | { type: "deleteTrack"; track: Track }
  | { type: "addToPlaylist"; track: Track }
  | { type: "editTags"; track: Track };

export const App: React.FC = () => {
  // Library state
  const [tracks, setTracks] = useState<Track[]>([]);
  const [folders, setFolders] = useState<FolderPlaylist[]>([]);
  const [customPlaylists, setCustomPlaylists] = useState<CustomPlaylist[]>([]);
  const [recentSearches, setRecentSearches] = useState<string[]>([]);
  const [recentHistory, setRecentHistory] = useState<PlaybackHistoryEntry[]>([]);
  const [settings, setSettings] = useState<UserSettings>(DEFAULT_SETTINGS);
  const [scanProgress, setScanProgress] = useState<ScanProgress>(DEFAULT_SCAN);
  const [isLoaded, setIsLoaded] = useState(false);

  // Navigation history
  const [routeHistory, setRouteHistory] = useState<Route[]>([{ page: "home" }]);
  const [routeIndex, setRouteIndex] = useState(0);
  const currentRoute = routeHistory[routeIndex] ?? { page: "home" };
  const [searchQuery, setSearchQuery] = useState("");
  const searchInputRef = useRef<HTMLInputElement | null>(null);

  // Desktop UI layout state (persisted lightly in localStorage)
  const [sidebarWidth, setSidebarWidth] = useState(() => {
    const saved = Number(localStorage.getItem("cf.sidebarWidth"));
    return Number.isFinite(saved) && saved >= 240 && saved <= 420 ? saved : 280;
  });
  const [sidebarCollapsed, setSidebarCollapsed] = useState(
    () => localStorage.getItem("cf.sidebarCollapsed") === "1",
  );
  const [rightPanelMode, setRightPanelMode] = useState<RightPanelMode>(() => {
    const saved = localStorage.getItem("cf.rightPanelMode");
    return saved === "none" || saved === "queue" || saved === "nowPlaying"
      ? saved
      : "nowPlaying";
  });

  // Playback & Queue state
  const [queueIds, setQueueIds] = useState<string[]>([]);
  const [originalQueueIds, setOriginalQueueIds] = useState<string[]>([]);
  const [currentTrackId, setCurrentTrackId] = useState<string | null>(null);
  const [playlistContextKey, setPlaylistContextKey] = useState<string>("");
  const [playlistContextName, setPlaylistContextName] = useState<string>("");
  const [shuffleEnabled, setShuffleEnabled] = useState(false);
  const [repeatMode, setRepeatMode] = useState<RepeatMode>("OFF");
  const [muted, setMuted] = useState(false);
  const [isPlaying, setIsPlaying] = useState(false);
  const [positionMs, setPositionMs] = useState(0);
  const [durationMs, setDurationMs] = useState(0);
  const [dynamicTint, setDynamicTint] = useState<string | null>(null);

  // UI overlays
  const [modal, setModal] = useState<ActiveModal | null>(null);
  const [contextMenu, setContextMenu] = useState<{
    x: number;
    y: number;
    items: ContextMenuItem[];
  } | null>(null);
  const [toasts, setToasts] = useState<ToastItem[]>([]);
  const toastSeqRef = useRef(1);

  // Refs for callbacks avoiding stale closures
  const recordedPlayForIdRef = useRef<string | null>(null);
  const crossfadeTriggeredForIdRef = useRef<string | null>(null);
  const lastSaveTsRef = useRef(0);
  const wasScanningRef = useRef(false);

  const showToast = useCallback((message: string, isError = false) => {
    const id = toastSeqRef.current++;
    setToasts((prev) => [...prev.slice(-3), { id, message, isError }]);
    window.setTimeout(() => {
      setToasts((prev) => prev.filter((t) => t.id !== id));
    }, isError ? 4200 : 2800);
  }, []);

  // Derived library collections
  const visibleTracks = useMemo(
    () => filterVisibleTracks(tracks, settings),
    [tracks, settings.hideShortClips, settings.minDurationSec],
  );

  const trackMap = useMemo(() => {
    const map = new Map<string, Track>();
    for (const t of tracks) map.set(t.id, t);
    return map;
  }, [tracks]);

  const playlists = useMemo(
    () => buildPlaylistSummaries(visibleTracks, folders, customPlaylists),
    [visibleTracks, folders, customPlaylists],
  );

  const artists = useMemo(() => buildArtistSummaries(visibleTracks), [visibleTracks]);
  const albums = useMemo(() => buildAlbumSummaries(visibleTracks), [visibleTracks]);

  const currentTrack = currentTrackId ? trackMap.get(currentTrackId) ?? null : null;
  const currentQueueIndex = currentTrackId ? queueIds.indexOf(currentTrackId) : -1;
  const queueTracks = useMemo(
    () =>
      queueIds
        .map((id) => trackMap.get(id))
        .filter((t): t is Track => Boolean(t)),
    [queueIds, trackMap],
  );

  // Keep refs updated for audio engine & keyboard listeners
  const stateRef = useRef({
    tracks,
    trackMap,
    queueIds,
    currentTrackId,
    playlistContextKey,
    playlistContextName,
    shuffleEnabled,
    repeatMode,
    muted,
    settings,
    positionMs,
  });
  stateRef.current = {
    tracks,
    trackMap,
    queueIds,
    currentTrackId,
    playlistContextKey,
    playlistContextName,
    shuffleEnabled,
    repeatMode,
    muted,
    settings,
    positionMs,
  };

  // Apply accent theme to document root
  useEffect(() => {
    const theme = settings.accentTheme === "diamond" ? "diamond" : "green";
    document.documentElement.dataset.accent = theme;
  }, [settings.accentTheme]);

  // Apply engine settings whenever they change
  useEffect(() => {
    playerEngine.setVolume(settings.volume);
    playerEngine.setMuted(muted);
    playerEngine.setCrossfadeSeconds(settings.crossfadeSeconds);
  }, [settings.volume, muted, settings.crossfadeSeconds]);

  // Dynamic tint for HomeView from current track artwork
  useEffect(() => {
    let cancelled = false;
    if (!settings.dynamicTintEnabled || !currentTrack?.artworkPath) {
      setDynamicTint(null);
      return;
    }
    const url = toAssetUrl(currentTrack.artworkPath);
    if (!url) {
      setDynamicTint(null);
      return;
    }
    extractArtworkTint(url).then((tint) => {
      if (!cancelled) setDynamicTint(tint);
    });
    return () => {
      cancelled = true;
    };
  }, [settings.dynamicTintEnabled, currentTrack?.artworkPath]);

  const persistPlayback = useCallback(
    (overrides?: Partial<{
      queueIds: string[];
      currentTrackId: string | null;
      positionMs: number;
      shuffleEnabled: boolean;
      repeatMode: RepeatMode;
      playlistContextKey: string;
      playlistContextName: string;
    }>) => {
      const s = stateRef.current;
      const nextQueue = overrides?.queueIds ?? s.queueIds;
      const nextTrackId =
        overrides && "currentTrackId" in overrides
          ? overrides.currentTrackId ?? null
          : s.currentTrackId;
      const currentIndex = nextTrackId ? Math.max(-1, nextQueue.indexOf(nextTrackId)) : -1;

      void savePlaybackState({
        queueIds: nextQueue,
        currentIndex,
        positionMs: Math.round(overrides?.positionMs ?? s.positionMs),
        shuffleEnabled: overrides?.shuffleEnabled ?? s.shuffleEnabled,
        repeatMode: overrides?.repeatMode ?? s.repeatMode,
        playlistContextKey: overrides?.playlistContextKey ?? s.playlistContextKey,
        playlistContextName: overrides?.playlistContextName ?? s.playlistContextName,
      }).catch(() => {});
    },
    [],
  );

  const patchSettings = useCallback(
    async (patch: SettingsPatch) => {
      setSettings((prev) => ({ ...prev, ...patch }));
      try {
        const updated = await updateSettings(patch);
        setSettings(updated);
      } catch (err) {
        showToast(err instanceof Error ? err.message : "Failed to save setting", true);
      }
    },
    [showToast],
  );

  const refreshLibrary = useCallback(async () => {
    const snap = await getLibrarySnapshot();
    setTracks(snap.tracks);
    setFolders(snap.folders);
    setCustomPlaylists(snap.customPlaylists);
    setRecentSearches(snap.recentSearches);
    setRecentHistory(snap.recentHistory);
    setSettings(snap.settings);
    return snap;
  }, []);

  // Navigation helpers
  const navigate = useCallback(
    (route: Route) => {
      setRouteHistory((prev) => {
        const sliced = prev.slice(0, routeIndex + 1);
        const last = sliced[sliced.length - 1];
        if (JSON.stringify(last) === JSON.stringify(route)) return prev;
        sliced.push(route);
        setRouteIndex(sliced.length - 1);
        return sliced;
      });
      if (route.page === "playlist") {
        const now = Date.now();
        if (route.key.startsWith("custom:")) {
          const id = route.key.slice("custom:".length);
          void updateCustomPlaylist(id, { lastOpenedAt: now })
            .then((updated) =>
              setCustomPlaylists((prev) => prev.map((p) => (p.id === id ? updated : p))),
            )
            .catch(() => {});
        } else if (route.key.startsWith("folder:")) {
          const fp = route.key.slice("folder:".length);
          void updateFolderMeta(fp, { lastOpenedAt: now })
            .then((updated) =>
              setFolders((prev) =>
                prev.map((f) => (f.folderPath === fp ? updated : f)),
              ),
            )
            .catch(() => {});
        }
      }
    },
    [routeIndex],
  );

  const goBack = useCallback(() => {
    setRouteIndex((idx) => Math.max(0, idx - 1));
  }, []);

  const goForward = useCallback(() => {
    setRouteIndex((idx) => Math.min(routeHistory.length - 1, idx + 1));
  }, [routeHistory.length]);

  // Playback core functions
  const playTrackDirect = useCallback(
    async (track: Track, useCrossfade = false) => {
      recordedPlayForIdRef.current = null;
      crossfadeTriggeredForIdRef.current = null;
      setCurrentTrackId(track.id);
      setPositionMs(0);
      setDurationMs(track.durationMs || 0);
      if (useCrossfade) {
        await playerEngine.crossfadeTo(track);
      } else {
        await playerEngine.loadTrack(track, true, 0);
      }
      persistPlayback({ currentTrackId: track.id, positionMs: 0 });
    },
    [persistPlayback],
  );

  const getNextTrackIndex = useCallback((allowWrap: boolean): number => {
    const s = stateRef.current;
    if (s.queueIds.length === 0) return -1;
    const idx = s.currentTrackId ? s.queueIds.indexOf(s.currentTrackId) : -1;
    if (idx === -1) return 0;
    if (idx + 1 < s.queueIds.length) return idx + 1;
    if (allowWrap || s.repeatMode === "ALL") return 0;
    return -1;
  }, []);

  const handleNext = useCallback(
    async (useCrossfade = false, allowWrap = false) => {
      const s = stateRef.current;
      const nextIdx = getNextTrackIndex(allowWrap);
      if (nextIdx === -1) {
        playerEngine.pause();
        setIsPlaying(false);
        return;
      }
      const nextTrack = s.trackMap.get(s.queueIds[nextIdx]);
      if (nextTrack) {
        await playTrackDirect(nextTrack, useCrossfade);
      }
    },
    [getNextTrackIndex, playTrackDirect],
  );

  const handlePrev = useCallback(async () => {
    const s = stateRef.current;
    if (playerEngine.getPositionMs() > 3000) {
      playerEngine.seek(0);
      setPositionMs(0);
      return;
    }
    if (s.queueIds.length === 0) return;
    const idx = s.currentTrackId ? s.queueIds.indexOf(s.currentTrackId) : 0;
    const prevIdx =
      idx > 0
        ? idx - 1
        : s.repeatMode === "ALL"
          ? s.queueIds.length - 1
          : 0;
    const prevTrack = s.trackMap.get(s.queueIds[prevIdx]);
    if (prevTrack) {
      await playTrackDirect(prevTrack, false);
    }
  }, [playTrackDirect]);

  const handleTogglePlay = useCallback(async () => {
    const s = stateRef.current;
    if (!s.currentTrackId && s.queueIds.length > 0) {
      const first = s.trackMap.get(s.queueIds[0]);
      if (first) {
        await playTrackDirect(first, false);
        return;
      }
    }
    const nowPlaying = await playerEngine.togglePlay();
    setIsPlaying(nowPlaying);
    if (!nowPlaying) {
      persistPlayback({ positionMs: playerEngine.getPositionMs() });
    }
  }, [playTrackDirect, persistPlayback]);

  const playContextTracks = useCallback(
    async (
      list: Track[],
      startTrack: Track | null,
      forceShuffle: boolean,
      label: string,
      ctxKey = "",
    ) => {
      if (list.length === 0) return;
      const baseIds = list.map((t) => t.id);
      const shouldShuffle = forceShuffle || stateRef.current.shuffleEnabled;
      const chosenTrack =
        startTrack ??
        (shouldShuffle
          ? list[Math.floor(Math.random() * list.length)]
          : list[0]);
      const finalIds = shouldShuffle ? shuffleIds(baseIds, chosenTrack.id) : baseIds;

      setOriginalQueueIds(baseIds);
      setQueueIds(finalIds);
      setPlaylistContextKey(ctxKey);
      setPlaylistContextName(label);
      if (forceShuffle && !stateRef.current.shuffleEnabled) {
        setShuffleEnabled(true);
      }

      recordedPlayForIdRef.current = null;
      crossfadeTriggeredForIdRef.current = null;
      setCurrentTrackId(chosenTrack.id);
      setPositionMs(0);
      setDurationMs(chosenTrack.durationMs || 0);
      await playerEngine.loadTrack(chosenTrack, true, 0);
      persistPlayback({
        queueIds: finalIds,
        currentTrackId: chosenTrack.id,
        positionMs: 0,
        playlistContextKey: ctxKey,
        playlistContextName: label,
        shuffleEnabled: shouldShuffle,
      });
    },
    [persistPlayback],
  );

  const handlePlayPlaylistKey = useCallback(
    (key: string) => {
      const list = getTracksForPlaylistKey(
        key,
        visibleTracks,
        folders,
        customPlaylists,
        true,
      );
      const pl = playlists.find((p) => p.key === key);
      void playContextTracks(list, null, false, pl?.name || "Playlist", key);
    },
    [visibleTracks, folders, customPlaylists, playlists, playContextTracks],
  );

  const handleToggleShuffle = useCallback(() => {
    const next = !shuffleEnabled;
    setShuffleEnabled(next);
    if (queueIds.length > 1) {
      if (next) {
        const nextIds = shuffleIds(queueIds, currentTrackId ?? undefined);
        setQueueIds(nextIds);
        persistPlayback({ queueIds: nextIds, shuffleEnabled: true });
      } else if (originalQueueIds.length > 0) {
        const present = new Set(queueIds);
        const restored = originalQueueIds.filter((id) => present.has(id));
        for (const id of queueIds) {
          if (!restored.includes(id)) restored.push(id);
        }
        setQueueIds(restored);
        persistPlayback({ queueIds: restored, shuffleEnabled: false });
      } else {
        persistPlayback({ shuffleEnabled: false });
      }
    } else {
      persistPlayback({ shuffleEnabled: next });
    }
  }, [shuffleEnabled, queueIds, originalQueueIds, currentTrackId, persistPlayback]);

  const handleCycleRepeat = useCallback(() => {
    const order: RepeatMode[] = ["OFF", "ALL", "ONE"];
    const next = order[(order.indexOf(repeatMode) + 1) % order.length];
    setRepeatMode(next);
    persistPlayback({ repeatMode: next });
  }, [repeatMode, persistPlayback]);

  const handleToggleLike = useCallback(
    async (trackId: string) => {
      try {
        const updated = await toggleLike(trackId);
        setTracks((prev) => prev.map((t) => (t.id === trackId ? updated : t)));
      } catch (err) {
        showToast(err instanceof Error ? err.message : "Failed to update like", true);
      }
    },
    [showToast],
  );

  // Queue editing actions
  const handlePlayNext = useCallback(
    (track: Track) => {
      setQueueIds((prev) => {
        if (prev.length === 0 || !currentTrackId) {
          setCurrentTrackId(track.id);
          void playerEngine.loadTrack(track, true, 0);
          return [track.id];
        }
        const filtered = prev.filter((id) => id !== track.id);
        const idx = filtered.indexOf(currentTrackId);
        const insertAt = idx === -1 ? filtered.length : idx + 1;
        filtered.splice(insertAt, 0, track.id);
        persistPlayback({ queueIds: filtered });
        return filtered;
      });
      showToast(`Playing “${displayTitle(track)}” next`);
    },
    [currentTrackId, persistPlayback, showToast],
  );

  const handleAddToQueue = useCallback(
    (track: Track) => {
      setQueueIds((prev) => {
        const next = [...prev, track.id];
        persistPlayback({ queueIds: next });
        return next;
      });
      showToast(`Added “${displayTitle(track)}” to queue`);
    },
    [persistPlayback, showToast],
  );

  const handlePlayQueueIndex = useCallback(
    (index: number) => {
      const id = queueIds[index];
      if (!id) return;
      const track = trackMap.get(id);
      if (track) void playTrackDirect(track, false);
    },
    [queueIds, trackMap, playTrackDirect],
  );

  const handleMoveQueueItem = useCallback(
    (fromIndex: number, toIndex: number) => {
      setQueueIds((prev) => {
        if (toIndex < 0 || toIndex >= prev.length || fromIndex === toIndex) return prev;
        const copy = [...prev];
        const [moved] = copy.splice(fromIndex, 1);
        copy.splice(toIndex, 0, moved);
        persistPlayback({ queueIds: copy });
        return copy;
      });
    },
    [persistPlayback],
  );

  const handleRemoveQueueItem = useCallback(
    (index: number) => {
      setQueueIds((prev) => {
        const copy = prev.filter((_, i) => i !== index);
        persistPlayback({ queueIds: copy });
        return copy;
      });
    },
    [persistPlayback],
  );

  const handleClearUpcoming = useCallback(() => {
    if (!currentTrackId) {
      setQueueIds([]);
      persistPlayback({ queueIds: [] });
      return;
    }
    setQueueIds((prev) => {
      const idx = prev.indexOf(currentTrackId);
      const next = idx === -1 ? [currentTrackId] : prev.slice(0, idx + 1);
      persistPlayback({ queueIds: next });
      return next;
    });
  }, [currentTrackId, persistPlayback]);

  // Initial load + Tauri event subscriptions
  useEffect(() => {
    let active = true;

    const init = async () => {
      try {
        const snap = await refreshLibrary();
        if (!active) return;

        playerEngine.setVolume(snap.settings.volume);
        playerEngine.setCrossfadeSeconds(snap.settings.crossfadeSeconds);

        const ps = snap.playbackState;
        if (ps && ps.queueIds.length > 0) {
          setQueueIds(ps.queueIds);
          setOriginalQueueIds(ps.queueIds);
          setShuffleEnabled(ps.shuffleEnabled);
          setRepeatMode(ps.repeatMode);
          setPlaylistContextKey(ps.playlistContextKey || "");
          setPlaylistContextName(ps.playlistContextName || "");
          const restoredId = ps.queueIds[ps.currentIndex];
          if (restoredId) {
            const restored = snap.tracks.find((t) => t.id === restoredId);
            if (restored) {
              setCurrentTrackId(restored.id);
              setPositionMs(ps.positionMs || 0);
              setDurationMs(restored.durationMs || 0);
              void playerEngine.loadTrack(restored, false, ps.positionMs || 0);
            }
          }
        }

        setIsLoaded(true);

        if (snap.settings.autoRescanOnLaunch && snap.settings.parentFolderPath) {
          void scanLibrary()
            .then(() => refreshLibrary())
            .catch(() => {});
        }
      } catch (err) {
        if (active) {
          setIsLoaded(true);
          showToast(
            err instanceof Error ? err.message : "Failed to load library",
            true,
          );
        }
      }
    };

    void init();

    const unlistenScanPromise = onScanProgress((prog) => {
      setScanProgress(prog);
      if (wasScanningRef.current && !prog.isScanning) {
        void refreshLibrary().catch(() => {});
      }
      wasScanningRef.current = prog.isScanning;
    });

    const unlistenTrayPromise = onTrayAction((action) => {
      if (action === "toggle-play") void handleTogglePlay();
      else if (action === "next") void handleNext(false, true);
      else if (action === "prev") void handlePrev();
    });

    return () => {
      active = false;
      void unlistenScanPromise.then((fn) => fn());
      void unlistenTrayPromise.then((fn) => fn());
    };
  }, [refreshLibrary, showToast, handleTogglePlay, handleNext, handlePrev]);

  // Wire audio engine listeners
  useEffect(() => {
    playerEngine.setMediaSessionHandlers({
      onPlay: () => void playerEngine.play(),
      onPause: () => playerEngine.pause(),
      onNext: () => void handleNext(false, true),
      onPrevious: () => void handlePrev(),
      onSeekTo: (ms) => {
        playerEngine.seek(ms);
        setPositionMs(ms);
      },
      onSeekBackward: (offset) => {
        const next = Math.max(0, playerEngine.getPositionMs() - offset);
        playerEngine.seek(next);
        setPositionMs(next);
      },
      onSeekForward: (offset) => {
        const next = Math.min(
          playerEngine.getDurationMs(),
          playerEngine.getPositionMs() + offset,
        );
        playerEngine.seek(next);
        setPositionMs(next);
      },
    });

    const offTime = playerEngine.onTimeUpdate(({ positionMs: pos, durationMs: dur, track }) => {
      setPositionMs(pos);
      if (dur > 0) setDurationMs(dur);

      const s = stateRef.current;

      // Record play after 5s
      if (track && pos >= 5000 && recordedPlayForIdRef.current !== track.id) {
        recordedPlayForIdRef.current = track.id;
        void recordPlay(track.id, s.playlistContextKey || undefined)
          .then((updated) => {
            setTracks((prev) =>
              prev.map((t) => (t.id === updated.id ? updated : t)),
            );
            setRecentHistory((prev) => [
              {
                id: Date.now(),
                trackId: track.id,
                playlistKey: s.playlistContextKey || "",
                playedAt: Date.now(),
              },
              ...prev.slice(0, 99),
            ]);
          })
          .catch(() => {});
      }

      // Trigger dual-deck crossfade near end of track
      const fadeSec = s.settings.crossfadeSeconds;
      if (
        track &&
        fadeSec > 0 &&
        dur > fadeSec * 1000 + 2000 &&
        dur - pos <= fadeSec * 1000 &&
        !playerEngine.isCrossfadeInProgress() &&
        s.repeatMode !== "ONE" &&
        crossfadeTriggeredForIdRef.current !== track.id
      ) {
        const nextIdx = getNextTrackIndex(false);
        if (nextIdx !== -1) {
          crossfadeTriggeredForIdRef.current = track.id;
          const nextTrack = s.trackMap.get(s.queueIds[nextIdx]);
          if (nextTrack) {
            void playTrackDirect(nextTrack, true);
          }
        }
      }

      // Debounced state save every 2s
      const now = Date.now();
      if (now - lastSaveTsRef.current >= 2000) {
        lastSaveTsRef.current = now;
        persistPlayback({ positionMs: pos });
      }
    });

    const offPlaying = playerEngine.onPlayingStateChange((playing) => {
      setIsPlaying(playing);
    });

    const offEnded = playerEngine.onEnded((track) => {
      if (track && stateRef.current.repeatMode === "ONE") {
        void playTrackDirect(track, false);
        return;
      }
      void handleNext(false, false);
    });

    const offError = playerEngine.onError((msg) => {
      showToast(msg, true);
    });

    const handleBeforeUnload = () => {
      persistPlayback({ positionMs: playerEngine.getPositionMs() });
    };
    window.addEventListener("beforeunload", handleBeforeUnload);

    return () => {
      offTime();
      offPlaying();
      offEnded();
      offError();
      window.removeEventListener("beforeunload", handleBeforeUnload);
    };
  }, [handleNext, handlePrev, getNextTrackIndex, playTrackDirect, persistPlayback, showToast]);

  // Global keyboard shortcuts
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      const target = e.target as HTMLElement | null;
      const inInput =
        target &&
        (target.tagName === "INPUT" ||
          target.tagName === "TEXTAREA" ||
          target.isContentEditable);

      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === "f") {
        e.preventDefault();
        searchInputRef.current?.focus();
        searchInputRef.current?.select();
        navigate({ page: "search" });
        return;
      }

      if (e.key === "Escape") {
        setModal(null);
        setContextMenu(null);
        return;
      }

      if (inInput) return;

      if (e.code === "Space") {
        e.preventDefault();
        void handleTogglePlay();
      } else if (e.key === "ArrowLeft") {
        e.preventDefault();
        if (e.ctrlKey || e.metaKey) {
          void handlePrev();
        } else {
          const next = Math.max(0, playerEngine.getPositionMs() - 5000);
          playerEngine.seek(next);
          setPositionMs(next);
        }
      } else if (e.key === "ArrowRight") {
        e.preventDefault();
        if (e.ctrlKey || e.metaKey) {
          void handleNext(false, true);
        } else {
          const next = Math.min(
            playerEngine.getDurationMs(),
            playerEngine.getPositionMs() + 5000,
          );
          playerEngine.seek(next);
          setPositionMs(next);
        }
      } else if (e.key === "ArrowUp") {
        e.preventDefault();
        const v = Math.min(1, Number((stateRef.current.settings.volume + 0.05).toFixed(2)));
        setMuted(false);
        void patchSettings({ volume: v });
      } else if (e.key === "ArrowDown") {
        e.preventDefault();
        const v = Math.max(0, Number((stateRef.current.settings.volume - 0.05).toFixed(2)));
        void patchSettings({ volume: v });
      } else if (e.key.toLowerCase() === "m") {
        setMuted((prev) => !prev);
      } else if (e.key.toLowerCase() === "l" && stateRef.current.currentTrackId) {
        void handleToggleLike(stateRef.current.currentTrackId);
      }
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [navigate, handleTogglePlay, handleNext, handlePrev, patchSettings, handleToggleLike]);

  // Library actions
  const handleChooseMusicFolder = useCallback(async () => {
    try {
      const picked = await pickMusicFolder();
      if (!picked) return;
      const folderName = picked.split(/[\\/]/).filter(Boolean).pop() ?? picked;
      await patchSettings({ parentFolderPath: picked, parentFolderName: folderName });
      showToast("Scanning music folder...");
      const res = await scanLibrary();
      await refreshLibrary();
      if (res.error) {
        showToast(res.error, true);
      } else {
        showToast(`Scan complete — ${res.scannedCount} songs indexed`);
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : "Failed to choose folder", true);
    }
  }, [patchSettings, refreshLibrary, showToast]);

  const handleRescan = useCallback(async () => {
    if (!settings.parentFolderPath) {
      await handleChooseMusicFolder();
      return;
    }
    try {
      const res = await scanLibrary();
      await refreshLibrary();
      if (res.error) showToast(res.error, true);
      else showToast(`Library updated (${res.addedCount} added, ${res.removedCount} removed)`);
    } catch (err) {
      showToast(err instanceof Error ? err.message : "Scan failed", true);
    }
  }, [settings.parentFolderPath, handleChooseMusicFolder, refreshLibrary, showToast]);

  const handleToggleRightPanel = useCallback((mode: Exclude<RightPanelMode, "none">) => {
    setRightPanelMode((prev) => {
      const next: RightPanelMode = prev === mode ? "none" : mode;
      localStorage.setItem("cf.rightPanelMode", next);
      return next;
    });
  }, []);

  // Context menu builders
  const openPlaylistContextMenu = useCallback(
    (e: React.MouseEvent, playlist: PlaylistSummary) => {
      e.preventDefault();
      e.stopPropagation();
      const items: ContextMenuItem[] = [
        {
          id: "play",
          label: "Play",
          onClick: () => handlePlayPlaylistKey(playlist.key),
        },
        {
          id: "shuffle",
          label: "Shuffle play",
          onClick: () => {
            const list = getTracksForPlaylistKey(
              playlist.key,
              visibleTracks,
              folders,
              customPlaylists,
              true,
            );
            void playContextTracks(list, null, true, playlist.name, playlist.key);
          },
        },
      ];

      if (playlist.kind === "CUSTOM") {
        const pl = customPlaylists.find((c) => c.id === playlist.id);
        if (pl) {
          items.push(
            {
              id: "pin",
              label: pl.isPinned ? "Unpin playlist" : "Pin playlist",
              dividerBefore: true,
              onClick: async () => {
                const updated = await updateCustomPlaylist(pl.id, { isPinned: !pl.isPinned });
                setCustomPlaylists((prev) => prev.map((x) => (x.id === pl.id ? updated : x)));
              },
            },
            {
              id: "rename",
              label: "Edit details",
              onClick: () => setModal({ type: "renamePlaylist", playlist: pl }),
            },
            {
              id: "cover",
              label: "Change cover image",
              onClick: async () => {
                const img = await pickImageFile();
                if (!img) return;
                const updated = await setCustomPlaylistCover(pl.id, img);
                setCustomPlaylists((prev) => prev.map((x) => (x.id === pl.id ? updated : x)));
                showToast("Playlist cover updated");
              },
            },
            {
              id: "delete",
              label: "Delete playlist",
              danger: true,
              dividerBefore: true,
              onClick: () => setModal({ type: "deletePlaylist", playlist }),
            },
          );
        }
      } else if (playlist.kind === "FOLDER" && playlist.folderPath) {
        const folder = folders.find((f) => f.folderPath === playlist.folderPath);
        if (folder) {
          items.push(
            {
              id: "pin",
              label: folder.isPinned ? "Unpin folder" : "Pin folder",
              dividerBefore: true,
              onClick: async () => {
                const updated = await updateFolderMeta(folder.folderPath, {
                  isPinned: !folder.isPinned,
                });
                setFolders((prev) =>
                  prev.map((x) => (x.folderPath === folder.folderPath ? updated : x)),
                );
              },
            },
            {
              id: "rename",
              label: "Rename display name",
              onClick: () => setModal({ type: "renameFolder", folder }),
            },
            {
              id: "cover",
              label: "Change cover image",
              onClick: async () => {
                const img = await pickImageFile();
                if (!img) return;
                const updated = await setFolderCover(folder.folderPath, img);
                setFolders((prev) =>
                  prev.map((x) => (x.folderPath === folder.folderPath ? updated : x)),
                );
                showToast("Folder cover updated");
              },
            },
            {
              id: "reveal",
              label: "Show in Explorer",
              dividerBefore: true,
              onClick: () => void revealInExplorer(folder.folderPath),
            },
          );
        }
      }

      setContextMenu({ x: e.clientX, y: e.clientY, items });
    },
    [
      handlePlayPlaylistKey,
      visibleTracks,
      folders,
      customPlaylists,
      playContextTracks,
      showToast,
    ],
  );

  const openTrackContextMenu = useCallback(
    (e: React.MouseEvent, track: Track, playlistCtx?: PlaylistSummary) => {
      e.preventDefault();
      e.stopPropagation();
      const items: ContextMenuItem[] = [
        {
          id: "play-next",
          label: "Play next",
          onClick: () => handlePlayNext(track),
        },
        {
          id: "add-queue",
          label: "Add to queue",
          onClick: () => handleAddToQueue(track),
        },
        {
          id: "add-pl",
          label: "Add to playlist…",
          dividerBefore: true,
          onClick: () => setModal({ type: "addToPlaylist", track }),
        },
        {
          id: "like",
          label: track.isLiked ? "Remove from Liked Songs" : "Save to Liked Songs",
          onClick: () => void handleToggleLike(track.id),
        },
        {
          id: "edit-tags",
          label: "Edit tags & cover",
          dividerBefore: true,
          onClick: () => setModal({ type: "editTags", track }),
        },
        {
          id: "reveal",
          label: "Show in Explorer",
          onClick: () => void revealInExplorer(track.path),
        },
      ];

      if (playlistCtx?.kind === "CUSTOM") {
        items.push({
          id: "remove-from-pl",
          label: "Remove from this playlist",
          dividerBefore: true,
          onClick: async () => {
            const trackIds = await removeTrackFromPlaylist(playlistCtx.id, track.id);
            setCustomPlaylists((prev) =>
              prev.map((p) => (p.id === playlistCtx.id ? { ...p, trackIds } : p)),
            );
            showToast("Removed from playlist");
          },
        });
      }

      items.push({
        id: "delete-disk",
        label: "Delete file from disk",
        danger: true,
        dividerBefore: true,
        onClick: () => setModal({ type: "deleteTrack", track }),
      });

      setContextMenu({ x: e.clientX, y: e.clientY, items });
    },
    [handlePlayNext, handleAddToQueue, handleToggleLike, showToast],
  );

  // Active route data
  const activePlaylist =
    currentRoute.page === "playlist"
      ? playlists.find((p) => p.key === currentRoute.key)
      : undefined;

  const activePlaylistTracks = useMemo(() => {
    if (currentRoute.page !== "playlist") return [];
    return getTracksForPlaylistKey(
      currentRoute.key,
      visibleTracks,
      folders,
      customPlaylists,
      false,
    );
  }, [currentRoute, visibleTracks, folders, customPlaylists]);

  const activeSubfolders = useMemo(() => {
    if (currentRoute.page !== "playlist" || !currentRoute.key.startsWith("folder:")) {
      return [];
    }
    const fp = currentRoute.key.slice("folder:".length);
    return folders.filter((f) => f.parentFolderPath === fp);
  }, [currentRoute, folders]);

  const activeAlbumTracks = useMemo(() => {
    if (currentRoute.page !== "album") return [];
    const targetAlbum = currentRoute.name.toLowerCase();
    return visibleTracks
      .filter((t) => displayAlbum(t).toLowerCase() === targetAlbum)
      .sort((a, b) => (a.trackNumber || 0) - (b.trackNumber || 0));
  }, [currentRoute, visibleTracks]);

  const activeArtistTracks = useMemo(() => {
    if (currentRoute.page !== "artist") return [];
    const targetArtist = currentRoute.name.toLowerCase();
    return visibleTracks.filter((t) =>
      trackArtistNames(t).some((name) => name.toLowerCase() === targetArtist),
    );
  }, [currentRoute, visibleTracks]);

  const handleSaveTags = useCallback(
    async (input: TagEditInput) => {
      const updated = await updateTrackTags(input);
      setTracks((prev) => prev.map((t) => (t.id === updated.id ? updated : t)));
      showToast("Track tags updated");
    },
    [showToast],
  );

  const handleExportBackup = useCallback(async () => {
    try {
      const path = await exportBackup();
      if (path) showToast("Backup exported successfully");
    } catch (err) {
      showToast(err instanceof Error ? err.message : "Export failed", true);
    }
  }, [showToast]);

  const handleImportBackup = useCallback(async () => {
    try {
      const path = await importBackup();
      if (path) {
        await refreshLibrary();
        showToast("Backup restored");
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : "Import failed", true);
    }
  }, [refreshLibrary, showToast]);

  if (!isLoaded) {
    return (
      <div
        className="cf-shell"
        style={{
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
          color: "var(--cf-text-secondary)",
          fontSize: 14,
        }}
      >
        Loading Crossfade…
      </div>
    );
  }

  return (
    <div className="cf-shell">
      <TopBar
        searchQuery={searchQuery}
        onSearchChange={(q) => {
          setSearchQuery(q);
          if (currentRoute.page !== "search") navigate({ page: "search" });
        }}
        onSearchFocus={() => {
          if (currentRoute.page !== "search") navigate({ page: "search" });
        }}
        searchInputRef={searchInputRef}
        isHomeActive={currentRoute.page === "home"}
        isSettingsActive={currentRoute.page === "settings"}
        canGoBack={routeIndex > 0}
        canGoForward={routeIndex < routeHistory.length - 1}
        onGoBack={goBack}
        onGoForward={goForward}
        onGoHome={() => navigate({ page: "home" })}
        onGoSettings={() => navigate({ page: "settings" })}
        scanProgress={scanProgress}
        onRescan={() => void handleRescan()}
      />

      <div className="cf-workspace">
        <LibrarySidebar
          playlists={playlists}
          artists={artists}
          albums={albums}
          route={currentRoute}
          playingContextKey={playlistContextKey}
          isPlaying={isPlaying}
          width={sidebarWidth}
          collapsed={sidebarCollapsed}
          gridView={settings.libraryGridView}
          onWidthChange={setSidebarWidth}
          onWidthCommit={(w) => localStorage.setItem("cf.sidebarWidth", String(w))}
          onToggleCollapse={() => {
            setSidebarCollapsed((prev) => {
              const next = !prev;
              localStorage.setItem("cf.sidebarCollapsed", next ? "1" : "0");
              return next;
            });
          }}
          onToggleGridView={() =>
            void patchSettings({ libraryGridView: !settings.libraryGridView })
          }
          onNavigate={navigate}
          onCreatePlaylist={() => setModal({ type: "createPlaylist" })}
          onChooseMusicFolder={() => void handleChooseMusicFolder()}
          onOpenPlaylistContextMenu={openPlaylistContextMenu}
          onOpenMenu={(x, y, items) => setContextMenu({ x, y, items })}
        />

        <main className="cf-main-panel">
          {currentRoute.page === "home" && (
            <HomeView
              hasMusicFolder={Boolean(settings.parentFolderPath)}
              tracks={visibleTracks}
              playlists={playlists}
              artists={artists}
              albums={albums}
              history={recentHistory}
              dynamicTint={dynamicTint}
              onChooseMusicFolder={() => void handleChooseMusicFolder()}
              onNavigate={navigate}
              onPlayPlaylist={handlePlayPlaylistKey}
              onPlayTrack={(track, list, label) =>
                void playContextTracks(list, track, false, label)
              }
              onOpenPlaylistContextMenu={openPlaylistContextMenu}
            />
          )}

          {currentRoute.page === "search" && (
            <SearchView
              query={searchQuery}
              recentSearches={recentSearches}
              tracks={visibleTracks}
              playlists={playlists}
              artists={artists}
              albums={albums}
              currentTrackId={currentTrackId}
              onSelectRecentSearch={(q) => setSearchQuery(q)}
              onRemoveRecentSearch={(q) =>
                void removeRecentSearch(q).then(setRecentSearches).catch(() => {})
              }
              onClearRecentSearches={() =>
                void clearRecentSearches()
                  .then(() => setRecentSearches([]))
                  .catch(() => {})
              }
              onSubmitSearch={(q) => {
                const trimmed = q.trim();
                if (trimmed) {
                  void addRecentSearch(trimmed).then(setRecentSearches).catch(() => {});
                }
              }}
              onNavigate={navigate}
              onPlayTrack={(track, list, label) =>
                void playContextTracks(list, track, false, label)
              }
              onPlayPlaylist={handlePlayPlaylistKey}
              onToggleLike={(id) => void handleToggleLike(id)}
            />
          )}

          {currentRoute.page === "playlist" && (
            <DetailView
              kind="playlist"
              playlist={activePlaylist}
              subfolders={activeSubfolders}
              tracks={activePlaylistTracks}
              currentTrackId={currentTrackId}
              isPlaying={isPlaying}
              dynamicTintEnabled={settings.dynamicTintEnabled}
              onPlayTrack={(track, list, label) =>
                void playContextTracks(list, track, false, label, currentRoute.key)
              }
              onTogglePlayPause={() => void handleTogglePlay()}
              onPlayAll={(list, shuffle, label) =>
                void playContextTracks(list, null, shuffle, label, currentRoute.key)
              }
              onToggleLike={(id) => void handleToggleLike(id)}
              onNavigate={navigate}
              onOpenPlaylistContextMenu={openPlaylistContextMenu}
              onOpenTrackContextMenu={openTrackContextMenu}
              onOpenMenu={(x, y, items) => setContextMenu({ x, y, items })}
            />
          )}

          {currentRoute.page === "album" && (
            <DetailView
              kind="album"
              albumMeta={
                albums.find(
                  (a) =>
                    a.name.toLowerCase() === currentRoute.name.toLowerCase() &&
                    a.artist.toLowerCase() === currentRoute.artist.toLowerCase(),
                ) ?? {
                  name: currentRoute.name,
                  artist: currentRoute.artist,
                  year: 0,
                  artworkPath: null,
                }
              }
              tracks={activeAlbumTracks}
              currentTrackId={currentTrackId}
              isPlaying={isPlaying}
              dynamicTintEnabled={settings.dynamicTintEnabled}
              onPlayTrack={(track, list, label) =>
                void playContextTracks(
                  list,
                  track,
                  false,
                  label,
                  `album:${currentRoute.name.toLowerCase()}::${currentRoute.artist.toLowerCase()}`,
                )
              }
              onTogglePlayPause={() => void handleTogglePlay()}
              onPlayAll={(list, shuffle, label) =>
                void playContextTracks(
                  list,
                  null,
                  shuffle,
                  label,
                  `album:${currentRoute.name.toLowerCase()}::${currentRoute.artist.toLowerCase()}`,
                )
              }
              onToggleLike={(id) => void handleToggleLike(id)}
              onNavigate={navigate}
              onOpenTrackContextMenu={openTrackContextMenu}
              onOpenMenu={(x, y, items) => setContextMenu({ x, y, items })}
            />
          )}

          {currentRoute.page === "artist" && (
            <DetailView
              kind="artist"
              artistMeta={
                artists.find(
                  (a) => a.name.toLowerCase() === currentRoute.name.toLowerCase(),
                ) ?? {
                  name: currentRoute.name,
                  artworkPath: null,
                  totalPlays: 0,
                  albumCount: 0,
                }
              }
              tracks={activeArtistTracks}
              currentTrackId={currentTrackId}
              isPlaying={isPlaying}
              dynamicTintEnabled={settings.dynamicTintEnabled}
              onPlayTrack={(track, list, label) =>
                void playContextTracks(
                  list,
                  track,
                  false,
                  label,
                  `artist:${currentRoute.name.toLowerCase()}`,
                )
              }
              onTogglePlayPause={() => void handleTogglePlay()}
              onPlayAll={(list, shuffle, label) =>
                void playContextTracks(
                  list,
                  null,
                  shuffle,
                  label,
                  `artist:${currentRoute.name.toLowerCase()}`,
                )
              }
              onToggleLike={(id) => void handleToggleLike(id)}
              onNavigate={navigate}
              onOpenTrackContextMenu={openTrackContextMenu}
              onOpenMenu={(x, y, items) => setContextMenu({ x, y, items })}
            />
          )}

          {currentRoute.page === "settings" && (
            <SettingsView
              settings={settings}
              scanProgress={scanProgress}
              trackCount={tracks.length}
              onUpdateSettings={(patch) => void patchSettings(patch)}
              onChooseMusicFolder={() => void handleChooseMusicFolder()}
              onRescan={() => void handleRescan()}
              onExportBackup={() => void handleExportBackup()}
              onImportBackup={() => void handleImportBackup()}
            />
          )}
        </main>

        <RightSidebar
          mode={rightPanelMode}
          currentTrack={currentTrack}
          queueTracks={queueTracks}
          currentQueueIndex={currentQueueIndex}
          sourceLabel={playlistContextName || null}
          onClose={() => {
            setRightPanelMode("none");
            localStorage.setItem("cf.rightPanelMode", "none");
          }}
          onSwitchMode={(mode) => {
            setRightPanelMode(mode);
            localStorage.setItem("cf.rightPanelMode", mode);
          }}
          onToggleLike={(id) => void handleToggleLike(id)}
          onEditTags={(track) => setModal({ type: "editTags", track })}
          onRevealFile={(path) => void revealInExplorer(path)}
          onPlayQueueIndex={handlePlayQueueIndex}
          onMoveQueueItem={handleMoveQueueItem}
          onRemoveQueueItem={handleRemoveQueueItem}
          onClearUpcoming={handleClearUpcoming}
          onOpenArtist={(name) => navigate({ page: "artist", name })}
          onOpenAlbum={(name, artist) => navigate({ page: "album", name, artist })}
        />
      </div>

      <PlayerBar
        currentTrack={currentTrack}
        isPlaying={isPlaying}
        positionMs={positionMs}
        durationMs={durationMs}
        volume={settings.volume}
        muted={muted}
        shuffleEnabled={shuffleEnabled}
        repeatMode={repeatMode}
        rightPanelMode={rightPanelMode}
        accentTheme={settings.accentTheme}
        onTogglePlay={() => void handleTogglePlay()}
        onPrev={() => void handlePrev()}
        onNext={() => void handleNext(false, true)}
        onSeek={(ms) => {
          playerEngine.seek(ms);
          setPositionMs(ms);
          persistPlayback({ positionMs: ms });
        }}
        onVolumeChange={(v) => {
          setMuted(v <= 0.001);
          void patchSettings({ volume: v });
        }}
        onToggleMute={() => setMuted((prev) => !prev)}
        onToggleShuffle={handleToggleShuffle}
        onCycleRepeat={handleCycleRepeat}
        onToggleLike={(id) => void handleToggleLike(id)}
        onToggleRightPanel={handleToggleRightPanel}
        onOpenAlbum={(name, artist) => navigate({ page: "album", name, artist })}
        onOpenArtist={(name) => navigate({ page: "artist", name })}
      />

      {/* Modals */}
      {modal?.type === "createPlaylist" && (
        <PlaylistModal
          mode="create"
          onClose={() => setModal(null)}
          onSubmit={async (name, description) => {
            try {
              let created = await createCustomPlaylist(name, description || undefined);
              if (modal.initialTrackId) {
                const trackIds = await addTrackToPlaylist(created.id, modal.initialTrackId);
                created = { ...created, trackIds };
              }
              setCustomPlaylists((prev) => [...prev, created]);
              setModal(null);
              showToast(`Created playlist “${created.name}”`);
            } catch (err) {
              showToast(err instanceof Error ? err.message : "Failed to create playlist", true);
            }
          }}
        />
      )}

      {modal?.type === "renamePlaylist" && (
        <PlaylistModal
          mode="renamePlaylist"
          initialName={modal.playlist.name}
          initialDescription={modal.playlist.description}
          onClose={() => setModal(null)}
          onSubmit={async (name, description) => {
            try {
              const updated = await updateCustomPlaylist(modal.playlist.id, {
                name,
                description,
              });
              setCustomPlaylists((prev) =>
                prev.map((p) => (p.id === updated.id ? updated : p)),
              );
              setModal(null);
              showToast("Playlist updated");
            } catch (err) {
              showToast(err instanceof Error ? err.message : "Failed to rename playlist", true);
            }
          }}
        />
      )}

      {modal?.type === "renameFolder" && (
        <PlaylistModal
          mode="renameFolder"
          initialName={modal.folder.displayName}
          onClose={() => setModal(null)}
          onSubmit={async (displayName) => {
            try {
              const updated = await updateFolderMeta(modal.folder.folderPath, {
                displayName,
              });
              setFolders((prev) =>
                prev.map((f) => (f.folderPath === updated.folderPath ? updated : f)),
              );
              setModal(null);
              showToast("Folder renamed");
            } catch (err) {
              showToast(err instanceof Error ? err.message : "Failed to rename folder", true);
            }
          }}
        />
      )}

      {modal?.type === "deletePlaylist" && (
        <ConfirmModal
          title="Delete playlist?"
          message={`“${modal.playlist.name}” will be removed from Crossfade. Your local audio files will not be deleted.`}
          confirmLabel="Delete"
          isDanger
          onClose={() => setModal(null)}
          onConfirm={async () => {
            try {
              const id = modal.playlist.id;
              await deleteCustomPlaylist(id);
              setCustomPlaylists((prev) => prev.filter((p) => p.id !== id));
              if (currentRoute.page === "playlist" && currentRoute.key === modal.playlist.key) {
                navigate({ page: "home" });
              }
              setModal(null);
              showToast("Playlist deleted");
            } catch (err) {
              showToast(err instanceof Error ? err.message : "Delete failed", true);
            }
          }}
        />
      )}

      {modal?.type === "deleteTrack" && (
        <ConfirmModal
          title="Delete file from disk?"
          message={`“${displayTitle(modal.track)}” (${modal.track.fileName}) will be permanently removed from your computer.`}
          confirmLabel="Delete permanently"
          isDanger
          onClose={() => setModal(null)}
          onConfirm={async () => {
            try {
              const id = modal.track.id;
              await deleteTrackFromDisk(id);
              setTracks((prev) => prev.filter((t) => t.id !== id));
              setQueueIds((prev) => prev.filter((qid) => qid !== id));
              if (currentTrackId === id) {
                playerEngine.clear();
                setCurrentTrackId(null);
                setIsPlaying(false);
                setPositionMs(0);
              }
              setModal(null);
              showToast("File deleted");
            } catch (err) {
              showToast(err instanceof Error ? err.message : "Failed to delete file", true);
            }
          }}
        />
      )}

      {modal?.type === "addToPlaylist" && (
        <AddToPlaylistModal
          trackTitle={displayTitle(modal.track)}
          trackId={modal.track.id}
          playlists={customPlaylists}
          onClose={() => setModal(null)}
          onCreateNew={() =>
            setModal({ type: "createPlaylist", initialTrackId: modal.track.id })
          }
          onAdd={async (playlistId) => {
            try {
              const trackIds = await addTrackToPlaylist(playlistId, modal.track.id);
              const plName =
                customPlaylists.find((p) => p.id === playlistId)?.name ?? "playlist";
              setCustomPlaylists((prev) =>
                prev.map((p) => (p.id === playlistId ? { ...p, trackIds } : p)),
              );
              setModal(null);
              showToast(`Added to “${plName}”`);
            } catch (err) {
              showToast(err instanceof Error ? err.message : "Failed to add track", true);
            }
          }}
        />
      )}

      {modal?.type === "editTags" && (
        <TagEditorModal
          track={modal.track}
          onClose={() => setModal(null)}
          onSave={handleSaveTags}
        />
      )}

      {contextMenu && (
        <ContextMenu
          x={contextMenu.x}
          y={contextMenu.y}
          items={contextMenu.items}
          onClose={() => setContextMenu(null)}
        />
      )}

      <ToastContainer toasts={toasts} />
    </div>
  );
};

export default App;
