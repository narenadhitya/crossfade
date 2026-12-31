import React, { useEffect, useLayoutEffect, useRef, useState } from "react";
import { AlertCircle, Check, Plus, X } from "lucide-react";
import { TrackArtwork } from "./Artwork";
import type { ContextMenuItem, CustomPlaylist } from "../types";

export interface ToastItem {
  id: number;
  message: string;
  isError?: boolean;
}

/* ---------------- Playlist Create / Rename Modal ---------------- */

interface PlaylistModalProps {
  mode: "create" | "renamePlaylist" | "renameFolder";
  initialName?: string;
  initialDescription?: string;
  onClose: () => void;
  onSubmit: (name: string, description: string) => void;
}

export const PlaylistModal: React.FC<PlaylistModalProps> = ({
  mode,
  initialName = "",
  initialDescription = "",
  onClose,
  onSubmit,
}) => {
  const [name, setName] = useState(initialName);
  const [description, setDescription] = useState(initialDescription);
  const inputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    inputRef.current?.focus();
    inputRef.current?.select();
  }, []);

  const title =
    mode === "create"
      ? "New Playlist"
      : mode === "renameFolder"
        ? "Rename Folder Display Name"
        : "Edit Playlist";

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = name.trim();
    if (!trimmed) return;
    onSubmit(trimmed, description.trim());
  };

  return (
    <div className="cf-modal-backdrop" onClick={onClose}>
      <form
        className="cf-modal"
        onClick={(e) => e.stopPropagation()}
        onSubmit={handleSubmit}
      >
        <div className="cf-modal-header">
          <h2 style={{ margin: 0, fontSize: 16, fontWeight: 600 }}>{title}</h2>
          <button
            type="button"
            className="cf-icon-btn"
            onClick={onClose}
            aria-label="Close"
          >
            <X size={18} />
          </button>
        </div>

        <div className="cf-modal-body">
          <label style={{ display: "flex", flexDirection: "column", gap: 6 }}>
            <span style={{ fontSize: 12.5, color: "var(--cf-text-secondary)" }}>
              Name
            </span>
            <input
              ref={inputRef}
              className="cf-input"
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder={mode === "create" ? "My Playlist" : "Playlist name"}
              maxLength={120}
            />
          </label>

          {mode !== "renameFolder" && (
            <label style={{ display: "flex", flexDirection: "column", gap: 6 }}>
              <span style={{ fontSize: 12.5, color: "var(--cf-text-secondary)" }}>
                Description (optional)
              </span>
              <input
                className="cf-input"
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                placeholder="Add a short note"
                maxLength={240}
              />
            </label>
          )}
        </div>

        <div className="cf-modal-footer">
          <button type="button" className="cf-btn cf-btn-ghost" onClick={onClose}>
            Cancel
          </button>
          <button
            type="submit"
            className="cf-btn cf-btn-primary"
            disabled={!name.trim()}
          >
            {mode === "create" ? "Create" : "Save"}
          </button>
        </div>
      </form>
    </div>
  );
};

/* ---------------- Confirm Modal ---------------- */

interface ConfirmModalProps {
  title: string;
  message: string;
  confirmLabel?: string;
  isDanger?: boolean;
  onClose: () => void;
  onConfirm: () => void;
}

export const ConfirmModal: React.FC<ConfirmModalProps> = ({
  title,
  message,
  confirmLabel = "Confirm",
  isDanger = false,
  onClose,
  onConfirm,
}) => {
  return (
    <div className="cf-modal-backdrop" onClick={onClose}>
      <div className="cf-modal" onClick={(e) => e.stopPropagation()}>
        <div className="cf-modal-header">
          <h2 style={{ margin: 0, fontSize: 16, fontWeight: 600 }}>{title}</h2>
          <button
            type="button"
            className="cf-icon-btn"
            onClick={onClose}
            aria-label="Close"
          >
            <X size={18} />
          </button>
        </div>
        <div className="cf-modal-body">
          <p
            style={{
              margin: 0,
              fontSize: 13.5,
              lineHeight: 1.55,
              color: "var(--cf-text-secondary)",
            }}
          >
            {message}
          </p>
        </div>
        <div className="cf-modal-footer">
          <button type="button" className="cf-btn cf-btn-ghost" onClick={onClose}>
            Cancel
          </button>
          <button
            type="button"
            className={`cf-btn ${isDanger ? "cf-btn-danger" : "cf-btn-primary"}`}
            onClick={onConfirm}
          >
            {confirmLabel}
          </button>
        </div>
      </div>
    </div>
  );
};

/* ---------------- Add to Playlist Modal ---------------- */

interface AddToPlaylistModalProps {
  trackTitle: string;
  trackId: string;
  playlists: CustomPlaylist[];
  onClose: () => void;
  onAdd: (playlistId: string) => void;
  onCreateNew: () => void;
}

