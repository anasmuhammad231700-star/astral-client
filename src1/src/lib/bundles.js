// Pacchetti Astral ("bundle"): catalogo per versione -> pacchetto (HUD, Performance, QoL, Utility...) -> file con
// flag enabled / hidden / type (dati in src/lib/astral-bundles.json, derivati da un catalogo pubblico di pacchetti
// Fabric e ripuliti: nessuna mod Polyfrost/OneConfig, vedi polyfrost.js).
// - selezione per profilo+versione = insieme di chiavi "bundle|pacchetto" dei file visibili;
//   un pacchetto è "preso" se almeno un suo file visibile è selezionato; i file nascosti seguono il pacchetto;
//   accendere un pacchetto seleziona i suoi file predefiniti (enabled && !hidden), spegnerlo li toglie tutti;
//   spegnere/accendere una mod vale in tutti i pacchetti presi che la contengono.
// Versioni senza catalogo esatto: si usa il catalogo della versione più vicina e ogni progetto
// viene cercato su Modrinth per versione + loader (quelli assenti spariscono, dipendenze al lancio).
const fs = require('fs');
const path = require('path');
const { getJson, pool } = require('./net');
const { loaderFor } = require('./versions');

const API = 'https://api.modrinth.com/v2';
const polyfrost = require('./polyfrost');
// Fix v1.5: OneConfig e le mod Polyfrost (e chi le richiede) non entrano MAI nei pacchetti, su nessuna versione.
// Il filtro gira qui al caricamento anche se il file dati venisse rigenerato con quelle voci.
function sanitize(data) {
  const out = { ...data, versions: {} };
  for (const [v, x] of Object.entries(data.versions || {})) {
    const bundles = (x.bundles || []).map((a) => ({ ...a, name: `Astral ${a.category || 'Pack'}`,
      files: (a.files || []).filter((f) => !polyfrost.isBlockedBundleFile(f)) })).filter((a) => a.files.length);
    out.versions[v] = { ...x, bundles };
  }
  return out;
}
const DATA = sanitize(require('./astral-bundles.json'));
const KEY = /^[A-Za-z0-9_\-]{1,32}\|[A-Za-z0-9_.\-]{1,64}$/;
const FOLDERS = ['mods', 'resourcepacks', 'shaderpacks'];
const SAFE_NAME = /^[\w.+\-() \[\]%]+\.(jar|zip)$/i;

// ---- confronto versioni (1.21.11 > 1.21.2; 26.x dopo 1.x) ----
const vnum = (v) => String(v).split(/[.\-]/).map((x) => (/^\d+$/.test(x) ? Number(x) : 0));
function cmpVer(a, b) {
  const x = vnum(a), y = vnum(b);
  for (let i = 0; i < Math.max(x.length, y.length); i++) if ((x[i] || 0) !== (y[i] || 0)) return (x[i] || 0) - (y[i] || 0);
  return 0;
}

// Catalogo di riferimento per una versione: esatto se presente, altrimenti il più vicino
function sourceFor(mcVersion) {
  const loader = loaderFor(mcVersion);
  const exact = DATA.versions[mcVersion];
  if (exact && exact.loader === loader) return { version: mcVersion, exact: true, loader };
  const pool_ = Object.entries(DATA.versions).filter(([, x]) => (loader === 'fabric' ? x.loader === 'fabric' : x.loader !== 'fabric'));
  if (!pool_.length) return null;
  // la più vicina: preferisce la prima versione >= richiesta, altrimenti l'ultima disponibile
  const sorted = pool_.map(([v]) => v).sort(cmpVer);
  const up = sorted.find((v) => cmpVer(v, mcVersion) >= 0);
  return { version: up || sorted[sorted.length - 1], exact: false, loader };
}

const pkgId = (f) => f.project || f.id;
const bundleKey = (a) => String(a.category || a.id).replace(/[^A-Za-z0-9_\-]/g, '').slice(0, 32) || 'bundle';

