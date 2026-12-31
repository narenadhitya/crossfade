import { toAssetUrl } from "../api";
import type { Track } from "../types";
import { displayAlbum, displayArtist, displayTitle } from "../utils/format";

export interface TimeUpdatePayload {
  positionMs: number;
  durationMs: number;
  track: Track | null;
}

export interface MediaSessionHandlers {
  onPlay?: () => void;
  onPause?: () => void;
  onPrevious?: () => void;
  onNext?: () => void;
  onSeekTo?: (positionMs: number) => void;
  onSeekBackward?: (offsetMs: number) => void;
  onSeekForward?: (offsetMs: number) => void;
}

type TimeUpdateCallback = (payload: TimeUpdatePayload) => void;
type EndedCallback = (track: Track | null) => void;
type ErrorCallback = (message: string, track: Track | null) => void;
type PlayingStateCallback = (isPlaying: boolean) => void;

export class PlayerEngine {
  private deckA: HTMLAudioElement;
  private deckB: HTMLAudioElement;
  private activeDeck: HTMLAudioElement;
  private currentTrack: Track | null = null;
  private outgoingDeck: HTMLAudioElement | null = null;

  private volume = 0.8;
  private muted = false;
  private crossfadeSeconds = 0;

  private fadeRafId: number | null = null;
  private isCrossfading = false;
  private fadeSwapFired = false;
  private lastPositionSyncTs = 0;
  private pendingStartPosMs: number | null = null;
  private activeGeneration = 0;

  private timeUpdateListeners = new Set<TimeUpdateCallback>();
  private endedListeners = new Set<EndedCallback>();
  private errorListeners = new Set<ErrorCallback>();
  private playingStateListeners = new Set<PlayingStateCallback>();

  private mediaHandlers: MediaSessionHandlers = {};

  constructor() {
    this.deckA = this.createDeck("a");
    this.deckB = this.createDeck("b");
    this.activeDeck = this.deckA;
    this.attachDeckListeners(this.deckA);
    this.attachDeckListeners(this.deckB);
    this.initMediaSession();
  }

  private createDeck(id: string): HTMLAudioElement {
    const audio = document.createElement("audio");
    audio.preload = "auto";
    audio.dataset.crossfadeDeck = id;
    audio.volume = this.muted ? 0 : this.volume;
    return audio;
  }

  private getInactiveDeck(): HTMLAudioElement {
    return this.activeDeck === this.deckA ? this.deckB : this.deckA;
  }

  private effectiveVolume(): number {
    return this.muted ? 0 : Math.max(0, Math.min(1, this.volume));
  }

  private attachDeckListeners(deck: HTMLAudioElement): void {
    deck.addEventListener("timeupdate", () => {
      if (deck !== this.activeDeck) return;
      const positionMs = Math.max(0, (deck.currentTime || 0) * 1000);
      const rawDuration = deck.duration;
      const durationMs =
        Number.isFinite(rawDuration) && rawDuration > 0
          ? rawDuration * 1000
          : this.currentTrack?.durationMs ?? 0;

      for (const cb of this.timeUpdateListeners) {
        cb({ positionMs, durationMs, track: this.currentTrack });
      }

      const now = performance.now();
      if (now - this.lastPositionSyncTs >= 1000) {
        this.lastPositionSyncTs = now;
        this.syncMediaSessionPosition(positionMs, durationMs);
      }
    });

    deck.addEventListener("loadedmetadata", () => {
      if (deck !== this.activeDeck) return;
      if (this.pendingStartPosMs !== null && this.pendingStartPosMs > 0) {
        const targetSec = this.pendingStartPosMs / 1000;
        const maxSec = Number.isFinite(deck.duration) ? Math.max(0, deck.duration - 0.1) : targetSec;
        try {
          deck.currentTime = Math.min(targetSec, maxSec);
        } catch {
          // Ignore seek errors before media is fully seekable
        }
        this.pendingStartPosMs = null;
      }
      const durationMs =
        Number.isFinite(deck.duration) && deck.duration > 0
          ? deck.duration * 1000
          : this.currentTrack?.durationMs ?? 0;
      const positionMs = Math.max(0, (deck.currentTime || 0) * 1000);
      this.syncMediaSessionPosition(positionMs, durationMs);
      for (const cb of this.timeUpdateListeners) {
        cb({ positionMs, durationMs, track: this.currentTrack });
      }
    });

    deck.addEventListener("play", () => {
      if (deck !== this.activeDeck) return;
      this.syncPlaybackState("playing");
      for (const cb of this.playingStateListeners) {
        cb(true);
      }
    });

    deck.addEventListener("pause", () => {
      if (deck !== this.activeDeck) return;
      this.syncPlaybackState("paused");
      for (const cb of this.playingStateListeners) {
        cb(false);
      }
    });

    deck.addEventListener("ended", () => {
      if (deck !== this.activeDeck) return;
      for (const cb of this.endedListeners) {
        cb(this.currentTrack);
      }
    });

    deck.addEventListener("error", () => {
      if (deck !== this.activeDeck) return;
      const err = deck.error;
      let message = "Unable to play this audio file.";
      if (err) {
        switch (err.code) {
          case MediaError.MEDIA_ERR_ABORTED:
            return; // Ignore intentional aborts during deck swap
          case MediaError.MEDIA_ERR_NETWORK:
            message = "A file or network error interrupted playback.";
            break;
          case MediaError.MEDIA_ERR_DECODE:
            message = "Audio file could not be decoded.";
            break;
          case MediaError.MEDIA_ERR_SRC_NOT_SUPPORTED:
            message = "Audio format is not supported or file is missing.";
            break;
        }
      }
      for (const cb of this.errorListeners) {
        cb(message, this.currentTrack);
      }
    });
  }

