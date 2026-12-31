import React, { useEffect, useMemo, useState } from "react";
import { Disc3, Folder, Heart, Library, Music2, User } from "lucide-react";
import { toAssetUrl } from "../api";
import type { PlaylistSummary } from "../types";

const FALLBACK_COLORS = [
  "#344845",
  "#3B3544",
  "#473B35",
  "#323E4D",
  "#44363C",
  "#3F4536",
  "#3A3A40",
  "#2F434A",
];

function hashSeed(seed: string): number {
  let hash = 0;
  for (let i = 0; i < seed.length; i += 1) {
    hash = (hash * 31 + seed.charCodeAt(i)) | 0;
  }
  return Math.abs(hash);
}

function fallbackBg(seed: string): string {
  return FALLBACK_COLORS[hashSeed(seed) % FALLBACK_COLORS.length];
}

export interface TrackArtworkProps {
  artworkPath: string | null | undefined;
  fallbackSeed?: string;
  size?: number | string;
  radius?: number | string;
  shape?: "rounded" | "square" | "circle";
  icon?: "music" | "album" | "artist" | "folder" | "library";
  iconSize?: number;
  className?: string;
  style?: React.CSSProperties;
  alt?: string;
  showBorder?: boolean;
}

export const TrackArtwork: React.FC<TrackArtworkProps> = ({
  artworkPath,
  fallbackSeed = "",
  size,
  radius = 6,
  shape = "rounded",
  icon = "music",
  iconSize,
  className = "",
  style,
  alt = "",
  showBorder = true,
}) => {
  const src = useMemo(() => toAssetUrl(artworkPath), [artworkPath]);
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    setFailed(false);
  }, [src]);

  const showImage = Boolean(src && !failed);
  const borderRadius =
    shape === "circle" ? "50%" : shape === "square" ? 0 : radius;

  const computedIconSize =
    iconSize ??
    (typeof size === "number" ? Math.max(14, Math.round(size * 0.42)) : 22);

  const IconEl =
    icon === "album"
      ? Disc3
      : icon === "artist"
        ? User
        : icon === "folder"
          ? Folder
          : icon === "library"
            ? Library
            : Music2;

  const containerStyle: React.CSSProperties = {
    width: size,
    height: size,
    borderRadius,
    backgroundColor: showImage ? "var(--bg-elevated)" : fallbackBg(fallbackSeed),
    ...style,
  };

  return (
    <div
      className={`artwork ${showBorder ? "artwork--bordered" : ""} ${className}`.trim()}
      style={containerStyle}
    >
      {showImage ? (
        <img
          src={src!}
          alt={alt}
          loading="lazy"
          decoding="async"
          draggable={false}
          className="artwork__img"
          onError={() => setFailed(true)}
        />
      ) : (
        <IconEl
          size={computedIconSize}
          strokeWidth={1.75}
          className="artwork__fallback-icon"
          aria-hidden="true"
        />
      )}
    </div>
  );
};

export interface ArtistArtworkProps {
  artworkPath: string | null | undefined;
  artistName: string;
  size?: number | string;
  iconSize?: number;
  className?: string;
  style?: React.CSSProperties;
}

export const ArtistArtwork: React.FC<ArtistArtworkProps> = ({
  artworkPath,
  artistName,
  size,
  iconSize,
  className,
  style,
}) => (
  <TrackArtwork
    artworkPath={artworkPath}
    fallbackSeed={artistName}
    size={size}
    shape="circle"
    icon="artist"
    iconSize={iconSize}
    className={className}
    style={style}
    alt={artistName}
  />
);

export interface AlbumArtworkProps {
  artworkPath: string | null | undefined;
  albumName: string;
  size?: number | string;
  radius?: number | string;
  iconSize?: number;
  className?: string;
  style?: React.CSSProperties;
}

export const AlbumArtwork: React.FC<AlbumArtworkProps> = ({
  artworkPath,
  albumName,
  size,
  radius = 8,
  iconSize,
  className,
  style,
}) => (
  <TrackArtwork
    artworkPath={artworkPath}
    fallbackSeed={albumName}
    size={size}
    radius={radius}
    icon="album"
    iconSize={iconSize}
    className={className}
    style={style}
    alt={albumName}
  />
);

export interface PlaylistArtworkProps {
  playlist: PlaylistSummary;
  size?: number | string;
  radius?: number | string;
  iconSize?: number;
  className?: string;
  style?: React.CSSProperties;
}

export const PlaylistArtwork: React.FC<PlaylistArtworkProps> = ({
  playlist,
  size,
  radius = 8,
  iconSize,
  className = "",
  style,
}) => {
  const computedIconSize =
    iconSize ??
    (typeof size === "number" ? Math.max(16, Math.round(size * 0.44)) : 26);

  const containerStyle: React.CSSProperties = {
    width: size,
    height: size,
    borderRadius: radius,
    ...style,
  };

  if (playlist.kind === "LIKED" && !playlist.coverArtPath) {
    return (
      <div
        className={`artwork artwork--bordered artwork--liked ${className}`.trim()}
        style={containerStyle}
      >
        <Heart
          size={computedIconSize}
          fill="currentColor"
          strokeWidth={1.5}
          className="artwork__smart-icon"
          aria-hidden="true"
        />
      </div>
    );
  }

  if (playlist.kind === "ALL_SONGS" && !playlist.coverArtPath) {
    return (
      <div
        className={`artwork artwork--bordered artwork--all-songs ${className}`.trim()}
        style={containerStyle}
      >
        <Library
          size={computedIconSize}
          strokeWidth={1.9}
          className="artwork__smart-icon"
          aria-hidden="true"
        />
      </div>
    );
  }

  if (playlist.coverArtPath) {
    return (
      <TrackArtwork
        artworkPath={playlist.coverArtPath}
        fallbackSeed={playlist.name}
        size={size}
        radius={radius}
        icon={playlist.kind === "FOLDER" ? "folder" : "library"}
        iconSize={computedIconSize}
        className={className}
        style={style}
        alt={playlist.name}
      />
    );
  }

  const validPaths = playlist.fallbackArtPaths.filter(Boolean);
  if (validPaths.length >= 4) {
    return (
      <div
        className={`artwork artwork--bordered artwork--collage ${className}`.trim()}
        style={containerStyle}
      >
        {validPaths.slice(0, 4).map((path, idx) => (
          <TrackArtwork
            key={`${path}-${idx}`}
            artworkPath={path}
            fallbackSeed={`${playlist.name}-${idx}`}
            shape="square"
            icon="music"
            iconSize={Math.max(11, Math.round(computedIconSize * 0.55))}
            showBorder={false}
            className="artwork__collage-tile"
          />
        ))}
      </div>
    );
  }

  if (validPaths.length > 0) {
    return (
      <TrackArtwork
        artworkPath={validPaths[0]}
        fallbackSeed={playlist.name}
        size={size}
        radius={radius}
        icon={playlist.kind === "FOLDER" ? "folder" : "music"}
        iconSize={computedIconSize}
        className={className}
        style={style}
        alt={playlist.name}
      />
    );
  }

  return (
    <TrackArtwork
      artworkPath={null}
      fallbackSeed={playlist.name}
      size={size}
      radius={radius}
      icon={playlist.kind === "FOLDER" ? "folder" : "library"}
      iconSize={computedIconSize}
      className={className}
      style={style}
      alt={playlist.name}
    />
  );
};
