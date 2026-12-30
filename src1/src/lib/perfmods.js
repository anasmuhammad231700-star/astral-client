// FPS Boost (v1.5): elenco delle mod di performance per versione, letto da perf-mods.json incluso nell'app.
// Schema (scritto dal ramo v1.5-mods alla radice del repo, copiato in src1/ da tools/sync-perf-mods.js):
//   { "<mcVersion>": [ { "name", "modrinthId", "loader", "optional": bool, "defaultOn": bool } ] }
// Il file può mancare o essere rovinato: in quel caso FPS Boost semplicemente non ha mod da proporre.
// Le chiavi che non sono versioni (es. "_comment", "$schema") e le voci non valide vengono ignorate.
const fs = require('fs');
const path = require('path');

const ID_RE = /^[A-Za-z0-9_-]{2,64}$/;          // id Modrinth (8 caratteri base62) o slug
const VERSION_RE = /^\d+(\.\d+){1,3}$/;          // 1.8.9, 1.21.11, 26.4
const MAX_PER_VERSION = 40;

function normLoader(l) {
  const s = String(l || 'fabric').toLowerCase().replace(/[\s_]+/g, '-');
  if (s === 'legacy-fabric' || s === 'legacyfabric') return 'legacy-fabric';
  if (s === 'fabric') return 'fabric';
  return null;                                   // loader non supportato dal launcher (forge, quilt...)
}

const cleanText = (t, n = 200) => String(t || '').replace(/[\u0000-\u001f]/g, ' ').trim().slice(0, n);
function normEntry(m, blockLoader) {
  if (!m || typeof m !== 'object') return null;
  const id = String(m.modrinthId || m.projectId || '').trim();
  const loader = normLoader(m.loader || blockLoader);
  if (!ID_RE.test(id) || !loader) return null;
  if (require('./polyfrost').isBlockedProject({ id, name: m.name || m.title, slug: m.slug || id })) return null;   // mai OneConfig/Polyfrost
  const isDep = Array.isArray(m.requiredBy) && m.requiredBy.length > 0;
  // schema 1 (v1.5-mods): ogni mod è scelta dal giocatore, defaultEnabled = consigliata; le dipendenze (requiredBy) non si
  // mostrano: le installa il risolutore insieme alla mod che le richiede. Schema piatto: optional/defaultOn.
  const schema1 = 'defaultEnabled' in m || 'projectId' in m;
  const optional = schema1 ? true : m.optional === true;
  const defaultOn = schema1 ? m.defaultEnabled === true : (optional ? m.defaultOn === true : true);
  const desc = m.description && typeof m.description === 'object' ? { en: cleanText(m.description.en), it: cleanText(m.description.it) } : (m.description ? { en: cleanText(m.description) } : null);
  const pin = typeof m.versionId === 'string' && /^[A-Za-z0-9]{8}$/.test(m.versionId) ? m.versionId : null;
  const javaMin = Number.isInteger(m.javaMin) && m.javaMin >= 8 && m.javaMin <= 99 ? m.javaMin : null;   // v1.6.2 (C2ME = 25)
  return { name: cleanText(m.name || m.title || id, 48), modrinthId: id, slug: m.slug ? cleanText(m.slug, 64) : null, loader, optional, defaultOn, javaMin,
    dependency: isDep, pinVersion: pin, category: m.category ? cleanText(m.category, 24) : null, ...(desc ? { description: desc } : {}) };
}