// ---- selezione ----
const key = (bundle, pkg) => `${bundle}|${pkg}`;
function bundleTaken(archive, selected) {
  return archive.files.some((f) => !f.hidden && selected.has(key(archive.key, f.pkg)));
}
function setArchive(archive, on, selected) {
  const visible = archive.files.filter((f) => !f.hidden);
  if (!on) { for (const f of visible) selected.delete(key(archive.key, f.pkg)); return; }
  const defaults = visible.filter((f) => f.enabled);
  for (const f of (defaults.length ? defaults : visible)) selected.add(key(archive.key, f.pkg));
}
function sharedModKeys(archives, editedKey, pkg, selected) {
  return archives
    .filter((a) => a.key === editedKey || bundleTaken(a, selected))
    .filter((a) => a.files.some((f) => !f.hidden && f.pkg === pkg))
    .map((a) => key(a.key, pkg));
}
function toggleKeys(selected, keys) {
  if (keys.some((k) => selected.has(k))) keys.forEach((k) => selected.delete(k));
  else keys.forEach((k) => selected.add(k));
}
// File voluti: visibili se selezionati, nascosti se il bundle è preso; un pacchetto una sola volta
function wantedFiles(archives, selected) {
  const out = new Map();
  for (const a of archives) {
    const taken = bundleTaken(a, selected);
    for (const f of a.files) {
      const want = f.hidden ? taken : selected.has(key(a.key, f.pkg));
      if (want && !out.has(f.pkg)) out.set(f.pkg, { ...f, bundle: a.key });
    }
  }
  return [...out.values()];
}

// Stato salvato nel profilo: { "<versione mc>": ["HUD|AibBIVmj", ...] }
function cleanState(raw) {
  const out = {};
  if (!raw || typeof raw !== 'object' || Array.isArray(raw)) return out;
  for (const [v, keys] of Object.entries(raw).slice(0, 80)) {
    if (!/^[\w.\-]{1,32}$/.test(v) || !Array.isArray(keys)) continue;
    out[v] = [...new Set(keys.filter((k) => typeof k === 'string' && KEY.test(k)))].slice(0, 600);
  }
  return out;
}

