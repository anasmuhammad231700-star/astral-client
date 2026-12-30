// Impostazioni salvate in userData/settings.json
// v2: profili (come Lunar) con versione, RAM, mod, account collegato.
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const { normalizeVersion, DEFAULT_VERSION } = require('./versions');

const DEFAULT_MODS = {
  'fabric-api': true, 'sodium': true, 'lithium': true, 'ferrite-core': true,
  'entityculling': true, 'immediatelyfast': true, 'dynamic-fps': true,
  'zoomify': true, 'modmenu': true, 'appleskin': true, 'iris': false, 'moreculling': true, 'badoptimizations': true, 'krypton': true, 'modernfix': true, 'sodium-extra': true, 'reeses-sodium-options': true, 'cull-leaves': true, 'clumps': true, 'c2me-fabric': false, 'scalablelux': true, 'vulkanmod': true, 'fps-boost-mode': true,
  'legacy-fabric-api': true, 'ksyxis': true, 'phosphor-legacy': true, 'menufpsunlocker': true, 'astral-hud': true
};
const COLORS = ['#7c5cff', '#22d3ee', '#5b8cff', '#f472b6', '#34d399', '#fbbf24'];

const DEFAULTS = {
  schema: 3,
  language: null,            // null = automatico (lingua di sistema)
  version: DEFAULT_VERSION,  // (legacy, usato solo per la migrazione)
  useFabric: true,
  ramMaxGB: 4,               // RAM predefinita (un profilo può sovrascriverla)
  width: 1280,
  height: 720,
  fullscreen: false,
  startMaximized: false,
  optimizedJvm: true,
  customJvmArgs: '',
  afterLaunch: 'hide',       // hide | minimize | keep
  disableLauncherGpu: false,
  gameDir: null,
  javaPath: null,            // null = Java automatico (Mojang)
  showLogs: false,
  compatAutoFix: true,       // v1.6.2: prima dell'avvio installa da solo le dipendenze mancanti (Modrinth o incluse nel launcher)
  desktopShortcut: true,     // Windows: collegamento sul desktop
  server: null,              // { name, host, port } ingresso diretto
  servers: [],               // server personali
  favorites: [],             // host preferiti
  recentServers: [],         // [{ name, host, port, at }]
  mods: { ...DEFAULT_MODS }, // (legacy)
  profiles: [],
  selectedProfile: null,
  showBadges: true,          // v1.4: badge di grado Astral accanto ai nomi
  gameBoost: false,          // v1.5: Game Boost (solo Windows, opt-in): propone di chiudere app non essenziali all'avvio
  gameBoostPowerPlan: false, // v1.5: piano energetico "Prestazioni elevate" durante la sessione (ripristinato dopo)
  gameBoostDiscord: false,   // v1.5: includere Discord tra le app che Game Boost può proporre di chiudere
  crashAutoSend: false,      // v1.6: crash report inviati senza chiedere (spento = chiede ogni volta)
  discordRpc: true,          // v1.6: Discord Rich Presence ("Astral Client" + stato del gioco)
  discordRpcShowServer: true,// v1.6: mostrare su Discord il server in cui si gioca
  friendsShowOnline: true,   // v1.6: gli amici vedono quando sono online
  friendsShowServer: true,   // v1.6: gli amici vedono in quale server gioco
  friendsAllowInvites: true, // v1.6: ricevere inviti nei server dagli amici
  background: null           // immagine di sfondo personalizzata (copiata in userData/backgrounds)
};

const file = (app) => path.join(app.getPath('userData'), 'settings.json');
const newId = () => crypto.randomBytes(6).toString('hex');

