import React from "react";
import {
  Download,
  FolderOpen,
  Music,
  RefreshCw,
  Upload,
} from "lucide-react";
import type {
  AccentTheme,
  ScanProgress,
  SettingsPatch,
  UserSettings,
} from "../types";

interface SettingsViewProps {
  settings: UserSettings;
  scanProgress: ScanProgress;
  trackCount: number;
  onUpdateSettings: (patch: SettingsPatch) => void;
  onChooseMusicFolder: () => void;
  onRescan: () => void;
  onExportBackup: () => void;
  onImportBackup: () => void;
}

const SHORTCUTS = [
  { keys: "Space", desc: "Play / Pause" },
  { keys: "← / →", desc: "Seek backward / forward 5 seconds" },
  { keys: "Ctrl + ← / →", desc: "Previous / Next track" },
  { keys: "↑ / ↓", desc: "Volume up / down 5%" },
  { keys: "M", desc: "Mute / Unmute" },
  { keys: "L", desc: "Like / Unlike current song" },
  { keys: "Ctrl + F", desc: "Focus search bar" },
];

export const SettingsView: React.FC<SettingsViewProps> = ({
  settings,
  scanProgress,
  trackCount,
  onUpdateSettings,
  onChooseMusicFolder,
  onRescan,
  onExportBackup,
  onImportBackup,
}) => {
  const selectTheme = (theme: AccentTheme) => {
    onUpdateSettings({ accentTheme: theme });
  };

  return (
    <div className="cf-scroll" style={{ flex: 1, padding: "24px 32px 40px" }}>
      <div style={{ maxWidth: 720, margin: "0 auto", display: "flex", flexDirection: "column", gap: 20 }}>
        <div style={{ marginBottom: 4 }}>
          <h1 style={{ margin: 0, fontSize: 26, fontWeight: 700, letterSpacing: "-0.025em" }}>
            Settings
          </h1>
          <p style={{ margin: "4px 0 0", fontSize: 13.5, color: "var(--cf-text-secondary)" }}>
            Configure your local library, playback, appearance, and backups.
          </p>
        </div>

        {/* Music Library */}
        <section className="cf-settings-card">
          <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between" }}>
            <h2 style={{ margin: 0, fontSize: 15, fontWeight: 600 }}>Music Library</h2>
            <span
              style={{
                display: "inline-flex",
                alignItems: "center",
                gap: 5,
                padding: "3px 10px",
                borderRadius: 999,
                background: "var(--cf-bg-elevated)",
                border: "1px solid var(--cf-border)",
                fontSize: 11.5,
                color: "var(--cf-text-secondary)",
              }}
            >
              <Music size={12} /> .m4a only
            </span>
          </div>

          <div
            style={{
              padding: "10px 12px",
              borderRadius: 8,
              background: "var(--cf-bg-elevated)",
              border: "1px solid var(--cf-border)",
              fontSize: 13,
              color: settings.parentFolderPath ? "var(--cf-text)" : "var(--cf-text-muted)",
              wordBreak: "break-all",
            }}
          >
            {settings.parentFolderPath || "No music folder selected yet"}
          </div>

          <div style={{ display: "flex", alignItems: "center", gap: 10, flexWrap: "wrap" }}>
            <button type="button" className="cf-btn cf-btn-primary" onClick={onChooseMusicFolder}>
              <FolderOpen size={15} />
              <span>Choose Folder</span>
            </button>
            <button
              type="button"
              className="cf-btn"
              onClick={onRescan}
              disabled={scanProgress.isScanning || !settings.parentFolderPath}
            >
              <RefreshCw
                size={15}
                className={scanProgress.isScanning ? "cf-spin" : undefined}
              />
              <span>{scanProgress.isScanning ? "Scanning..." : "Rescan Library"}</span>
            </button>
            <span style={{ fontSize: 12.5, color: "var(--cf-text-muted)" }}>
              {scanProgress.isScanning
                ? `${scanProgress.statusText || "Scanning"} (${scanProgress.scannedCount})`
                : `${trackCount} ${trackCount === 1 ? "song" : "songs"} indexed`}
            </span>
          </div>

          {scanProgress.lastScanError && (
            <div style={{ fontSize: 12.5, color: "var(--cf-error)" }}>
              Last scan error: {scanProgress.lastScanError}
            </div>
          )}

          <div style={{ height: 1, background: "var(--cf-border)" }} />

          <div className="cf-settings-row">
            <div>
              <div style={{ fontSize: 13.5, fontWeight: 500 }}>Auto-rescan on launch</div>
              <div style={{ fontSize: 12, color: "var(--cf-text-muted)", marginTop: 2 }}>
                Check for new or removed .m4a files when Crossfade opens
              </div>
            </div>
            <button
              type="button"
              className={`cf-toggle ${settings.autoRescanOnLaunch ? "is-on" : ""}`}
              onClick={() =>
                onUpdateSettings({ autoRescanOnLaunch: !settings.autoRescanOnLaunch })
              }
              aria-label="Toggle auto-rescan on launch"
            />
          </div>

          <div className="cf-settings-row">
            <div>
              <div style={{ fontSize: 13.5, fontWeight: 500 }}>Hide short clips</div>
              <div style={{ fontSize: 12, color: "var(--cf-text-muted)", marginTop: 2 }}>
                Exclude sound effects or short snippets from library views
              </div>
            </div>
            <button
              type="button"
              className={`cf-toggle ${settings.hideShortClips ? "is-on" : ""}`}
              onClick={() => onUpdateSettings({ hideShortClips: !settings.hideShortClips })}
              aria-label="Toggle hide short clips"
            />
          </div>

          {settings.hideShortClips && (
            <div style={{ display: "flex", flexDirection: "column", gap: 6 }}>
              <div style={{ display: "flex", justifyContent: "space-between", fontSize: 12.5 }}>
                <span style={{ color: "var(--cf-text-secondary)" }}>Minimum duration</span>
                <span style={{ fontWeight: 600 }}>{settings.minDurationSec}s</span>
              </div>
              <input
                type="range"
                className="cf-range"
                min={0}
                max={180}
                step={5}
                value={settings.minDurationSec}
                onChange={(e) =>
                  onUpdateSettings({ minDurationSec: Number(e.target.value) })
                }
              />
            </div>
          )}
        </section>

        {/* Playback */}
        <section className="cf-settings-card">
          <h2 style={{ margin: 0, fontSize: 15, fontWeight: 600 }}>Playback</h2>
          <div style={{ display: "flex", flexDirection: "column", gap: 8 }}>
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
              <div>
                <div style={{ fontSize: 13.5, fontWeight: 500 }}>Crossfade</div>
                <div style={{ fontSize: 12, color: "var(--cf-text-muted)", marginTop: 2 }}>
                  Smoothly blend between tracks at the end of a song
                </div>
              </div>
              <span
                style={{
                  fontSize: 13,
                  fontWeight: 600,
                  color: "var(--cf-accent)",
                  minWidth: 36,
                  textAlign: "right",
                }}
              >
                {settings.crossfadeSeconds === 0 ? "Off" : `${settings.crossfadeSeconds}s`}
              </span>
            </div>
            <input
              type="range"
              className="cf-range"
              min={0}
              max={12}
              step={1}
              value={settings.crossfadeSeconds}
              onChange={(e) =>
                onUpdateSettings({ crossfadeSeconds: Number(e.target.value) })
              }
            />
          </div>
        </section>

        {/* Appearance */}
        <section className="cf-settings-card">
          <h2 style={{ margin: 0, fontSize: 15, fontWeight: 600 }}>Appearance</h2>

          <div>
            <div style={{ fontSize: 13.5, fontWeight: 500, marginBottom: 10 }}>
              Accent Theme
            </div>
            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 12 }}>
              {/* Green card */}
              <button
                type="button"
                onClick={() => selectTheme("green")}
                style={{
                  padding: 14,
                  borderRadius: 10,
                  border:
                    settings.accentTheme === "green"
                      ? "1.5px solid #32c973"
                      : "1px solid var(--cf-border-strong)",
                  background: "var(--cf-bg-elevated)",
                  color: "var(--cf-text)",
                  display: "flex",
                  alignItems: "center",
                  gap: 12,
                  cursor: "pointer",
                  textAlign: "left",
                }}
              >
                <div
                  style={{
                    width: 34,
                    height: 34,
                    borderRadius: "50%",
                    background: "#32c973",
                    flexShrink: 0,
                  }}
                />
                <div>
                  <div style={{ fontSize: 13.5, fontWeight: 600 }}>Green</div>
                  <div style={{ fontSize: 11.5, color: "var(--cf-text-muted)" }}>
                    Sage-emerald accent
                  </div>
                </div>
              </button>

              {/* Diamond Prism card */}
              <button
                type="button"
                onClick={() => selectTheme("diamond")}
                style={{
                  padding: 14,
                  borderRadius: 10,
                  border:
                    settings.accentTheme === "diamond"
                      ? "1.5px solid #e8f8ff"
                      : "1px solid var(--cf-border-strong)",
                  background: "var(--cf-bg-elevated)",
                  color: "var(--cf-text)",
                  display: "flex",
                  alignItems: "center",
                  gap: 12,
                  cursor: "pointer",
                  textAlign: "left",
                }}
              >
                <div
                  style={{
                    width: 34,
                    height: 34,
                    borderRadius: "50%",
                    background:
                      "linear-gradient(135deg, #f8faff 0%, #c5e0ef 35%, #d2d7ee 68%, #f9f1fc 100%)",
                    border: "1px solid rgba(255,255,255,0.8)",
                    boxShadow:
                      "-2px 0 6px rgba(154,228,247,0.45), 2px 0 6px rgba(236,177,227,0.45)",
                    flexShrink: 0,
                  }}
                />
                <div>
                  <div style={{ fontSize: 13.5, fontWeight: 600 }}>Diamond Prism</div>
                  <div style={{ fontSize: 11.5, color: "var(--cf-text-muted)" }}>
                    Prismatic refraction
                  </div>
                </div>
              </button>
            </div>
          </div>

          <div style={{ height: 1, background: "var(--cf-border)" }} />

          <div className="cf-settings-row">
            <div>
              <div style={{ fontSize: 13.5, fontWeight: 500 }}>Dynamic artwork tint</div>
              <div style={{ fontSize: 12, color: "var(--cf-text-muted)", marginTop: 2 }}>
                Subtle radial wash derived from playlist and track cover art
              </div>
            </div>
            <button
              type="button"
              className={`cf-toggle ${settings.dynamicTintEnabled ? "is-on" : ""}`}
              onClick={() =>
                onUpdateSettings({ dynamicTintEnabled: !settings.dynamicTintEnabled })
              }
              aria-label="Toggle dynamic artwork tint"
            />
          </div>

          <div className="cf-settings-row">
            <div>
              <div style={{ fontSize: 13.5, fontWeight: 500 }}>Library grid view</div>
              <div style={{ fontSize: 12, color: "var(--cf-text-muted)", marginTop: 2 }}>
                Display sidebar playlists and folders as artwork tiles
              </div>
            </div>
            <button
              type="button"
              className={`cf-toggle ${settings.libraryGridView ? "is-on" : ""}`}
              onClick={() =>
                onUpdateSettings({ libraryGridView: !settings.libraryGridView })
              }
              aria-label="Toggle library grid view"
            />
          </div>
        </section>

        {/* Desktop & Keyboard Shortcuts */}
        <section className="cf-settings-card">
          <h2 style={{ margin: 0, fontSize: 15, fontWeight: 600 }}>
            Desktop
          </h2>
          <div className="cf-settings-row">
            <div>
              <div style={{ fontSize: 13.5, fontWeight: 500 }}>Close to system tray</div>
              <div style={{ fontSize: 12, color: "var(--cf-text-muted)", marginTop: 2 }}>
                Keep playback running in the system tray when closing the window
              </div>
            </div>
            <button
              type="button"
              className={`cf-toggle ${settings.closeToTray ? "is-on" : ""}`}
              onClick={() => onUpdateSettings({ closeToTray: !settings.closeToTray })}
              aria-label="Toggle close to system tray"
            />
          </div>
          <div style={{ height: 1, background: "var(--cf-border)" }} />
          <h3 style={{ margin: 0, fontSize: 14, fontWeight: 600 }}>
            Keyboard Shortcuts
          </h3>
          <div style={{ display: "flex", flexDirection: "column", gap: 9 }}>
            {SHORTCUTS.map((s) => (
              <div
                key={s.keys}
                style={{
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "space-between",
                  fontSize: 13,
                }}
              >
                <span style={{ color: "var(--cf-text-secondary)" }}>{s.desc}</span>
                <span className="cf-kbd">{s.keys}</span>
              </div>
            ))}
          </div>
        </section>

        {/* Backup & Restore */}
        <section className="cf-settings-card">
          <h2 style={{ margin: 0, fontSize: 15, fontWeight: 600 }}>
            Backup &amp; Restore
          </h2>
          <p style={{ margin: 0, fontSize: 12.5, color: "var(--cf-text-muted)", lineHeight: 1.5 }}>
            Export or import playlists, liked songs, folder pins, and metadata as JSON.
            Compatible with Crossfade Android v1 backups.
          </p>
          <div style={{ display: "flex", alignItems: "center", gap: 10, flexWrap: "wrap" }}>
            <button type="button" className="cf-btn" onClick={onExportBackup}>
              <Download size={15} />
              <span>Export Backup</span>
            </button>
            <button type="button" className="cf-btn" onClick={onImportBackup}>
              <Upload size={15} />
              <span>Import Backup</span>
            </button>
          </div>
        </section>
      </div>
    </div>
  );
};
