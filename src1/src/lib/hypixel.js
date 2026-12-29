// v1.6 Stato Hypixel delle mod: "Ammessa su Hypixel" / "Non ammessa" / "Non verificata".
// Fonte: hypixel-mods.json (elenco curato, ogni voce con link e citazione della policy ufficiale di Hypixel).
// Regola: mai "ammessa" senza una fonte. Una mod che non è nell'elenco (o una voce senza fonte) è "Non verificata".
const fs = require('fs');
const path = require('path');

const STATUS = ['allowed', 'disallowed'];
const norm = (s) => String(s || '').toLowerCase().normalize('NFKD').replace(/[^a-z0-9]/g, '');

function parse(data) {
  if (typeof data === 'string') { try { data = JSON.parse(data); } catch { return empty(); } }
  if (!data || typeof data !== 'object' || !Array.isArray(data.mods)) return empty();
  const byId = new Map(); const bySlug = new Map(); const byTitle = new Map(); const list = [];
  for (const m of data.mods.slice(0, 2000)) {
    if (!m || !STATUS.includes(m.status)) continue;
    // senza fonte https della policy Hypixel la voce non conta
    if (typeof m.source !== 'string' || !/^https:\/\/(support\.)?hypixel\.net\//.test(m.source) || !m.quote) continue;
    const e = { name: String(m.name || '').slice(0, 64), status: m.status, basis: m.basis === 'named' ? 'named' : 'category',
      source: m.source, quote: String(m.quote).slice(0, 600), note: m.note ? String(m.note).slice(0, 400) : null };
    list.push(e);
    if (m.modrinthId) byId.set(`modrinth:${m.modrinthId}`, e);
    if (m.curseforgeId) byId.set(`curseforge:${m.curseforgeId}`, e);
    if (m.slug) bySlug.set(norm(m.slug), e);
    for (const t of (Array.isArray(m.titles) ? m.titles : [m.name])) if (norm(t)) byTitle.set(norm(t), e);
  }
  return { byId, bySlug, byTitle, list, policy: data.policy || null, checkedAt: data.checkedAt || null };
}
function empty() { return { byId: new Map(), bySlug: new Map(), byTitle: new Map(), list: [], policy: null, checkedAt: null }; }

let cache = null;
function load(file = path.join(__dirname, 'hypixel-mods.json')) {
  if (!cache) { try { cache = parse(fs.readFileSync(file, 'utf8')); } catch { cache = empty(); } }
  return cache;
}

/**
 * mod = { source?: 'modrinth'|'curseforge', projectId?, slug?, title? }
 * @returns {{ status: 'allowed'|'disallowed'|'unverified', name?, basis?, source?, quote?, note? }}
 */
function statusFor(mod, db = load()) {
  if (!mod) return { status: 'unverified' };
  const src = mod.source === 'curseforge' ? 'curseforge' : 'modrinth';
  const e = (mod.projectId && db.byId.get(`${src}:${mod.projectId}`))
    || (src === 'modrinth' && mod.slug && db.bySlug.get(norm(mod.slug)))
    || (mod.title && db.byTitle.get(norm(mod.title)))
    || (src === 'modrinth' && mod.projectId && db.bySlug.get(norm(mod.projectId)));
  return e ? { ...e } : { status: 'unverified' };
}

// Per il renderer: tutto l'elenco in forma semplice (il renderer non legge file)
function forUi(db = load()) {
  const out = { policy: db.policy, checkedAt: db.checkedAt, ids: {}, slugs: {}, titles: {} };
  const pack = (e) => ({ s: e.status, n: e.name, b: e.basis, u: e.source, q: e.quote, x: e.note });
  for (const [k, e] of db.byId) out.ids[k] = pack(e);
  for (const [k, e] of db.bySlug) out.slugs[k] = pack(e);
  for (const [k, e] of db.byTitle) out.titles[k] = pack(e);
  return out;
}

module.exports = { parse, load, statusFor, forUi, norm };
