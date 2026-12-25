// Aggiornamenti automatici gratuiti tramite GitHub Releases (nessun server da pagare).
// Ogni release contiene update.json + app.asar + le mod Astral HUD (.jar).
// update.json: { "version": "0.6.1-beta", "notes": "...",
//   "app":  { "file": "app.asar", "sha256": "...", "size": 123 },
//   "mods": [ { "file": "astral-hud-0.5.1-mc1.21.11.jar", "sha256": "..." } ] }
// Il launcher controlla all'avvio e ogni 30 minuti; scarica in background, verifica SHA-256
// e al prossimo avvio (o subito con "Riavvia") parte la versione nuova.
const path = require('path');
const crypto = require('crypto');
const ofs = require('original-fs');           // scrive i .asar come file normali
const { UA } = require('./net');

const SAFE = /^[\w.\-+]+\.(asar|jar)$/;
const num = (v) => String(v).split(/[.\-+]/).map((x) => (/^\d+$/.test(x) ? Number(x) : -1));
function newer(a, b) {
  const x = num(a), y = num(b);
  for (let i = 0; i < Math.max(x.length, y.length); i++) { const p = x[i] ?? 0, q = y[i] ?? 0; if (p !== q) return p > q; }
  return false;
}
const sha256 = (buf) => crypto.createHash('sha256').update(buf).digest('hex');
const readJson = (f) => { try { return JSON.parse(ofs.readFileSync(f, 'utf8')); } catch { return null; } };

async function get(url, json, onProgress, timeoutMs) {
  const ctl = timeoutMs ? AbortSignal.timeout(timeoutMs) : undefined;
  const r = await fetch(url, { headers: { 'User-Agent': UA, Accept: json ? 'application/vnd.github+json' : 'application/octet-stream' }, redirect: 'follow', signal: ctl });
  if (!r.ok) throw new Error(`HTTP ${r.status}`);
  if (json) return r.json();
  const total = Number(r.headers.get('content-length')) || 0;
  if (!onProgress || !r.body) return Buffer.from(await r.arrayBuffer());
  const parts = []; let got = 0;
  for await (const chunk of r.body) { parts.push(Buffer.from(chunk)); got += chunk.length; onProgress(got, total); }
  return Buffer.concat(parts);
}
async function fetchVerified(url, expected, onProgress) {
  const buf = await get(url, false, onProgress);
  if (!expected || sha256(buf) !== String(expected).toLowerCase()) throw new Error('checksum');
  return buf;
}
function writeAtomic(file, buf) {
  ofs.mkdirSync(path.dirname(file), { recursive: true });
  ofs.writeFileSync(file + '.part', buf);
  ofs.renameSync(file + '.part', file);
}

function create({ app, repo, currentVersion, onState }) {
  const dir = path.join(app.getPath('userData'), 'updates');
  const modsDir = path.join(dir, 'mods');
  let state = { state: 'idle', current: currentVersion };
  let busy = false;
  const listeners = new Set();
  const set = (s) => { state = { ...state, ...s }; onState?.(state); for (const l of listeners) { try { l(state); } catch {} } };
  const onStateChange = (fn) => { listeners.add(fn); return () => listeners.delete(fn); };
  let running = null;
  let lastTick = 0;
  const prog = (file) => (got, total) => {
    const now = Date.now(); if (now - lastTick < 120 && got < total) return; lastTick = now;
    set({ state: 'downloading', file, got, total });
  };

  // Il launcher si è avviato bene: la versione nuova è sana
  function markBootOk() { try { ofs.rmSync(path.join(dir, 'booting.json'), { force: true }); } catch {} }

  function check() {
    if (running) return running;
    running = doCheck().finally(() => { running = null; });
    return running;
  }
  async function doCheck() {
    if (busy || !repo || !/^[\w.\-]+\/[\w.\-]+$/.test(repo)) return state;
    busy = true;
    try {
      set({ state: 'checking' });
      const rel = await get(`https://api.github.com/repos/${repo}/releases/latest`, true, null, 8000);
      const asset = (n) => (rel.assets || []).find((a) => a.name === n);
      const metaAsset = asset('update.json');
      if (!metaAsset) { set({ state: 'none' }); return state; }
      const meta = JSON.parse((await get(metaAsset.browser_download_url, false)).toString('utf8'));

      // 1) mod Astral HUD nuove (valgono subito, al prossimo "Gioca")
      let modsUpdated = 0;
      for (const m of Array.isArray(meta.mods) ? meta.mods.slice(0, 20) : []) {
        if (!m || !SAFE.test(m.file || '') || !m.file.endsWith('.jar')) continue;
        const dest = path.join(modsDir, m.file);
        if (ofs.existsSync(dest) && sha256(ofs.readFileSync(dest)) === m.sha256) continue;
        const a = asset(m.file); if (!a) continue;
        set({ state: 'downloading', file: m.file });
        writeAtomic(dest, await fetchVerified(a.browser_download_url, m.sha256, prog(m.file)));
        modsUpdated++;
      }

      // 2) launcher nuovo
      const cur = readJson(path.join(dir, 'current.json'));
      const have = cur && newer(cur.version, currentVersion) ? cur.version : currentVersion;
      if (meta.version && newer(meta.version, have) && meta.app && SAFE.test(meta.app.file || '')) {
        const a = asset(meta.app.file);
        if (a) {
          set({ state: 'downloading', file: meta.app.file, version: meta.version });
          const buf = await fetchVerified(a.browser_download_url, meta.app.sha256, prog(meta.app.file));
          const file = `app-${String(meta.version).replace(/[^\w.\-]/g, '')}.asar`;
          writeAtomic(path.join(dir, file), buf);
          writeAtomic(path.join(dir, 'current.json'), Buffer.from(JSON.stringify({ version: meta.version, file, notes: String(meta.notes || '').slice(0, 2000) })));
          // pulizia: tiene solo la versione nuova
          for (const f of ofs.readdirSync(dir)) if (/^app-.*\.asar$/.test(f) && f !== file) { try { ofs.rmSync(path.join(dir, f), { force: true }); } catch {} }
          set({ state: 'ready', version: meta.version, notes: meta.notes || '', modsUpdated });
          return state;
        }
      }
      set({ state: have !== currentVersion ? 'ready' : 'none', version: have, modsUpdated });
      return state;
    } catch (e) {
      set({ state: 'error', error: e.message });
      return state;
    } finally { busy = false; }
  }

  function restart() { app.relaunch(); app.exit(0); }
  return { check, restart, markBootOk, modsDir, onStateChange, getState: () => state };
}

module.exports = { create, newer };