export const AddToPlaylistModal: React.FC<AddToPlaylistModalProps> = ({
  trackTitle,
  trackId,
  playlists,
  onClose,
  onAdd,
  onCreateNew,
}) => {
  return (
    <div className="cf-modal-backdrop" onClick={onClose}>
      <div className="cf-modal" onClick={(e) => e.stopPropagation()}>
        <div className="cf-modal-header">
          <div style={{ minWidth: 0 }}>
            <h2 style={{ margin: 0, fontSize: 16, fontWeight: 600 }}>
              Add to playlist
            </h2>
            <div
              className="cf-truncate"
              style={{ fontSize: 12.5, color: "var(--cf-text-secondary)", marginTop: 2 }}
            >
              {trackTitle}
            </div>
          </div>
          <button
            type="button"
            className="cf-icon-btn"
            onClick={onClose}
            aria-label="Close"
          >
            <X size={18} />
          </button>
        </div>

        <div
          className="cf-modal-body cf-scroll"
          style={{ maxHeight: 340, padding: 12, gap: 4 }}
        >
          <button
            type="button"
            className="cf-lib-item"
            onClick={() => {
              onClose();
              onCreateNew();
            }}
          >
            <div
              style={{
                width: 42,
                height: 42,
                borderRadius: 6,
                background: "var(--cf-bg-elevated)",
                border: "1px dashed var(--cf-border-strong)",
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                color: "var(--cf-text)",
                flexShrink: 0,
              }}
            >
              <Plus size={18} />
            </div>
            <div style={{ fontSize: 13.5, fontWeight: 500 }}>New playlist</div>
          </button>

          {playlists.length === 0 ? (
            <div
              style={{
                padding: "18px 12px",
                textAlign: "center",
                fontSize: 13,
                color: "var(--cf-text-muted)",
              }}
            >
              No custom playlists yet.
            </div>
          ) : (
            playlists.map((pl) => {
              const alreadyIn = pl.trackIds.includes(trackId);
              return (
                <button
                  key={pl.id}
                  type="button"
                  className="cf-lib-item"
                  onClick={() => onAdd(pl.id)}
                  disabled={alreadyIn}
                  style={{ opacity: alreadyIn ? 0.6 : 1 }}
                >
                  <TrackArtwork
                    artworkPath={pl.coverArtPath}
                    fallbackSeed={pl.name}
                    size={42}
                    radius={6}
                    icon="library"
                  />
                  <div style={{ flex: 1, minWidth: 0 }}>
                    <div
                      className="cf-truncate"
                      style={{ fontSize: 13.5, fontWeight: 500 }}
                    >
                      {pl.name}
                    </div>
                    <div style={{ fontSize: 12, color: "var(--cf-text-muted)" }}>
                      {pl.trackIds.length} {pl.trackIds.length === 1 ? "song" : "songs"}
                    </div>
                  </div>
                  {alreadyIn && (
                    <span
                      style={{
                        display: "inline-flex",
                        alignItems: "center",
                        gap: 4,
                        fontSize: 12,
                        color: "var(--cf-accent)",
                      }}
                    >
                      <Check size={14} /> Added
                    </span>
                  )}
                </button>
              );
            })
          )}
        </div>
      </div>
    </div>
  );
};

/* ---------------- Floating Context Menu ---------------- */

interface ContextMenuProps {
  x: number;
  y: number;
  items: ContextMenuItem[];
  onClose: () => void;
}

export const ContextMenu: React.FC<ContextMenuProps> = ({
  x,
  y,
  items,
  onClose,
}) => {
  const menuRef = useRef<HTMLDivElement>(null);
  const [pos, setPos] = useState({ left: x, top: y });

  useLayoutEffect(() => {
    const el = menuRef.current;
    if (!el) return;
    const rect = el.getBoundingClientRect();
    const pad = 8;
    const left = Math.min(x, window.innerWidth - rect.width - pad);
    const top = Math.min(y, window.innerHeight - rect.height - pad);
    setPos({ left: Math.max(pad, left), top: Math.max(pad, top) });
  }, [x, y, items.length]);

  useEffect(() => {
    const handlePointer = (e: MouseEvent) => {
      if (menuRef.current && !menuRef.current.contains(e.target as Node)) {
        onClose();
      }
    };
    const handleKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") onClose();
    };
    window.addEventListener("mousedown", handlePointer);
    window.addEventListener("keydown", handleKey);
    return () => {
      window.removeEventListener("mousedown", handlePointer);
      window.removeEventListener("keydown", handleKey);
    };
  }, [onClose]);

  return (
    <div
      ref={menuRef}
      className="cf-menu"
      style={{ left: pos.left, top: pos.top }}
      role="menu"
    >
      {items.map((item) => {
        return (
          <React.Fragment key={item.id}>
            {item.dividerBefore && <div className="cf-menu-sep" />}
            <button
              type="button"
              className={`cf-menu-item ${item.danger ? "is-danger" : ""}`}
              disabled={item.disabled}
              onClick={() => {
                onClose();
                item.onClick();
              }}
            >
              <span>{item.label}</span>
            </button>
          </React.Fragment>
        );
      })}
    </div>
  );
};

/* ---------------- Toasts ---------------- */

export const ToastContainer: React.FC<{ toasts: ToastItem[] }> = ({ toasts }) => {
  if (toasts.length === 0) return null;
  return (
    <div className="cf-toasts" role="status" aria-live="polite">
      {toasts.map((t) => (
        <div key={t.id} className={`cf-toast ${t.isError ? "is-error" : ""}`}>
          {t.isError && <AlertCircle size={15} />}
          <span>{t.message}</span>
        </div>
      ))}
    </div>
  );
};
