// Impostazioni condivise (come Lunar): opzioni di gioco, config Astral HUD e cartelle
// resourcepacks/shaderpacks restano uguali tra profili e versioni, finché l'utente non le cambia.
// Due famiglie: "legacy" (1.8.9 - 1.12) e "modern" (1.13+), perché i formati di options.txt sono diversi.
const fs = require('fs');
const path = require('path');

const FILES = ['options.txt', 'optionsof.txt', 'config/astral-client.json', 'config/iris.properties',
  'config/sodium-options.json', '.astral-fpsboost.json', 'servers.dat'];
const DIRS = ['resourcepacks', 'shaderpacks'];

function family(mcVersion) {
  const m = /^1\.(\d+)/.exec(String(mcVersion || ''));
  return m && Number(m[1]) < 13 ? 'legacy' : 'modern';
}
const sharedRoot = (root) => path.resolve(root, 'shared');

function mtime(p) { try { return fs.statSync(p).mtimeMs; } catch { return -1; } }
function copyKeepTime(src, dst) {
  fs.mkdirSync(path.dirname(dst), { recursive: true });
  fs.copyFileSync(src, dst + '.tmp');
  fs.renameSync(dst + '.tmp', dst);
  const st = fs.statSync(src);
  fs.utimesSync(dst, st.atime, st.mtime);
}

// Cartella in comune: junction su Windows (non serve admin). Se non si può, copia nei due sensi.
function linkDir(shared, local) {
  fs.mkdirSync(shared, { recursive: true });
  let st = null;
  try { st = fs.lstatSync(local); } catch {}
  if (st && st.isSymbolicLink()) {
    try { if (fs.realpathSync(local) === fs.realpathSync(shared)) return true; } catch {}
    try { fs.unlinkSync(local); } catch { fs.rmSync(local, { recursive: true, force: true }); }
    st = null;
  }
  if (st && st.isDirectory()) {
    // pack già presenti nell'istanza: li spostiamo nella cartella comune
    for (const f of fs.readdirSync(local)) {
      const s = path.join(local, f), d = path.join(shared, f);
      if (fs.existsSync(d)) continue;
      try { fs.renameSync(s, d); } catch { try { fs.cpSync(s, d, { recursive: true }); } catch (e) { console.warn('shared move', f, e.message); } }
    }
    try { fs.rmSync(local, { recursive: true, force: true }); } catch (e) { console.warn('shared rm', e.message); return copyFallback(shared, local); }
  }
  fs.mkdirSync(path.dirname(local), { recursive: true });
  try { fs.symlinkSync(shared, local, process.platform === 'win32' ? 'junction' : 'dir'); return true; }
  catch (e) { console.warn('shared link', e.message); return copyFallback(shared, local); }
}
function copyFallback(shared, local) {
  fs.mkdirSync(local, { recursive: true });
  for (const f of fs.readdirSync(shared)) {
    const d = path.join(local, f);
    if (!fs.existsSync(d)) { try { fs.cpSync(path.join(shared, f), d, { recursive: true }); } catch {} }
  }
  return false;
}

// Prima dell'avvio: porta nell'istanza le impostazioni più recenti salvate
function prepare(root, gameDir, mcVersion) {
  const base = path.join(sharedRoot(root), family(mcVersion));
  for (const rel of FILES) {
    const s = path.join(base, rel), l = path.join(gameDir, rel);
    const ms = mtime(s);
    if (ms < 0 || ms <= mtime(l)) continue;
    try {
      if (rel === 'options.txt' && fs.existsSync(l)) {
        // teniamo la riga "version:" dell'istanza (formato della sua versione di Minecraft)
        const own = fs.readFileSync(l, 'utf8').split(/\r?\n/).find((x) => x.startsWith('version:'));
        let txt = fs.readFileSync(s, 'utf8');
        if (own) txt = txt.split(/\r?\n/).filter((x) => !x.startsWith('version:')).concat([]).join('\n').replace(/^/, own + '\n');
        fs.writeFileSync(l, txt);
        const st = fs.statSync(s); fs.utimesSync(l, st.atime, st.mtime);
      } else copyKeepTime(s, l);
    } catch (e) { console.warn('shared prepare', rel, e.message); }
  }
  const linked = {};
  for (const d of DIRS) {
    try { linked[d] = linkDir(path.join(sharedRoot(root), d), path.join(gameDir, d)); } catch (e) { console.warn('shared dir', d, e.message); }
  }
  return linked;
}

// Alla chiusura del gioco: salva quello che l'utente ha cambiato
function persist(root, gameDir, mcVersion) {
  const base = path.join(sharedRoot(root), family(mcVersion));
  for (const rel of FILES) {
    const s = path.join(base, rel), l = path.join(gameDir, rel);
    const ml = mtime(l);
    if (ml < 0 || ml <= mtime(s)) continue;
    try { copyKeepTime(l, s); } catch (e) { console.warn('shared persist', rel, e.message); }
  }
  for (const d of DIRS) {
    const local = path.join(gameDir, d), shared = path.join(sharedRoot(root), d);
    try {
      if (fs.lstatSync(local).isSymbolicLink()) continue;
      fs.mkdirSync(shared, { recursive: true });
      for (const f of fs.readdirSync(local)) {
        const t = path.join(shared, f);
        if (!fs.existsSync(t)) fs.cpSync(path.join(local, f), t, { recursive: true });
      }
    } catch {}
  }
}

module.exports = { prepare, persist, family, FILES, DIRS };
