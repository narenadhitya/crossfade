import React from "react";

export interface IconProps {
  size?: number;
  className?: string;
  title?: string;
}

export interface StatefulIconProps extends IconProps {
  filled?: boolean;
}

/** Outlined / filled house matching Crossfade Android `SpotifyIcons.kt`. */
export const HomeIcon: React.FC<StatefulIconProps> = ({
  filled = false,
  size = 22,
  className,
  title,
}) => (
  <svg
    width={size}
    height={size}
    viewBox="0 0 24 24"
    fill="none"
    className={className}
    aria-hidden={title ? undefined : true}
    role={title ? "img" : undefined}
  >
    {title ? <title>{title}</title> : null}
    {filled ? (
      <path
        fill="currentColor"
        fillRule="evenodd"
        clipRule="evenodd"
        d="M12.6 2.7a1 1 0 0 0-1.2 0L3.3 9.4a1 1 0 0 0-.3.75V19.8A1.2 1.2 0 0 0 4.2 21H9.5v-6.2a.8.8 0 0 1 .8-.8h3.4a.8.8 0 0 1 .8.8V21h5.3a1.2 1.2 0 0 0 1.2-1.2V10.15a1 1 0 0 0-.3-.75Z"
      />
    ) : (
      <path
        d="M3.5 10.2 12 3.2l8.5 7v9.6a1.2 1.2 0 0 1-1.2 1.2h-4.8v-6.2a.8.8 0 0 0-.8-.8h-3.4a.8.8 0 0 0-.8.8V21H4.7a1.2 1.2 0 0 1-1.2-1.2Z"
        stroke="currentColor"
        strokeWidth="1.75"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    )}
  </svg>
);

/** Outlined / filled magnifying glass matching Crossfade Android `SpotifyIcons.kt`. */
export const SearchIcon: React.FC<StatefulIconProps> = ({
  filled = false,
  size = 22,
  className,
  title,
}) => (
  <svg
    width={size}
    height={size}
    viewBox="0 0 24 24"
    fill="none"
    className={className}
    aria-hidden={title ? undefined : true}
    role={title ? "img" : undefined}
  >
    {title ? <title>{title}</title> : null}
    {filled ? (
      <>
        <path
          d="M17.5 10.75a6.75 6.75 0 1 1-13.5 0 6.75 6.75 0 0 1 13.5 0ZM15.7 15.7l4.8 4.8"
          stroke="currentColor"
          strokeWidth="2.4"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
        <circle cx="10.75" cy="10.75" r="3.55" fill="currentColor" />
      </>
    ) : (
      <path
        d="M17.5 10.75a6.75 6.75 0 1 1-13.5 0 6.75 6.75 0 0 1 13.5 0ZM15.6 15.6l4.9 4.9"
        stroke="currentColor"
        strokeWidth="1.75"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    )}
  </svg>
);

/** Outlined / filled 3-bar Library icon matching Crossfade Android `SpotifyIcons.kt`. */
export const LibraryIcon: React.FC<StatefulIconProps> = ({
  filled = false,
  size = 22,
  className,
  title,
}) => (
  <svg
    width={size}
    height={size}
    viewBox="0 0 24 24"
    fill="none"
    className={className}
    aria-hidden={title ? undefined : true}
    role={title ? "img" : undefined}
  >
    {title ? <title>{title}</title> : null}
    {filled ? (
      <>
        <path
          d="M4.5 4v16M9 4v16"
          stroke="currentColor"
          strokeWidth="2.1"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
        <path
          d="M13 3.8 20 8.2v12h-7Z"
          fill="currentColor"
          stroke="currentColor"
          strokeWidth="0.8"
          strokeLinejoin="round"
        />
      </>
    ) : (
      <path
        d="M4.5 4v16M9 4v16M13.5 4v16h6V8Z"
        stroke="currentColor"
        strokeWidth="1.75"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    )}
  </svg>
);

/** Speaker-with-bracket Connect icon matching Crossfade Android `SpotifyIcons.kt`. */
export const ConnectSpeakerIcon: React.FC<IconProps> = ({
  size = 20,
  className,
  title,
}) => (
  <svg
    width={size}
    height={size}
    viewBox="0 0 24 24"
    fill="none"
    className={className}
    aria-hidden={title ? undefined : true}
    role={title ? "img" : undefined}
  >
    {title ? <title>{title}</title> : null}
    <path
      d="M7.2 5.5H5A1.5 1.5 0 0 0 3.5 7v10A1.5 1.5 0 0 0 5 18.5h2.2"
      stroke="currentColor"
      strokeWidth="1.8"
      strokeLinecap="round"
      strokeLinejoin="round"
    />
    <rect
      x="10.5"
      y="4.5"
      width="10"
      height="15"
      rx="1.7"
      stroke="currentColor"
      strokeWidth="1.8"
    />
    <circle cx="15.5" cy="8.8" r="1.2" fill="currentColor" />
    <circle cx="15.5" cy="14.6" r="2.5" fill="currentColor" />
  </svg>
);

/** Crossfade brand mark: restrained geometric intersecting waves inside a rounded square/circle. */
export const CrossfadeLogo: React.FC<IconProps> = ({
  size = 28,
  className,
  title = "Crossfade",
}) => (
  <svg
    width={size}
    height={size}
    viewBox="0 0 32 32"
    fill="none"
    className={className}
    role="img"
    aria-label={title}
  >
    <circle cx="16" cy="16" r="15" fill="var(--accent)" />
    <path
      d="M8.5 19.5c2.8 0 4.6-7 7.5-7s4.7 7 7.5 7"
      stroke="var(--accent-ink)"
      strokeWidth="2.4"
      strokeLinecap="round"
    />
    <path
      d="M8.5 12.5c2.8 0 4.6 7 7.5 7s4.7-7 7.5-7"
      stroke="var(--accent-ink)"
      strokeOpacity="0.58"
      strokeWidth="2.2"
      strokeLinecap="round"
    />
  </svg>
);

export {
  Heart,
  Music2,
  Folder,
  Disc3,
  User,
  Library,
  Play,
  Pause,
  SkipBack,
  SkipForward,
  Shuffle,
  Repeat,
  Repeat1,
  Volume2,
  Volume1,
  VolumeX,
  ListMusic,
  PanelRight,
  Settings,
  RefreshCw,
  Plus,
  MoreHorizontal,
  Pin,
  Trash2,
  Edit3,
  FolderOpen,
  X,
  Check,
  ChevronLeft,
  ChevronRight,
  ChevronDown,
  Clock,
  SlidersHorizontal,
  LayoutGrid,
  List,
} from "lucide-react";
