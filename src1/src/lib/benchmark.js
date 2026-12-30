// v1.6 Benchmark FPS: legge i risultati scritti dalla mod Astral in <gameDir>/astral/benchmarks/<timestamp>.json,
// li normalizza, confronta "Senza FPS Boost" e "Con FPS Boost" e tiene lo storico in userData/benchmarks.json.
// Il gioco parte con -Dastral.benchmark=<secondi>; la mod misura e scrive il file, poi il gioco si chiude.
const fs = require('fs');
const path = require('path');

const DEFAULT_SECONDS = 30;
const HISTORY_MAX = 60;
const VERSION_RE = /^\d+(\.\d+){1,3}$/;

const num = (v, d = 1) => (typeof v === 'number' && Number.isFinite(v) && v >= 0 && v < 100000 ? Math.round(v * 10 ** d) / 10 ** d : null);
const str = (v, n = 40) => (typeof v === 'string' ? v.replace(/[\u0000-\u001f]/g, ' ').trim().slice(0, n) : '');

// Formato della mod (0.7): { avgFps, low1, low01, min, max, frameTimeMs (media ms), frameTimes [ms], mcVersion, modVersion, settings, perfMods }.
function parseResult(data) {
  if (typeof data === 'string') { try { data = JSON.parse(data); } catch { return null; } }
  if (!data || typeof data !== 'object' || Array.isArray(data)) return null;
  const avgFps = num(data.avgFps);
  if (avgFps === null || avgFps <= 0) return null;
  let frameTimeMs = null; let frameTimes = null;
  // formato della mod 0.7: frameTimeMs = media (numero), frameTimes = campioni in ms; si accetta anche frameTimeMs come elenco
  const samples = Array.isArray(data.frameTimes) ? data.frameTimes : (Array.isArray(data.frameTimeMs) ? data.frameTimeMs : null);
  if (samples) {
    frameTimes = samples.map((x) => num(x, 2)).filter((x) => x !== null && x > 0).slice(0, 20000);
    if (!frameTimes.length) frameTimes = null;
  }
  frameTimeMs = Array.isArray(data.frameTimeMs) ? null : num(data.frameTimeMs, 2);
  if (frameTimeMs === null && frameTimes) frameTimeMs = Math.round((frameTimes.reduce((a, b) => a + b, 0) / frameTimes.length) * 100) / 100;
  if (frameTimeMs === null) frameTimeMs = Math.round((1000 / avgFps) * 100) / 100;
  const low1 = num(data.low1); const low01 = num(data.low01); const min = num(data.min);
  const settings = data.settings && typeof data.settings === 'object' && !Array.isArray(data.settings)
    ? Object.fromEntries(Object.entries(data.settings).slice(0, 40).filter(([k, v]) => /^[\w.-]{1,40}$/.test(k) && ['string', 'number', 'boolean'].includes(typeof v)).map(([k, v]) => [k, typeof v === 'string' ? str(v, 60) : v]))
    : {};
  const perfMods = Array.isArray(data.perfMods) ? data.perfMods.map((m) => str(typeof m === 'object' && m ? (m.name || m.id) : m, 48)).filter(Boolean).slice(0, 60) : [];
  return {
    avgFps, low1: low1 ?? null, low01: low01 ?? null, min: min ?? null, frameTimeMs,
    frameTimes: frameTimes ? downsample(frameTimes, 240) : null,
    mcVersion: VERSION_RE.test(str(data.mcVersion, 16)) ? str(data.mcVersion, 16) : null,
    modVersion: str(data.modVersion, 24) || null,
    max: num(data.max), seconds: num(data.measuredSeconds, 2) ?? num(data.seconds, 0),
    settings, perfMods
  };
}

// Riduce i campioni a n punti (massimo del gruppo: gli scatti restano visibili)
function downsample(arr, n) {
  if (arr.length <= n) return arr.slice();
  const out = []; const step = arr.length / n;
  for (let i = 0; i < n; i++) {
    const seg = arr.slice(Math.floor(i * step), Math.max(Math.floor((i + 1) * step), Math.floor(i * step) + 1));
    out.push(Math.max(...seg));
  }
  return out;
}

