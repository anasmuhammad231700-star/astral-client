// Esplora Modrinth: ricerca mod / resource pack, risoluzione dipendenze obbligatorie
// e blocco delle mod da cheat (xray, killaura, ...). Tutto passa dal processo principale.
const { getJson } = require('./net');
const { loaderFor } = require('./versions');

const API = 'https://api.modrinth.com/v2';

// Parole vietate: Astral Client non mostra né installa mod da cheat
const BLOCK_COMPACT = ['xray', 'killaura', 'aimbot', 'autoclicker', 'baritone', 'wurst', 'liquidbounce',
  'meteorclient', 'aristois', 'triggerbot', 'clickcrystal', 'cheatutils', 'hackclient', 'autocrystal', 'crystalaura',
  'autototem', 'tracers', 'aimassist', 'optimalaim', 'freecamhack', 'nofall', 'antiknockback', 'velocityhack'];
// Nella descrizione cerchiamo solo i termini inequivocabili (le mod anti-ESP lato server restano visibili)
const BLOCK_DESC = ['xray', 'killaura', 'aimbot', 'autoclicker', 'triggerbot', 'baritone', 'crystalaura', 'autocrystal', 'autototem'];
const BLOCK_TOKENS = ['reach', 'esp', 'hack', 'hacks', 'cheat', 'cheats', 'nuker', 'scaffold', 'bhop'];

function isBlocked(...texts) {
  for (const raw of texts) {
    if (!raw) continue;
    const s = String(raw).toLowerCase();
    const compact = s.replace(/[^a-z0-9]/g, '');
    if (BLOCK_COMPACT.some((w) => compact.includes(w))) return true;
    const tokens = s.split(/[^a-z0-9]+/);
    if (tokens.some((tk) => BLOCK_TOKENS.includes(tk))) return true;
    if (/(perfect|long|extended|extra|far)reach|reach(hack|extend|it$)|hacks$|hackclient|cheatclient/.test(compact)) return true;
    if (tokens.some((tk) => tk.length > 3 && (tk.endsWith('esp') || tk.startsWith('esp')) && !/^esp(resso|ecial|anol|ana|ere)/.test(tk))) return true;
  }
  return false;
}
function isBlockedProject(p) {
  if (isBlocked(p.slug, p.title)) return true;
  if (require('./polyfrost').isBlockedProject(p)) return true;   // OneConfig / Polyfrost: mai (prendono Right Shift)
  const d = String(p.description || '').toLowerCase().replace(/[^a-z0-9 ]/g, '');
  return BLOCK_DESC.some((w) => d.split(/\s+/).some((tk) => tk === w || tk === w + 's'))
    || /auto ?clicker|kill ?aura|x ?ray (mod|hack|vision)/.test(d);
}

function loaderOf(mcVersion) { return loaderFor(mcVersion); }

const SORTS = { relevance: 'relevance', downloads: 'downloads', updated: 'updated', newest: 'newest', follows: 'follows' };
// Categorie Modrinth proposte nel browser (slug ufficiali)
const CATEGORIES = ['optimization', 'utility', 'library', 'decoration', 'equipment', 'social', 'storage', 'technology', 'worldgen', 'magic', 'adventure', 'food', 'mobs', 'transportation', 'game-mechanics'];

const CONTENT_CATS = new Set([...CATEGORIES, 'cursed', 'minigame', 'management', 'combat', 'blocks', 'entities', 'items', 'lightweight', 'realistic', 'simplistic', 'themed', 'tweaks', 'utility', 'vanilla-like', 'gui', 'fonts', 'audio', 'models', 'locale', 'core-shaders', 'environment']);
function mapHit(h) {
  return {
    id: h.project_id, slug: h.slug, title: h.title, description: h.description, author: h.author,
    downloads: h.downloads, follows: h.follows || 0,
    icon: h.icon_url && /^https:\/\/cdn\.modrinth\.com\//.test(h.icon_url) ? h.icon_url : null,
    // solo categorie di contenuto (niente loader come fabric/babric/ornithe...)
    categories: (h.display_categories || h.categories || []).filter((c) => CONTENT_CATS.has(c)).slice(0, 3),
    updated: h.date_modified || null, source: 'modrinth',
    url: `https://modrinth.com/${h.project_type === 'resourcepack' ? 'resourcepack' : 'mod'}/${encodeURIComponent(h.slug)}`
  };
}

