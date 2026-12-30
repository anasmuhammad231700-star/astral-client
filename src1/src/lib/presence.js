// v1.6 Stato di gioco dalla mod Astral (<gameDir>/astral/status.json) -> Discord Rich Presence e stato per gli amici.
// status.json = { schema, state: "menu" | "singleplayer" | "multiplayer", server, showServer, mcVersion, modVersion, updatedAt }
// updatedAt: millisecondi o ISO. Un file più vecchio di STALE_MS è considerato scaduto (gioco chiuso o bloccato).
const STATE = ['menu', 'singleplayer', 'multiplayer'];
const STALE_MS = 3 * 60 * 1000;
const HOST_RE = /^[a-z0-9.\-]{1,80}(:\d{1,5})?$/i;

function parseStatus(data, now = Date.now()) {
  if (typeof data === 'string') { try { data = JSON.parse(data); } catch { return null; } }
  if (!data || typeof data !== 'object' || Array.isArray(data)) return null;
  const state = STATE.includes(data.state) ? data.state : null;
  if (!state) return null;
  let server = typeof data.server === 'string' ? data.server.trim().toLowerCase() : '';
  if (server.endsWith(':25565')) server = server.slice(0, -6);
  // showServer:false = l'utente ha nascosto il server nella mod: non si condivide (Discord e amici)
  if (state !== 'multiplayer' || !HOST_RE.test(server) || data.showServer === false) server = '';
  const ts = typeof data.updatedAt === 'number' ? data.updatedAt : Date.parse(data.updatedAt);
  const updatedAt = Number.isFinite(ts) ? (ts < 1e12 ? ts * 1000 : ts) : null;   // accetta anche secondi
  const mcVersion = typeof data.mcVersion === 'string' && /^\d+(\.\d+){1,3}$/.test(data.mcVersion) ? data.mcVersion : null;
  return { state, server, mcVersion, updatedAt, fresh: updatedAt !== null && now - updatedAt < STALE_MS && updatedAt - now < 60000 };
}

// Nomi leggibili per i server più noti; gli altri restano l'indirizzo (senza "mc." / "play.")
const KNOWN = [
  [/(^|\.)hypixel\.net$/, 'Hypixel'], [/(^|\.)minemen\.club$/, 'Minemen Club'], [/(^|\.)pvp\.land$/, 'PvP Land'],
  [/(^|\.)cubecraft\.net$/, 'CubeCraft'], [/(^|\.)mineplex\.com$/, 'Mineplex'], [/(^|\.)2b2t\.org$/, '2b2t'],
  [/(^|\.)wynncraft\.com$/, 'Wynncraft'], [/(^|\.)mccentral\.org$/, 'MC Central'], [/(^|\.)manacube\.com$/, 'ManaCube'],
  [/(^|\.)complex\.gg$/, 'Complex Gaming'], [/(^|\.)purpleprison\.org$/, 'Purple Prison'], [/(^|\.)bedwarspractice\.club$/, 'Bedwars Practice'],
  [/(^|\.)coralmc\.it$/, 'CoralMC']
];
function serverName(host) {
  const h = String(host || '').toLowerCase().replace(/:\d+$/, '');
  if (!h) return '';
  for (const [re, name] of KNOWN) if (re.test(h)) return name;
  return h.replace(/^(mc|play|join|server)\./, '');
}

// v1.6.2: logo Astral (PNG 512x512, 59 418 byte) nel ramo pubblico "source" del repository, fissato al commit 32a98a5
// (v1.1.0 source): l'URL non cambia anche se il ramo va avanti. Verificato il 2026-12-30: HTTP 200, image/png.
const LOGO_URL = 'https://raw.githubusercontent.com/anasmuhammad231700-star/astral-client/32a98a53be82cf2093209856240e5e2bf139068c/branding/v1.1/png/astral-icon-512.png';

/**
 * Attività Discord. t = funzione di traduzione della lingua del launcher (una sola lingua per volta).
 * opts = { status, gameRunning, launcherVersion, mcVersion, showServer, startedAt, joinUrl }
 */
function activityFor(opts, t) {
  const { status, gameRunning, launcherVersion, showServer, startedAt, joinUrl } = opts;
  const mc = (status && status.mcVersion) || opts.mcVersion || '';
  let state;
  if (!gameRunning) state = t('rpc.launcher');
  else if (!status || !status.fresh) state = t('rpc.starting');
  else if (status.state === 'menu') state = t('rpc.menu');
  else if (status.state === 'singleplayer') state = t('rpc.singleplayer');
  else if (status.server && showServer) state = t('rpc.playingOn', { server: serverName(status.server) });
  else state = t('rpc.multiplayer');
  const details = gameRunning && mc ? t('rpc.details', { v: launcherVersion, mc }) : t('rpc.detailsLauncher', { v: launcherVersion });
  const a = {
    details: details.slice(0, 128),
    state: state.slice(0, 128),
    // v1.6.2: immagine da URL https (Discord la accetta come large_image): nessun asset da caricare nel Developer Portal
    // (le chiavi "astral_logo"/"minecraft" non esistevano e Discord mostrava il segnaposto "?").
    assets: { large_image: LOGO_URL, large_text: `Astral Client ${launcherVersion}`.slice(0, 128) },
    instance: false
  };
  if (gameRunning && startedAt) a.timestamps = { start: Math.floor(startedAt / 1000) };
  // v1.6.2: niente small_image: il repository pubblico non ha un'immagine di Minecraft (non ospitiamo grafica Mojang) e una
  // chiave inesistente mostrerebbe di nuovo "?". La versione di Minecraft resta nella riga "details".
  if (joinUrl) a.buttons = [{ label: t('rpc.joinDiscord').slice(0, 32), url: joinUrl }];
  return a;
}

/**
 * Stato inviato agli amici (heartbeat al Worker). privacy = { showOnline, showServer }.
 * Ritorna null se l'utente ha scelto di apparire offline.
 */
function friendPresence({ status, gameRunning, mcVersion }, privacy = {}) {
  if (privacy.showOnline === false) return null;
  if (!gameRunning) return { state: 'launcher', mcVersion: '', server: '' };
  const st = status && status.fresh ? status.state : 'menu';
  const server = st === 'multiplayer' && privacy.showServer !== false ? (status.server || '') : '';
  return { state: st, mcVersion: (status && status.mcVersion) || mcVersion || '', server };
}

module.exports = { parseStatus, activityFor, friendPresence, serverName, STALE_MS, LOGO_URL };
