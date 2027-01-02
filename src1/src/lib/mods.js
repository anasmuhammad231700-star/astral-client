// Scarica le mod attive da Modrinth per la versione scelta (licenze aperte,
// download diretto dai server Modrinth) e copia le mod Astral incluse.
const fs = require('fs');
const path = require('path');
const { getJson, download } = require('./net');
const { loaderFor } = require('./versions');

const API = 'https://api.modrinth.com/v2';

// Catalogo mod: per versioni moderne (fabric) e per 1.7-1.13 (legacy-fabric)
const CATALOG = {
  'fabric-api':        { loaders: ['fabric'] },
  'sodium':            { loaders: ['fabric'] },
  'lithium':           { loaders: ['fabric'] },
  'ferrite-core':      { loaders: ['fabric'] },
  'entityculling':     { loaders: ['fabric'] },
  'immediatelyfast':   { loaders: ['fabric'] },
  'dynamic-fps':       { loaders: ['fabric'] },
  'zoomify':           { loaders: ['fabric'] },
  'modmenu':           { loaders: ['fabric'] },
  'appleskin':         { loaders: ['fabric'] },
  'iris':              { loaders: ['fabric'] },
  'moreculling': { loaders: ['fabric'] },
  'badoptimizations': { loaders: ['fabric'] },
  'krypton': { loaders: ['fabric'] },
  'modernfix': { loaders: ['fabric'] },
  'sodium-extra': { loaders: ['fabric'] },
  'reeses-sodium-options': { loaders: ['fabric'] },
  'cull-leaves': { loaders: ['fabric'] },
  'clumps': { loaders: ['fabric'] },
  'c2me-fabric': { loaders: ['fabric'] },
  'scalablelux': { loaders: ['fabric'] },
  'vulkanmod': { loaders: ['fabric'] },

  'legacy-fabric-api': { loaders: ['legacy-fabric'] },
  'ksyxis':            { loaders: ['legacy-fabric'] },
  'phosphor-legacy':   { loaders: ['legacy-fabric'] },
  'menufpsunlocker':   { loaders: ['legacy-fabric'] }
};

async function resolveLegacyUnused(slug, loader, mcVersion) {
  const q = new URLSearchParams({
    loaders: JSON.stringify([loader]),
    game_versions: JSON.stringify([mcVersion])
  });
  const versions = await getJson(`${API}/project/${slug}/version?${q}`);
  const v = versions.find((x) => x.version_type === 'release') || versions[0];
  if (!v) return null;
  const f = v.files.find((x) => x.primary) || v.files[0];
  return { filename: f.filename, url: f.url, sha1: f.hashes.sha1 };
}