  private initMediaSession(): void {
    if (typeof navigator === "undefined" || !("mediaSession" in navigator)) {
      return;
    }
    const ms = navigator.mediaSession;
    const safeSet = (
      action: MediaSessionAction,
      handler: MediaSessionActionHandler | null,
    ) => {
      try {
        ms.setActionHandler(action, handler);
      } catch {
        // Some WebViews don't support every action
      }
    };

    safeSet("play", () => {
      if (this.mediaHandlers.onPlay) {
        this.mediaHandlers.onPlay();
      } else {
        void this.play();
      }
    });
    safeSet("pause", () => {
      if (this.mediaHandlers.onPause) {
        this.mediaHandlers.onPause();
      } else {
        this.pause();
      }
    });
    safeSet("previoustrack", () => {
      this.mediaHandlers.onPrevious?.();
    });
    safeSet("nexttrack", () => {
      this.mediaHandlers.onNext?.();
    });
    safeSet("seekto", (details) => {
      if (details.seekTime == null) return;
      const targetMs = Math.max(0, details.seekTime * 1000);
      if (this.mediaHandlers.onSeekTo) {
        this.mediaHandlers.onSeekTo(targetMs);
      } else {
        this.seek(targetMs);
      }
    });
    safeSet("seekbackward", (details) => {
      const offsetMs = (details.seekOffset ?? 10) * 1000;
      if (this.mediaHandlers.onSeekBackward) {
        this.mediaHandlers.onSeekBackward(offsetMs);
      } else {
        this.seek(Math.max(0, this.getPositionMs() - offsetMs));
      }
    });
    safeSet("seekforward", (details) => {
      const offsetMs = (details.seekOffset ?? 10) * 1000;
      if (this.mediaHandlers.onSeekForward) {
        this.mediaHandlers.onSeekForward(offsetMs);
      } else {
        this.seek(this.getPositionMs() + offsetMs);
      }
    });
  }

  public setMediaSessionHandlers(handlers: MediaSessionHandlers): void {
    this.mediaHandlers = { ...this.mediaHandlers, ...handlers };
  }

  private updateMediaMetadata(track: Track | null): void {
    if (typeof navigator === "undefined" || !("mediaSession" in navigator)) {
      return;
    }
    if (!track) {
      navigator.mediaSession.metadata = null;
      return;
    }
    const artUrl = toAssetUrl(track.artworkPath);
    const artwork: MediaImage[] = artUrl
      ? [{ src: artUrl, sizes: "512x512" }]
      : [];
    try {
      navigator.mediaSession.metadata = new MediaMetadata({
        title: displayTitle(track),
        artist: displayArtist(track),
        album: displayAlbum(track),
        artwork,
      });
    } catch {
      // Ignore unsupported MediaMetadata shapes
    }
  }

  private syncPlaybackState(state: MediaSessionPlaybackState): void {
    if (typeof navigator === "undefined" || !("mediaSession" in navigator)) {
      return;
    }
    try {
      navigator.mediaSession.playbackState = state;
    } catch {
      // Ignore
    }
  }

  private syncMediaSessionPosition(positionMs: number, durationMs: number): void {
    if (
      typeof navigator === "undefined" ||
      !("mediaSession" in navigator) ||
      typeof navigator.mediaSession.setPositionState !== "function"
    ) {
      return;
    }
    const durationSec = durationMs / 1000;
    if (!Number.isFinite(durationSec) || durationSec <= 0) return;
    const positionSec = Math.max(0, Math.min(durationSec, positionMs / 1000));
    try {
      navigator.mediaSession.setPositionState({
        duration: durationSec,
        playbackRate: this.activeDeck.playbackRate || 1,
        position: positionSec,
      });
    } catch {
      // Ignore range errors during transitions
    }
  }

