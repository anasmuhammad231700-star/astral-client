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

module.exports = { ensureDeps, missingDeps, providedIds, hardDeps, bundledFor, loadManifest, isAstral, PROJECTS, BUILTIN };
