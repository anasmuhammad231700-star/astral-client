// v1.6.2: dipendenze obbligatorie (fabric.mod.json "depends") garantite PRIMA di ogni avvio.
// Bug 1.6.1: "Mod 'Astral Client' requires any version of legacy-fabric-api, which is missing".
// Le API arrivavano solo dal download Modrinth di syncMods: senza internet (syncLocalAstral copia solo il jar Astral),
// con un download fallito (ignorato, e la pulizia finale cancellava anche la copia già presente) o con il file
// nella lista delle mod bloccate, Astral restava da solo in mods/. Il controllo di compatibilità saltava i jar
// astral-hud-* (protetti), quindi nessuno se ne accorgeva e Fabric si fermava.
// Ora: per ogni dipendenza mancante -> Modrinth (se c'è internet) -> jar incluso nel launcher (resources/bundled-mods,
// verificato con sha256 dal manifest astral-apis.json) -> se manca ancora, errore chiaro nel launcher.
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');

let AdmZip = null;
try { AdmZip = require('adm-zip'); } catch { AdmZip = null; }

// fornite da Minecraft / Fabric Loader stesso, mai dei jar
const BUILTIN = new Set(['minecraft', 'java', 'fabricloader', 'fabric-loader', 'mixinextras']);
// id della mod -> progetto Modrinth (quando lo slug non coincide con l'id)
const PROJECTS = { 'fabric-api': 'P7dR8mSH', 'fabric': 'P7dR8mSH', 'legacy-fabric-api': '9CJED7xi' };
const ALIAS = { 'fabric': 'fabric-api' };
const isAstral = (f) => /^astral-hud-.*\.jar$/i.test(f);
const safeName = (f) => typeof f === 'string' && f === path.basename(f) && /\.jar$/i.test(f) && !f.includes('..');

function loadManifest(dirs = []) {
  const files = [];
  for (const d of [...dirs, __dirname].filter(Boolean)) {
    try {
      const m = JSON.parse(fs.readFileSync(path.join(d, 'astral-apis.json'), 'utf8'));
      for (const f of m.files || []) if (!files.some((x) => x.file === f.file && x.mcVersion === f.mcVersion)) files.push(f);
    } catch { /* nessun manifest in questa cartella */ }
  }
  return files;
}

function fmjOf(file) {
  if (!AdmZip) return null;
  try {
    const t = require('./compat').treeFromZip(new AdmZip(file));
    return t ? require('./compat').fromTree(t) : null;
  } catch { return null; }
}
// dipendenze obbligatorie di un jar (solo mod vere: niente minecraft/java/loader)
function hardDeps(file) {
  const m = fmjOf(file);
  if (!m) return [];
  return Object.keys(m.depends || {}).filter((d) => !BUILTIN.has(d));
}
// id forniti dai jar in mods/ (anche "provides" e jar annidati)
function providedIds(modsDir) {
  const ids = new Set();
  let files = [];
  try { files = fs.readdirSync(modsDir).filter((f) => f.toLowerCase().endsWith('.jar')); } catch { return ids; }
  for (const f of files) {
    const m = fmjOf(path.join(modsDir, f));
    if (!m) continue;
    const walk = (x) => { ids.add(x.id); (x.provides || []).forEach((p) => ids.add(p)); (x.nested || []).forEach(walk); };
    walk(m);
  }
  if (ids.has('fabric-api')) ids.add('fabric');
  return ids;
}
// dipendenze mancanti: [{ dep, for: file, name }]
function missingDeps(modsDir, { only = null } = {}) {
  const have = providedIds(modsDir);
  const out = [];
  let files = [];
  try { files = fs.readdirSync(modsDir).filter((f) => f.toLowerCase().endsWith('.jar')); } catch { return out; }
  for (const f of files) {
    if (only && !only(f)) continue;
    const m = fmjOf(path.join(modsDir, f));
    if (!m) continue;
    for (const d of Object.keys(m.depends || {})) {
      if (BUILTIN.has(d) || have.has(d)) continue;
      if (!out.some((x) => x.dep === d)) out.push({ dep: d, for: f, name: m.name });
    }
  }
  return out;
}

