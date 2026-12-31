const tintCache = new Map<string, string | null>();
const inflight = new Map<string, Promise<string | null>>();

/**
 * Extracts a muted, tasteful translucent RGB color string (e.g. "rgba(56, 82, 74, 0.42)")
 * from an artwork URL for subtle radial header tints. Caches results in memory and fails gracefully.
 */
export async function extractArtworkTint(
  url: string | null | undefined,
): Promise<string | null> {
  if (!url) return null;
  if (tintCache.has(url)) {
    return tintCache.get(url) ?? null;
  }
  const existing = inflight.get(url);
  if (existing) return existing;

  const task = new Promise<string | null>((resolve) => {
    const img = new Image();
    img.crossOrigin = "anonymous";
    img.decoding = "async";

    const finish = (value: string | null) => {
      tintCache.set(url, value);
      inflight.delete(url);
      resolve(value);
    };

    img.onerror = () => finish(null);
    img.onload = () => {
      try {
        const size = 24;
        const canvas = document.createElement("canvas");
        canvas.width = size;
        canvas.height = size;
        const ctx = canvas.getContext("2d", { willReadFrequently: true });
        if (!ctx) {
          finish(null);
          return;
        }
        ctx.drawImage(img, 0, 0, size, size);
        const { data } = ctx.getImageData(0, 0, size, size);

        let rSum = 0;
        let gSum = 0;
        let bSum = 0;
        let weightSum = 0;

        for (let i = 0; i < data.length; i += 4) {
          const a = data[i + 3];
          if (a < 180) continue;
          const r = data[i];
          const g = data[i + 1];
          const b = data[i + 2];

          const max = Math.max(r, g, b);
          const min = Math.min(r, g, b);
          const sat = max === 0 ? 0 : (max - min) / max;
          const lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255;

          // Ignore near-black and near-white pixels; gently favor moderately saturated tones
          if (lum < 0.08 || lum > 0.92) continue;
          const weight = 0.35 + sat * 1.65;
          rSum += r * weight;
          gSum += g * weight;
          bSum += b * weight;
          weightSum += weight;
        }

        if (weightSum <= 0) {
          finish(null);
          return;
        }

        let r = rSum / weightSum;
        let g = gSum / weightSum;
        let b = bSum / weightSum;

        // Softly desaturate and cap brightness so tint stays matte and readable behind white text
        const avg = (r + g + b) / 3;
        const desat = 0.22;
        r = r * (1 - desat) + avg * desat;
        g = g * (1 - desat) + avg * desat;
        b = b * (1 - desat) + avg * desat;

        const maxCh = Math.max(r, g, b, 1);
        const scale = maxCh > 150 ? 150 / maxCh : 1;
        const rr = Math.round(r * scale);
        const gg = Math.round(g * scale);
        const bb = Math.round(b * scale);

        finish(`rgba(${rr}, ${gg}, ${bb}, 0.44)`);
      } catch {
        // SecurityError if canvas is tainted, or other decoding failure
        finish(null);
      }
    };

    img.src = url;
  });

  inflight.set(url, task);
  return task;
}

export function clearArtworkTintCache(): void {
  tintCache.clear();
  inflight.clear();
}
