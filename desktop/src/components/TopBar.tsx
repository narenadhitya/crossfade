import React from "react";
import {
  ChevronLeft,
  ChevronRight,
  RefreshCw,
  Settings,
  X,
} from "lucide-react";
import { CrossfadeLogo, HomeIcon, SearchIcon } from "./Icons";
import type { ScanProgress } from "../types";

interface TopBarProps {
  searchQuery: string;
  onSearchChange: (q: string) => void;
  onSearchFocus: () => void;
  searchInputRef: React.RefObject<HTMLInputElement | null>;
  isHomeActive: boolean;
  isSettingsActive: boolean;
  canGoBack: boolean;
  canGoForward: boolean;
  onGoBack: () => void;
  onGoForward: () => void;
  onGoHome: () => void;
  onGoSettings: () => void;
  scanProgress: ScanProgress;
  onRescan: () => void;
}

export const TopBar: React.FC<TopBarProps> = ({
  searchQuery,
  onSearchChange,
  onSearchFocus,
  searchInputRef,
  isHomeActive,
  isSettingsActive,
  canGoBack,
  canGoForward,
  onGoBack,
  onGoForward,
  onGoHome,
  onGoSettings,
  scanProgress,
  onRescan,
}) => {
  const scanTooltip = scanProgress.isScanning
    ? `${scanProgress.statusText || "Scanning..."} (${scanProgress.scannedCount})`
    : "Rescan music folder";

  return (
    <header className="cf-topbar">
      <div style={{ display: "flex", alignItems: "center", gap: 4 }}>
        <button
          type="button"
          className="cf-brand"
          onClick={onGoHome}
          title="Crossfade Home"
        >
          <CrossfadeLogo size={24} />
          <span>Crossfade</span>
        </button>

        <div className="cf-nav-arrows">
          <button
            type="button"
            className="cf-icon-btn"
            onClick={onGoBack}
            disabled={!canGoBack}
            title="Go back"
            aria-label="Go back"
          >
            <ChevronLeft size={19} />
          </button>
          <button
            type="button"
            className="cf-icon-btn"
            onClick={onGoForward}
            disabled={!canGoForward}
            title="Go forward"
            aria-label="Go forward"
          >
            <ChevronRight size={19} />
          </button>
        </div>
      </div>

      <div className="cf-topbar-center">
        <button
          type="button"
          className={`cf-home-pill ${isHomeActive ? "is-active" : ""}`}
          onClick={onGoHome}
          title="Home"
          aria-label="Home"
        >
          <HomeIcon size={20} filled={isHomeActive} />
        </button>

        <div className="cf-search-box">
          <span className="cf-search-icon">
            <SearchIcon size={18} />
          </span>
          <input
            ref={searchInputRef}
            type="text"
            value={searchQuery}
            onChange={(e) => onSearchChange(e.target.value)}
            onFocus={onSearchFocus}
            placeholder="Search songs, playlists, artists, or albums (Ctrl+F)"
            aria-label="Search library"
          />
          {searchQuery && (
            <button
              type="button"
              className="cf-icon-btn cf-search-clear"
              onClick={() => {
                onSearchChange("");
                searchInputRef.current?.focus();
              }}
              aria-label="Clear search"
              title="Clear search"
            >
              <X size={16} />
            </button>
          )}
        </div>
      </div>

      <div className="cf-topbar-right">
        {scanProgress.isScanning && (
          <span
            className="cf-truncate"
            style={{
              fontSize: 12,
              color: "var(--cf-text-secondary)",
              maxWidth: 160,
              marginRight: 4,
            }}
          >
            {scanProgress.statusText || "Scanning"} · {scanProgress.scannedCount}
          </span>
        )}
        <button
          type="button"
          className="cf-icon-btn"
          onClick={onRescan}
          disabled={scanProgress.isScanning}
          title={scanTooltip}
          aria-label="Rescan library"
        >
          <RefreshCw
            size={18}
            className={scanProgress.isScanning ? "cf-spin" : undefined}
          />
        </button>
        <button
          type="button"
          className={`cf-icon-btn ${isSettingsActive ? "is-active" : ""}`}
          onClick={onGoSettings}
          title="Settings"
          aria-label="Settings"
        >
          <Settings size={19} />
        </button>
      </div>
    </header>
  );
};