// Risolve una lista di progetti + TUTTE le dipendenze obbligatorie (ricorsive).
// Una mod la cui dipendenza non esiste per questa versione viene scartata,
// così Fabric non si blocca con "Incompatible mods found".
async function resolveWithDeps(roots, mcVersion, { exclude = null } = {}) {
  const { bestVersion, fileOf, isBlocked } = require('./modrinth');
  const nodes = new Map(); // key -> { v, file, deps: [keys], ok }
  const keyOf = (v) => v.project_id;
  const { getJson } = require('./net');
  async function visit(id, depth, pin) {
    if (depth > 6) return null;
    let v;
    // dipendenza con versione esatta (es. Iris -> Sodium x.y): la rispettiamo
    if (pin) { try { v = await getJson(`${API}/version/${encodeURIComponent(pin)}`); } catch { v = null; } }
    if (v && !(v.game_versions || []).includes(mcVersion)) v = null;
    if (!v) { try { v = await bestVersion(id, mcVersion, 'mod'); } catch { v = null; } pin = null; }
    if (!v) return null;
    const key = keyOf(v);
    if (nodes.has(key)) {
      const n = nodes.get(key);
      if (pin && !n.pinned && n.v.id !== v.id) {
        const f = fileOf(v);
        if (f) { n.v = v; n.file = f; n.pinned = true; }
      }
      return key;
    }
    const file = fileOf(v);
    const pf = require('./polyfrost');
    // OneConfig / Polyfrost e chi li richiede: mai installati (anche come dipendenza); chi ne dipende cade a cascata
    const poly = pf.BLOCKED_IDS.has(v.project_id) || pf.requiresBlocked(v) || pf.isBlockedBundleFile({ filename: file?.filename || '', name: v.name || '' });
    const node = { v, file, deps: [], ok: !!file && !poly && !isBlocked(v.name || '', file?.filename || ''), order: nodes.size, pinned: !!pin };
    nodes.set(key, node);
    for (const d of v.dependencies || []) {
      if (d.dependency_type !== 'required' || !d.project_id) continue;
      const dk = await visit(d.project_id, depth + 1, d.version_id || null);
      if (!dk) node.ok = false; else node.deps.push(dk);
    }
    return key;
  }
  const rootKeys = [];
  for (const r of roots) {
    // radice: id/slug, oppure { id, pin } (versione fissata, es. FPS Boost da perf-mods.json)
    const k = r && typeof r === 'object' ? await visit(r.id, 0, r.pin || null) : await visit(r, 0);
    if (k) rootKeys.push(k); else console.warn('mod non disponibile', r, mcVersion);
  }
  // mod dichiarate incompatibili su Modrinth: vince quella richiesta per prima
  // (le mod base del profilo vengono prima dei pacchetti), l'altra viene scartata
  const incompatibleWith = (a, b) => (a.v.dependencies || []).some((d) => d.dependency_type === 'incompatible' && d.project_id === b.v.project_id);
  const ordered = [...nodes.values()].sort((a, b) => a.order - b.order);
  for (const n of ordered) {
    if (!n.ok) continue;
    if (ordered.some((m) => m !== n && m.ok && m.order < n.order && (incompatibleWith(n, m) || incompatibleWith(m, n)))) {
      n.ok = false; console.warn('mod incompatibile scartata', n.v.project_id);
    }
  }
  // propaga i fallimenti: se una dipendenza non va, cade anche chi la richiede
  let changed = true;
  while (changed) {
    changed = false;
    for (const n of nodes.values()) {
      if (n.ok && n.deps.some((k) => !nodes.get(k)?.ok)) { n.ok = false; changed = true; }
    }
  }
  const out = new Map();
  const add = (k) => {
    const n = nodes.get(k);
    if (!n || !n.ok || out.has(k)) return;
    // progetto già fornito (con versione fissata) da un pacchetto mod: non lo duplichiamo
    if (!(exclude && exclude.has(k))) out.set(k, n.file);
    else out.set(k, null);
    n.deps.forEach(add);
  };
  rootKeys.forEach(add);
  return [...out.values()].filter(Boolean);
}

// Id Modrinth delle mod di rendering che VulkanMod sostituisce (FPS Boost usa gli id, il catalogo gli slug)
// Sodium e mod che con VulkanMod non funzionano (Sodium, Iris, Sodium Extra, Reese's, ImmediatelyFast, More Culling, Cull Leaves,
// BadOptimizations, Entity Culling + v1.6: Cubes Without Borders, Gnetum, Resourcify)
const VK_CONFLICT_IDS = ['AANobbMI', 'YL57xq9U', 'PtjYWJkn', 'Bh37bMuy', '5ZwdcRci', '51shyZVL', 'GNxdLCoP', 'g96Z4WVZ', 'NNAgCjsB', 'ETlrkaYF', '7MoE34WK', 'RLzHAoZe'];

// perfRoots: id Modrinth scelti con FPS Boost (perf-mods.json) per questa versione
// Jar Astral HUD più recente per questa versione tra le cartelle locali (aggiornamenti + incluse nell'exe) -> { f, d } | null
const verOf = (f) => (/-(\d+(?:\.\d+)*)-mc/.exec(f)?.[1] || '0').split('.').map(Number);
const newer = (a, b) => { const x = verOf(a), y = verOf(b); for (let i = 0; i < Math.max(x.length, y.length); i++) { if ((x[i] || 0) !== (y[i] || 0)) return (x[i] || 0) > (y[i] || 0); } return false; };
function bestAstralJar(bundledDir, mcVersion) {
  const dirs = (Array.isArray(bundledDir) ? bundledDir : [bundledDir]).filter((d) => d && fs.existsSync(d));
  const found = dirs.flatMap((d) => fs.readdirSync(d).filter((f) => f.startsWith('astral-hud-') && f.endsWith(`-mc${mcVersion}.jar`)).map((f) => ({ f, d })));
  return found.reduce((b, x) => (!b || newer(x.f, b.f) ? x : b), null);
}