const sha256 = (file) => crypto.createHash('sha256').update(fs.readFileSync(file)).digest('hex');
// jar incluso nel launcher per questa dipendenza e questa versione di Minecraft -> { src, file } | null
function bundledFor(dep, mcVersion, dirs = [], manifest = null) {
  const id = ALIAS[dep] || dep;
  const list = manifest || loadManifest(dirs);
  for (const e of list.filter((x) => x.id === id && x.mcVersion === mcVersion && safeName(x.file))) {
    for (const d of dirs.filter(Boolean)) {
      const p = path.join(d, e.file);
      try { if (fs.existsSync(p) && (!e.sha256 || sha256(p) === e.sha256)) return { src: p, file: e.file, version: e.version }; } catch {}
    }
  }
  // voce nel manifest ma file assente o sha256 diverso: niente ripiego su file non verificati
  if (list.some((x) => x.id === id && x.mcVersion === mcVersion)) return null;
  // senza voce nel manifest: un jar "<id>-*.jar" che dichiara proprio questo id e la stessa versione di Minecraft
  for (const d of dirs.filter(Boolean)) {
    let files = [];
    try { files = fs.readdirSync(d).filter((f) => f.startsWith(`${id}-`) && f.endsWith('.jar')); } catch { continue; }
    for (const f of files) {
      const m = fmjOf(path.join(d, f));
      if (!m || m.id !== id) continue;
      const mc = m.depends && m.depends.minecraft;
      if (mc != null && !require('./compat').satisfies(mcVersion, mc)) continue;
      return { src: path.join(d, f), file: f, version: m.version };
    }
  }
  return null;
}

// Scarica da Modrinth l'ultima versione della dipendenza per questa versione di Minecraft (verifica sha1/sha512).
async function fromModrinth(dep, mcVersion, modsDir) {
  const { bestVersion, fileOf } = require('./modrinth');
  const { download } = require('./net');
  const v = await bestVersion(PROJECTS[dep] || dep, mcVersion, 'mod');
  const f = v && fileOf(v);
  if (!f || !safeName(f.filename)) return null;
  await download(f.url, path.join(modsDir, f.filename), f.sha1, f.sha512);
  return { file: f.filename, version: v.version_number || '' };
}

/**
 * Garantisce le dipendenze obbligatorie dei jar in mods/.
 * opts: { modsDir, mcVersion, bundledDirs, online, only(file)->bool (default: tutti), resolve(dep, mc, modsDir) (test) }
 * Ritorna { installed: [{ dep, file, source: 'modrinth'|'bundled', for }], missing: [{ dep, for, name }] }
 */
async function ensureDeps({ modsDir, mcVersion, bundledDirs = [], online = true, only = null, resolve = fromModrinth } = {}) {
  fs.mkdirSync(modsDir, { recursive: true });
  const installed = [];
  const tried = new Set();
  const manifest = loadManifest(bundledDirs);
  // a cascata: una dipendenza installata qui può richiederne altre (si guardano solo i jar scelti + quelli appena installati)
  const filt = (f) => (only ? only(f) : true) || installed.some((i) => i.file === f);
  for (let round = 0; round < 4; round++) {
    const miss = missingDeps(modsDir, { only: filt }).filter((m) => !tried.has(m.dep));
    if (!miss.length) break;
    for (const m of miss) {
      tried.add(m.dep);
      let done = null;
      if (online) {
        try {
          const r = await resolve(m.dep, mcVersion, modsDir);
          // il jar scaricato deve fornire davvero questa dipendenza (slug Modrinth != id della mod)
          if (r && r.file && providedIds(modsDir).has(m.dep)) done = { dep: m.dep, file: r.file, source: 'modrinth', for: m.for };
          else if (r && r.file && safeName(r.file)) { try { fs.unlinkSync(path.join(modsDir, r.file)); } catch {} }
        } catch (e) { console.warn('[Astral] dipendenza da Modrinth non scaricata', m.dep, e.message); }
      }
      if (!done) {
        const b = bundledFor(m.dep, mcVersion, bundledDirs, manifest);
        if (b) {
          fs.copyFileSync(b.src, path.join(modsDir, b.file));
          if (providedIds(modsDir).has(m.dep)) done = { dep: m.dep, file: b.file, source: 'bundled', for: m.for };
        }
      }
      if (done) installed.push(done);
    }
  }
  return { installed, missing: missingDeps(modsDir, { only }) };
}

