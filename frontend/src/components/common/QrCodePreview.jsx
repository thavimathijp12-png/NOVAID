import { useMemo } from 'react';

function hashString(str) {
  let h1 = 0xdeadbeef;
  let h2 = 0x41c6ce57;
  for (let i = 0; i < str.length; i++) {
    const ch = str.charCodeAt(i);
    h1 = Math.imul(h1 ^ ch, 2654435761);
    h2 = Math.imul(h2 ^ ch, 1597334677);
  }
  h1 = Math.imul(h1 ^ (h1 >>> 16), 2246822507) ^ Math.imul(h2 ^ (h2 >>> 13), 3266489909);
  h2 = Math.imul(h2 ^ (h2 >>> 16), 2246822507) ^ Math.imul(h1 ^ (h1 >>> 13), 3266489909);
  return (h2 >>> 0) * 4294967296 + (h1 >>> 0);
}

function isFinderCell(r, c, size) {
  const inTopLeft = r < 7 && c < 7;
  const inTopRight = r < 7 && c >= size - 7;
  const inBottomLeft = r >= size - 7 && c < 7;
  if (!inTopLeft && !inTopRight && !inBottomLeft) return null;

  const lr = r >= size - 7 ? r - (size - 7) : r;
  const lc = c >= size - 7 ? c - (size - 7) : c;
  if (lr === 0 || lr === 6 || lc === 0 || lc === 6) return true;
  if (lr >= 2 && lr <= 4 && lc >= 2 && lc <= 4) return true;
  return false;
}

function isSeparatorCell(r, c, size) {
  if (r === 7 && c <= 7) return true;
  if (c === 7 && r <= 7) return true;
  if (r === 7 && c >= size - 8) return true;
  if (c === size - 8 && r <= 7) return true;
  if (r === size - 8 && c <= 7) return true;
  if (c === 7 && r >= size - 8) return true;
  return false;
}

export function QrCodePreview({
  value = '',
  qrImageUrl = null,
  size = 180,
  svgId,
  className = '',
}) {
  const gridSize = 25;

  const matrix = useMemo(() => {
    const seed = hashString(String(value || 'NOVAID'));
    const rows = [];
    for (let r = 0; r < gridSize; r++) {
      const row = [];
      for (let c = 0; c < gridSize; c++) {
        const finder = isFinderCell(r, c, gridSize);
        if (finder !== null) {
          row.push(finder);
          continue;
        }
        if (isSeparatorCell(r, c, gridSize)) {
          row.push(false);
          continue;
        }
        // Timing patterns
        if (r === 6 || c === 6) {
          row.push((r + c) % 2 === 0);
          continue;
        }
        // Alignment pattern near bottom-right (16..20, 16..20)
        if (r >= 16 && r <= 20 && c >= 16 && c <= 20) {
          const dr = Math.abs(r - 18);
          const dc = Math.abs(c - 18);
          row.push(dr === 2 || dc === 2 || (dr === 0 && dc === 0));
          continue;
        }
        // Deterministic pseudo-random module from token
        const cellHash = hashString(`${seed}:${r}:${c}`);
        row.push(cellHash % 10 < 5);
      }
      rows.push(row);
    }
    return rows;
  }, [value]);

  if (qrImageUrl) {
    return (
      <div
        className={`inline-flex items-center justify-center bg-white p-3 rounded-xl border border-[#C0C0C0]/30 ${className}`}
      >
        <img
          src={qrImageUrl}
          alt="NOVAID Recovery QR Code"
          width={size}
          height={size}
          decoding="async"
          className="block rounded"
        />
      </div>
    );
  }

  return (
    <div
      className={`inline-flex items-center justify-center bg-white p-3 rounded-xl border border-[#C0C0C0]/30 ${className}`}
    >
      <svg
        id={svgId}
        width={size}
        height={size}
        viewBox={`0 0 ${gridSize} ${gridSize}`}
        xmlns="http://www.w3.org/2000/svg"
        role="img"
        aria-label={`NOVAID QR Code Preview for ${value || 'NOVAID'}`}
      >
        <rect width={gridSize} height={gridSize} fill="#FFFFFF" />
        {matrix.map((row, r) =>
          row.map((filled, c) =>
            filled ? <rect key={`${r}-${c}`} x={c} y={r} width={1} height={1} fill="#0B0B0D" /> : null
          )
        )}
      </svg>
    </div>
  );
}