// Senza internet: copia solo il jar Astral HUD locale (le altre mod già scaricate restano come sono, niente download).
// Toglie le altre copie di Astral HUD (due copie = crash di Fabric). Ritorna il nome del jar o null.
function syncLocalAstral({ gameDir, mcVersion, enabled = {}, bundledDir }) {
  if (enabled['astral-hud'] === false) return null;
  const best = bestAstralJar(bundledDir, mcVersion);
  if (!best) return null;
  const modsDir = path.join(gameDir, 'mods');
  fs.mkdirSync(modsDir, { recursive: true });
  for (const f of fs.readdirSync(modsDir)) if (f.startsWith('astral-hud-') && f.endsWith('.jar') && f !== best.f) fs.unlinkSync(path.join(modsDir, f));
  fs.copyFileSync(path.join(best.d, best.f), path.join(modsDir, best.f));
  return best.f;
}

async function syncMods({ gameDir, mcVersion, enabled, extraMods = [], perfRoots = [], bundlePlan = null, bundledDir, onProgress, renderer = 'sodium' }) {
  const loader = loaderFor(mcVersion);
  const modsDir = path.join(gameDir, 'mods');   // ogni versione ha la sua istanza: niente conflitti
  fs.mkdirSync(modsDir, { recursive: true });

  // Mod Astral per questa versione?
  // se nella cartella ci sono più versioni di Astral HUD per la stessa MC, solo la più recente
  // (due copie della stessa mod = crash di Fabric)
  const best = enabled['astral-hud'] ? bestAstralJar(bundledDir, mcVersion) : null;
  const astralJars = best ? [best.f] : [];
  const astralSrc = best ? best.d : null;

  // Con un pacchetto Astral attivo le mod base del launcher non si aggiungono:
  // restano solo Astral HUD e la sua Fabric API, così non ci sono doppioni o conflitti con il pacchetto.
  const useBundles = !!(bundlePlan && bundlePlan.any);
  const wanted = useBundles ? [] : Object.keys(CATALOG).filter((s) => enabled[s] && CATALOG[s].loaders.includes(loader));
  if (!useBundles && enabled.iris && loader === 'fabric' && !wanted.includes('sodium')) wanted.push('sodium');
  // v1.6: il renderer lo decide la scelta del profilo (FPS Boost > Renderer), non più l'interruttore "vulkanmod":
  // Sodium (consigliato) oppure VulkanMod (sperimentale). Mai i due insieme.
  { const i = wanted.indexOf('vulkanmod'); if (i >= 0) wanted.splice(i, 1); }
  if (renderer === 'vulkanmod' && loader === 'fabric') wanted.push('vulkanmod');
  // VulkanMod sostituisce tutto il renderer OpenGL: le mod che toccano il rendering vanno tolte,
  // altrimenti il gioco crasha all'avvio. Le ottimizzazioni lato logica (Lithium, FerriteCore,
  // C2ME, ScalableLux, Krypton, Dynamic FPS) restano e si sommano al guadagno di Vulkan.
  // VulkanMod solo dove esiste una build per questa versione (es. 1.21.11, non 26.4):
  // altrimenti si tengono Sodium e le altre mod di rendering
  if (wanted.includes('vulkanmod')) {
    let vkOk = false;
    try { vkOk = !!(await require('./modrinth').bestVersion('vulkanmod', mcVersion, 'mod')); } catch { vkOk = false; }
    if (!vkOk) wanted.splice(wanted.indexOf('vulkanmod'), 1);
  }
  if (wanted.includes('vulkanmod')) {
    const VK_CONFLICTS = ['sodium', 'iris', 'sodium-extra', 'reeses-sodium-options', 'immediatelyfast', 'moreculling', 'cull-leaves', 'badoptimizations', 'entityculling'];
    for (const c of VK_CONFLICTS) { const i = wanted.indexOf(c); if (i >= 0) wanted.splice(i, 1); }
    // VulkanMod per prima: se una mod del pacchetto è incompatibile, cade quella e non Vulkan
    wanted.splice(wanted.indexOf('vulkanmod'), 1); wanted.unshift('vulkanmod');
  }
  // Astral HUD ha già lo zoom (tasto C): niente doppioni
  if (astralJars.length) { const i = wanted.indexOf('zoomify'); if (i >= 0) wanted.splice(i, 1); }
  // Astral HUD richiede Fabric API
  if (astralJars.length && loader === 'fabric' && !wanted.includes('fabric-api')) wanted.push('fabric-api');
  if (astralJars.length && loader === 'legacy-fabric' && !wanted.includes('legacy-fabric-api')) wanted.push('legacy-fabric-api');

  const { isBlocked } = require('./modrinth');
  const fromBundles = useBundles ? bundlePlan.roots : [];
  // FPS Boost: con VulkanMod attivo le mod di rendering (Sodium & co.) non si aggiungono, altrimenti crash
  const vk = wanted.includes('vulkanmod');
  const perf = (Array.isArray(perfRoots) ? perfRoots : []).filter((r) => !(vk && VK_CONFLICT_IDS.includes(typeof r === 'object' ? r.id : r)));
  const { modrinthRoots, cfFiles } = require('./modsources').splitForLaunch(extraMods, mcVersion, isBlocked);
  const roots = [...wanted, ...perf, ...fromBundles, ...modrinthRoots];
  onProgress?.(5, 'Modrinth');
  // v1.6: i file dei pacchetti seguono il renderer (con VulkanMod niente Sodium & co., con Sodium niente VulkanMod)
  const exact = (useBundles ? bundlePlan.exact : []).filter((f) => (vk ? !VK_CONFLICT_IDS.includes(f.project) : f.project !== 'JYQhtZtO'));
  const exclude = new Set(exact.flatMap((f) => [f.project, f.pkg]).filter(Boolean));
  const pf = require('./polyfrost');
  const files = [...exact.filter((f) => f.folder === 'mods' && !pf.isBlockedBundleFile({ ...f, ...f.file }) && !pf.BLOCKED_IDS.has(f.project)).map((f) => f.file),
    ...(await resolveWithDeps(roots, mcVersion, { exclude })),
    ...cfFiles];   // file CurseForge fissati (scelti nel browser per questa versione), verificati con sha1

  // resource pack / shader pack del pacchetto (solo se mancano)
  for (const f of exact.filter((x) => x.folder !== 'mods')) {
    try { await download(f.file.url, path.join(gameDir, f.folder, f.file.filename), f.file.sha1); } catch (e) { console.warn('pack skip', f.file.filename, e.message); }
  }
  // override del pacchetto: regole di compatibilità per Fabric Loader (unite a quelle già presenti)
  if (useBundles) {
    for (const [rel, data] of Object.entries(bundlePlan.overrides || {})) {
      const dest = path.join(gameDir, rel);
      let cur = {};
      try { cur = JSON.parse(fs.readFileSync(dest, 'utf8')); } catch {}
      const merged = { version: data.version || cur.version || 1, overrides: { ...(cur.overrides || {}), ...data.overrides } };
      fs.mkdirSync(path.dirname(dest), { recursive: true });
      fs.writeFileSync(dest, JSON.stringify(merged, null, 2));
    }
  }

  const keep = new Set();
  // mod già tolte dal controllo anti-crash (stesso file = stesso problema): non si riscaricano
  let blocked = new Set();
  try { blocked = require('./modcheck').blockedFiles(gameDir); } catch {}
  // v1.6: mod spostate in mods-disabled-conflicts/ (scelta dell'utente): non si riscaricano finché non le ripristina
  try { for (const f of require('./compat').blockedFiles(gameDir)) blocked.add(f); } catch {}
  // v1.6.3: le API richieste da Astral HUD non sono mai bloccate (Fabric API / Legacy Fabric API)
  if (astralJars.length) { const { API_NAME } = require('./astraldeps'); for (const f of [...blocked]) if (API_NAME.test(f)) blocked.delete(f); }
  let i = 0;
  for (const file of files) {
    onProgress?.(Math.round(10 + (i++ / Math.max(files.length, 1)) * 85), file.filename);
    if (keep.has(file.filename) || blocked.has(file.filename)) continue;
    try {
      await download(file.url, path.join(modsDir, file.filename), file.sha1, file.sha512);
      keep.add(file.filename);
    } catch (e) {
      // v1.6.2: download fallito (rete, Modrinth giù): la copia già presente NON va cancellata dalla pulizia qui sotto
      // (prima spariva anche la Fabric API / Legacy Fabric API già installata e Astral HUD restava senza dipendenza)
      if (fs.existsSync(path.join(modsDir, file.filename))) keep.add(file.filename);
      console.warn('mod skip', file.filename, e.message);
    }
  }

  for (const f of astralJars) {
    fs.copyFileSync(path.join(astralSrc, f), path.join(modsDir, f));
    keep.add(f);
  }

  // Rimuove le mod disattivate o vecchie
  // v1.6.3: mai un jar che fornisce una dipendenza obbligatoria di Astral HUD, se nessun jar tenuto la fornisce già
  const D = require('./astraldeps');
  const need = new Set(astralJars.flatMap((f) => D.hardDeps(path.join(modsDir, f)).map((d) => (d === 'fabric' ? 'fabric-api' : d))));
  const covered = (id) => [...keep].some((k) => !D.isAstral(k) && fs.existsSync(path.join(modsDir, k)) && D.providesAny(path.join(modsDir, k), new Set([id])));
  // v1.6.4 Mod aggiunte a mano (jar messi dall'utente in mods/, es. scaricati da Modrinth): NON si cancellano più.
  // Bug 1.6.3: qui veniva cancellato ogni jar non scaricato dal launcher in questo avvio, quindi la mod messa a mano
  // spariva a ogni avvio ("metto il file dentro ma la mod non arriva"). Ora si tolgono solo i file che il launcher
  // stesso aveva messo (registro .astral-managed.json). Primo avvio senza registro: si toglie solo una copia vecchia di
  // una mod che il launcher ha appena rimesso (stesso id mod = doppione) e i vecchi Astral HUD; il resto resta.
  const managed = readManaged(modsDir);
  const keptIds = managed ? null : new Set([...keep].flatMap((k) => modIdsOf(path.join(modsDir, k))));
  const launcherOwned = (f) => {
    if (/^astral-hud-/i.test(f)) return true;
    if (managed) return managed.has(f);
    return modIdsOf(path.join(modsDir, f)).some((id) => keptIds.has(id));
  };
  for (const f of fs.readdirSync(modsDir)) {
    if (!f.endsWith('.jar') || keep.has(f)) continue;
    if (!launcherOwned(f)) continue;   // mod dell'utente: resta dov'è
    if (need.size) {
      const gives = [...need].filter((id) => D.providesAny(path.join(modsDir, f), new Set([id])));
      if (gives.length && gives.some((id) => !covered(id)) && !D.wrongForVersion(path.join(modsDir, f), mcVersion)) { keep.add(f); continue; }
    }
    fs.unlinkSync(path.join(modsDir, f));
  }
  writeManaged(modsDir, keep);
  onProgress?.(100);
  return modsDir;
}

