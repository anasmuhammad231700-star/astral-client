// v1.6.1 "Confronto mod": due insiemi di mod/impostazioni (Test A e Test B) misurati uno dopo l'altro con il benchmark
// della mod Astral. Qui solo logica pura + file: preset, conflitto Sodium/VulkanMod, override in memoria del profilo,
// copia e ripristino della cartella mods, regola della raccomandazione. Nessun numero viene mai inventato: i risultati
// arrivano solo dal file JSON scritto dalla mod a ogni avvio (benchmark.findResult); se manca, quel test ha un errore.
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const { loaderFor } = require('./versions');

// Sodium e la sua famiglia (compat.SODIUM_FAMILY): con VulkanMod non possono esserci
const SODIUM_FAMILY = ['sodium', 'iris', 'sodium-extra', 'reeses-sodium-options', 'indium'];
// id Modrinth della famiglia Sodium tra le mod FPS Boost (Sodium, Iris, Sodium Extra, Reese's)
const SODIUM_FAMILY_IDS = ['AANobbMI', 'YL57xq9U', 'PtjYWJkn', 'Bh37bMuy'];
const VULKAN_ID = 'JYQhtZtO';
const PRESETS = ['sodium-vs-vulkan', 'fpsboost', 'custom'];
const TOO_SMALL_PCT = 3;
const SLUG_RE = /^[a-z0-9_-]{2,64}$/i;

// Preset disponibili per una versione. vk = risultato di vulkanFor(version) (build VulkanMod reale su Modrinth):
// "Sodium vs VulkanMod" solo su Fabric moderno con una build VulkanMod disponibile (oggi 1.21.11; non 1.8.9 né 26.4).
function presetsFor(mcVersion, vk) {
  const vkOk = loaderFor(mcVersion) === 'fabric' && !!(vk && vk.available === true);
  return PRESETS.filter((p) => p !== 'sodium-vs-vulkan' || vkOk);
}

const bool = (v) => v === true;
const cleanMap = (m, re = SLUG_RE) => {
  const out = {};
  if (m && typeof m === 'object' && !Array.isArray(m)) for (const [k, v] of Object.entries(m).slice(0, 200)) if (re.test(k)) out[k] = v === true;
  return out;
};
// Configurazione di un test: { sodium, vulkanmod, fpsBoost, mods: {slug: bool}, perf: {modrinthId: bool}, extra: {projectId|slug: bool} }
function cleanConfig(c) {
  c = c && typeof c === 'object' ? c : {};
  const mods = cleanMap(c.mods);
  for (const k of [...SODIUM_FAMILY, 'vulkanmod', 'astral-hud']) delete mods[k];   // si decidono con sodium/vulkanmod; Astral HUD sempre accesa
  return { sodium: bool(c.sodium), vulkanmod: bool(c.vulkanmod), fpsBoost: bool(c.fpsBoost), mods, perf: cleanMap(c.perf, /^[A-Za-z0-9_-]{2,64}$/), extra: cleanMap(c.extra, /^[A-Za-z0-9_.-]{2,80}$/) };
}

const extraKey = (m) => String((m && (m.projectId || m.slug || m.filename)) || '');
// Configurazione che corrisponde al profilo salvato così com'è (punto di partenza di Test A / Test B)
function configFromProfile(profile) {
  const p = profile || {};
  const mods = p.mods || {};
  const fb = p.fpsBoost || { on: false, mods: {} };
  const sodiumFromBoost = fb.on === true && (fb.mods && 'AANobbMI' in fb.mods ? fb.mods.AANobbMI === true : true);
  return cleanConfig({
    sodium: loaderFor(p.version) === 'fabric' && (mods.sodium === true || mods.iris === true || sodiumFromBoost) && p.renderer !== 'vulkanmod',
    vulkanmod: p.renderer === 'vulkanmod',
    fpsBoost: fb.on === true,
    mods: Object.fromEntries(Object.entries(mods).filter(([k]) => !SODIUM_FAMILY.includes(k) && k !== 'vulkanmod')),
    perf: fb.mods || {},
    extra: Object.fromEntries((Array.isArray(p.extraMods) ? p.extraMods : []).map((m) => [extraKey(m), true]).filter(([k]) => k))
  });
}

