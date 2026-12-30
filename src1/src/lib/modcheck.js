// Controllo mod prima dell'avvio (e dopo un crash): legge fabric.mod.json di ogni jar
// e toglie da sola le mod che farebbero crashare Fabric ("Incompatible mods found"):
// versione di Minecraft sbagliata, Java troppo vecchio, Fabric Loader troppo vecchio,
// dipendenze mancanti, due copie della stessa mod. Le mod tolte finiscono in
// mods/.astral-disabled e il file viene ricordato in .astral-modcheck.json, così al
// prossimo avvio non viene riscaricato (una versione nuova della mod viene riprovata).
const fs = require('fs');
const path = require('path');
const { spawnSync } = require('child_process');

let AdmZip = null;
try { AdmZip = require('adm-zip'); } catch { AdmZip = null; }

const STATE = '.astral-modcheck.json';
const BUILTIN = new Set(['minecraft', 'java', 'fabricloader', 'fabric-loader', 'fabric']);

// ---------- versioni (sintassi dei range di Fabric) ----------
function parts(v) {
  const core = String(v || '0').trim().replace(/^v/i, '').split(/[+-]/)[0];
  return core.split('.').map((x) => (x === 'x' || x === 'X' || x === '*') ? null : (parseInt(x, 10) || 0));
}
function cmp(a, b) {
  const x = parts(a), y = parts(b);
  for (let i = 0; i < Math.max(x.length, y.length); i++) {
    const p = x[i] ?? 0, q = y[i] ?? 0;
    if (p !== q) return p > q ? 1 : -1;
  }
  return 0;
}
function one(pred, ver) {
  pred = pred.trim();
  if (!pred || pred === '*') return true;
  const m = /^(>=|<=|>|<|=|~|\^)?\s*(.+)$/.exec(pred);
  const op = m[1] || '=';
  const v = m[2];
  const wild = /(^|\.)(x|X|\*)($|\.)/.test(v);
  if (op === '=' || wild) {
    const want = parts(v);
    const have = parts(ver);
    if (wild) return want.every((p, i) => p === null || (have[i] ?? 0) === p);
    return cmp(ver, v) === 0;
  }
  const c = cmp(ver, v);
  if (op === '>=') return c >= 0;
  if (op === '<=') return c <= 0;
  if (op === '>') return c > 0;
  if (op === '<') return c < 0;
  const p = parts(v).map((n) => n || 0);
  if (op === '~') { // stessa major.minor
    const hi = [p[0], (p[1] || 0) + 1].join('.');
    return c >= 0 && cmp(ver, hi) < 0;
  }
  if (op === '^') { // stessa major
    const hi = String((p[0] || 0) + 1);
    return c >= 0 && cmp(ver, hi) < 0;
  }
  return true;
}
function satisfies(ver, range) {
  if (ver == null) return true; // non sappiamo: non togliamo niente
  if (Array.isArray(range)) return range.length === 0 || range.some((r) => satisfies(ver, r));
  return String(range).trim().split(/\s+/).every((p) => one(p, ver));
}

// ---------- lettura jar ----------
function readJson(text) {
  try { return JSON.parse(text); } catch {}
  try { // fabric.mod.json a volte ha caratteri di controllo / virgole finali
    return JSON.parse(text.replace(/[\u0000-\u001f]+/g, ' ').replace(/,\s*([}\]])/g, '$1'));
  } catch { return null; }
}
function metaOf(zip, depth = 0) {
  const e = zip.getEntry('fabric.mod.json');
  if (!e) return null;
  const j = readJson(zip.readAsText(e));
  if (!j || !j.id) return null;
  const provides = new Set([j.id, ...(Array.isArray(j.provides) ? j.provides : [])]);
  if (depth < 3) {
    for (const n of j.jars || []) {
      try {
        const sub = zip.getEntry(n.file);
        if (!sub) continue;
        const m = metaOf(new AdmZip(sub.getData()), depth + 1);
        if (m) m.provides.forEach((p) => provides.add(p));
      } catch {}
    }
  }
  return { id: j.id, version: String(j.version || '0'), depends: j.depends || {}, provides };
}

function javaMajor(javaPath) {
  if (!javaPath) return null;
  try {
    const r = spawnSync(javaPath.replace(/javaw(\.exe)?$/i, (m) => m.replace(/w/i, '')), ['-version'], { encoding: 'utf8', timeout: 8000, windowsHide: true });
    const out = `${r.stderr || ''}${r.stdout || ''}`;
    const m = /version "(\d+)(?:\.(\d+))?/.exec(out);
    if (!m) return null;
    const a = Number(m[1]);
    return a === 1 ? Number(m[2]) : a;
  } catch { return null; }
}
function loaderVersionOf(customId) {
  const m = /loader-(\d+(?:\.\d+)+)/.exec(String(customId || ''));
  return m ? m[1] : null;
}

function loadState(gameDir) {
  try { return JSON.parse(fs.readFileSync(path.join(gameDir, STATE), 'utf8')) || {}; } catch { return {}; }
}
function saveState(gameDir, st) {
  try { fs.writeFileSync(path.join(gameDir, STATE), JSON.stringify(st, null, 2)); } catch {}
}
// file da non riscaricare (controllato da syncMods)
function blockedFiles(gameDir) { return new Set(Object.keys(loadState(gameDir).blocked || {})); }

const PROTECTED = (f) => /^astral-hud-/i.test(f);

