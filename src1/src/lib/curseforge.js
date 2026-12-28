// CurseForge nel browser mod (v1.5). Il launcher NON contiene alcuna chiave API: tutte le richieste passano dal
// proxy del nostro Worker Cloudflare (/cf/v1/...), che aggiunge la chiave dal secret CF_API_KEY.
// Se il proxy non risponde (Worker non ancora aggiornato, secret mancante, rete) la sorgente risulta
// "non ancora disponibile" e l'interfaccia lo mostra senza errori.
const { isBlockedProject } = require('./modrinth');
const { UA } = require('./net');

const PROXY = 'https://astral-cosmetics.anasmuhammad231700.workers.dev/cf';
const CLASS = { mod: 6, resourcepack: 12 };
// ModLoaderType di CurseForge: 4 = Fabric. CurseForge non ha un tipo "Legacy Fabric": per 1.8.9 si filtra per
// Fabric + versione 1.8.9 (le mod Legacy Fabric su CurseForge sono pubblicate così).
const LOADER_TYPE = { fabric: 4, 'legacy-fabric': 4 };
const SORT = { relevance: 1, popularity: 2, downloads: 6, updated: 3, newest: 11 };
// Hosting file ufficiale di CurseForge: nessun altro host viene scaricato
const FILE_HOST = /^https:\/\/(edge|mediafilez|media)\.forgecdn\.net\//;
const IMG_HOST = /^https:\/\/media\.forgecdn\.net\//;
// Librerie già fornite dal launcher tramite Modrinth: non le scarichiamo due volte (doppia Fabric API = crash)
// (per id noto e, per sicurezza, anche per slug dopo aver letto il progetto)
const PROVIDED_SLUG = {
  'fabric-api': { projectId: 'P7dR8mSH', slug: 'fabric-api', title: 'Fabric API' },
  'legacy-fabric-api': { projectId: '9CJED7xi', slug: 'legacy-fabric-api', title: 'Legacy Fabric API' }
};
const PROVIDED = { 306612: PROVIDED_SLUG['fabric-api'] };
const REL_REQUIRED = 3;
const SAFE_NAME = /^[\w.+\-() [\]]+\.(jar|zip)$/i;