  private cancelCrossfade(): void {
    if (this.fadeRafId !== null) {
      cancelAnimationFrame(this.fadeRafId);
      this.fadeRafId = null;
    }
    if (this.outgoingDeck) {
      try {
        this.outgoingDeck.pause();
        this.outgoingDeck.currentTime = 0;
        this.outgoingDeck.removeAttribute("src");
        this.outgoingDeck.load();
      } catch {
        // Ignore cleanup errors
      }
      this.outgoingDeck = null;
    }
    this.isCrossfading = false;
    this.fadeSwapFired = false;
    this.activeDeck.volume = this.effectiveVolume();
  }

  public getCurrentTrack(): Track | null {
    return this.currentTrack;
  }

  public getPositionMs(): number {
    return Math.max(0, (this.activeDeck.currentTime || 0) * 1000);
  }

  public getDurationMs(): number {
    if (Number.isFinite(this.activeDeck.duration) && this.activeDeck.duration > 0) {
      return this.activeDeck.duration * 1000;
    }
    return this.currentTrack?.durationMs ?? 0;
  }

  public isPlaying(): boolean {
    return !this.activeDeck.paused && !this.activeDeck.ended;
  }

  public isCrossfadeInProgress(): boolean {
    return this.isCrossfading;
  }

  public getCrossfadeSeconds(): number {
    return this.crossfadeSeconds;
  }

  public setCrossfadeSeconds(seconds: number): void {
    this.crossfadeSeconds = Math.max(0, Math.min(12, Math.round(seconds)));
  }

  public setVolume(volume: number): void {
    this.volume = Math.max(0, Math.min(1, volume));
    if (!this.isCrossfading) {
      this.activeDeck.volume = this.effectiveVolume();
    }
  }

  public getVolume(): number {
    return this.volume;
  }

  public setMuted(muted: boolean): void {
    this.muted = muted;
    if (muted) {
      this.deckA.volume = 0;
      this.deckB.volume = 0;
    } else if (!this.isCrossfading) {
      this.activeDeck.volume = this.effectiveVolume();
    }
  }

  public isMuted(): boolean {
    return this.muted;
  }

  public async loadTrack(
    track: Track,
    autoplay = true,
    startPosMs = 0,
  ): Promise<void> {
    this.cancelCrossfade();
    this.activeGeneration += 1;
    const gen = this.activeGeneration;

    const src = toAssetUrl(track.path);
    if (!src) {
      this.currentTrack = track;
      for (const cb of this.errorListeners) {
        cb("Cannot resolve audio file path.", track);
      }
      return;
    }

    this.currentTrack = track;
    this.pendingStartPosMs = startPosMs > 0 ? startPosMs : null;

    const deck = this.activeDeck;
    deck.src = src;
    deck.volume = this.effectiveVolume();
    deck.load();

    this.updateMediaMetadata(track);

    if (startPosMs > 0) {
      const attemptSeek = () => {
        if (gen !== this.activeGeneration) return;
        try {
          if (deck.readyState >= 1) {
            deck.currentTime = startPosMs / 1000;
            this.pendingStartPosMs = null;
          }
        } catch {
          // Will retry on loadedmetadata
        }
      };
      attemptSeek();
    }

    if (autoplay) {
      try {
        await deck.play();
      } catch (err) {
        if (gen !== this.activeGeneration) return;
        // AbortError occurs harmlessly if user skips quickly
        if (err instanceof DOMException && err.name === "AbortError") return;
        for (const cb of this.errorListeners) {
          cb("Playback was blocked or failed to start.", track);
        }
      }
    } else {
      this.syncPlaybackState("paused");
    }
  }

  public async play(): Promise<void> {
    if (!this.activeDeck.src) return;
    try {
      await this.activeDeck.play();
    } catch (err) {
      if (err instanceof DOMException && err.name === "AbortError") return;
      for (const cb of this.errorListeners) {
        cb("Unable to resume playback.", this.currentTrack);
      }
    }
  }

  public pause(): void {
    this.activeDeck.pause();
    if (this.outgoingDeck) {
      this.outgoingDeck.pause();
    }
  }

  public async togglePlay(): Promise<boolean> {
    if (this.isPlaying()) {
      this.pause();
      return false;
    }
    await this.play();
    return true;
  }

  public seek(ms: number): void {
    const clampedMs = Math.max(0, ms);
    const durationMs = this.getDurationMs();
    const targetMs = durationMs > 0 ? Math.min(clampedMs, durationMs) : clampedMs;

    if (this.isCrossfading) {
      this.cancelCrossfade();
    }

    if (this.activeDeck.readyState >= 1) {
      try {
        this.activeDeck.currentTime = targetMs / 1000;
      } catch {
        this.pendingStartPosMs = targetMs;
      }
    } else {
      this.pendingStartPosMs = targetMs;
    }

    this.syncMediaSessionPosition(targetMs, durationMs);
    for (const cb of this.timeUpdateListeners) {
      cb({ positionMs: targetMs, durationMs, track: this.currentTrack });
    }
  }