// Legacy Fabric (1.8.9): niente Sodium né VulkanMod; VulkanMod solo dove esiste una build (vk.available)
function forVersion(cfg, mcVersion, vk) {
  const c = cleanConfig(cfg);
  if (loaderFor(mcVersion) !== 'fabric') { c.sodium = false; c.vulkanmod = false; }
  if (c.vulkanmod && !(vk && vk.available === true)) throw Object.assign(new Error('vulkan_' + ((vk && vk.reason) || 'no_build')), { code: 'vulkan_' + ((vk && vk.reason) || 'no_build') });
  return c;
}

// Preset -> { a, b } (configurazioni). Il preset FPS Boost è quello esistente: tutto uguale, FPS Boost spento/acceso.
function presetConfigs(preset, profile) {
  const base = configFromProfile(profile);
  if (preset === 'sodium-vs-vulkan') return { a: { ...base, sodium: true, vulkanmod: false }, b: { ...base, sodium: false, vulkanmod: true } };
  if (preset === 'fpsboost') return { a: { ...base, fpsBoost: false }, b: { ...base, fpsBoost: true } };
  return { a: { ...base }, b: { ...base } };
}

// ---- conflitto Sodium (famiglia/Iris) + VulkanMod ----
const hasConflict = (c) => !!(c && c.sodium && c.vulkanmod);
// keep = 'sodium' | 'vulkanmod': per quel test l'altro viene spento (solo in memoria)
function resolveConflict(c, keep) {
  if (!hasConflict(c)) return { ...c };
  return keep === 'vulkanmod' ? { ...c, sodium: false } : { ...c, vulkanmod: false };
}
// Piano dei due avvii. Se un test ha Sodium e VulkanMod insieme serve first ('sodium' | 'vulkanmod'):
// Test A usa first, Test B lo scambio (l'altro renderer). Ritorna { a, b } oppure { needsChoice: true }.
function planRuns(a, b, first) {
  a = cleanConfig(a); b = cleanConfig(b);
  if (!hasConflict(a) && !hasConflict(b)) return { a, b };
  if (first !== 'sodium' && first !== 'vulkanmod') return { needsChoice: true };
  const swap = first === 'sodium' ? 'vulkanmod' : 'sodium';
  if (hasConflict(a) && hasConflict(b)) return { a: resolveConflict(a, first), b: resolveConflict(b, swap) };
  // un solo test in conflitto: quel test diventa i due avvii (prima first, poi lo stesso test con lo scambio);
  // l'interfaccia mostra il piano prima di partire.
  const c = hasConflict(a) ? a : b;
  return { a: resolveConflict(c, first), b: resolveConflict(c, swap), split: hasConflict(a) ? 'a' : 'b' };
}

// Override IN MEMORIA del profilo per un avvio (come versionOverride/fpsBoostOverride): niente viene salvato.
function toOverride(cfg, profile) {
  const c = cleanConfig(cfg);
  if (hasConflict(c)) throw Object.assign(new Error('modcompare_conflict'), { code: 'modcompare_conflict' });
  const p = profile || {};
  const mods = { ...(p.mods || {}), ...c.mods, 'astral-hud': true };
  for (const k of SODIUM_FAMILY) if (!c.sodium) mods[k] = false;
  if (c.sodium) mods.sodium = true;
  mods.vulkanmod = c.vulkanmod;
  const fbMods = { ...((p.fpsBoost && p.fpsBoost.mods) || {}), ...c.perf };
  for (const id of SODIUM_FAMILY_IDS) if (!c.sodium) fbMods[id] = false;
  if (c.sodium && c.fpsBoost && !('AANobbMI' in c.perf)) fbMods.AANobbMI = true;
  const extraMods = (Array.isArray(p.extraMods) ? p.extraMods : []).filter((m) => c.extra[extraKey(m)] !== false)
    .filter((m) => !(c.vulkanmod && (SODIUM_FAMILY_IDS.includes(m.projectId) || SODIUM_FAMILY.includes(m.slug))))
    .filter((m) => !(!c.vulkanmod && (m.projectId === VULKAN_ID || m.slug === 'vulkanmod')));
  return { renderer: c.vulkanmod ? 'vulkanmod' : 'sodium', mods, fpsBoost: { on: c.fpsBoost, mods: fbMods }, extraMods };
}
// Modifica salvata nel profilo quando l'utente preme "Usa questa configurazione" (solo allora)
function profileUpdate(cfg, profile) {
  const o = toOverride(cfg, profile);
  const hud = profile && profile.mods ? profile.mods['astral-hud'] : undefined;   // Astral HUD resta com'era (acceso solo per il benchmark)
  if (hud !== undefined) o.mods['astral-hud'] = hud; else delete o.mods['astral-hud'];
  return { renderer: o.renderer, mods: o.mods, fpsBoost: o.fpsBoost, extraMods: o.extraMods };
}

