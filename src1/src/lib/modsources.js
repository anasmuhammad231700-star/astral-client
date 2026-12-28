// Sorgenti del browser mod (v1.5): Modrinth (API pubblica) e CurseForge (tramite il proxy del Worker).
// Interfaccia comune: search / project / plan. Qui vive anche la logica "pura" (senza rete) che decide
// a quale sorgente appartiene una mod installata e come la gestisce il lancio, così è testabile.
const modrinth = require('./modrinth');
const curseforgeLib = require('./curseforge');

const SOURCES = ['modrinth', 'curseforge'];
const normalizeSource = (s) => (SOURCES.includes(s) ? s : 'modrinth');
// Una mod installata appartiene a CurseForge se lo dice il record o se l'id ha il prefisso "cf:"
const sourceOf = (m) => (m && (m.source === 'curseforge' || /^cf:\d+$/.test(String(m.projectId || ''))) ? 'curseforge' : 'modrinth');

// Record salvato in profile.extraMods per un elemento del piano di installazione
function extraEntry(item, prev, mcVersion) {
  const base = {
    projectId: item.projectId, slug: item.slug, title: item.title, filename: item.filename,
    dependency: prev ? !!(prev.dependency && item.dependency) : !!item.dependency,
    source: item.source === 'curseforge' ? 'curseforge' : 'modrinth'
  };
  if (item.icon) base.icon = item.icon;
  if (base.source === 'curseforge') {
    // file CurseForge fissato: valido solo per la versione per cui è stato scelto
    Object.assign(base, { cfId: item.cfId, fileId: item.fileId, url: item.url, sha1: item.sha1, mcVersion });
  }
  return base;
}

// Aggiorna la lista extraMods dopo un'installazione (sostituisce i record degli stessi progetti)
function mergeExtra(extraMods, items, mcVersion) {
  const list = Array.isArray(extraMods) ? extraMods : [];
  const real = items.filter((i) => !i.provided);
  const out = list.filter((m) => !real.some((i) => i.projectId === m.projectId));
  for (const it of real) out.push(extraEntry(it, list.find((m) => m.projectId === it.projectId), mcVersion));
  // librerie fornite dal launcher (es. Fabric API richiesta da una mod CurseForge): restano come dipendenza Modrinth
  for (const it of items.filter((i) => i.provided)) {
    if (!out.some((m) => m.projectId === it.projectId)) out.push({ projectId: it.projectId, slug: it.slug, title: it.title, filename: '', dependency: true, source: 'modrinth' });
  }
  return out;
}

// File da rimuovere quando un progetto passa a un file nuovo (aggiornamento) o viene disinstallato
function staleFiles(extraMods, items) {
  const out = [];
  for (const it of items) {
    const prev = (extraMods || []).find((m) => m.projectId === it.projectId);
    if (prev && prev.filename && prev.filename !== it.filename) out.push(prev.filename);
  }
  return out;
}

// Al lancio: le mod Modrinth si risolvono per la versione del profilo (radici); quelle CurseForge sono file fissati
// e valgono solo se scelte per questa stessa versione.
function splitForLaunch(extraMods, mcVersion, isBlocked = () => false) {
  const modrinthRoots = []; const cfFiles = [];
  for (const m of Array.isArray(extraMods) ? extraMods : []) {
    if (!m || isBlocked(m.slug, m.title)) continue;
    if (sourceOf(m) === 'curseforge') {
      if (m.mcVersion === mcVersion && m.url && m.sha1 && m.filename) cfFiles.push({ filename: m.filename, url: m.url, sha1: m.sha1 });
    } else if (m.projectId) modrinthRoots.push(m.projectId);
  }
  return { modrinthRoots, cfFiles };
}

function create({ fetchImpl, cfBase } = {}) {
  const curseforge = curseforgeLib.create({ fetchImpl, base: cfBase });
  const impl = {
    modrinth: {
      name: 'modrinth',
      available: async () => true,
      search: (a) => modrinth.search(a),
      project: (id) => modrinth.project(id),
      plan: (a) => modrinth.plan(a)
    },
    curseforge
  };
  const get = (name) => impl[normalizeSource(name)];

  async function status() {
    return { modrinth: true, curseforge: await curseforge.available() };
  }

  // Aggiornamenti delle mod installate dal browser: confronta il file installato con il migliore per la versione.
  async function updates(extraMods, mcVersion, loader) {
    const list = (Array.isArray(extraMods) ? extraMods : []).filter((m) => m && !m.dependency && m.filename).slice(0, 60);
    const out = [];
    let i = 0;
    const worker = async () => {
      while (i < list.length) {
        const m = list[i++];
        try {
          if (sourceOf(m) === 'curseforge') {
            if (m.mcVersion !== mcVersion) continue;
            const f = await curseforge.bestFile(m.cfId || String(m.projectId).slice(3), mcVersion, 'mod', loader);
            if (f && f.id !== m.fileId && f.fileName !== m.filename) out.push({ projectId: m.projectId, source: 'curseforge', from: m.filename, to: f.fileName });
          } else {
            const v = await modrinth.bestVersion(m.projectId, mcVersion, 'mod', loader);
            const f = v && modrinth.fileOf(v);
            if (f && f.filename !== m.filename) out.push({ projectId: m.projectId, source: 'modrinth', from: m.filename, to: f.filename, version: v.version_number || '' });
          }
        } catch { /* sorgente non raggiungibile: nessun aggiornamento segnalato */ }
      }
    };
    await Promise.all([worker(), worker(), worker(), worker()]);
    return out;
  }

  return { SOURCES, get, status, updates, curseforge };
}

module.exports = { create, SOURCES, normalizeSource, sourceOf, extraEntry, mergeExtra, staleFiles, splitForLaunch };