function disable(gameDir, modsDir, file, reason, st) {
  const dir = path.join(modsDir, '.astral-disabled');
  fs.mkdirSync(dir, { recursive: true });
  try { fs.renameSync(path.join(modsDir, file), path.join(dir, file)); }
  catch { try { fs.unlinkSync(path.join(modsDir, file)); } catch {} }
  st.blocked = st.blocked || {};
  st.blocked[file] = { reason, at: new Date().toISOString() };
}

// Controllo completo. Ritorna [{ file, id, reason }] delle mod tolte.
function checkMods({ gameDir, mcVersion, javaPath, customId }) {
  const modsDir = path.join(gameDir, 'mods');
  if (!AdmZip || !fs.existsSync(modsDir)) return [];
  const env = { minecraft: mcVersion, java: javaMajor(javaPath), fabricloader: loaderVersionOf(customId) };
  const st = loadState(gameDir);
  const removed = [];
  let mods = [];
  for (const f of fs.readdirSync(modsDir)) {
    if (!f.endsWith('.jar')) continue;
    try { const m = metaOf(new AdmZip(path.join(modsDir, f))); if (m) mods.push({ file: f, ...m }); }
    catch (e) { // jar rotto = crash sicuro
      if (!PROTECTED(f)) { disable(gameDir, modsDir, f, 'jar danneggiato', st); removed.push({ file: f, id: '?', reason: 'jar danneggiato' }); }
    }
  }
  // v1.6.3: le dipendenze obbligatorie di Astral HUD non si tolgono mai (si sostituiscono in astraldeps.healRequired)
  const astralNeed = new Set(mods.filter((m) => PROTECTED(m.file)).flatMap((m) => Object.keys(m.depends || {})));
  if (astralNeed.has('fabric')) astralNeed.add('fabric-api');
  const drop = (m, reason) => {
    if (PROTECTED(m.file)) return false;
    if ([...m.provides].some((p) => astralNeed.has(p)) || /^(legacy-fabric-api|fabric-api)[-+_.]/i.test(m.file)) return false;
    disable(gameDir, modsDir, m.file, reason, st);
    removed.push({ file: m.file, id: m.id, reason });
    return true;
  };
  // 1) Minecraft / Java / Fabric Loader
  mods = mods.filter((m) => {
    for (const k of ['minecraft', 'java']) {
      const r = m.depends[k];
      if (r != null && !satisfies(env[k], r)) return !drop(m, `richiede ${k} ${JSON.stringify(r)} (c'è ${env[k]})`);
    }
    const r = m.depends.fabricloader ?? m.depends['fabric-loader'];
    if (r != null && !satisfies(env.fabricloader, r)) return !drop(m, `richiede Fabric Loader ${JSON.stringify(r)} (c'è ${env.fabricloader})`);
    return true;
  });
  // 2) doppioni: resta la versione più nuova
  const byId = new Map();
  for (const m of mods) {
    const o = byId.get(m.id);
    if (!o) { byId.set(m.id, m); continue; }
    const loser = cmp(m.version, o.version) > 0 ? o : m;
    if (drop(loser, 'copia doppia')) { if (loser === o) byId.set(m.id, m); }
  }
  mods = mods.filter((m) => !removed.some((r) => r.file === m.file));
  // 3) dipendenze mancanti (a cascata)
  let changed = true;
  while (changed) {
    changed = false;
    const provided = new Set(BUILTIN);
    mods.forEach((m) => m.provides.forEach((p) => provided.add(p)));
    for (const m of [...mods]) {
      const miss = Object.keys(m.depends).find((d) => !provided.has(d));
      if (miss && drop(m, `manca la mod ${miss}`)) { mods = mods.filter((x) => x !== m); changed = true; }
    }
  }
  if (removed.length) saveState(gameDir, st);
  return removed;
}

// Dopo un crash: legge il log e blocca le mod nominate da Fabric/Mixin come colpevoli.
// Ritorna i file bloccati (vuoto se non si capisce di chi è la colpa).
function blameFromLog({ gameDir, logText }) {
  const modsDir = path.join(gameDir, 'mods');
  if (!AdmZip || !fs.existsSync(modsDir) || !logText) return [];
  const ids = new Set();
  const re1 = /- Mod '[^']*' \(([\w.\-]+)\) [^\n]* requires [^\n]*(?:'java'|\(java\)|'Minecraft'|\(minecraft\)|fabricloader|Fabric Loader)/gi;
  const re2 = /Mixin apply for mod ([\w.\-]+) failed/gi;
  const re3 = /Mod resolution encountered an incompatible mod set[\s\S]*?- Mod '[^']*' \(([\w.\-]+)\)/gi;
  for (const re of [re1, re2, re3]) { let m; while ((m = re.exec(logText))) ids.add(m[1]); }
  if (!ids.size) return [];
  const st = loadState(gameDir);
  const out = [];
  for (const f of fs.readdirSync(modsDir)) {
    if (!f.endsWith('.jar') || PROTECTED(f)) continue;
    try {
      const z = new AdmZip(path.join(modsDir, f));
      const e = z.getEntry('fabric.mod.json');
      const j = e && readJson(z.readAsText(e));
      if (j && ids.has(j.id)) { disable(gameDir, modsDir, f, 'causava il crash', st); out.push(f); }
    } catch {}
  }
  if (out.length) saveState(gameDir, st);
  return out;
}

module.exports = { checkMods, blameFromLog, blockedFiles, satisfies, javaMajor, loaderVersionOf };