// ---------- v1.6.4 registro dei jar messi dal launcher ----------
const MANAGED_FILE = '.astral-managed.json';
function readManaged(modsDir) {
  try {
    const j = JSON.parse(fs.readFileSync(path.join(modsDir, MANAGED_FILE), 'utf8'));
    return Array.isArray(j.files) ? new Set(j.files.filter((f) => typeof f === 'string' && f === path.basename(f))) : null;
  } catch { return null; }
}
function writeManaged(modsDir, files) {
  const list = [...files].filter((f) => f === path.basename(f) && fs.existsSync(path.join(modsDir, f))).sort();
  try { fs.writeFileSync(path.join(modsDir, MANAGED_FILE), JSON.stringify({ version: 1, files: list }, null, 2)); } catch (e) { console.warn('managed list', e.message); }
}
// id mod dichiarati dal jar (fabric.mod.json / mcmod.info); [] se non leggibile
function modIdsOf(file) {
  try {
    const zip = new (require('adm-zip'))(file);
    const e = zip.getEntry('fabric.mod.json');
    if (e) { const j = JSON.parse(zip.readAsText(e).replace(/^\uFEFF/, '')); return [j.id, ...(Array.isArray(j.provides) ? j.provides : [])].filter((x) => typeof x === 'string' && x); }
  } catch {}
  return [];
}
// Jar in mods/ che l'utente ha messo a mano (non messi dal launcher, non Astral HUD)
function userJars(gameDir) {
  const modsDir = path.join(gameDir, 'mods');
  if (!fs.existsSync(modsDir)) return [];
  const managed = readManaged(modsDir) || new Set();
  return fs.readdirSync(modsDir).filter((f) => /\.jar$/i.test(f) && !managed.has(f) && !/^astral-hud-/i.test(f)).sort((a, b) => a.localeCompare(b));
}

module.exports = { syncMods, syncLocalAstral, bestAstralJar, resolveWithDeps, CATALOG, readManaged, writeManaged, userJars, modIdsOf, MANAGED_FILE };