  /**
   * Smoothly crossfades from the active deck to `nextTrack` using an equal-power curve.
   * Falls back to an immediate `loadTrack` if crossfade is disabled or nothing is playing.
   */
  public async crossfadeTo(
    nextTrack: Track,
    onSwapped?: (track: Track) => void,
  ): Promise<void> {
    const fadeDurationMs = this.crossfadeSeconds * 1000;
    if (fadeDurationMs <= 0 || !this.isPlaying() || !this.currentTrack) {
      await this.loadTrack(nextTrack, true, 0);
      onSwapped?.(nextTrack);
      return;
    }

    if (this.isCrossfading) {
      this.cancelCrossfade();
    }

    const src = toAssetUrl(nextTrack.path);
    if (!src) {
      for (const cb of this.errorListeners) {
        cb("Cannot resolve next audio file path.", nextTrack);
      }
      return;
    }

    this.activeGeneration += 1;
    const gen = this.activeGeneration;

    const outgoing = this.activeDeck;
    const incoming = this.getInactiveDeck();

    this.outgoingDeck = outgoing;
    this.activeDeck = incoming;
    this.currentTrack = nextTrack;
    this.pendingStartPosMs = null;
    this.isCrossfading = true;
    this.fadeSwapFired = false;

    incoming.src = src;
    incoming.currentTime = 0;
    incoming.volume = 0;
    incoming.load();

    this.updateMediaMetadata(nextTrack);

    try {
      await incoming.play();
    } catch (err) {
      if (gen !== this.activeGeneration) return;
      if (err instanceof DOMException && err.name === "AbortError") return;
      // Restore outgoing if incoming fails to start
      this.outgoingDeck = null;
      this.activeDeck = outgoing;
      this.isCrossfading = false;
      for (const cb of this.errorListeners) {
        cb("Could not crossfade into the next track.", nextTrack);
      }
      return;
    }

    if (gen !== this.activeGeneration) return;

    if (!this.fadeSwapFired) {
      this.fadeSwapFired = true;
      onSwapped?.(nextTrack);
    }

    const startTime = performance.now();

    const step = (now: number) => {
      if (gen !== this.activeGeneration || !this.isCrossfading) return;

      const elapsed = now - startTime;
      const t = Math.min(1, elapsed / fadeDurationMs);
      const targetVol = this.effectiveVolume();

      // Equal-power crossfade curve avoids mid-fade volume dip
      const outGain = Math.cos(t * Math.PI * 0.5);
      const inGain = Math.sin(t * Math.PI * 0.5);

      outgoing.volume = Math.max(0, Math.min(1, targetVol * outGain));
      incoming.volume = Math.max(0, Math.min(1, targetVol * inGain));

      if (t < 1) {
        this.fadeRafId = requestAnimationFrame(step);
      } else {
        this.fadeRafId = null;
        this.isCrossfading = false;
        this.fadeSwapFired = false;
        incoming.volume = targetVol;
        try {
          outgoing.pause();
          outgoing.currentTime = 0;
          outgoing.removeAttribute("src");
          outgoing.load();
        } catch {
          // Ignore cleanup errors
        }
        this.outgoingDeck = null;
      }
    };

    this.fadeRafId = requestAnimationFrame(step);
  }

  public onTimeUpdate(cb: TimeUpdateCallback): () => void {
    this.timeUpdateListeners.add(cb);
    return () => this.timeUpdateListeners.delete(cb);
  }

  public onEnded(cb: EndedCallback): () => void {
    this.endedListeners.add(cb);
    return () => this.endedListeners.delete(cb);
  }

  public onError(cb: ErrorCallback): () => void {
    this.errorListeners.add(cb);
    return () => this.errorListeners.delete(cb);
  }

  public onPlayingStateChange(cb: PlayingStateCallback): () => void {
    this.playingStateListeners.add(cb);
    return () => this.playingStateListeners.delete(cb);
  }

  public clear(): void {
    this.cancelCrossfade();
    this.currentTrack = null;
    try {
      this.activeDeck.pause();
      this.activeDeck.removeAttribute("src");
      this.activeDeck.load();
    } catch {
      // Ignore
    }
    this.updateMediaMetadata(null);
    this.syncPlaybackState("none");
  }

  public dispose(): void {
    this.clear();
    this.timeUpdateListeners.clear();
    this.endedListeners.clear();
    this.errorListeners.clear();
    this.playingStateListeners.clear();
  }
}

export const playerEngine = new PlayerEngine();