// File di risultato più recente scritto dopo sinceMs
// v1.6.1: exclude = nomi di file già usati (Confronto mod: il risultato di A non può diventare quello di B)
function findResult(gameDir, sinceMs = 0, exclude = null) {
  const dir = path.join(gameDir, 'astral', 'benchmarks');
  let files = [];
  try {
    files = fs.readdirSync(dir).filter((f) => /\.json$/i.test(f))
      .map((f) => { const p = path.join(dir, f); try { return { p, f, m: fs.statSync(p).mtimeMs }; } catch { return null; } })
      .filter((x) => x && x.m >= sinceMs - 2000 && !(exclude && exclude.has(x.f))).sort((a, b) => b.m - a.m);
  } catch { return null; }
  for (const x of files) {
    try { const r = parseResult(fs.readFileSync(x.p, 'utf8')); if (r) return { ...r, file: x.f }; } catch { /* prossimo */ }
  }
  return null;
}

const pct = (a, b) => (a && b !== null && b !== undefined && a > 0 ? Math.round(((b - a) / a) * 1000) / 10 : null);
// Confronto: off = senza FPS Boost, on = con FPS Boost
function compare(off, on) {
  if (!off || !on) return null;
  const row = (k) => ({ off: off[k] ?? null, on: on[k] ?? null, delta: off[k] !== null && off[k] !== undefined && on[k] !== null && on[k] !== undefined ? Math.round((on[k] - off[k]) * 10) / 10 : null, pct: pct(off[k], on[k]) });
  return { avgFps: row('avgFps'), low1: row('low1'), low01: row('low01'), min: row('min'), max: row('max'),
    frameTimeMs: { off: off.frameTimeMs, on: on.frameTimeMs, delta: Math.round((on.frameTimeMs - off.frameTimeMs) * 100) / 100, pct: pct(off.frameTimeMs, on.frameTimeMs) } };
}

// ---- storico ----
// schema 1: { schema, items: [single|compare] }. v1.6.1 (schema 2): le voci 'modcompare' stanno in "modcompare" accanto a
// "items", così un launcher 1.6.0 che legge lo stesso file vede solo le voci che sa disegnare (niente crash su it.result).
const histFile = (dir) => path.join(dir, 'benchmarks.json');
const OLD_MODES = new Set(['single', 'compare']);
const validOld = (x) => x && x.id && x.mcVersion && (x.mode === 'compare' ? !!(x.off && x.on) : !!x.result);
const validMc = (x) => x && x.id && x.mcVersion && x.mode === 'modcompare' && x.a && x.b;
function readHistory(dir) {
  try {
    const d = JSON.parse(fs.readFileSync(histFile(dir), 'utf8'));
    const old = Array.isArray(d.items) ? d.items.filter((x) => validOld(x) && (!x.mode || OLD_MODES.has(x.mode))) : [];
    const mc = Array.isArray(d.modcompare) ? d.modcompare.filter(validMc) : [];
    return [...old, ...mc].sort((a, b) => (b.at || 0) - (a.at || 0));
  } catch { return []; }
}
function writeHistory(dir, items) {
  fs.mkdirSync(dir, { recursive: true });
  const all = items.slice(0, HISTORY_MAX);
  const data = { schema: 2, items: all.filter((x) => x.mode !== 'modcompare'), modcompare: all.filter((x) => x.mode === 'modcompare') };
  fs.writeFileSync(histFile(dir) + '.tmp', JSON.stringify(data, null, 1));
  fs.renameSync(histFile(dir) + '.tmp', histFile(dir));
}
// entry = { mode: 'single', mcVersion, profileName, fpsBoost, result } | { mode: 'compare', off, on, compare }
//       | { mode: 'modcompare', mcVersion, profileName, a: {label, config, renderer, fpsBoost, mods, result|null, error|null}, b: {...}, compare|null, recommendation|null }
function addHistory(dir, entry) {
  const id = `${Date.now().toString(36)}${Math.random().toString(36).slice(2, 6)}`;
  const item = { id, at: Date.now(), ...entry };
  writeHistory(dir, [item, ...readHistory(dir)]);
  return item;
}
function removeHistory(dir, id) { writeHistory(dir, readHistory(dir).filter((x) => x.id !== id)); return readHistory(dir); }

function jvmFlag(seconds = DEFAULT_SECONDS) {
  const s = Math.max(10, Math.min(120, Math.round(Number(seconds) || DEFAULT_SECONDS)));
  return `-Dastral.benchmark=${s}`;
}
// Argomenti JVM del benchmark: durata + chiusura del gioco a fine misura (la mod legge astral.benchmark.quit)
function jvmFlags(seconds = DEFAULT_SECONDS) { return [jvmFlag(seconds), '-Dastral.benchmark.quit=true']; }

module.exports = { parseResult, findResult, compare, readHistory, addHistory, removeHistory, jvmFlag, jvmFlags, downsample, DEFAULT_SECONDS };
