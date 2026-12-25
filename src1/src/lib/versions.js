// Versioni supportate da Astral Client: solo queste tre (niente elenco completo dal manifest).
// Il manifest ufficiale Mojang serve ancora per scaricare il JSON della versione scelta.
const { getJson } = require('./net');
const MANIFEST = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json';

// Ordine = ordine nel selettore. "tag" sceglie l'etichetta mostrata sotto il numero.
const SUPPORTED = [
  { id: '1.8.9', tag: 'pvp' },
  { id: '1.21.11', tag: 'recommended' },
  { id: '26.4', tag: 'latest' }
];
const SUPPORTED_IDS = SUPPORTED.map((v) => v.id);
const DEFAULT_VERSION = '1.21.11';
const LATEST_VERSION = '26.4';

// Versione salvata non più supportata -> 1.21.11
const normalizeVersion = (id) => (SUPPORTED_IDS.includes(id) ? id : DEFAULT_VERSION);

let cache = null;
async function manifest() {
  if (!cache) cache = await getJson(MANIFEST);
  return cache;
}

// Nessuna richiesta di rete: l'elenco è fisso
async function listReleases() {
  return {
    latest: LATEST_VERSION,
    recommended: DEFAULT_VERSION,
    list: SUPPORTED.map((v) => ({ id: v.id, tag: v.tag, loader: loaderFor(v.id), pvp: v.id === '1.8.9' }))
  };
}

async function versionJson(id) {
  const m = await manifest();
  const v = m.versions.find((x) => x.id === id);
  if (!v) throw new Error('unknown_version');
  return getJson(v.url);
}

// Fabric per 1.14+ (e nuove versioni 26.x), Legacy Fabric per 1.8.9 (1.7.10 - 1.13.2)
function loaderFor(id) {
  const m = /^1\.(\d+)/.exec(id);
  if (!m) return 'fabric';                 // es. 26.4 (nuovo schema di versioni)
  return Number(m[1]) >= 14 ? 'fabric' : 'legacy-fabric';
}

module.exports = { listReleases, versionJson, loaderFor, normalizeVersion, SUPPORTED_IDS, DEFAULT_VERSION, LATEST_VERSION };