// Il gioco è partito davvero con la configurazione chiesta? ids = id Fabric dei jar presenti in mods/ durante l'avvio.
function verifyRun(cfg, ids) {
  const set = new Set((ids || []).map((x) => String(x).toLowerCase()));
  const sodiumIn = SODIUM_FAMILY.some((k) => set.has(k));
  const vkIn = set.has('vulkanmod');
  if (cfg.vulkanmod && !vkIn) return 'vulkan_missing';
  if (!cfg.vulkanmod && vkIn) return 'vulkan_unexpected';
  if (cfg.sodium && !sodiumIn) return 'sodium_missing';
  if (!cfg.sodium && sodiumIn) return 'sodium_unexpected';
  return null;
}

// ---- raccomandazione ----
// Vince l'1% low; se la differenza dell'1% low è sotto il 3%, decide la media FPS; se anche quella è sotto il 3%:
// "differenza troppo piccola". Le percentuali sono quelle della tabella (B rispetto ad A).
// Se un test non ha un risultato reale (errore o file mancante) -> nessuna raccomandazione (null).
const pctOf = (a, b) => (typeof a === 'number' && typeof b === 'number' && a > 0 ? ((b - a) / a) * 100 : null);
function recommend(a, b) {
  if (!a || !b || typeof a.avgFps !== 'number' || typeof b.avgFps !== 'number' || a.avgFps <= 0 || b.avgFps <= 0) return null;
  const low = pctOf(a.low1, b.low1);
  if (low !== null && Math.abs(low) >= TOO_SMALL_PCT) return { winner: low > 0 ? 'b' : 'a', by: 'low1', pct: Math.round(low * 10) / 10 };
  const avg = pctOf(a.avgFps, b.avgFps);
  if (avg !== null && Math.abs(avg) >= TOO_SMALL_PCT) return { winner: avg > 0 ? 'b' : 'a', by: 'avg', pct: Math.round(avg * 10) / 10 };
  return { winner: null, by: 'tooSmall', pct: low !== null ? Math.round(low * 10) / 10 : Math.round(avg * 10) / 10 };
}