// =============================== v1.6.3: auto-riparazione delle API richieste ===============================
// Bug 1.6.2: falso errore "Mod per un'altra versione di Minecraft" sulla Legacy Fabric API; "Risolvi automaticamente"
// la spostava in mods-disabled-conflicts/ e la metteva fra le mod bloccate -> Astral senza API, ciclo infinito.
// Prima di ogni avvio: le API richieste da Astral HUD tornano in mods/ (da qualunque cartella di disattivazione),
// escono dalle liste di blocco e, se sono davvero per un'altra versione, vengono SOSTITUITE (mai disattivate).
const API_NAME = /^(legacy-fabric-api|fabric-api)[-+_.]/i;
function requiredIdsFor(modsDir, mcVersion, dirs = []) {
  const ids = new Set();
  let files = [];
  try { files = fs.readdirSync(modsDir).filter(isAstral); } catch {}
  for (const f of files) for (const d of hardDeps(path.join(modsDir, f))) { ids.add(ALIAS[d] || d); }
  for (const e of loadManifest(dirs)) if (e.mcVersion === mcVersion && e.id) ids.add(e.id);
  return ids;
}
function providesAny(file, ids) {
  const m = fmjOf(file);
  if (!m) return false;
  let hit = false;
  const walk = (x) => { if (ids.has(x.id) || (x.provides || []).some((p) => ids.has(p))) hit = true; (x.nested || []).forEach(walk); };
  walk(m);
  return hit;
}
const isRequiredFile = (file, ids) => API_NAME.test(path.basename(file)) || providesAny(file, ids);
// L'API è per un'altra versione? (minecraft del jar, oppure nessuna variante annidata per questa versione)
function wrongForVersion(file, mcVersion) {
  const c = require('./compat');
  const m = fmjOf(file);
  if (!m) return true;   // jar illeggibile
  if (m.depends && m.depends.minecraft != null && !c.satisfies(mcVersion, m.depends.minecraft)) return true;
  const r = c.analyze([{ file: path.basename(file), mod: m }], { minecraft: mcVersion });
  return r.issues.some((i) => i.type === 'mc' && i.file === path.basename(file));
}
function readJson(p) { try { return JSON.parse(fs.readFileSync(p, 'utf8')); } catch { return null; } }
function writeJson(p, d) { try { fs.writeFileSync(p, JSON.stringify(d, null, 2)); } catch {} }

/**
 * opts: { gameDir, mcVersion, bundledDirs, online, resolve(dep, mc, dir) (test) }
 * Ritorna { restored: [file], unblocked: [file], replaced: [{ from, to, source }] }
 */
