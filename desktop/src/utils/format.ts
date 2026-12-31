import type { Track } from "../types";

export function formatDuration(ms: number): string {
  if (!Number.isFinite(ms) || ms <= 0) return "0:00";
  const totalSeconds = Math.floor(ms / 1000);
  const hours = Math.floor(totalSeconds / 3600);
  const minutes = Math.floor((totalSeconds % 3600) / 60);
  const seconds = totalSeconds % 60;
  const paddedSec = seconds.toString().padStart(2, "0");
  if (hours > 0) {
    const paddedMin = minutes.toString().padStart(2, "0");
    return `${hours}:${paddedMin}:${paddedSec}`;
  }
  return `${minutes}:${paddedSec}`;
}

export function formatTotalDurationHuman(ms: number): string {
  if (!Number.isFinite(ms) || ms <= 0) return "0 min";
  const totalMinutes = Math.max(1, Math.floor(ms / 60_000));
  const hours = Math.floor(totalMinutes / 60);
  const minutes = totalMinutes % 60;
  if (hours > 0 && minutes > 0) return `${hours}h ${minutes}m`;
  if (hours > 0) return `${hours}h`;
  return `${minutes} min`;
}

export function formatFileSize(bytes: number): string {
  if (!Number.isFinite(bytes) || bytes <= 0) return "0 B";
  const units = ["B", "KB", "MB", "GB", "TB"];
  let value = bytes;
  let idx = 0;
  while (value >= 1024 && idx < units.length - 1) {
    value /= 1024;
    idx += 1;
  }
  return `${value >= 100 || idx === 0 ? Math.round(value) : value.toFixed(1)} ${units[idx]}`;
}

export function formatRelativeTime(ms: number): string {
  if (!Number.isFinite(ms) || ms <= 0) return "";
  const now = Date.now();
  // Support unix seconds if a timestamp looks too small
  const ts = ms < 1e12 ? ms * 1000 : ms;
  const diffSec = Math.max(0, Math.floor((now - ts) / 1000));
  if (diffSec < 60) return "Just now";
  const diffMin = Math.floor(diffSec / 60);
  if (diffMin < 60) return `${diffMin}m ago`;
  const diffHr = Math.floor(diffMin / 60);
  if (diffHr < 24) return `${diffHr}h ago`;
  const diffDay = Math.floor(diffHr / 24);
  if (diffDay === 1) return "Yesterday";
  if (diffDay < 7) return `${diffDay}d ago`;
  const diffWeek = Math.floor(diffDay / 7);
  if (diffWeek < 5) return `${diffWeek}w ago`;
  const diffMonth = Math.floor(diffDay / 30);
  if (diffMonth < 12) return `${diffMonth}mo ago`;
  const diffYear = Math.floor(diffDay / 365);
  return `${diffYear}y ago`;
}

export function displayTitle(track: Pick<Track, "title" | "fileName">): string {
  const title = track.title?.trim();
  if (title) return title;
  const fileName = track.fileName || "Untitled";
  const lastDot = fileName.lastIndexOf(".");
  return lastDot > 0 ? fileName.slice(0, lastDot) : fileName;
}

export function displayArtist(track: Pick<Track, "artist">): string {
  const artist = track.artist?.trim();
  return artist || "Unknown Artist";
}

const PROTECTED_ARTIST_NAMES = [
  "Tyler, The Creator",
  "Earth, Wind & Fire",
  "Simon & Garfunkel",
  "Florence + The Machine",
  "Florence + the Machine",
  "Above & Beyond",
  "Mumford & Sons",
  "Brooks & Dunn",
  "Daryl Hall & John Oates",
  "Hall & Oates",
  "Hootie & the Blowfish",
  "Hootie & The Blowfish",
  "She & Him",
  "Tegan & Sara",
  "AC/DC",
  "K/DA",
  "M/A/R/R/S",
  "B/B",
  "Crosby, Stills, Nash & Young",
  "Crosby, Stills & Nash",
  "Emerson, Lake & Palmer",
  "Peter, Paul & Mary",
  "Portugal. The Man",
  "Bob Marley & The Wailers",
  "Tom Petty & The Heartbreakers",
  "Huey Lewis & The News",
  "Kool & The Gang",
  "Bell Biv DeVoe",
  "Blood, Sweat & Tears",
  "Gnarls Barkley",
  "Chase & Status",
  "Angus & Julia Stone",
  "Tones & I",
  "Foster The People",
  "Black Eyed Peas",
  "Dan + Shay",
  "twenty one pilots",
].sort((a, b) => b.length - a.length);

const ESCAPE_REGEX = /[.*+?^${}()|[\]\\]/g;
const MAIN_ARTIST_SPLIT_REGEX =
  /\u0000|\s*;\s*|\s*,\s*|\s+(?:feat\.?|ft\.?|featuring|vs\.?|with|x|×|\+|&)\s+|\s*\/\s*/i;
const SIMPLE_SLASH_SPLIT_REGEX = /(?<=[^\s/])\/(?=[^\s/])/;
const PAREN_FEAT_REGEX =
  /[\[(]\s*(?:feat\.?|ft\.?|featuring)\s+([^\]\)]+)[\])]/gi;

/**
 * Splits collaboration artist tags (e.g. "Artist A, Artist B", "A feat. B",
 * "A & B", "A / B", "A; B", "A x B") into distinct individual artist names
 * while preserving well-known group names (e.g. "AC/DC", "Tyler, The Creator").
 */
export function splitArtists(raw: string | null | undefined): string[] {
  const trimmed = (raw ?? "").trim();
  if (!trimmed) return ["Unknown Artist"];

  const placeholders = new Map<string, string>();
  let working = trimmed;

  PROTECTED_ARTIST_NAMES.forEach((name, idx) => {
    const escaped = name.replace(ESCAPE_REGEX, "\\$&");
    const regex = new RegExp(`(?<![\\p{L}\\p{N}])${escaped}(?![\\p{L}\\p{N}])`, "giu");
    const match = working.match(regex);
    if (match && match[0]) {
      const token = `__ARTIST_TOKEN_${idx}__`;
      placeholders.set(token, match[0]);
      working = working.replace(regex, token);
    }
  });

  const extras: string[] = [];
  working = working.replace(PAREN_FEAT_REGEX, (_full, inner: string) => {
    if (inner) extras.push(inner);
    return " ";
  });

  const parts: string[] = [];
  const addSegments = (text: string) => {
    for (const seg of text.split(MAIN_ARTIST_SPLIT_REGEX)) {
      for (const leaf of seg.split(SIMPLE_SLASH_SPLIT_REGEX)) {
        let restored = leaf.trim();
        placeholders.forEach((original, token) => {
          restored = restored.replaceAll(token, original);
        });
        restored = restored.replace(/^[\s,;/\-()\[\]]+|[\s,;/\-()\[\]]+$/g, "");
        if (restored.length > 0) {
          parts.push(restored);
        }
      }
    }
  };

  addSegments(working);
  for (const extra of extras) addSegments(extra);

  const seen = new Set<string>();
  const result: string[] = [];
  for (const name of parts) {
    const key = name.toLowerCase();
    if (!seen.has(key)) {
      seen.add(key);
      result.push(name);
    }
  }
  return result.length > 0 ? result : [trimmed];
}

export function trackArtistNames(track: Pick<Track, "artist">): string[] {
  return splitArtists(track.artist);
}

export function primaryArtist(track: Pick<Track, "artist">): string {
  return trackArtistNames(track)[0] || "Unknown Artist";
}

export function displayAlbum(track: Pick<Track, "album">): string {
  const album = track.album?.trim();
  return album || "Unknown Album";
}