// ---- copia e ripristino della configurazione reale delle mod ----
const SAVED_DIRS = ['mods', 'mods-disabled-conflicts'];
const sha256 = (f) => crypto.createHash('sha256').update(fs.readFileSync(f)).digest('hex');
function listTree(dir, rel = '') {
  let out = [];
  let ents = [];
  try { ents = fs.readdirSync(path.join(dir, rel), { withFileTypes: true }); } catch { return out; }
  for (const e of ents) {
    const r = rel ? path.join(rel, e.name) : e.name;
    if (e.isDirectory()) out = out.concat(listTree(dir, r));
    else if (e.isFile()) out.push(r);
  }
  return out.sort();
}
// Impronta di una cartella: { "<percorso relativo>": sha256 }
function fingerprint(dir) {
  const out = {};
  for (const r of listTree(dir)) out[r.split(path.sep).join('/')] = sha256(path.join(dir, r));
  return out;
}
function copyTree(src, dest) {
  fs.mkdirSync(dest, { recursive: true });
  for (const r of listTree(src)) { fs.mkdirSync(path.dirname(path.join(dest, r)), { recursive: true }); fs.copyFileSync(path.join(src, r), path.join(dest, r)); }
}
// Prima del primo avvio: copia mods/ e mods-disabled-conflicts/ in astral/modcompare-backup/<id>/ + manifest con gli sha256
function backup(gameDir, id = `${Date.now().toString(36)}${crypto.randomBytes(3).toString('hex')}`) {
  const dir = path.join(gameDir, 'astral', 'modcompare-backup', id);
  const manifest = { id, at: Date.now(), dirs: {} };
  for (const d of SAVED_DIRS) {
    const src = path.join(gameDir, d);
    const exists = fs.existsSync(src);
    manifest.dirs[d] = { exists, files: exists ? fingerprint(src) : {} };
    if (exists) copyTree(src, path.join(dir, d));
  }
  fs.mkdirSync(dir, { recursive: true });
  fs.writeFileSync(path.join(dir, 'manifest.json'), JSON.stringify(manifest, null, 1));
  return { id, dir, manifest };
}
const sameMap = (x, y) => { const a = Object.keys(x).sort(), b = Object.keys(y).sort(); return a.length === b.length && a.every((k, i) => k === b[i] && x[k] === y[k]); };
// Dopo i due avvii (o dopo un errore): rimette le cartelle esattamente come prima, poi verifica con gli sha256.
// ok -> la copia viene cancellata; non ok -> la copia resta (nessun file perso) e si segnalano le differenze.
function restore(gameDir, backupDir) {
  let manifest;
  try { manifest = JSON.parse(fs.readFileSync(path.join(backupDir, 'manifest.json'), 'utf8')); } catch { return { ok: false, error: 'no_backup', diff: [] }; }
  for (const d of SAVED_DIRS) {
    const info = manifest.dirs[d]; if (!info) continue;
    const target = path.join(gameDir, d);
    fs.rmSync(target, { recursive: true, force: true });
    if (info.exists) copyTree(path.join(backupDir, d), target);
  }
  const diff = [];
  for (const d of SAVED_DIRS) {
    const info = manifest.dirs[d]; if (!info) continue;
    const now = fs.existsSync(path.join(gameDir, d)) ? fingerprint(path.join(gameDir, d)) : {};
    if (!sameMap(now, info.files) || (!info.exists && fs.existsSync(path.join(gameDir, d)))) diff.push(d);
  }
  if (!diff.length) fs.rmSync(backupDir, { recursive: true, force: true });
  return { ok: diff.length === 0, diff };
}
// Copie rimaste da un confronto interrotto (launcher chiuso a metà): si ripristinano al prossimo avvio del launcher
function pendingBackups(gameDir) {
  const base = path.join(gameDir, 'astral', 'modcompare-backup');
  try { return fs.readdirSync(base).map((d) => path.join(base, d)).filter((d) => fs.existsSync(path.join(d, 'manifest.json'))); } catch { return []; }
}

// Voce di storico di un singolo test (solo dati reali dell'avvio; result null se il test è fallito)
function testEntry(label, cfg, run) {
  return {
    label: String(label || '').slice(0, 40),
    config: cleanConfig(cfg),
    renderer: cfg.vulkanmod ? 'vulkanmod' : (cfg.sodium ? 'sodium' : 'vanilla'),
    fpsBoost: !!cfg.fpsBoost,
    mods: Array.isArray(run && run.mods) ? run.mods.map((m) => String(m).slice(0, 80)).slice(0, 300) : [],
    result: run && run.result ? run.result : null,
    error: run && run.error ? String(run.error).slice(0, 60) : null
  };
}

module.exports = { PRESETS, SODIUM_FAMILY, SODIUM_FAMILY_IDS, TOO_SMALL_PCT, presetsFor, cleanConfig, configFromProfile, presetConfigs, hasConflict, resolveConflict,
  planRuns, forVersion, toOverride, profileUpdate, verifyRun, recommend, backup, restore, fingerprint, pendingBackups, testEntry };