// ---- catalogo risolto per una versione (cache in memoria + disco, 12 ore) ----
const TTL = 12 * 3600 * 1000;
const mem = new Map();
let cacheFile = null;
function setCacheDir(dir) { cacheFile = path.join(dir, 'bundles-cache-v3.json'); }   // v3: cache senza Polyfrost
function readDisk() { try { return JSON.parse(fs.readFileSync(cacheFile, 'utf8')); } catch { return {}; } }
function writeDisk(k, val) {
  if (!cacheFile) return;
  try {
    const all = readDisk();
    for (const x of Object.keys(all)) if (Date.now() - (all[x].at || 0) > TTL) delete all[x];
    all[k] = val;
    fs.mkdirSync(path.dirname(cacheFile), { recursive: true });
    fs.writeFileSync(cacheFile, JSON.stringify(all));
  } catch {}
}
const httpsIcon = (u) => (u && /^https:\/\/(cdn\.modrinth\.com|raw\.githubusercontent\.com)\//.test(u) ? u : null);

async function projectMeta(ids) {
  const out = new Map();
  for (let i = 0; i < ids.length; i += 100) {
    const chunk = ids.slice(i, i + 100);
    try {
      const r = await getJson(`${API}/projects?ids=${encodeURIComponent(JSON.stringify(chunk))}`);
      for (const p of r) out.set(p.id, p);
    } catch {}
  }
  return out;
}

async function catalogFor(mcVersion, { force = false } = {}) {
  const src = sourceFor(mcVersion);
  const loader = loaderFor(mcVersion);
  if (!src) return { version: mcVersion, loader, exact: false, source: null, bundles: [] };
  const ck = `${mcVersion}|${loader}|${DATA.fetchedAt}`;
  const hit = mem.get(ck) || (!force && cacheFile ? readDisk()[ck] : null);
  if (!force && hit && Date.now() - hit.at < TTL) { mem.set(ck, hit); return hit; }

  const { isBlocked, isBlockedProject, bestVersion, fileOf } = require('./modrinth');
  const base = DATA.versions[src.version].bundles;
  const ids = [...new Set(base.flatMap((a) => a.files.map((f) => f.project).filter(Boolean)))];
  const meta = await projectMeta(ids);
  let errors = 0;

  // versione senza catalogo esatto: quali progetti hanno davvero una build per questa versione + loader?
  const mapped = new Map();
  if (!src.exact) {
    const check = ids.filter((id) => {
      const p = meta.get(id);
      return p && (p.loaders || []).includes(loader) && (p.game_versions || []).includes(mcVersion);
    });
    await pool(check, 6, async (id) => {
      try { const v = await bestVersion(id, mcVersion, 'mod'); if (v && fileOf(v)) mapped.set(id, true); } catch { errors++; }
    });
  }

  const bundles = base.map((a) => {
    const files = [];
    for (const f of a.files) {
      const folder = f.path.split('/')[0];
      const name = f.path.split('/').pop();
      if (!FOLDERS.includes(folder) || !SAFE_NAME.test(name)) continue;
      if (src.exact && !/^https:\/\/(cdn\.modrinth\.com|github\.com)\//.test(f.url || '')) continue;
      const p = f.project ? meta.get(f.project) : null;
      if (isBlocked(name, f.name) || (p && isBlockedProject(p))) continue;
      if (polyfrost.isBlockedBundleFile(f) || (p && polyfrost.isBlockedProject(p))) continue;   // mai Polyfrost/OneConfig
      if (!src.exact && (folder !== 'mods' || !f.project || !mapped.get(f.project))) continue;
      files.push({
        pkg: pkgId(f), project: f.project, enabled: f.enabled, hidden: f.hidden, type: f.type, folder,
        title: f.name || p?.title || name.replace(/\.(jar|zip)$/i, ''), description: f.description || p?.description || '',
        icon: httpsIcon(f.icon || p?.icon_url),
        // file esatto (solo se il catalogo è per questa versione)
        ...(src.exact ? { file: { filename: name, url: f.url, sha1: f.sha1, size: f.size } } : {})
      });
    }
    const firstVisible = files.find((f) => !f.hidden && f.enabled && f.icon) || files.find((f) => f.icon);
    return { key: bundleKey(a), name: a.name, category: a.category, enabled: a.enabled, icon: firstVisible?.icon || null, files, overrides: a.overrides || {} };
  });
  const res = { at: Date.now(), version: mcVersion, loader, exact: src.exact, source: src.version, sourceLoader: DATA.versions[src.version].loader, bundles };
  if (!errors) { mem.set(ck, res); writeDisk(ck, res); }
  return res;
}

// Versione leggera per l'interfaccia (senza override e dati di download)
function forUi(cat) {
  return {
    version: cat.version, loader: cat.loader, exact: cat.exact, source: cat.source, sourceLoader: cat.sourceLoader,
    bundles: cat.bundles.map((b) => ({
      key: b.key, name: b.name, category: b.category, enabled: b.enabled, icon: b.icon,
      files: b.files.filter((f) => !f.hidden).map((f) => ({ pkg: f.pkg, title: f.title, description: f.description, icon: f.icon, enabled: f.enabled, type: f.type })),
      hiddenCount: b.files.filter((f) => f.hidden).length
    }))
  };
}

// Applica un'azione dell'interfaccia alla selezione (toggle pacchetto / toggle mod)
function applyAction(cat, keys, action) {
  const selected = new Set(keys || []);
  const a = cat.bundles.find((b) => b.key === action.bundle);
  if (!a) throw new Error('unknown_bundle');
  if (action.type === 'bundle') {
    const on = typeof action.on === 'boolean' ? action.on : !bundleTaken(a, selected);
    setArchive(a, on, selected);
  } else if (action.type === 'mod') {
    if (!a.files.some((f) => !f.hidden && f.pkg === action.pkg)) throw new Error('unknown_mod');
    toggleKeys(selected, sharedModKeys(cat.bundles, a.key, action.pkg, selected));
  } else throw new Error('bad_action');
  return [...selected];
}

// Piano di installazione per il lancio
function installPlan(cat, keys) {
  const selected = new Set(keys || []);
  const taken = cat.bundles.filter((b) => bundleTaken(b, selected));
  // difesa in profondità: anche da una cache vecchia non esce mai un file Polyfrost/OneConfig
  const files = wantedFiles(cat.bundles, selected).filter((f) => !polyfrost.isBlockedBundleFile({ ...f, ...(f.file || {}) }) && !polyfrost.BLOCKED_IDS.has(f.project));
  const overrides = {};
  for (const b of taken) {
    for (const [rel, text] of Object.entries(b.overrides || {})) {
      if (rel !== 'config/fabric_loader_dependencies.json') continue;   // l'unico override pubblicato
      try {
        const j = JSON.parse(text);
        overrides[rel] = overrides[rel] || { version: j.version || 1, overrides: {} };
        Object.assign(overrides[rel].overrides, j.overrides || {});
      } catch {}
    }
  }
  return {
    any: taken.length > 0,
    exact: files.filter((f) => f.file),               // file con versione e hash fissati dal bundle
    roots: files.filter((f) => !f.file && f.project).map((f) => f.project),  // da risolvere su Modrinth
    projects: new Set(files.map((f) => f.project).filter(Boolean)),
    overrides
  };
}

module.exports = { DATA, sanitize, catalogFor, forUi, applyAction, installPlan, cleanState, setCacheDir, sourceFor, bundleTaken, wantedFiles, setArchive, sharedModKeys, toggleKeys };