async function healRequired({ gameDir, mcVersion, bundledDirs = [], online = true, resolve = fromModrinth } = {}) {
  const out = { restored: [], unblocked: [], replaced: [] };
  const modsDir = path.join(gameDir, 'mods');
  fs.mkdirSync(modsDir, { recursive: true });
  const ids = requiredIdsFor(modsDir, mcVersion, bundledDirs);
  if (!ids.size) return out;
  const inMods = () => { try { return fs.readdirSync(modsDir).filter((f) => f.toLowerCase().endsWith('.jar')); } catch { return []; } };
  const haveProvider = (id) => inMods().some((f) => !isAstral(f) && providesAny(path.join(modsDir, f), new Set([id])) && !wrongForVersion(path.join(modsDir, f), mcVersion));
  const restore = (src, file) => {
    const m = fmjOf(src);
    if (!m) return false;
    if (wrongForVersion(src, mcVersion)) return false;   // copia per un'altra versione: si installa quella giusta sotto
    const id = [...ids].find((i) => providesAny(src, new Set([i])));
    const dest = path.join(modsDir, file);
    if (fs.existsSync(dest) || (id && haveProvider(id))) return false;
    try { fs.renameSync(src, dest); } catch { try { fs.copyFileSync(src, dest); fs.unlinkSync(src); } catch { return false; } }
    out.restored.push(file);
    return true;
  };
  // 1) mods-disabled-conflicts/ (manifest del controllo di compatibilità)
  const { DISABLED_DIR, MANIFEST } = require('./compat');
  const manPath = path.join(gameDir, DISABLED_DIR, MANIFEST);
  const man = readJson(manPath);
  if (man && Array.isArray(man.items)) {
    const keep = [];
    for (const it of man.items) {
      const src = path.join(gameDir, DISABLED_DIR, it.stored || it.file);
      const req = safeName(it.file) && ((fs.existsSync(src) && isRequiredFile(src, ids)) || API_NAME.test(it.file));
      if (!req) { keep.push(it); continue; }
      if (fs.existsSync(src)) restore(src, it.file);
      out.unblocked.push(it.file);
    }
    if (keep.length !== man.items.length) writeJson(manPath, { ...man, items: keep });
  }
  // 2) altre cartelle di disattivazione: mods/.astral-disabled, mods-disabled-*
  const dirs = [path.join(modsDir, '.astral-disabled')];
  try { for (const d of fs.readdirSync(gameDir)) if (/^mods-disabled/i.test(d) && d !== DISABLED_DIR) dirs.push(path.join(gameDir, d)); } catch {}
  for (const d of dirs) {
    let files = [];
    try { files = fs.readdirSync(d).filter((f) => f.toLowerCase().endsWith('.jar') && safeName(f)); } catch { continue; }
    for (const f of files) if (isRequiredFile(path.join(d, f), ids)) restore(path.join(d, f), f);
  }
  // 3) liste di blocco del vecchio controllo anti-crash (.astral-modcheck.json)
  const stPath = path.join(gameDir, '.astral-modcheck.json');
  const st = readJson(stPath);
  if (st && st.blocked && typeof st.blocked === 'object') {
    let changed = false;
    for (const f of Object.keys(st.blocked)) {
      const disabledCopy = path.join(modsDir, '.astral-disabled', f);
      if (API_NAME.test(f) || (fs.existsSync(disabledCopy) && providesAny(disabledCopy, ids)) || (fs.existsSync(path.join(modsDir, f)) && providesAny(path.join(modsDir, f), ids))) {
        delete st.blocked[f]; changed = true; if (!out.unblocked.includes(f)) out.unblocked.push(f);
      }
    }
    if (changed) writeJson(stPath, st);
  }
  // 4) API in mods/ per un'altra versione (o doppie): sostituite con quella giusta (Modrinth, poi inclusa). Mai disattivate.
  const manifest = loadManifest(bundledDirs);
  for (const id of ids) {
    const provs = inMods().filter((f) => !isAstral(f) && (fmjOf(path.join(modsDir, f)) || {}).id === id);
    const good = provs.filter((f) => !wrongForVersion(path.join(modsDir, f), mcVersion));
    const bad = provs.filter((f) => !good.includes(f));
    // doppioni buoni: resta il più nuovo
    if (good.length > 1) {
      const c = require('./compat');
      const sorted = [...good].sort((a, b) => c.cmpVer(fmjOf(path.join(modsDir, b)).version, fmjOf(path.join(modsDir, a)).version));
      for (const f of sorted.slice(1)) { try { fs.unlinkSync(path.join(modsDir, f)); out.replaced.push({ from: f, to: sorted[0], source: 'duplicate' }); } catch {} }
    }
    if (!bad.length) continue;
    let to = good[0] || null; let source = good.length ? 'present' : null;
    if (!to && online) {
      const tmp = fs.mkdtempSync(path.join(require('os').tmpdir(), 'astral-api-'));
      try {
        const r = await resolve(id, mcVersion, tmp);
        const p = r && r.file && safeName(r.file) ? path.join(tmp, r.file) : null;
        if (p && fs.existsSync(p) && providesAny(p, new Set([id])) && !wrongForVersion(p, mcVersion) && !bad.includes(r.file)) {
          fs.copyFileSync(p, path.join(modsDir, r.file)); to = r.file; source = 'modrinth';
        }
      } catch (e) { console.warn('[Astral] API da Modrinth non scaricata', id, e.message); }
      try { fs.rmSync(tmp, { recursive: true, force: true }); } catch {}
    }
    if (!to) {
      const b = bundledFor(id, mcVersion, bundledDirs, manifest);
      if (b && !bad.includes(b.file)) { fs.copyFileSync(b.src, path.join(modsDir, b.file)); to = b.file; source = 'bundled'; }
    }
    if (!to) continue;   // niente sostituto: la copia resta (il launcher mostra astral_deps_missing, non la disattiva)
    for (const f of bad) { try { fs.unlinkSync(path.join(modsDir, f)); out.replaced.push({ from: f, to, source }); } catch {} }
  }
  return out;
}

module.exports = { healRequired, requiredIdsFor, providesAny, wrongForVersion, API_NAME, ensureDeps, missingDeps, providedIds, hardDeps, bundledFor, loadManifest, isAstral, PROJECTS, BUILTIN };
