// Badge di grado Astral (v1.4) - colore del logo accanto al nome, come nei client "premium".
// Fonte dei gradi, in ordine:
//   1. Worker  GET /v1/badges?uuids=...  (solo account verificati Mojang)
//   2. ranks.json sul sito GitHub Pages  (l'UNICO posto dove si modificano i gradi)
//   3. ultima copia salvata in userData/badges-cache.json
//   4. founder integrato; altrimenti "user" (bianco)
// Il badge viene mostrato solo per account verificati: il proprio account Microsoft (non offline) e gli amici
// che il Worker considera verificati (presenza/indice firmati con il certificato Mojang).
const fs = require('fs');
const path = require('path');

const API = 'https://astral-cosmetics.anasmuhammad231700.workers.dev';
const RANKS_URL = 'https://anasmuhammad231700-star.github.io/astral-client/ranks.json';
const RANKS = ['user', 'beta', 'plus', 'creator', 'staff', 'founder'];
const BUILTIN = { '72856044167848e8b44fd14baabff204': 'founder' };
const norm = (u) => { u = String(u || '').toLowerCase().replace(/-/g, ''); return /^[0-9a-f]{32}$/.test(u) ? u : null; };
const cleanRank = (r) => { r = String(r || '').toLowerCase(); return RANKS.includes(r) ? r : null; };

function parseDirectory(d) {
  if (!d || typeof d !== 'object' || !d.ranks || typeof d.ranks !== 'object') return null;
  const out = {};
  for (const [k, v] of Object.entries(d.ranks)) { const u = norm(k), r = cleanRank(v); if (u && r) out[u] = r; }
  return out;
}

function create(app, { fetchImpl } = {}) {
  const f = fetchImpl || ((...a) => fetch(...a));
  const cacheFile = () => path.join(app.getPath('userData'), 'badges-cache.json');
  let dir = null, dirAt = 0, workerDownUntil = 0;
  try { const c = JSON.parse(fs.readFileSync(cacheFile(), 'utf8')); dir = parseDirectory(c); dirAt = 0; } catch { /* nessuna cache */ }

  async function getJson(url, ms = 5000) {
    const ac = new AbortController(); const t = setTimeout(() => ac.abort(), ms);
    try {
      const r = await f(url, { headers: { 'user-agent': 'AstralClient', accept: 'application/json' }, signal: ac.signal });
      if (!r.ok) return null;
      return await r.json();
    } catch { return null; } finally { clearTimeout(t); }
  }
  async function directory() {
    if (dir && Date.now() - dirAt < 3600e3) return dir;
    const d = parseDirectory(await getJson(`${RANKS_URL}?t=${Math.floor(Date.now() / 3600e3)}`));
    if (d) {
      dir = d; dirAt = Date.now();
      try { fs.writeFileSync(cacheFile(), JSON.stringify({ ranks: d, at: dirAt })); } catch { /* sola lettura */ }
    } else dirAt = Date.now() - 3000e3; // riprova tra ~10 minuti
    return dir || {};
  }
  const fromDir = (d, u) => d[u] || BUILTIN[u] || 'user';

  // items: [{ uuid, verified }] -> { <uuid>: rank }   (solo per verified, o per chi il Worker conferma)
  async function resolve(items) {
    const list = (Array.isArray(items) ? items : []).map((i) => ({ uuid: norm(i && i.uuid), verified: !!(i && i.verified) })).filter((i) => i.uuid).slice(0, 100);
    const out = {};
    if (!list.length) return out;
    if (Date.now() > workerDownUntil) {
      const w = await getJson(`${API}/v1/badges?uuids=${list.map((i) => i.uuid).join(',')}`);
      if (w && w.badges && typeof w.badges === 'object') {
        for (const [k, v] of Object.entries(w.badges)) { const u = norm(k), r = cleanRank(v); if (u && r) out[u] = r; }
      } else workerDownUntil = Date.now() + 10 * 60e3; // endpoint assente (Worker vecchio) o offline: fallback
    }
    const need = list.filter((i) => i.verified && !out[i.uuid]);
    if (need.length) { const d = await directory(); for (const i of need) out[i.uuid] = fromDir(d, i.uuid); }
    return out;
  }
  return { resolve };
}
module.exports = { create, parseDirectory, RANKS };