function makeProfile(p = {}) {
  return {
    id: p.id || newId(),
    name: String(p.name || 'Astral').slice(0, 32),
    version: normalizeVersion(p.version),    // solo 1.8.9 / 1.21.11 / 26.4, altrimenti 1.21.11
    color: COLORS.includes(p.color) ? p.color : (p.color && /^#[0-9a-f]{6}$/i.test(p.color) ? p.color : COLORS[0]),
    ramMaxGB: p.ramMaxGB ? Number(p.ramMaxGB) : null,      // null = usa quella globale
    useFabric: p.useFabric !== false,
    mods: { ...DEFAULT_MODS, ...(p.mods || {}) },
    extraMods: Array.isArray(p.extraMods) ? p.extraMods : [], // mod da Esplora (Modrinth)
    bundles: require('./bundles').cleanState(p.bundles),     // pacchetti mod: { pvp: { on, off: [slug] } }
    fpsBoost: require('./perfmods').cleanPrefs(p.fpsBoost),  // v1.5 FPS Boost: { on, mods: { <modrinthId>: bool } } (spento di default)
    renderer: p.renderer === 'vulkanmod' ? 'vulkanmod' : 'sodium',   // v1.6: renderer scelto (Sodium consigliato, VulkanMod sperimentale)
    javaMajor: [21, 25].includes(Number(p.javaMajor)) ? Number(p.javaMajor) : null, // v1.6: Java gestito scelto per il profilo (null = quello di Mojang)
    accountUuid: p.accountUuid || null,                     // gioca sempre con questo account
    perVersionInstance: !!p.perVersionInstance,             // profilo migrato: instances/<versione>
    createdAt: p.createdAt || Date.now()
  };
}

// Migrazione: le vecchie impostazioni singole diventano il profilo "Predefinito"
function migrate(s) {
  if (!Array.isArray(s.profiles) || !s.profiles.length) {
    s.profiles = [makeProfile({
      name: 'Default', version: s.version, useFabric: s.useFabric,
      mods: s.mods, perVersionInstance: true
    })];
  } else {
    s.profiles = s.profiles.map(makeProfile);
  }
  if (!s.profiles.some((p) => p.id === s.selectedProfile)) s.selectedProfile = s.profiles[0].id;
  // v3 (0.7.0): VulkanMod e C2ME accesi di default dove supportati
  if ((s.schema || 0) < 3) {
    for (const p of s.profiles) { p.mods = { ...(p.mods || {}), vulkanmod: true, 'c2me-fabric': true }; }
  }
  // v4 (1.6.0): C2ME (1.21.11 richiede Java 25) non è più acceso di default: si toglie l'accensione automatica della v3.
  // Resta attivabile a mano (opt-in); con Java 25 nel profilo entra comunque nel pacchetto (vedi c2meAllowed).
  if ((s.schema || 0) < 4) {
    for (const p of s.profiles) { p.mods = { ...(p.mods || {}), 'c2me-fabric': false }; }
  }
  s.schema = 4;
  return s;
}

function readRaw(app) {
  try { return JSON.parse(fs.readFileSync(file(app), 'utf8')); } catch { return {}; }
}

function load(app) {
  const saved = readRaw(app);
  const s = { ...JSON.parse(JSON.stringify(DEFAULTS)), ...saved, mods: { ...DEFAULT_MODS, ...(saved.mods || {}) } };
  // sfondo cancellato dal disco o percorso non valido -> sfondo predefinito
  if (s.background && (typeof s.background !== 'string' || !fs.existsSync(s.background))) s.background = null;
  const out = migrate(s);
  // primo avvio: il profilo "Default" appena creato va salvato subito, altrimenti ogni load() genera un id nuovo
  // e la prima modifica del profilo (pacchetti, FPS Boost, mod) ne creerebbe una copia
  if (!Array.isArray(saved.profiles) || !saved.profiles.length) { try { write(app, out); } catch { /* sola lettura */ } }
  return out;
}

function write(app, data) {
  fs.mkdirSync(path.dirname(file(app)), { recursive: true });
  fs.writeFileSync(file(app) + '.tmp', JSON.stringify(data, null, 2));
  fs.renameSync(file(app) + '.tmp', file(app));
}

// Chiavi che il renderer può modificare direttamente (i profili passano da funzioni dedicate)
const ALLOWED = ['crashAutoSend', 'discordRpc', 'discordRpcShowServer', 'friendsShowOnline', 'friendsShowServer', 'friendsAllowInvites', 'showBadges', 'gameBoost', 'gameBoostPowerPlan', 'gameBoostDiscord', 'language', 'theme', 'ramMaxGB', 'width', 'height', 'fullscreen', 'startMaximized', 'optimizedJvm',
  'customJvmArgs', 'afterLaunch', 'disableLauncherGpu', 'showLogs', 'desktopShortcut', 'server', 'servers', 'favorites',
  'recentServers', 'selectedProfile'];

const HOST = /^[a-z0-9.\-]{1,80}$/i;
function cleanServer(sv) {
  if (!sv || typeof sv !== 'object' || !HOST.test(sv.host || '')) return null;
  const port = Number(sv.port) || 25565;
  return { name: String(sv.name || sv.host).slice(0, 32), host: sv.host.toLowerCase(), port: port > 0 && port < 65536 ? port : 25565, ...(sv.at ? { at: Number(sv.at) } : {}) };
}

function save(app, patch = {}) {
  const next = load(app);
  for (const k of ALLOWED) if (k in patch) next[k] = patch[k];
  next.ramMaxGB = Math.max(1, Math.min(64, Math.round((Number(next.ramMaxGB) || 4) * 2) / 2)); // passi da 0.5 GB
  next.width = Math.max(640, Math.min(7680, Number(next.width) || 1280));
  next.height = Math.max(480, Math.min(4320, Number(next.height) || 720));
  next.customJvmArgs = String(next.customJvmArgs || '').slice(0, 2000);
  if (!['hide', 'minimize', 'keep'].includes(next.afterLaunch)) next.afterLaunch = 'hide';
  if (!['astral', 'crimson', 'emerald', 'sunset', 'ocean', 'mono'].includes(next.theme)) next.theme = 'astral';
  next.server = cleanServer(next.server);
  next.servers = (Array.isArray(next.servers) ? next.servers : []).map(cleanServer).filter(Boolean).slice(0, 100);
  next.recentServers = (Array.isArray(next.recentServers) ? next.recentServers : []).map(cleanServer).filter(Boolean).slice(0, 8);
  next.favorites = (Array.isArray(next.favorites) ? next.favorites : []).filter((h) => typeof h === 'string' && HOST.test(h)).slice(0, 100);
  for (const k of ['gameBoost', 'gameBoostPowerPlan', 'gameBoostDiscord', 'crashAutoSend']) next[k] = next[k] === true;
  for (const k of ['discordRpc', 'discordRpcShowServer', 'friendsShowOnline', 'friendsShowServer', 'friendsAllowInvites']) next[k] = next[k] !== false;
  if (!next.profiles.some((p) => p.id === next.selectedProfile)) next.selectedProfile = next.profiles[0].id;
  write(app, next);
  return next;
}

// Percorsi scelti solo tramite finestra di dialogo nel processo principale
function setPaths(app, { gameDir, javaPath }) {
  const next = load(app);
  if (gameDir !== undefined) next.gameDir = gameDir;
  if (javaPath !== undefined) next.javaPath = javaPath;
  write(app, next); return next;
}

// Sfondo personalizzato: il percorso lo imposta solo il processo principale (dopo la copia in userData)
function setBackground(app, file) {
  const next = load(app);
  next.background = file || null;
  write(app, next); return next;
}

function currentProfile(s) {
  return s.profiles.find((p) => p.id === s.selectedProfile) || s.profiles[0];
}

function upsertProfile(app, data) {
  const s = load(app);
  const existing = s.profiles.find((p) => p.id === data.id);
  const merged = makeProfile(existing ? { ...existing, ...data, id: existing.id,
    mods: { ...existing.mods, ...(data.mods || {}) } } : { ...data, id: undefined });
  s.profiles = existing ? s.profiles.map((p) => (p.id === merged.id ? merged : p)) : s.profiles.concat(merged);
  if (!existing) s.selectedProfile = merged.id;
  write(app, s); return s;
}

function deleteProfile(app, id) {
  const s = load(app);
  if (s.profiles.length <= 1) return s; // ne resta sempre almeno uno
  s.profiles = s.profiles.filter((p) => p.id !== id);
  if (s.selectedProfile === id) s.selectedProfile = s.profiles[0].id;
  write(app, s); return s;
}

// C2ME (id Modrinth VSNURh3q): nel pacchetto solo se il profilo usa Java 25+ oppure se l'utente l'ha acceso a mano.
const C2ME_IDS = new Set(['c2me-fabric', 'VSNURh3q']);
function c2meAllowed(profile, javaMajor) {
  return !!(profile && profile.mods && profile.mods['c2me-fabric'] === true) || (Number(javaMajor) || 0) >= 25;
}
// Toglie C2ME da un piano di installazione dei pacchetti (exact = file fissati, roots = progetti Modrinth)
function withoutC2me(plan) {
  if (!plan) return plan;
  const isC = (f) => C2ME_IDS.has(f && (f.project || f.id)) || /(^|\/)c2me-/i.test(String(f && (f.path || (f.file && f.file.filename)) || ''));
  return { ...plan, exact: (plan.exact || []).filter((f) => !isC(f)), roots: (plan.roots || []).filter((r) => !C2ME_IDS.has(r)) };
}

// v1.6.2: Java gestito che il profilo usa davvero. Scelta manuale (21 o 25) = quella; nessuna scelta: 1.21.11 usa Java 25
// gestito (runtime Mojang java-runtime-epsilon, già usato dalle 26.x), così C2ME è di nuovo attivo di default in sicurezza
// (regola: C2ME solo con Java 25+); le altre versioni restano sul Java indicato da Mojang (null).
const JAVA25_DEFAULT_VERSIONS = new Set(['1.21.11']);
function effectiveJavaMajor(profile) {
  if (!profile) return null;
  const m = Number(profile.javaMajor);
  if (m === 21 || m === 25) return m;
  return JAVA25_DEFAULT_VERSIONS.has(String(profile.version)) ? 25 : null;
}

module.exports = { effectiveJavaMajor, JAVA25_DEFAULT_VERSIONS, c2meAllowed, withoutC2me, C2ME_IDS, load, save, setPaths, setBackground, upsertProfile, deleteProfile, currentProfile, DEFAULTS, DEFAULT_MODS, COLORS };