function create({ fetchImpl, base = PROXY, timeoutMs = 8000 } = {}) {
  const f = fetchImpl || ((...a) => fetch(...a));
  let downUntil = 0;

  async function call(path, { method = 'GET', body } = {}) {
    if (Date.now() < downUntil) throw new Error('cf_unavailable');
    const ac = new AbortController(); const t = setTimeout(() => ac.abort(), timeoutMs);
    let r;
    try {
      r = await f(base + path, {
        method, signal: ac.signal, body: body ? JSON.stringify(body) : undefined,
        headers: { 'User-Agent': UA, accept: 'application/json', ...(body ? { 'content-type': 'application/json' } : {}) }
      });
    } catch { downUntil = Date.now() + 60e3; throw new Error('cf_unavailable'); } finally { clearTimeout(t); }
    if (r.status === 404 && /\/v1\/mods\/\d+/.test(path)) throw new Error('no_compatible_version');
    // proxy assente (Worker vecchio -> 404 sulla ricerca), secret mancante (503), limite, errori: "non disponibile"
    if (!r.ok) { if (r.status !== 429) downUntil = Date.now() + 60e3; throw new Error(r.status === 429 ? 'cf_rate' : 'cf_unavailable'); }
    const d = await r.json().catch(() => null);
    if (!d || typeof d !== 'object') throw new Error('cf_unavailable');
    return d;
  }

  // Disponibilità: una ricerca minima. Mai eccezioni.
  async function available() {
    try { await call('/v1/mods/search?classId=6&pageSize=1'); return true; } catch { return false; }
  }

  const iconOf = (m) => { const u = m && m.logo && (m.logo.thumbnailUrl || m.logo.url); return typeof u === 'string' && IMG_HOST.test(u) ? u : null; };
  function mapMod(m) {
    return {
      id: `cf:${m.id}`, cfId: m.id, slug: m.slug, title: m.name, description: m.summary || '',
      author: (m.authors && m.authors[0] && m.authors[0].name) || '', downloads: Math.round(m.downloadCount || 0), follows: 0,
      icon: iconOf(m), categories: (m.categories || []).map((c) => c.name).filter(Boolean).slice(0, 3),
      updated: m.dateModified || null, source: 'curseforge',
      url: (m.links && typeof m.links.websiteUrl === 'string' && /^https:\/\/www\.curseforge\.com\//.test(m.links.websiteUrl)) ? m.links.websiteUrl : null
    };
  }
  const blocked = (m) => isBlockedProject({ slug: m.slug, title: m.name, description: m.summary, author: (m.authors || []).map((a) => a.name).join(' ') });

  async function search({ query = '', type = 'mod', mcVersion, loader = 'fabric', offset = 0, sort, limit = 30 }) {
    const q = new URLSearchParams({
      classId: String(CLASS[type] || CLASS.mod), gameVersion: mcVersion, searchFilter: String(query).slice(0, 80),
      sortField: String(SORT[sort] || (query ? SORT.relevance : SORT.popularity)), sortOrder: 'desc',
      pageSize: String(Math.max(1, Math.min(50, Number(limit) || 30))), index: String(Math.max(0, Number(offset) || 0))
    });
    if (type !== 'resourcepack' && LOADER_TYPE[loader]) q.set('modLoaderType', String(LOADER_TYPE[loader]));
    const d = await call(`/v1/mods/search?${q}`);
    const hits = (d.data || []).filter((m) => m && Number.isInteger(m.id) && !blocked(m)).map(mapMod);
    return { hits, total: Math.min((d.pagination && d.pagination.totalCount) || hits.length, 10000) };
  }

  async function mod(id) {
    const d = await call(`/v1/mods/${Number(id)}`);
    if (!d.data) throw new Error('no_compatible_version');
    if (blocked(d.data)) throw new Error('blocked_mod');
    return d.data;
  }
  async function project(id) { return mapMod(await mod(String(id).replace(/^cf:/, ''))); }

  const sha1Of = (file) => { const h = (file.hashes || []).find((x) => x.algo === 1); return h && /^[0-9a-f]{40}$/i.test(h.value) ? h.value.toLowerCase() : null; };
  // Migliore file per versione + loader: release (1) prima di beta (2) e alpha (3), il più recente
  async function bestFile(cfId, mcVersion, type, loader) {
    const q = new URLSearchParams({ gameVersion: mcVersion, pageSize: '50' });
    if (type !== 'resourcepack' && LOADER_TYPE[loader]) q.set('modLoaderType', String(LOADER_TYPE[loader]));
    const d = await call(`/v1/mods/${Number(cfId)}/files?${q}`);
    const files = (d.data || []).filter((x) => x && x.isAvailable !== false && (x.gameVersions || []).includes(mcVersion));
    files.sort((a, b) => (a.releaseType - b.releaseType) || (Date.parse(b.fileDate || 0) - Date.parse(a.fileDate || 0)));
    return files[0] || null;
  }
  function fileInfo(file) {
    if (!file.downloadUrl) throw new Error('cf_no_download');          // l'autore non consente download da terze parti
    if (!FILE_HOST.test(file.downloadUrl) || !SAFE_NAME.test(file.fileName || '')) throw new Error('no_compatible_version');
    const sha1 = sha1Of(file);
    if (!sha1) throw new Error('no_compatible_version');                // niente hash = niente download
    return { filename: file.fileName, url: file.downloadUrl, sha1, fileId: file.id };
  }

  // Piano: la mod + dipendenze obbligatorie (ricorsive). Le librerie del launcher vengono segnate come "provided".
  async function plan({ projectId, mcVersion, type = 'mod', loader = 'fabric' }) {
    const out = []; const seen = new Set();
    async function visit(cfId, isDep, depth) {
      if (seen.has(cfId) || depth > 6) return;
      seen.add(cfId);
      if (PROVIDED[cfId]) { out.push({ ...PROVIDED[cfId], source: 'modrinth', dependency: true, provided: true, filename: '' }); return; }
      const m = await mod(cfId);
      if (isDep && PROVIDED_SLUG[m.slug]) { out.push({ ...PROVIDED_SLUG[m.slug], source: 'modrinth', dependency: true, provided: true, filename: '' }); return; }
      const file = await bestFile(cfId, mcVersion, type, loader);
      if (!file) { if (isDep) throw new Error(`dependency_unavailable:${m.name}`); throw new Error('no_compatible_version'); }
      out.push({ projectId: `cf:${m.id}`, cfId: m.id, slug: m.slug, title: m.name, versionNumber: file.displayName || '',
        ...fileInfo(file), dependency: isDep, source: 'curseforge', icon: iconOf(m) });
      if (type === 'resourcepack') return;
      for (const dep of file.dependencies || []) {
        if (dep.relationType === REL_REQUIRED && Number.isInteger(dep.modId)) await visit(dep.modId, true, depth + 1);
      }
    }
    await visit(Number(String(projectId).replace(/^cf:/, '')), false, 0);
    return out;
  }

  return { name: 'curseforge', available, search, project, plan, bestFile, fileInfo };
}

module.exports = { create, PROXY, PROVIDED, LOADER_TYPE };