async function search({ query = '', type = 'mod', mcVersion, loader, offset = 0, sort, category, limit = 30 }) {
  const facets = [[`project_type:${type === 'resourcepack' ? 'resourcepack' : 'mod'}`], [`versions:${mcVersion}`]];
  if (type !== 'resourcepack') facets.push([`categories:${loader || loaderOf(mcVersion)}`]);
  if (category && CATEGORIES.includes(category)) facets.push([`categories:${category}`]);
  const index = SORTS[sort] || (query ? 'relevance' : 'downloads');
  const q = new URLSearchParams({
    query: String(query).slice(0, 80), limit: String(Math.max(1, Math.min(50, Number(limit) || 30))), offset: String(Math.max(0, Number(offset) || 0)),
    index, facets: JSON.stringify(facets)
  });
  const r = await getJson(`${API}/search?${q}`);
  const hits = (r.hits || []).filter((h) => !isBlockedProject(h)).map(mapHit);
  return { hits, total: r.total_hits || 0 };
}

// Dettagli di un progetto per la scheda del browser (descrizione breve, link, licenza)
async function project(id) {
  const p = await getJson(`${API}/project/${encodeURIComponent(id)}`);
  if (isBlockedProject(p)) throw new Error('blocked_mod');
  return {
    id: p.id, slug: p.slug, title: p.title, description: p.description, downloads: p.downloads, follows: p.followers || 0,
    icon: p.icon_url && /^https:\/\/cdn\.modrinth\.com\//.test(p.icon_url) ? p.icon_url : null,
    categories: (p.categories || []).filter((c) => CONTENT_CATS.has(c)).slice(0, 4), license: (p.license && p.license.id) || '', updated: p.updated || null,
    source: 'modrinth', url: `https://modrinth.com/${p.project_type === 'resourcepack' ? 'resourcepack' : 'mod'}/${encodeURIComponent(p.slug)}`
  };
}

async function bestVersion(projectId, mcVersion, type, loader) {
  const q = new URLSearchParams({ game_versions: JSON.stringify([mcVersion]) });
  if (type !== 'resourcepack') q.set('loaders', JSON.stringify([loader || loaderOf(mcVersion)]));
  const versions = await getJson(`${API}/project/${encodeURIComponent(projectId)}/version?${q}`);
  return versions.find((v) => v.version_type === 'release') || versions[0] || null;
}

function fileOf(v) {
  const f = v.files.find((x) => x.primary) || v.files[0];
  if (!f || !/^https:\/\/cdn\.modrinth\.com\//.test(f.url)) return null;
  if (!/^[\w.+\-() \[\]]+\.(jar|zip)$/i.test(f.filename)) return null;
  return { filename: f.filename, url: f.url, sha1: f.hashes.sha1, sha512: f.hashes.sha512 || null };
}

// Piano di installazione: la mod scelta + tutte le dipendenze obbligatorie (ricorsive)
async function plan({ projectId, mcVersion, type = 'mod' }) {
  const out = [];
  const seen = new Set();
  async function visit(pid, version, isDep, depth) {
    if (seen.has(pid) || depth > 6) return;
    seen.add(pid);
    const project = await getJson(`${API}/project/${encodeURIComponent(pid)}`);
    if (isBlockedProject(project)) throw new Error('blocked_mod');
    const v = version || await bestVersion(pid, mcVersion, type);
    if (!v) { if (isDep) throw new Error(`dependency_unavailable:${project.title}`); throw new Error('no_compatible_version'); }
    if (require('./polyfrost').requiresBlocked(v)) throw new Error('blocked_polyfrost');
    const f = fileOf(v);
    if (!f) throw new Error('no_compatible_version');
    out.push({ projectId: project.id, slug: project.slug, title: project.title, versionId: v.id, versionNumber: v.version_number || '', ...f, dependency: isDep, source: 'modrinth',
      icon: project.icon_url && /^https:\/\/cdn\.modrinth\.com\//.test(project.icon_url) ? project.icon_url : null });
    if (type === 'resourcepack') return;
    for (const d of v.dependencies || []) {
      if (d.dependency_type !== 'required') continue;
      let depVersion = null; let depProject = d.project_id;
      if (d.version_id) {
        depVersion = await getJson(`${API}/version/${encodeURIComponent(d.version_id)}`);
        depProject = depProject || depVersion.project_id;
      }
      if (depProject) await visit(depProject, depVersion, true, depth + 1);
    }
  }
  await visit(projectId, null, false, 0);
  return out;
}

module.exports = { search, project, plan, bestVersion, fileOf, isBlocked, isBlockedProject, CATEGORIES, SORTS };