// Ritorna { "<mcVersion>": [ { name, modrinthId, loader, optional, defaultOn, dependency, pinVersion, description } ] }; mai eccezioni.
// Accetta lo schema piatto { "<v>": [..] } e lo schema 1 di perf-mods.json { schema: 1, versions: { "<v>": { loader, mods: [..] } } }.
function parse(data) {
  if (typeof data === 'string') { try { data = JSON.parse(data); } catch { return {}; } }
  const out = {};
  if (!data || typeof data !== 'object' || Array.isArray(data)) return out;
  let blocks;
  if (data.versions && typeof data.versions === 'object' && !Array.isArray(data.versions)) {
    if (data.schema !== undefined && data.schema !== 1) return out;           // schema sconosciuto: ignorato
    blocks = Object.entries(data.versions).map(([v, b]) => [v, b && Array.isArray(b.mods) ? b.mods : null, b && b.loader]);
  } else blocks = Object.entries(data).map(([v, list]) => [v, list, null]);
  for (const [ver, list, blockLoader] of blocks) {
    if (!VERSION_RE.test(ver) || !Array.isArray(list)) continue;
    const seen = new Set(); const mods = [];
    for (const m of list) {
      const e = normEntry(m, blockLoader);
      if (!e || seen.has(e.modrinthId.toLowerCase())) continue;
      seen.add(e.modrinthId.toLowerCase()); mods.push(e);
      if (mods.length >= MAX_PER_VERSION) break;
    }
    if (mods.length) out[ver] = mods;
  }
  return out;
}

// Cerca il file in ordine: accanto all'app (src1/perf-mods.json) e nelle risorse dell'exe.
function candidates(baseDir, resourcesPath) {
  const list = [path.join(baseDir, 'perf-mods.json')];
  if (resourcesPath) list.push(path.join(resourcesPath, 'perf-mods.json'));
  return list;
}
function load(baseDir, resourcesPath) {
  for (const f of candidates(baseDir, resourcesPath)) {
    try { if (fs.existsSync(f)) { const p = parse(fs.readFileSync(f, 'utf8')); if (Object.keys(p).length) return p; } } catch { /* prossimo */ }
  }
  return {};
}

// Mod per la versione e il loader del profilo
function forVersion(map, mcVersion, loader) {
  return ((map && map[mcVersion]) || []).filter((m) => !loader || m.loader === loader);
}

// prefs = profile.fpsBoost = { on: bool, mods: { <modrinthId>: bool } }
// Spento -> nessuna mod. Acceso -> tutte le non opzionali + le opzionali scelte (o defaultOn se mai toccate).
// Le voci "dipendenza" non si scelgono: arrivano con la mod che le richiede (risolutore Modrinth, sha512 verificato).
function selected(list, prefs) {
  if (!prefs || prefs.on !== true) return [];
  const pick = (prefs.mods && typeof prefs.mods === 'object') ? prefs.mods : {};
  return list.filter((m) => !m.dependency && (!m.optional || (m.modrinthId in pick ? pick[m.modrinthId] === true : m.defaultOn)));
}
// Radici per il lancio: id + versione fissata in perf-mods.json (se ancora valida per la versione, altrimenti la migliore)
// v1.6.2: opts.javaMajor = Java del gioco; le mod con javaMin più alto non entrano (0/assente = Java sconosciuto -> fuori)
const javaOk = (m, opts) => !m.javaMin || !opts || opts.javaMajor === undefined || (Number(opts.javaMajor) || 0) >= m.javaMin;
const roots = (list, prefs, opts) => selected(list, prefs).filter((m) => javaOk(m, opts)).map((m) => (m.pinVersion ? { id: m.modrinthId, pin: m.pinVersion } : m.modrinthId));

// Pulisce lo stato salvato nel profilo
function cleanPrefs(p) {
  const out = { on: !!(p && p.on === true), mods: {} };
  if (p && p.mods && typeof p.mods === 'object') {
    for (const [k, v] of Object.entries(p.mods).slice(0, 200)) if (ID_RE.test(k)) out.mods[k] = v === true;
  }
  return out;
}

// Per l'interfaccia: elenco con stato acceso/spento di ogni mod
function forUi(map, mcVersion, loader, prefs) {
  const list = forVersion(map, mcVersion, loader);
  const sel = new Set(selected(list, { ...cleanPrefs(prefs), on: true }).map((m) => m.modrinthId));
  return {
    version: mcVersion, loader, available: list.length > 0, on: !!(prefs && prefs.on === true),
    mods: list.filter((m) => !m.dependency).map((m) => ({ ...m, enabled: sel.has(m.modrinthId) }))
  };
}

module.exports = { parse, load, forVersion, selected, roots, cleanPrefs, forUi, normLoader };
