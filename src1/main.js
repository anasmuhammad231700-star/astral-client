// Astral Client - processo principale Electron
// Login Microsoft ufficiale (msmc) + download legale da Mojang (minecraft-launcher-core)
// + Fabric + mod di performance scaricate da Modrinth al momento del lancio.
// Tutto l'accesso al disco passa da qui (il renderer è isolato: contextIsolation + niente Node).
const { app, BrowserWindow, ipcMain, shell, safeStorage, Menu, dialog, clipboard, screen, nativeImage } = require('electron');
const path = require('path');
const fs = require('fs');
const { Auth } = require('msmc');
const { Client, Authenticator } = require('minecraft-launcher-core');

const settingsStore = require('./src/lib/settings');
const accounts = require('./src/lib/accounts');
const { ensureJava } = require('./src/lib/java');
const { installFabric } = require('./src/lib/fabric');
const { prepareLegacyProfile } = require('./src/lib/legacy-natives');
const { syncMods, syncLocalAstral } = require('./src/lib/mods');
const sharedCfg = require('./src/lib/shared');
const modcheck = require('./src/lib/modcheck');
const AstralDeps = require('./src/lib/astraldeps');
const { listReleases } = require('./src/lib/versions');
const modrinth = require('./src/lib/modrinth');
const modsources = require('./src/lib/modsources');
const perfmods = require('./src/lib/perfmods');
const gameboostLib = require('./src/lib/gameboost');
const { loaderFor } = require('./src/lib/versions');
const bundles = require('./src/lib/bundles');
const inst = require('./src/lib/instance');
const { download } = require('./src/lib/net');
const { ensureShortcuts } = require('./src/lib/shortcuts');
const updaterLib = require('./src/lib/updater');
// v1.6
const crashLib = require('./src/lib/crash');
const benchmarkLib = require('./src/lib/benchmark');
const modCompare = require('./src/lib/modcompare');
const presenceLib = require('./src/lib/presence');
const discordRpcLib = require('./src/lib/discordRpc');
const hypixelLib = require('./src/lib/hypixel');
const astralApiLib = require('./src/lib/astralApi');

// Versione che sta girando davvero (quella inclusa o quella aggiornata da bootstrap.js)
const PKG = require('./package.json');
const RUNNING_VERSION = PKG.version;
const BOOT = global.astralBoot || { bundledBase: __dirname };
const updater = updaterLib.create({
  app, repo: (PKG.astralUpdate && PKG.astralUpdate.repo) || '', currentVersion: RUNNING_VERSION,
  onState: (st) => send('update:state', st)
});

const APP_ID = (() => { try { return require('./package.json').build.appId; } catch { return 'com.astralclient.launcher'; } })();
if (process.platform === 'win32') { try { app.setAppUserModelId(APP_ID); } catch {} }

// Meno consumo: niente menu e GPU del launcher spenta se richiesto dall'utente
const bootSettings = settingsStore.load(app);
if (bootSettings.disableLauncherGpu) app.disableHardwareAcceleration();

// Icona finestra/taskbar: su Windows il .ico multi-risoluzione resta nitido a 16/24/32 px
const APP_ICON = path.join(__dirname, 'assets', process.platform === 'win32' ? 'icon.ico' : 'icon.png');

// RAM di sistema: totale e disponibile (su Linux MemAvailable, os.freemem() sottostima)
function memInfo() {
  const os = require('os');
  const total = os.totalmem();
  let free = os.freemem();
  if (process.platform === 'linux') {
    try {
      const m = /MemAvailable:\s+(\d+)\s+kB/.exec(fs.readFileSync('/proc/meminfo', 'utf8'));
      if (m) free = Number(m[1]) * 1024;
    } catch {}
  }
  return { totalBytes: total, freeBytes: Math.min(free, total) };
}

const jvmLib = require('./src/lib/jvm');   // v1.6.2: flag JVM, -Xmx, FPS Boost (options.txt)

let mainWindow = null;
let gameState = 'idle';          // idle | launching | running
let lastLaunch = null;           // { profileId, mcVersion, customId, root, logPath }
const closeWaiters = [];         // v1.6: chi aspetta la chiusura del gioco (benchmark)

function createWindow() {
  Menu.setApplicationMenu(null);
  mainWindow = new BrowserWindow({
    width: 1200,
    height: 740,
    minWidth: 1000,
    minHeight: 640,
    frame: false,
    backgroundColor: '#07060f',
    icon: APP_ICON,
    show: false,
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,   // sicuro: il renderer non ha accesso diretto a Node
      nodeIntegration: false,
      sandbox: false,           // il preload legge solo i file di traduzione
      backgroundThrottling: true
    }
  });
  mainWindow.loadFile(path.join(__dirname, 'src', 'index.html'));
  mainWindow.once('ready-to-show', () => {
    mainWindow.show();
    if (splash && !splash.isDestroyed()) splash.close();
    splash = null;
    updater.markBootOk();
    // aggiornamenti: all'avvio li controlla la finestra di aggiornamento, poi ogni 30 minuti
    if (!checkedAtStart) setTimeout(() => { if (gameState === 'idle') updater.check(); }, 4000);
    setInterval(() => { if (gameState === 'idle') updater.check(); }, 30 * 60 * 1000);
  });
  // Nessuna navigazione o finestra esterna dentro il launcher
  mainWindow.webContents.setWindowOpenHandler(({ url }) => {
    if (/^https:\/\//.test(url)) shell.openExternal(url);
    return { action: 'deny' };
  });
  mainWindow.webContents.on('will-navigate', (e) => e.preventDefault());
  mainWindow.on('maximize', () => send('win:state', { maximized: true }));
  mainWindow.on('unmaximize', () => send('win:state', { maximized: false }));
  // L'animazione delle stelle si ferma quando la finestra è nascosta/ridotta
  for (const ev of ['hide', 'minimize']) mainWindow.on(ev, () => send('win:visible', false));
  for (const ev of ['show', 'restore', 'focus']) mainWindow.on(ev, () => send('win:visible', true));
}

// Finestra di aggiornamento all'avvio (come Lunar): controlla GitHub, scarica e riavvia
// prima di aprire il launcher. Senza internet o dopo 8 s di attesa apre il launcher normale.
let splash = null;
let checkedAtStart = false;
function splashState(st) {
  if (splash && !splash.isDestroyed()) splash.webContents.executeJavaScript(`window.setState && setState(${JSON.stringify(st)})`).catch(() => {});
}
async function startWithUpdateCheck() {
  Menu.setApplicationMenu(null);
  splash = new BrowserWindow({
    width: 440, height: 300, frame: false, resizable: false, maximizable: false, fullscreenable: false,
    backgroundColor: '#0B0C10', icon: APP_ICON, show: false, center: true,
    webPreferences: { contextIsolation: true, nodeIntegration: false, sandbox: true }
  });
  splash.loadFile(path.join(__dirname, 'src', 'splash.html'), { query: { v: RUNNING_VERSION } });
  splash.once('ready-to-show', () => splash && splash.show());
  splash.on('closed', () => { splash = null; });
  const unsub = updater.onStateChange((st) => splashState(st));
  let st;
  try {
    st = await Promise.race([updater.check(), new Promise((r) => setTimeout(() => r(null), 8000))]);
    // se sta già scaricando lascia finire (la finestra mostra la barra)
    if (!st && updater.getState().state === 'downloading') st = await updater.check();
  } catch { st = null; }
  checkedAtStart = true;
  unsub();
  if (st && st.state === 'ready' && st.version && updaterLib.newer(st.version, RUNNING_VERSION)) {
    splashState({ state: 'restarting', version: st.version });
    setTimeout(() => updater.restart(), 900);
    return;
  }
  createWindow();
}

app.whenReady().then(() => {
  startWithUpdateCheck();
  // Game Boost: se l'ultima sessione si è chiusa male, rimette il piano energetico di prima
  gameboost.restorePowerPlan().catch(() => {});
  // Windows: collegamenti desktop + menu Start (mai bloccante)
  setTimeout(() => {
    try { ensureShortcuts(app, shell, { desktop: settingsStore.load(app).desktopShortcut !== false, appId: APP_ID }); }
    catch (e) { console.warn('shortcuts', e); }
  }, 1500);
});
app.on('window-all-closed', () => { if (gameState === 'idle') app.quit(); });
app.on('before-quit', () => { gameboost.restorePowerPlan().catch(() => {}); });

const send = (channel, payload) => {
  if (mainWindow && !mainWindow.isDestroyed()) mainWindow.webContents.send(channel, payload);
};
const gameRoot = (s = settingsStore.load(app)) => s.gameDir || path.join(app.getPath('userData'), 'minecraft');
const profileById = (s, id) => s.profiles.find((p) => p.id === id) || settingsStore.currentProfile(s);
const wrap = (fn) => async (...args) => {
  try { return await fn(...args); } catch (e) { console.error(e); return { ok: false, error: e.message || 'error' }; }
};

// ---------------- Finestra ----------------
ipcMain.on('win:minimize', () => mainWindow?.minimize());
ipcMain.on('win:maximize', () => { if (!mainWindow) return; mainWindow.isMaximized() ? mainWindow.unmaximize() : mainWindow.maximize(); });
ipcMain.on('win:close', () => mainWindow?.close());
ipcMain.handle('open-external', (_e, url) => {
  if (typeof url === 'string' && /^https:\/\//.test(url)) shell.openExternal(url);
});
ipcMain.handle('clipboard:write', (_e, text) => { clipboard.writeText(String(text).slice(0, 200000)); return true; });

// ---------------- Impostazioni e profili ----------------
ipcMain.handle('settings:get', () => settingsStore.load(app));
ipcMain.handle('settings:set', (_e, patch) => {
  const s = settingsStore.save(app, patch || {});
  if (patch && patch.desktopShortcut === true) ensureShortcuts(app, shell, { desktop: true, appId: APP_ID });
  return s;
});
ipcMain.handle('settings:pickGameDir', async () => {
  const r = await dialog.showOpenDialog(mainWindow, { properties: ['openDirectory', 'createDirectory'] });
  if (r.canceled || !r.filePaths[0]) return settingsStore.load(app);
  return settingsStore.setPaths(app, { gameDir: r.filePaths[0] });
});
ipcMain.handle('settings:pickJava', async () => {
  const r = await dialog.showOpenDialog(mainWindow, {
    properties: ['openFile'],
    filters: process.platform === 'win32' ? [{ name: 'Java', extensions: ['exe'] }] : []
  });
  const f = r.filePaths && r.filePaths[0];
  if (r.canceled || !f || !/^javaw?(\.exe)?$/i.test(path.basename(f))) return settingsStore.load(app);
  return settingsStore.setPaths(app, { javaPath: f });
});
ipcMain.handle('settings:resetPath', (_e, key) => {
  if (key === 'gameDir') return settingsStore.setPaths(app, { gameDir: null });
  if (key === 'javaPath') return settingsStore.setPaths(app, { javaPath: null });
  return settingsStore.load(app);
});
// ---------------- Sfondo personalizzato ----------------
// L'immagine scelta viene copiata in userData/backgrounds (il percorso originale può sparire).
const BG_EXT = { '.png': 'png', '.jpg': 'jpg', '.jpeg': 'jpg', '.webp': 'webp' };
const BG_MAX = 25 * 1024 * 1024;
const bgDir = () => path.join(app.getPath('userData'), 'backgrounds');
function imageKind(buf) {
  if (buf.length >= 8 && buf.subarray(0, 8).toString('hex') === '89504e470d0a1a0a') return 'png';
  if (buf.length >= 3 && buf[0] === 0xff && buf[1] === 0xd8 && buf[2] === 0xff) return 'jpg';
  if (buf.length >= 12 && buf.subarray(0, 4).toString('ascii') === 'RIFF' && buf.subarray(8, 12).toString('ascii') === 'WEBP') return 'webp';
  return null;
}
function removeOldBackgrounds(keep) {
  try {
    for (const f of fs.readdirSync(bgDir())) {
      const p = path.join(bgDir(), f);
      if (p !== keep && /^custom-\d+\.(png|jpg|webp)$/.test(f)) { try { fs.unlinkSync(p); } catch {} }
    }
  } catch {}
}
ipcMain.handle('settings:pickBackground', async () => {
  const r = await dialog.showOpenDialog(mainWindow, {
    properties: ['openFile'], filters: [{ name: 'Images', extensions: ['png', 'jpg', 'jpeg', 'webp'] }]
  });
  const src = r.filePaths && r.filePaths[0];
  if (r.canceled || !src) return { ok: false, error: 'cancelled', settings: settingsStore.load(app) };
  const ext = BG_EXT[path.extname(src).toLowerCase()];
  if (!ext) return { ok: false, error: 'bg_type', settings: settingsStore.load(app) };
  let buf;
  try {
    if (fs.statSync(src).size > BG_MAX) return { ok: false, error: 'bg_toolarge', settings: settingsStore.load(app) };
    buf = fs.readFileSync(src);
  } catch { return { ok: false, error: 'bg_read', settings: settingsStore.load(app) }; }
  const kind = imageKind(buf);
  if (!kind) return { ok: false, error: 'bg_type', settings: settingsStore.load(app) };
  try {
    fs.mkdirSync(bgDir(), { recursive: true });
    const dest = path.join(bgDir(), `custom-${Date.now()}.${kind}`);   // nome nuovo = niente cache vecchia
    fs.writeFileSync(dest, buf);
    const s = settingsStore.setBackground(app, dest);
    removeOldBackgrounds(dest);
    return { ok: true, settings: s };
  } catch (e) { console.warn('background', e.message); return { ok: false, error: 'bg_read', settings: settingsStore.load(app) }; }
});
ipcMain.handle('settings:resetBackground', () => {
  const s = settingsStore.setBackground(app, null);
  removeOldBackgrounds(null);
  return s;
});
ipcMain.handle('profiles:save', (_e, p) => {
  const clean = {
    id: p && typeof p.id === 'string' ? p.id : undefined,
    name: p?.name, version: p?.version, color: p?.color,
    ramMaxGB: p?.ramMaxGB, useFabric: p?.useFabric, mods: p?.mods,
    fpsBoost: p?.fpsBoost,
    renderer: p?.renderer,
    accountUuid: p?.accountUuid || null
  };
  for (const k of Object.keys(clean)) if (clean[k] === undefined) delete clean[k];
  return settingsStore.upsertProfile(app, clean);
});
ipcMain.handle('profiles:delete', (_e, id) => settingsStore.deleteProfile(app, id));

ipcMain.handle('versions:list', () => listReleases());
ipcMain.handle('system:memory', () => memInfo());
ipcMain.handle('system:info', () => ({
  totalMemGB: Math.floor(require('os').totalmem() / 1024 ** 3),
  ...memInfo(),
  platform: process.platform,
  version: RUNNING_VERSION
}));
ipcMain.handle('update:state', () => updater.getState());
ipcMain.handle('update:check', () => updater.check());
ipcMain.handle('update:restart', () => { if (gameState === 'idle') updater.restart(); return gameState === 'idle'; });

// ---------------- Account ----------------
ipcMain.handle('accounts:list', () => accounts.publicList(app));
ipcMain.handle('accounts:select', (_e, uuid) => accounts.select(app, uuid));
ipcMain.handle('accounts:remove', (_e, uuid) => accounts.remove(app, uuid));
// Account offline sbloccati in questa sessione (serve la password per usarli)
const offlineUnlockedSession = new Set();
ipcMain.handle('accounts:addOffline', (_e, name, pw) => {
  const r = accounts.addOffline(app, name, pw);
  if (r.ok) offlineUnlockedSession.add(r.account.uuid);
  return r;
});
ipcMain.handle('accounts:unlockOffline', (_e, uuid, pw) => {
  if (!accounts.checkOfflinePassword(app, uuid, pw)) return { ok: false, error: 'offline_wrongpw' };
  offlineUnlockedSession.add(uuid);
  return { ok: true };
});

// LOGIN MICROSOFT: si apre la pagina ufficiale Microsoft (OAuth2).
// Il launcher non vede mai email o password: riceve solo un token.
ipcMain.handle('auth:microsoft', async () => {
  try {
    const authManager = new Auth('select_account');
    const xbox = await authManager.launch('electron', {
      width: 520, height: 680, resizable: false, title: 'Microsoft - Astral Client'
    });
    const mc = await xbox.getMinecraft();
    if (!mc.profile || mc.isDemo()) {
      return { ok: false, error: 'not_owned' }; // l'account non possiede Minecraft Java
    }
    const acc = accounts.upsert(app, safeStorage, {
      uuid: mc.profile.id,
      name: mc.profile.name,
      refreshToken: xbox.save()
    });
    return { ok: true, account: acc };
  } catch (err) {
    console.error('Login fallito:', err);
    const code = String(err && (err.message || err));
    return { ok: false, error: code.includes('error.gui.closed') ? 'cancelled' : 'login_failed' };
  }
});

// ---------------- Cambia skin (solo account Microsoft premium) ----------------
// Usa l'API ufficiale Mojang: la skin la vedono tutti i giocatori, anche senza Astral.
const MC_API = 'https://api.minecraftservices.com/minecraft/profile';
const skinTokens = new Map(); // uuid -> { token, at }
let pickedSkin = null; // { buf, w, h }
async function mcTokenFor(uuid) {
  const acc = accounts.publicList(app).list.find((a) => a.uuid === uuid);
  if (!acc) throw new Error('skin_noaccount');
  if (acc.type === 'offline') throw new Error('skin_offline');
  const c = skinTokens.get(uuid);
  if (c && Date.now() - c.at < 15 * 60 * 1000) return c.token;
  const refreshToken = accounts.getRefreshToken(app, safeStorage, uuid);
  let mc;
  try {
    const xbox = await new Auth('select_account').refresh(refreshToken);
    mc = await xbox.getMinecraft();
  } catch (e) { throw new Error((await hasInternet()) ? 'session_expired' : 'skin_network'); }
  if (!mc.profile || mc.isDemo()) throw new Error('not_owned');
  // salvato solo dopo il controllo di proprietà (upsert sblocca anche gli account offline)
  accounts.upsert(app, safeStorage, { uuid: mc.profile.id, name: mc.profile.name, refreshToken: xbox.save() });
  const token = mc.mclc().access_token;
  skinTokens.set(uuid, { token, at: Date.now() });
  return token;
}
function pngSize(buf) {
  const sig = '89504e470d0a1a0a';
  if (buf.length < 24 || buf.subarray(0, 8).toString('hex') !== sig || buf.subarray(12, 16).toString('ascii') !== 'IHDR') return null;
  return { w: buf.readUInt32BE(16), h: buf.readUInt32BE(20) };
}
function skinErr(status) {
  if (status === 401 || status === 403) return 'session_expired';
  if (status === 400) return 'skin_invalid';
  if (status === 429) return 'skin_rate';
  return 'skin_failed';
}
ipcMainSkin();
function ipcMainSkin() {
  ipcMain.handle('skin:pick', async () => {
    const r = await dialog.showOpenDialog(mainWindow, { properties: ['openFile'], filters: [{ name: 'Skin PNG', extensions: ['png'] }] });
    if (r.canceled || !r.filePaths[0]) return { ok: false, error: 'cancelled' };
    let buf;
    try { buf = fs.readFileSync(r.filePaths[0]); } catch { return { ok: false, error: 'skin_read' }; }
    if (buf.length > 1024 * 1024) return { ok: false, error: 'skin_toolarge' };
    const sz = pngSize(buf);
    if (!sz) return { ok: false, error: 'skin_notpng' };
    if (!(sz.w === 64 && (sz.h === 64 || sz.h === 32))) return { ok: false, error: 'skin_badsize', w: sz.w, h: sz.h };
    pickedSkin = { buf, w: sz.w, h: sz.h };
    return { ok: true, name: path.basename(r.filePaths[0]), w: sz.w, h: sz.h, dataUrl: 'data:image/png;base64,' + buf.toString('base64') };
  });
  ipcMain.handle('skin:upload', async (_e, uuid, variant) => {
    try {
      if (!pickedSkin) return { ok: false, error: 'skin_nofile' };
      const token = await mcTokenFor(uuid);
      const form = new FormData();
      form.append('variant', variant === 'slim' ? 'slim' : 'classic');
      form.append('file', new Blob([pickedSkin.buf], { type: 'image/png' }), 'skin.png');
      const res = await fetch(MC_API + '/skins', { method: 'POST', headers: { Authorization: 'Bearer ' + token }, body: form });
      if (res.status === 401) skinTokens.delete(uuid);
      if (!res.ok) return { ok: false, error: skinErr(res.status) };
      return { ok: true };
    } catch (e) { return { ok: false, error: String(e.message || '').match(/^(skin_\w+|session_expired|not_owned)$/) ? e.message : 'skin_network' }; }
  });
  ipcMain.handle('skin:reset', async (_e, uuid) => {
    try {
      const token = await mcTokenFor(uuid);
      const res = await fetch(MC_API + '/skins/active', { method: 'DELETE', headers: { Authorization: 'Bearer ' + token } });
      if (res.status === 401) skinTokens.delete(uuid);
      if (!res.ok) return { ok: false, error: skinErr(res.status) };
      return { ok: true };
    } catch (e) { return { ok: false, error: String(e.message || '').match(/^(skin_\w+|session_expired|not_owned)$/) ? e.message : 'skin_network' }; }
  });
}

// Ricava le credenziali di gioco per l'account scelto.
// Online: rinnova il token Microsoft. Offline (niente internet): consentito SOLO
// per account Microsoft già verificati come proprietari del gioco -> giocatore singolo.
// v1.6: due cose diverse, prima confuse in un solo flag "offline":
//   offline        = nessuna sessione Microsoft (account offline, oppure Microsoft senza internet)
//   offlineAccount = account offline (non premium)  -> le mod locali si installano come per gli altri profili
//   network        = c'è internet -> download di Fabric e mod; senza internet solo file già presenti + jar Astral locale
async function resolveAuthorization(acc) {
  if (acc.type === 'offline') {
    // Account offline: solo server non premium (offline-mode), LAN e giocatore singolo.
    // Si sbloccano SOLO dopo aver aggiunto un account Microsoft che possiede Minecraft (accounts.hasPremium).
    if (!accounts.hasPremium(app)) throw Object.assign(new Error('offline_locked'), { fatal: true });
    const auth = await Authenticator.getAuth(acc.name);
    auth.uuid = acc.uuid;
    return { authorization: auth, offline: true, offlineAccount: true, network: await hasInternet() };
  }
  const refreshToken = accounts.getRefreshToken(app, safeStorage, acc.uuid);
  try {
    const authManager = new Auth('select_account');
    const xbox = await authManager.refresh(refreshToken);
    const mc = await xbox.getMinecraft();
    if (!mc.profile || mc.isDemo()) throw Object.assign(new Error('not_owned'), { fatal: true });
    const keepSelected = accounts.publicList(app).selected;
    accounts.upsert(app, safeStorage, { uuid: mc.profile.id, name: mc.profile.name, refreshToken: xbox.save() });
    if (keepSelected && keepSelected !== mc.profile.id) accounts.select(app, keepSelected);
    return { authorization: mc.mclc(), offline: false, offlineAccount: false, network: true };
  } catch (err) {
    if (err.fatal) throw err;
    const online = await hasInternet();
    if (online) throw Object.assign(new Error('session_expired'), { fatal: true });
    // Modalità offline per account premium già verificato
    const auth = await Authenticator.getAuth(acc.name);
    auth.uuid = acc.uuid;
    return { authorization: auth, offline: true, offlineAccount: false, network: false };
  }
}

async function hasInternet() {
  try {
    const r = await fetch('https://piston-meta.mojang.com/mc/game/version_manifest_v2.json', { method: 'HEAD' });
    return r.ok;
  } catch { return false; }
}

// Divide gli argomenti JVM personalizzati rispettando le virgolette; solo opzioni "-..."
function parseJvmArgs(str) {
  const out = [];
  const re = /"([^"]*)"|'([^']*)'|(\S+)/g;
  let m;
  while ((m = re.exec(String(str || '')))) {
    const a = m[1] ?? m[2] ?? m[3];
    if (a && a.startsWith('-') && !/^-X(mx|ms)/i.test(a)) out.push(a);
  }
  return out.slice(0, 64);
}

function recordRecent(settings, server) {
  if (!server) return;
  const recent = [{ name: server.name, host: server.host, port: server.port || 25565, at: Date.now() }]
    .concat((settings.recentServers || []).filter((r) => r.host !== server.host)).slice(0, 8);
  settingsStore.save(app, { recentServers: recent });
}

// ---------------- GIOCA ----------------
// v1.6: opzioni extra per il benchmark FPS -> { seconds, versionOverride, fpsBoostOverride } (solo in memoria, nulla viene salvato)
async function launchGame({ profileId, repairFirst = false, autoFixed = false, bench = null } = {}) {
  if (gameState !== 'idle') return { ok: false, error: 'already_running' };
  gameState = 'launching';
  const settings = settingsStore.load(app);
  const baseProfile = profileById(settings, profileId);
  // v1.6.1 Confronto mod: profileOverride = { renderer, mods, fpsBoost, extraMods } solo per questo avvio (mai salvato)
  const profile = bench ? { ...baseProfile, ...(bench.versionOverride ? { version: bench.versionOverride } : {}), ...(bench.fpsBoostOverride ? { fpsBoost: bench.fpsBoostOverride } : {}), ...(bench.profileOverride || {}) } : baseProfile;
  const launchStartedAt = Date.now();
  // "Gioca sempre questo profilo con questo account" (come Lunar)
  const all = accounts.publicList(app);
  const acc = (profile.accountUuid && all.list.find((a) => a.uuid === profile.accountUuid)) || accounts.current(app);
  if (!acc) { gameState = 'idle'; return { ok: false, error: 'no_account' }; }
  // account offline con password: va sbloccata una volta per sessione (il renderer apre la richiesta e riprova)
  if (acc.type === 'offline' && !offlineUnlockedSession.has(acc.uuid) && accounts.needsOfflinePassword(app, acc.uuid)) {
    gameState = 'idle'; return { ok: false, error: 'offline_password', uuid: acc.uuid, name: acc.name };
  }

  const root = gameRoot(settings);
  fs.mkdirSync(root, { recursive: true });
  const progress = (key, percent, extra) => send('launch:progress', { key, percent, extra });
  const mcVersion = profile.version;
  const gameDir = inst.instanceDir(root, profile);
  fs.mkdirSync(gameDir, { recursive: true });
  // impostazioni e texture pack condivisi: restano uguali finché l'utente non li cambia
  try { sharedCfg.prepare(root, gameDir, mcVersion); } catch (e) { console.warn('shared', e.message); }

  // Fix v1.5: a ogni avvio i jar OneConfig/Polyfrost (prendono Right Shift e aprono OneClient) escono dalla
  // cartella mods dell'istanza e finiscono in mods-disabled-polyfrost/ (backup, nessuna cancellazione)
  try {
    const moved = require('./src/lib/polyfrost').quarantine(gameDir);
    if (moved.length) { console.warn('[Astral] Polyfrost/OneConfig spostate:', moved); send('launch:modsFixed', { removed: moved.map((f) => ({ file: f, reason: 'polyfrost' })) }); }
  } catch (e) { console.warn('polyfrost', e.message); }

  try {
    if (repairFirst && lastLaunch && lastLaunch.root === root) {
      progress('repair', 0);
      await inst.repair(root, lastLaunch.mcVersion, lastLaunch.customId, (p) => progress('repair', p));
    }
    progress('auth', 0);
    const { authorization, offline, offlineAccount, network } = await resolveAuthorization(acc);

    let customId = null;
    let javaPath = settings.javaPath && fs.existsSync(settings.javaPath) ? settings.javaPath : null;
    const bundledDirs = [updater.modsDir, app.isPackaged ? path.join(process.resourcesPath, 'bundled-mods') : path.join(BOOT.bundledBase || __dirname, 'bundled-mods')];
    // v1.6.3 Auto-riparazione: le API richieste da Astral HUD (Legacy Fabric API / Fabric API) tornano in mods/ da
    // mods-disabled-conflicts/ (o da qualunque cartella di disattivazione), escono dalle liste di blocco e, se sono per
    // un'altra versione, vengono sostituite. Bug 1.6.2: "Risolvi automaticamente" disattivava la Legacy Fabric API.
    if (profile.useFabric) {
      try {
        const heal = await AstralDeps.healRequired({ gameDir, mcVersion, bundledDirs, online: !!network });
        if (heal.restored.length || heal.unblocked.length || heal.replaced.length) console.warn('[Astral] API ripristinate:', JSON.stringify(heal));
      } catch (e) { console.warn('[Astral] ripristino API', e.message); }
    }
    // v1.6: la scelta dipende da internet, NON dal tipo di account: un profilo offline riceve mod Astral, Fabric API,
    // FPS Boost e pacchetti esattamente come un profilo Microsoft (prima li saltava: il menu Astral non si caricava).
    if (network) {
      if (!javaPath) {
        progress('java', 0);
        javaPath = await ensureJava(app, mcVersion, (p) => progress('java', p), false, settingsStore.effectiveJavaMajor(profile));
      }
      if (profile.useFabric) {
        progress('fabric', 0);
        customId = await installFabric(root, mcVersion);
        progress('mods', 0);
        // C2ME (1.21.11 vuole Java 25): solo con Java 25+ nel profilo, oppure se l'utente l'ha acceso a mano
        let javaMajorNow = 0;
        try { javaMajorNow = modcheck.javaMajor(javaPath) || settingsStore.effectiveJavaMajor(profile) || 0; } catch { javaMajorNow = settingsStore.effectiveJavaMajor(profile) || 0; }
        const c2meOk = settingsStore.c2meAllowed(profile, javaMajorNow);
        await syncMods({
          gameDir, mcVersion, enabled: { ...(profile.mods || {}), 'c2me-fabric': c2meOk }, extraMods: profile.extraMods,
          // FPS Boost: mod di performance da perf-mods.json per questa versione (solo se l'utente l'ha acceso)
          // v1.6.2: mod con javaMin (C2ME = Java 25+) solo se il Java del gioco basta; C2ME segue anche la regola c2meOk
          perfRoots: perfmods.roots(perfmods.forVersion(perfList(), mcVersion, loaderFor(mcVersion)), profile.fpsBoost, { javaMajor: javaMajorNow })
            .filter((r) => c2meOk || !settingsStore.C2ME_IDS.has(typeof r === 'object' ? r.id : r)),
          bundlePlan: await (async () => {
            const keys = (profile.bundles || {})[mcVersion] || [];
            if (!keys.length) return null;
            bundles.setCacheDir(app.getPath('userData'));
            try { const plan = bundles.installPlan(await bundles.catalogFor(mcVersion), keys); return c2meOk ? plan : settingsStore.withoutC2me(plan); }
            catch (e) { console.warn('pacchetti mod non disponibili', e.message); return null; }
          })(),
          // mod Astral HUD: quelle arrivate con gli aggiornamenti + quelle incluse nell'exe (vince la più nuova)
          bundledDir: bundledDirs,
          onProgress: (p, name) => progress('mods', p, name),
          renderer: profile.renderer
        });
      }
    } else {
      if (!javaPath) {
        // senza internet: il Java del profilo (1.21.11 = Java 25 gestito); se non è ancora stato scaricato, quello di Mojang
        try { javaPath = await ensureJava(app, mcVersion, null, true, settingsStore.effectiveJavaMajor(profile)); }
        catch (e) { if (!settingsStore.effectiveJavaMajor(profile)) throw e; javaPath = await ensureJava(app, mcVersion, null, true, null); }
      }
      if (profile.useFabric) {
        customId = (await installFabric(root, mcVersion, true));
        // senza internet: nessun download, si copia solo il jar Astral HUD locale (le mod già scaricate restano)
        if (customId) { try { syncLocalAstral({ gameDir, mcVersion, enabled: profile.mods || {}, bundledDir: bundledDirs }); } catch (e) { console.warn('astral local', e.message); } }
      }
    }

    // v1.6.2 Dipendenze obbligatorie (fabric.mod.json "depends") garantite prima di OGNI avvio, qualunque sia l'account
    // e con o senza internet: Modrinth se c'è rete, altrimenti il jar incluso nel launcher (resources/bundled-mods).
    // Bug 1.6.1: un profilo offline/senza rete (o un download fallito) lasciava Astral HUD senza legacy-fabric-api
    // e Fabric si fermava con "requires legacy-fabric-api, which is missing".
    // Con "correzione automatica" accesa (predefinita) vale per tutte le mod; spenta, solo per Astral HUD.
    if (profile.useFabric) {
      progress('deps', 0);
      let deps = { installed: [], missing: [] };
      try {
        deps = await AstralDeps.ensureDeps({ modsDir: path.join(gameDir, 'mods'), mcVersion, bundledDirs, online: !!network,
          only: settings.compatAutoFix === false ? AstralDeps.isAstral : null });
      } catch (e) { console.warn('[Astral] dipendenze', e.message); deps.missing = AstralDeps.missingDeps(path.join(gameDir, 'mods'), { only: AstralDeps.isAstral }); }
      if (deps.installed.length) {
        console.warn('[Astral] dipendenze installate:', deps.installed.map((d) => `${d.dep}=${d.file} (${d.source})`).join(', '));
        send('launch:depsInstalled', { installed: deps.installed });
      }
      const astralMiss = deps.missing.filter((m) => AstralDeps.isAstral(m.for));
      if (astralMiss.length) {
        gameState = 'idle';
        return { ok: false, error: 'astral_deps_missing', deps: [...new Set(astralMiss.map((m) => m.dep))], network: !!network };
      }
    }

    // v1.6 Controllo di compatibilità PRIMA dell'avvio: legge tutti i jar (anche annidati) e confronta breaks, Minecraft,
    // Java che useremo, Fabric Loader, dipendenze. Niente viene tolto da solo: se c'è un problema il launcher si ferma
    // e mostra il dialogo con le scelte (le mod scelte vengono SPOSTATE in mods-disabled-conflicts/).
    if (profile.useFabric) {
      const compat = CompatCheck.run({ profile, gameDir, mcVersion, javaPath, customId });
      // dipendenza di Astral HUD ancora mancante o di versione sbagliata: errore chiaro, non il crash di Fabric
      if (compat && compat.astralMissing && compat.astralMissing.length) {
        gameState = 'idle';
        return { ok: false, error: 'astral_deps_missing', deps: [...new Set(compat.astralMissing.map((m) => m.dep))], network: !!network };
      }
      if (compat && compat.groups.length) {
        gameState = 'idle';
        return { ok: false, error: 'compat', compat: compat.forUi };
      }
    }

    // FPS Boost Mode: impostazioni di gioco che danno FPS veri (non tocca le scelte già fatte a mano
    // dopo il primo avvio: le chiavi vengono riscritte solo se l'utente non le ha cambiate da quel valore)
    // v1.6.2: anche con FPS Boost (pacchetto mod) acceso: V-Sync off e FPS illimitati vanno con le mod di performance
    if (jvmLib.fpsBoostOptionsOn(profile)) {
      try { jvmLib.applyFpsBoost(gameDir, mcVersion); } catch (e) { console.warn('fps boost', e.message); }
    }

    // Legacy Fabric: natives LWJGL fuori dal classpath (fix ZipException lwjgl-platform)
    let nativesDir = null;
    if (customId) nativesDir = await prepareLegacyProfile(root, customId);

    // Avvio massimizzato: la finestra del gioco prende tutta l'area utile dello schermo
    let win = { width: settings.width, height: settings.height, fullscreen: settings.fullscreen };
    if (settings.startMaximized && !settings.fullscreen) {
      const wa = screen.getPrimaryDisplay().workAreaSize;
      win = { width: wa.width, height: wa.height - 30, fullscreen: false };
    }
    // v1.6.2: -Xmx = RAM scelta, ma al massimo RAM totale - 2 GB (altrimenti swap e FPS a picco); -Xms = metà (max 2 GB)
    const heap = jvmLib.saneHeapGb(profile.ramMaxGB || settings.ramMaxGB, memInfo().totalBytes);
    const ram = heap.gb;
    const { xmx, xms } = jvmLib.heapArgs(ram);
    // v1.6.2: i flag dipendono dal Java che parte davvero (letto dal binario): 1.21.11 ora usa Java 25 gestito,
    // un Java personalizzato vecchio non riceve flag che non conosce.
    let autoJavaMajor = 0;
    try { autoJavaMajor = modcheck.javaMajor(javaPath) || 0; } catch { autoJavaMajor = 0; }

    const logPath = inst.newLogFile(root, profile);
    const logStream = fs.createWriteStream(logPath, { flags: 'a' });
    const tail = [];
    const pushLog = (text) => {
      logStream.write(text);
      for (const line of String(text).split(/\r?\n/)) {
        if (!line.trim()) continue;
        tail.push(line); if (tail.length > 400) tail.shift();
        if (settings.showLogs) send('launch:log', line);
      }
    };
    lastLaunch = { profileId: profile.id, mcVersion, customId, root, logPath };
    { const mi = memInfo(); pushLog(`[Astral] Java ${autoJavaMajor || '?'}; RAM: -Xmx${xmx} -Xms${xms}${heap.capped ? ' (limitata: RAM di sistema)' : ''} (sistema ${(mi.totalBytes / 1024 ** 3).toFixed(1)} GB, libera ${(mi.freeBytes / 1024 ** 3).toFixed(1)} GB)\n`); }

    const launcher = new Client();
    const opts = {
      authorization,
      root,
      javaPath,
      version: { number: mcVersion, type: 'release', ...(customId ? { custom: customId } : {}) },
      memory: { max: xmx, min: xms },
      window: win,
      customArgs: [...(settings.optimizedJvm ? jvmLib.optimizedJvmArgs(autoJavaMajor) : []), ...parseJvmArgs(settings.customJvmArgs),
        // la mod 0.7.0 legge astral.account: con un account offline spegne le funzioni online (amici, chat, presenza, cosmetici)
        ...(offlineAccount ? ['-Dastral.account=offline'] : []),
        ...(bench ? benchmarkLib.jvmFlags(bench.seconds) : [])],
      overrides: { detached: false, gameDirectory: gameDir, ...(nativesDir ? { natives: nativesDir } : {}) },
      // benchmark: niente ingresso diretto nel server (la misura la fa la mod, nel menu/mondo di prova)
      ...(settings.server && !offline && !bench ? { quickPlay: quickPlayFor(mcVersion, settings.server) } : {})
    };
    if (settings.server && !offline && !bench) recordRecent(settings, settings.server);
    if (bench) pushLog(`[Astral] Benchmark: ${benchmarkLib.jvmFlags(bench.seconds).join(' ')} (FPS Boost ${profile.fpsBoost && profile.fpsBoost.on ? 'on' : 'off'})\n`);

    launcher.on('progress', (e) => {
      if (!e.total) return;
      progress('game', Math.round((e.task / e.total) * 100), e.type);
    });
    launcher.on('debug', (m) => { console.log('[MCLC]', m); pushLog(`${m}\n`); });
    launcher.on('data', (d) => {
      pushLog(d);
      if (gameState !== 'running') {
        gameState = 'running';
        progress('running', 100);
        try { GameStatus.start({ gameDir, mcVersion, startedAt: launchStartedAt, plannedServer: settings.server && !offline && !bench ? serverString(settings.server) : '' }); } catch (e) { console.warn('status', e.message); }
        if (settings.afterLaunch === 'hide') mainWindow?.hide();
        if (settings.afterLaunch === 'minimize') mainWindow?.minimize();
      }
    });
    launcher.on('close', (code) => {
      gameState = 'idle';
      gameboost.restorePowerPlan().catch(() => {});
      try { GameStatus.stop(); } catch {}
      try { sharedCfg.persist(root, gameDir, mcVersion); } catch (e) { console.warn('shared persist', e.message); }
      pushLog(`\n[Astral] exit code ${code}\n`);
      logStream.end();
      if (mainWindow && !mainWindow.isDestroyed()) mainWindow.show();
      else return app.quit();
      send('launch:closed', { code, bench: !!bench });
      for (const w of closeWaiters.splice(0)) { try { w({ code, gameDir, startedAt: launchStartedAt, mcVersion }); } catch {} }
      // v1.6: crash = exit code != 0 oppure crash-reports/*.txt o hs_err_pid*.log nuovi
      let artifacts = { crashReport: null, hsErr: null };
      try { artifacts = crashLib.findArtifacts({ gameDir, root, sinceMs: launchStartedAt }); } catch {}
      const crashed = crashLib.isCrash(code, artifacts);
      // v1.6: se Fabric si è fermato con "Incompatible mods found!" (o il log indica la mod colpevole) si mostra lo stesso
      // dialogo del controllo pre-avvio: nessuna mod viene tolta da sola, nessun riavvio automatico.
      if (crashed && !bench && profile.useFabric) {
        let fromLog = null;
        try { fromLog = CompatCheck.fromLog({ profile, gameDir, mcVersion, javaPath, customId, logText: tail.join('\n') }); } catch (e) { console.warn('compat log', e.message); }
        if (fromLog && fromLog.groups.length) { send('compat:issues', { ...fromLog.forUi, fromCrash: true, code }); return; }
      }
      // Crash: finestra con le ultime righe del log + report redatto (inviato solo con il consenso)
      if (crashed) {
        let report = null;
        try { report = CrashReports.prepare({ code, gameDir, root, sinceMs: launchStartedAt, logTail: tail, mcVersion, javaPath, artifacts }); }
        catch (e) { console.warn('crash report', e.message); }
        send('launch:crash', { code, tail: tail.slice(-40).join('\n'), logPath, report, bench: !!bench });
        if (report && settingsStore.load(app).crashAutoSend === true) CrashReports.send(report.id).then((r) => send('crash:sent', r)).catch(() => {});
      }
    });

    progress('game', 0);
    const proc = await launcher.launch(opts);
    if (!proc) throw new Error('launch_failed');
    // Game Boost (opt-in, Windows): priorità Alta per javaw + piano "Prestazioni elevate" facoltativo
    if (settings.gameBoost && gameboost.supported) {
      const pri = gameboost.boostPriority(proc.pid);
      pushLog(`[Astral] Game Boost: priority ${pri ? 'High' : 'unchanged'} (pid ${proc.pid})\n`);
      if (settings.gameBoostPowerPlan) {
        gameboost.enablePowerPlan().then((r) => {
          pushLog(`[Astral] Game Boost: power plan ${r.ok ? (r.changed ? 'High performance' : 'already High performance') : 'not changed (' + r.reason + ')'}\n`);
          if (!r.ok && r.reason === 'missing') send('gameboost:notice', { key: 'gameboost.noPlan' });
        }).catch(() => {});
      }
    }
    return { ok: true, offline, network, gameDir };
  } catch (err) {
    console.error(err);
    gameState = 'idle';
    return { ok: false, error: err.message || 'launch_failed' };
  }
}
ipcMain.handle('game:launch', (_e, opts) => launchGame({ profileId: opts && opts.profileId }));
// Ripara: cancella profilo versione, librerie corrotte e natives, poi rilancia
ipcMain.handle('game:repair', () => launchGame({ profileId: lastLaunch?.profileId, repairFirst: true }));
ipcMain.handle('logs:open', () => {
  if (!lastLaunch) return false;
  const p = lastLaunch.logPath;
  if (!inst.isInside(inst.logsDir(lastLaunch.root), p)) return false;
  shell.openPath(p); return true;
});
ipcMain.handle('logs:openFolder', () => {
  const dir = inst.logsDir(gameRoot());
  fs.mkdirSync(dir, { recursive: true }); shell.openPath(dir); return true;
});

// Ingresso diretto nel server scelto: --quickPlayMultiplayer (1.20+) o --server (vecchie versioni)
function quickPlayFor(mcVersion, server) {
  const id = `${server.host}:${server.port || 25565}`;
  const m = /^1\.(\d+)/.exec(mcVersion);
  const modern = !m || Number(m[1]) >= 20;
  return { type: modern ? 'multiplayer' : 'legacy', identifier: id };
}

// ---- FPS Boost Mode / flag JVM: in src/lib/jvm.js (v1.6.2, testati in test/jvm.test.js) ----

// Stato del server (giocatori online, ping) per la lista server del launcher
const statusMem = new Map(); // host -> { at, data }
ipcMain.handle('server:status', async (_e, host) => {
  if (typeof host !== 'string' || !/^[a-z0-9.\-]+(:\d{1,5})?$/i.test(host)) return { online: false, players: 0, max: 0 };
  const key = host.toLowerCase();
  const hit = statusMem.get(key);
  if (hit && Date.now() - hit.at < 45000) return hit.data;
  try {
    const r = await fetch(`https://api.mcsrvstat.us/3/${encodeURIComponent(key)}`, { headers: { 'User-Agent': 'AstralClient/0.8' } });
    const d = await r.json();
    const icon = typeof d.icon === 'string' && /^data:image\/png;base64,[A-Za-z0-9+/=]+$/.test(d.icon) && d.icon.length < 60000 ? d.icon : null;
    const data = { online: !!d.online, players: d.players?.online ?? 0, max: d.players?.max ?? 0, version: d.version || '', icon,
      motd: Array.isArray(d.motd?.clean) ? d.motd.clean.join(' ').replace(/\s+/g, ' ').trim().slice(0, 90) : '', at: Date.now() };
    statusMem.set(key, { at: Date.now(), data });
    return data;
  } catch { return hit ? hit.data : { online: false, players: 0, max: 0 }; }
});
// Giocatori Astral online adesso (numeri veri dal Worker: stato inviato dai launcher aperti)
ipcMain.handle('astral:stats', async () => {
  try {
    const r = await fetch('https://astral-cosmetics.anasmuhammad231700.workers.dev/v1/stats', { headers: { 'User-Agent': 'AstralClient/0.8' } });
    return r.ok ? await r.json() : null;
  } catch { return null; }
});

// ---------------- Screenshot ----------------
const currentCtx = (profileId) => {
  const s = settingsStore.load(app);
  return { s, root: gameRoot(s), profile: profileById(s, profileId) };
};
ipcMain.handle('screens:list', wrap((_e, profileId) => {
  const { root, profile } = currentCtx(profileId);
  return { ok: true, ...inst.listScreenshots(root, profile) };
}));
ipcMain.handle('screens:openFolder', wrap((_e, profileId) => {
  const { root, profile } = currentCtx(profileId);
  const dir = inst.screenshotsDir(root, profile);
  fs.mkdirSync(dir, { recursive: true }); shell.openPath(dir); return { ok: true };
}));
ipcMain.handle('screens:open', wrap((_e, profileId, name) => {
  const { root, profile } = currentCtx(profileId);
  shell.openPath(inst.screenshotPath(root, profile, name)); return { ok: true };
}));
ipcMain.handle('screens:delete', wrap(async (_e, profileId, name) => {
  const { root, profile } = currentCtx(profileId);
  const p = inst.screenshotPath(root, profile, name);
  try { await shell.trashItem(p); } catch { fs.unlinkSync(p); }
  return { ok: true };
}));

// ---------------- Browser mod (Modrinth + CurseForge via proxy del Worker) ----------------
const sources = modsources.create();
const cleanSort = (s) => (['relevance', 'downloads', 'updated', 'newest', 'follows', 'popularity'].includes(s) ? s : undefined);
ipcMain.handle('mods:sources', wrap(async () => ({ ok: true, ...(await sources.status()) })));
ipcMain.handle('mods:search', wrap(async (_e, q) => {
  const { profile } = currentCtx(q && q.profileId);
  const src = modsources.normalizeSource(q && q.source);
  const type = q?.type === 'resourcepack' ? 'resourcepack' : 'mod';
  const r = await sources.get(src).search({ query: q?.query || '', type, mcVersion: profile.version, loader: loaderFor(profile.version),
    offset: q?.offset, sort: cleanSort(q?.sort), category: typeof q?.category === 'string' ? q.category : undefined });
  return { ok: true, source: src, version: profile.version, loader: loaderFor(profile.version), ...r };
}));
ipcMain.handle('mods:project', wrap(async (_e, q) => {
  const src = modsources.normalizeSource(q && q.source);
  return { ok: true, project: await sources.get(src).project(String(q.projectId)) };
}));
async function planFor(q, profile) {
  const src = modsources.normalizeSource(q && q.source);
  const type = q?.type === 'resourcepack' ? 'resourcepack' : 'mod';
  const items = await sources.get(src).plan({ projectId: String(q.projectId), mcVersion: profile.version, type, loader: loaderFor(profile.version) });
  return { src, type, items };
}
ipcMain.handle('mods:plan', wrap(async (_e, q) => {
  const { profile } = currentCtx(q && q.profileId);
  const { items } = await planFor(q, profile);
  return { ok: true, items, version: profile.version };
}));
// Installa: il piano viene ricalcolato qui (non ci si fida del renderer). Ogni file è verificato (sha1, + sha512 Modrinth).
async function installMod(q) {
  const { root, profile } = currentCtx(q && q.profileId);
  const { type, items } = await planFor(q, profile);
  const files = items.filter((it) => !it.provided && it.url);
  if (type === 'resourcepack') {
    const dir = inst.resourcepacksDir(root, profile);
    for (const it of files) await download(it.url, inst.assertInside(dir, path.join(dir, it.filename)), it.sha1, it.sha512);
    return { ok: true, items };
  }
  const gameDir = inst.instanceDir(root, profile);
  const dir = path.join(gameDir, 'mods');
  // v1.6: prima di metterle in mods/ le scarichiamo (hash verificato) in una cartella temporanea e leggiamo fabric.mod.json:
  // se "rompono" una mod installata o vogliono un Java/Minecraft diverso, l'utente sceglie (niente installazione a sorpresa).
  const tmp = fs.mkdtempSync(path.join(app.getPath('temp'), 'astral-install-'));
  try {
    for (const it of files) await download(it.url, path.join(tmp, path.basename(it.filename)), it.sha1, it.sha512);
    const installed = compatLib.scan(dir).filter((j) => j.mod && !files.some((f) => f.filename === j.file) && !(profile.extraMods || []).some((m) => m.projectId === q.projectId && m.filename === j.file));
    let javaMajorNow = null;
    try { javaMajorNow = modcheck.javaMajor(settingsStore.load(app).javaPath) || (settingsStore.effectiveJavaMajor(profile) || (/^1\.(\d+)/.test(profile.version) && Number(/^1\.(\d+)/.exec(profile.version)[1]) < 17 ? 8 : (/^1\./.test(profile.version) ? 21 : 25))); } catch {}
    const env = { minecraft: profile.version, java: javaMajorNow, renderer: profile.renderer || 'sodium' };
    const report = { conflicts: [], java: null, mc: null };
    for (const it of files) {
      let tree = null;
      try { tree = compatLib.treeFromZip(new (require('adm-zip'))(path.join(tmp, path.basename(it.filename)))); } catch {}
      if (!tree) continue;
      const c = compatLib.checkCandidate(tree, installed, env);
      for (const x of c.conflicts) if (!report.conflicts.some((y) => y.file === x.file)) report.conflicts.push({ ...x, with: it.title || it.filename });
      if (c.java && !report.java) report.java = { range: c.java.range, have: c.java.have, name: it.title || it.filename, fix: compatLib.javaFix(c.java.range, profile.version) };
      if (c.mc && !report.mc) report.mc = { range: c.mc.range, name: it.title || it.filename };
    }
    // con VulkanMod scelto come renderer non si installa Sodium (e viceversa) senza chiederlo
    const rendererClash = files.some((f) => (env.renderer === 'vulkanmod' ? ['AANobbMI', 'YL57xq9U'].includes(f.projectId) : f.projectId === 'JYQhtZtO'));
    const blocked = report.conflicts.length || report.mc || (report.java && !(q.useJava && report.java.fix)) || rendererClash;
    if (blocked && q.resolve !== 'replace') return { ok: false, error: 'compat_install', compat: { ...report, renderer: env.renderer, rendererClash, title: (items.find((i) => !i.dependency) || items[0] || {}).title || q.projectId } };
    if (report.mc) throw Object.assign(new Error('compat_mc'), { code: 'compat_mc' });
    if (report.conflicts.length) compatLib.disableMods(gameDir, report.conflicts.map((x) => ({ file: x.file, name: x.name, reason: 'install' })), { mcVersion: profile.version });
    if (report.java && q.useJava && report.java.fix) settingsStore.upsertProfile(app, { id: profile.id, javaMajor: report.java.fix });
    if (rendererClash) settingsStore.upsertProfile(app, { id: profile.id, renderer: env.renderer === 'vulkanmod' ? 'sodium' : 'vulkanmod' });
    fs.mkdirSync(dir, { recursive: true });
    for (const it of files) {
      const dest = inst.assertInside(dir, path.join(dir, it.filename));
      try { fs.renameSync(path.join(tmp, path.basename(it.filename)), dest); } catch { fs.copyFileSync(path.join(tmp, path.basename(it.filename)), dest); }
    }
  } finally { try { fs.rmSync(tmp, { recursive: true, force: true }); } catch {} }
  // aggiornamento: il file vecchio dello stesso progetto viene tolto subito
  for (const f of modsources.staleFiles(profile.extraMods, files)) {
    if (f === path.basename(f)) { try { fs.unlinkSync(inst.assertInside(dir, path.join(dir, f))); } catch {} }
  }
  const extra = modsources.mergeExtra(profile.extraMods, items, profile.version);
  return { ok: true, items, settings: settingsStore.upsertProfile(app, { id: profile.id, extraMods: extra }) };
}
ipcMain.handle('mods:install', wrap((_e, q) => installMod(q)));
async function uninstallMod(q) {
  const { root, profile } = currentCtx(q && q.profileId);
  const m = (profile.extraMods || []).find((x) => x.projectId === q.projectId);
  if (m && m.filename) {
    const dir = path.join(inst.instanceDir(root, profile), 'mods');
    if (m.filename === path.basename(m.filename)) { try { fs.unlinkSync(inst.assertInside(dir, path.join(dir, m.filename))); } catch {} }
  }
  return { ok: true, settings: settingsStore.upsertProfile(app, { id: profile.id, extraMods: (profile.extraMods || []).filter((x) => x.projectId !== q.projectId) }) };
}
ipcMain.handle('mods:uninstall', wrap((_e, q) => uninstallMod(q)));
ipcMain.handle('mods:updates', wrap(async (_e, q) => {
  const { profile } = currentCtx(q && q.profileId);
  return { ok: true, updates: await sources.updates(profile.extraMods, profile.version, loaderFor(profile.version)), version: profile.version };
}));
// Canali v1.4 (Modrinth) mantenuti per compatibilità: stessa logica con source = modrinth
ipcMain.handle('modrinth:search', wrap(async (_e, q) => {
  const { profile } = currentCtx(q && q.profileId);
  return { ok: true, ...(await modrinth.search({ query: q?.query || '', type: q?.type, mcVersion: profile.version, offset: q?.offset })) };
}));
ipcMain.handle('modrinth:plan', wrap(async (_e, q) => {
  const { profile } = currentCtx(q && q.profileId);
  const { items } = await planFor({ ...q, source: 'modrinth' }, profile);
  return { ok: true, items, version: profile.version };
}));
ipcMain.handle('modrinth:install', wrap((_e, q) => installMod({ ...q, source: 'modrinth' })));
ipcMain.handle('modrinth:uninstall', wrap((_e, q) => uninstallMod(q)));

// ---------------- FPS Boost (mod di performance da perf-mods.json) ----------------
let perfCache = null;
function perfList() {
  // __dirname = radice dell'app.asar in esecuzione (inclusa o aggiornata): il file viaggia con gli aggiornamenti
  if (!perfCache) perfCache = perfmods.load(__dirname, app.isPackaged ? process.resourcesPath : null);
  return perfCache;
}
// Dati veri dei progetti (icona, descrizione, download) dall'API Modrinth, in cache per 6 ore
const perfMeta = new Map();
async function perfProjects(ids) {
  const need = ids.filter((id) => !perfMeta.has(id) || Date.now() - perfMeta.get(id).at > 6 * 3600e3);
  if (need.length) {
    try {
      const { getJson } = require('./src/lib/net');
      const list = await getJson(`https://api.modrinth.com/v2/projects?ids=${encodeURIComponent(JSON.stringify(need))}`);
      for (const p of list) perfMeta.set(p.id, { at: Date.now(), title: p.title, description: p.description, downloads: p.downloads,
        icon: p.icon_url && /^https:\/\/cdn\.modrinth\.com\//.test(p.icon_url) ? p.icon_url : null, slug: p.slug });
    } catch { /* offline: restano nome e testo del launcher */ }
  }
  return Object.fromEntries(ids.filter((id) => perfMeta.has(id)).map((id) => [id, perfMeta.get(id)]));
}
ipcMain.handle('fpsboost:get', wrap(async (_e, q) => {
  const { profile } = currentCtx(q && q.profileId);
  const ui = perfmods.forUi(perfList(), profile.version, loaderFor(profile.version), profile.fpsBoost);
  const meta = await perfProjects(ui.mods.map((m) => m.modrinthId));
  ui.mods = ui.mods.map((m) => (meta[m.modrinthId] ? { ...m, icon: meta[m.modrinthId].icon, liveDescription: meta[m.modrinthId].description, downloads: meta[m.modrinthId].downloads } : m));
  return { ok: true, ...ui, vulkan: !!(profile.mods && profile.mods.vulkanmod) && loaderFor(profile.version) === 'fabric' };
}));
ipcMain.handle('fpsboost:set', wrap((_e, q) => {
  const { profile } = currentCtx(q && q.profileId);
  const cur = perfmods.cleanPrefs(profile.fpsBoost);
  if (typeof q?.on === 'boolean') cur.on = q.on;
  if (typeof q?.mod === 'string' && typeof q?.value === 'boolean') {
    const m = perfmods.forVersion(perfList(), profile.version, loaderFor(profile.version)).find((x) => x.modrinthId === q.mod);
    if (m && m.optional) cur.mods[m.modrinthId] = q.value;
  }
  const settings = settingsStore.upsertProfile(app, { id: profile.id, fpsBoost: cur });
  const p = settings.profiles.find((x) => x.id === profile.id) || settingsStore.currentProfile(settings);
  return { ok: true, settings, ...perfmods.forUi(perfList(), p.version, loaderFor(p.version), p.fpsBoost) };
}));

// ---------------- Game Boost (Windows, opt-in) ----------------
const gameboost = gameboostLib.create({ app });
ipcMain.handle('gameboost:scan', wrap(async () => {
  const s = settingsStore.load(app);
  if (!gameboost.supported || !s.gameBoost) return { ok: true, supported: gameboost.supported, enabled: !!s.gameBoost, apps: [] };
  const apps = await gameboost.scan({ includeVoice: !!s.gameBoostDiscord });
  return { ok: true, supported: true, enabled: true, apps: apps.map((a) => ({ key: a.key, label: a.label, category: a.category, known: a.known, memBytes: a.memBytes, title: a.title, count: a.pids.length })) };
}));
// Chiude SOLO le app confermate dall'utente (chiavi dell'ultimo elenco), prima in modo gentile
ipcMain.handle('gameboost:close', wrap(async (_e, q) => {
  if (!gameboost.supported || !settingsStore.load(app).gameBoost) return { ok: false, error: 'unsupported' };
  const keys = Array.isArray(q && q.keys) ? q.keys.map(String).slice(0, 40) : [];
  const r = q && q.force === true ? await gameboost.forceClose(keys) : await gameboost.closeGracefully(keys);
  return { ok: true, ...r };
}));

// ---------------- Pacchetti Astral (bundle per versione) ----------------
ipcMain.handle('bundles:list', wrap(async (_e, q) => {
  const { profile } = currentCtx(q && q.profileId);
  bundles.setCacheDir(app.getPath('userData'));
  const cat = await bundles.catalogFor(profile.version, { force: !!(q && q.force) });
  return { ok: true, ...bundles.forUi(cat), selected: (profile.bundles || {})[profile.version] || [] };
}));
ipcMain.handle('bundles:set', wrap(async (_e, q) => {
  const { profile } = currentCtx(q && q.profileId);
  bundles.setCacheDir(app.getPath('userData'));
  const cat = await bundles.catalogFor(profile.version);
  const keys = bundles.applyAction(cat, (profile.bundles || {})[profile.version] || [],
    { type: q && q.type, bundle: String(q && q.bundle), pkg: q && q.pkg != null ? String(q.pkg) : undefined, on: q && q.on });
  const state = { ...(profile.bundles || {}), [profile.version]: keys };
  const settings = settingsStore.upsertProfile(app, { id: profile.id, bundles: bundles.cleanState(state) });
  return { ok: true, settings, selected: keys };
}));
ipcMain.handle('packs:list', wrap((_e, profileId) => {
  const { root, profile } = currentCtx(profileId);
  return { ok: true, items: inst.listResourcepacks(root, profile) };
}));
ipcMain.handle('packs:delete', wrap(async (_e, profileId, name) => {
  const { root, profile } = currentCtx(profileId);
  const p = inst.resourcepackPath(root, profile, name);
  try { await shell.trashItem(p); } catch { fs.unlinkSync(p); }
  return { ok: true };
}));
ipcMain.handle('packs:openFolder', wrap((_e, profileId) => {
  const { root, profile } = currentCtx(profileId);
  const dir = inst.resourcepacksDir(root, profile);
  fs.mkdirSync(dir, { recursive: true }); shell.openPath(dir); return { ok: true };
}));
// v1.6.4 Cartella mods del profilo (ogni profilo/versione ha la sua istanza, NON .minecraft/mods):
// apri cartella, elenco dei jar aggiunti a mano, aggiungi .jar dal PC, togli (nel Cestino)
const modsDirOf = (root, profile) => path.join(inst.instanceDir(root, profile), 'mods');
ipcMain.handle('mods:openFolder', wrap((_e, profileId) => {
  const { root, profile } = currentCtx(profileId);
  const dir = modsDirOf(root, profile);
  fs.mkdirSync(dir, { recursive: true }); shell.openPath(dir); return { ok: true, dir };
}));
ipcMain.handle('mods:userList', wrap((_e, profileId) => {
  const { root, profile } = currentCtx(profileId);
  const gameDir = inst.instanceDir(root, profile);
  let scanned = [];
  try { scanned = compatLib.scan(path.join(gameDir, 'mods')); } catch {}
  const items = require('./src/lib/mods').userJars(gameDir).map((file) => {
    const j = scanned.find((x) => x.file === file);
    return { file, name: (j && j.mod && (j.mod.name || j.mod.id)) || null, version: (j && j.mod && j.mod.version) || null };
  });
  return { ok: true, dir: modsDirOf(root, profile), items };
}));
ipcMain.handle('mods:addFiles', wrap(async (_e, profileId) => {
  const { root, profile } = currentCtx(profileId);
  const r = await dialog.showOpenDialog(mainWindow, { properties: ['openFile', 'multiSelections'], filters: [{ name: 'Mod (.jar)', extensions: ['jar'] }] });
  if (r.canceled || !r.filePaths.length) return { ok: false, error: 'cancelled' };
  const dir = modsDirOf(root, profile);
  fs.mkdirSync(dir, { recursive: true });
  const added = [];
  for (const src of r.filePaths) {
    const name = path.basename(src);
    if (!/\.jar$/i.test(name) || /^astral-hud-/i.test(name)) continue;
    fs.copyFileSync(src, inst.assertInside(dir, path.join(dir, name)));
    added.push(name);
  }
  return { ok: true, added, dir };
}));
ipcMain.handle('mods:removeUser', wrap(async (_e, profileId, name) => {
  const { root, profile } = currentCtx(profileId);
  if (typeof name !== 'string' || name !== path.basename(name) || !/\.jar$/i.test(name) || /^astral-hud-/i.test(name)) throw new Error('bad_name');
  const dir = modsDirOf(root, profile);
  const p = inst.assertInside(dir, path.join(dir, name));
  try { await shell.trashItem(p); } catch { fs.unlinkSync(p); }
  return { ok: true };
}));


// ---- Amici / stato online / party: v1.6 in src/lib/astralApi.js (sezione in fondo al file) ----
const fwrap = (fn) => async (...a) => { try { return { ok: true, data: await fn(...a) }; } catch (e) { return { ok: false, error: e.message }; } };
// Badge di grado Astral (v1.4): il proprio account Microsoft e' verificato; gli altri solo se il Worker li conferma
const badges = require('./src/lib/badges').create(app);
ipcMain.handle('badges:resolve', fwrap((_e, items) => {
  const acc = accounts.current(app);
  const own = acc && acc.type !== 'offline' ? String(acc.uuid || '').replace(/-/g, '').toLowerCase() : null;
  const list = (Array.isArray(items) ? items : []).slice(0, 100).map((i) => {
    const u = String((i && i.uuid) || '').replace(/-/g, '').toLowerCase();
    // verificato: il proprio account Microsoft, oppure un amico online (presenza firmata col certificato Mojang, dal Worker)
    return { uuid: u, verified: (!!own && u === own) || !!(i && i.online) };
  });
  return badges.resolve(list);
}));

// =====================================================================================================
// v1.6: crash report, benchmark FPS, Discord Rich Presence, amici & chat (Worker Astral), stato Hypixel
// =====================================================================================================

// Traduzioni anche nel processo principale (Discord RPC): stessi file del renderer, una lingua alla volta
const I18N = (() => {
  const out = {};
  try { for (const f of fs.readdirSync(path.join(__dirname, 'src', 'i18n'))) if (f.endsWith('.json')) out[f.slice(0, -5)] = JSON.parse(fs.readFileSync(path.join(__dirname, 'src', 'i18n', f), 'utf8')); } catch {}
  return out;
})();
function mainT() {
  const s = settingsStore.load(app);
  const lang = I18N[s.language] ? s.language : (I18N[(app.getLocale() || 'en').slice(0, 2)] ? (app.getLocale() || 'en').slice(0, 2) : 'en');
  const dict = I18N[lang] || {};
  return (key, params = {}) => String(dict[key] ?? key).replace(/\{(\w+)\}/g, (_, k) => (params[k] ?? ''));
}
const knownIdentities = () => {
  const list = accounts.publicList(app).list;
  return { names: list.map((a) => a.name).filter(Boolean), uuids: list.map((a) => a.uuid).filter(Boolean) };
};

// ---------------- Token Astral (sessione amici/chat), cifrato con il portachiavi del sistema ----------------
const sessionFile = () => path.join(app.getPath('userData'), 'astral-session.json');
let sessionMem = null;
const sessionStore = {
  get() {
    if (sessionMem) return sessionMem;
    try {
      const d = JSON.parse(fs.readFileSync(sessionFile(), 'utf8'));
      if (!d || !d.enc || !safeStorage.isEncryptionAvailable()) return null;
      sessionMem = JSON.parse(safeStorage.decryptString(Buffer.from(d.enc, 'base64')));
      return sessionMem;
    } catch { return null; }
  },
  set(v) {
    sessionMem = v;
    try {   // senza cifratura del sistema il token resta solo in memoria (si rifà l'accesso al prossimo avvio)
      if (safeStorage.isEncryptionAvailable()) fs.writeFileSync(sessionFile(), JSON.stringify({ enc: safeStorage.encryptString(JSON.stringify(v)).toString('base64') }));
    } catch {}
  },
  clear() { sessionMem = null; try { fs.unlinkSync(sessionFile()); } catch {} }
};

// Token Minecraft dell'account (stesso rinnovo msmc del gioco e delle skin); il token resta sul PC, va solo a Mojang
const astralApi = astralApiLib.create({
  getAccount: () => accounts.current(app),
  getMinecraftToken: async (acc) => {
    if (acc.type === 'offline') throw new Error('premium_required');
    try { return await mcTokenFor(acc.uuid); }
    catch (e) { throw new Error(e.message === 'skin_network' ? 'offline' : (e.message === 'skin_offline' ? 'premium_required' : e.message)); }
  },
  store: sessionStore
});

// ---------------- Crash report ----------------
const CrashReports = (() => {
  const pending = new Map();   // id locale -> { payload, preview, files, sent }
  function prepare(opts) {
    // versione della mod Astral: dal jar nella cartella mods dell'istanza (senza jar: session.json, dentro buildReport)
    let modVersion = null;
    try { const j = fs.readdirSync(path.join(opts.gameDir, 'mods')).find((f) => /^astral-hud-[\d.]+-mc/.test(f)); if (j) modVersion = /^astral-hud-([\d.]+)-mc/.exec(j)[1]; } catch {}
    const r = crashLib.buildReport({ modVersion, ...opts, launcherVersion: RUNNING_VERSION, platform: process.platform, arch: process.arch, known: knownIdentities() });
    const id = `c${Date.now().toString(36)}`;
    pending.set(id, { ...r, sent: null, gameDir: opts.gameDir, root: opts.root });
    for (const k of [...pending.keys()].slice(0, -5)) pending.delete(k);
    return { id, summary: r.summary, preview: r.preview, bytes: Buffer.byteLength(r.preview), hasCrashReport: r.hasCrashReport, hasHsErr: r.hasHsErr };
  }
  async function send(id) {
    const p = pending.get(id);
    if (!p) throw new Error('crash_unknown');
    if (p.sent) return { id, reportId: p.sent };
    // il payload inviato è esattamente quello mostrato all'utente (già redatto quando è stato creato)
    const res = await astralApi.sendCrash(p.payload);
    p.sent = res.id;
    return { id, reportId: res.id };
  }
  return { prepare, send, get: (id) => pending.get(id) };
})();
ipcMain.handle('crash:send', fwrap(async (_e, q) => {
  if (q && q.always === true) settingsStore.save(app, { crashAutoSend: true });
  return CrashReports.send(String(q && q.id));
}));
ipcMain.handle('crash:copy', fwrap((_e, id) => {
  const p = CrashReports.get(String(id));
  if (!p) throw new Error('crash_unknown');
  clipboard.writeText(p.preview.slice(0, 400000));
  return true;
}));
ipcMain.handle('crash:openFolder', fwrap((_e, id) => {
  const p = CrashReports.get(String(id));
  const root = gameRoot();
  let target = p && p.files && (p.files.crashReport || p.files.hsErr);
  if (target && inst.isInside(root, target)) { shell.showItemInFolder(target); return true; }
  const dir = inst.logsDir(root);
  fs.mkdirSync(dir, { recursive: true }); shell.openPath(dir); return true;
}));

// ---------------- Stato del gioco (status.json della mod) -> Discord + amici ----------------
const GameStatus = (() => {
  let cur = null;      // { gameDir, mcVersion, startedAt, plannedServer, status }
  let timer = null;
  function read() {
    if (!cur) return;
    let st = null;
    try { st = presenceLib.parseStatus(fs.readFileSync(path.join(cur.gameDir, 'astral', 'status.json'), 'utf8')); } catch { st = null; }
    // file di una sessione precedente: ignorato
    if (st && st.updatedAt && st.updatedAt < cur.startedAt - 5000) st = null;
    const key = JSON.stringify(st && { s: st.state, v: st.server, f: st.fresh });
    if (key !== cur.key) { cur.key = key; cur.status = st; onChange(); }
  }
  function onChange() { Rpc.update(); Social.heartbeat(); send('game:status', snapshot()); }
  function snapshot() { return { running: !!cur, mcVersion: cur ? cur.mcVersion : '', status: cur ? cur.status : null }; }
  return {
    start(o) { cur = { ...o, status: null, key: '' }; clearInterval(timer); timer = setInterval(read, 5000); read(); onChange(); },
    stop() { clearInterval(timer); timer = null; cur = null; onChange(); },
    snapshot,
    get: () => cur
  };
})();

// ---------------- Discord Rich Presence ----------------
const DISCORD_APP_ID = '1586071862822047918';
const DISCORD_INVITE = 'https://discord.gg/xtnah3SAXJ';
const Rpc = (() => {
  let client = null; let state = 'off'; let retry = null; let refresh = null; let lastAct = '';
  const enabled = () => settingsStore.load(app).discordRpc !== false;
  async function ensure() {
    if (!enabled()) return false;
    if (client && client.isConnected()) return true;
    if (state === 'connecting') return false;
    state = 'connecting';
    client = discordRpcLib.create({ clientId: DISCORD_APP_ID });
    client.on('close', () => { state = 'disconnected'; lastAct = ''; send('rpc:state', { state }); });
    const ok = await client.connect().catch(() => false);
    state = ok ? 'connected' : 'unavailable';
    send('rpc:state', { state });
    return ok;
  }
  async function update() {
    if (!enabled()) return;
    if (!(await ensure())) return;
    const s = settingsStore.load(app);
    const g = GameStatus.get();
    const act = presenceLib.activityFor({
      status: g && g.status, gameRunning: !!g, launcherVersion: RUNNING_VERSION, mcVersion: g && g.mcVersion,
      showServer: s.discordRpcShowServer !== false, startedAt: g && g.startedAt, joinUrl: DISCORD_INVITE
    }, mainT());
    const key = JSON.stringify(act);
    if (key === lastAct) return;
    try { await client.setActivity(act); lastAct = key; } catch (e) { console.warn('rpc', e.message); }
  }
  async function disable() {
    lastAct = '';
    if (client) { try { await client.clearActivity(); } catch {} client.close(); }
    client = null; state = 'off'; send('rpc:state', { state });
  }
  function startLoop() {
    clearInterval(retry);
    // Discord aperto dopo il launcher: nuovo tentativo ogni 30 s (connessione locale, nessuna rete)
    retry = setInterval(() => { if (enabled() && !(client && client.isConnected())) { state = 'off'; update(); } }, 30000);
    // v1.6.2: ricontrollo ogni 15 s anche da collegato. Un aggiornamento perso (Discord in collegamento o setActivity fallito
    // nel momento in cui status.json passava da "avvio" a "menu") lasciava "Avvio del gioco" fino al cambio di stato
    // successivo. Se l'attività non è cambiata non si invia nulla (stesso JSON = nessuna chiamata a Discord).
    clearInterval(refresh);
    refresh = setInterval(() => { if (enabled() && client && client.isConnected()) update(); }, 15000);
    update();
  }
  return { update, disable, startLoop, state: () => state };
})();
app.whenReady().then(() => setTimeout(() => Rpc.startLoop(), 3000));
app.on('before-quit', () => { Rpc.disable().catch(() => {}); });
ipcMain.handle('rpc:state', () => ({ state: Rpc.state(), enabled: settingsStore.load(app).discordRpc !== false }));
ipcMain.handle('rpc:apply', async () => {
  const s = settingsStore.load(app);
  if (s.discordRpc === false) await Rpc.disable(); else await Rpc.update();
  return { state: Rpc.state(), enabled: s.discordRpc !== false };
});

// ---------------- Amici, presenza, inviti, chat ----------------
const Social = (() => {
  let lastBeat = 0; let beating = false;
  const privacy = () => { const s = settingsStore.load(app); return { showOnline: s.friendsShowOnline !== false, showServer: s.friendsShowServer !== false }; };
  async function heartbeat(force = false) {
    if (beating || (!force && Date.now() - lastBeat < 15000 && !GameStatus.get())) return;
    if (!astralApi.isSignedIn()) return;   // l'accesso agli amici lo decide l'utente (pagina Amici)
    beating = true;
    try {
      const g = GameStatus.get();
      const pv = privacy();
      const p = presenceLib.friendPresence({ status: g && g.status, gameRunning: !!g, mcVersion: g && g.mcVersion }, pv);
      // impostazione "nascondi server": anche il Worker la riceve (hideServer=true -> il server non viene mai condiviso)
      await astralApi.presence(p, { hideServer: pv.showServer === false });
      lastBeat = Date.now();
    } catch (e) { /* Worker offline: riprova al prossimo giro */ }
    finally { beating = false; }
  }
  return { heartbeat };
})();
// heartbeat ogni 60 s (la presenza scade dopo 90 s sul Worker)
setInterval(() => Social.heartbeat(true), 60000);
app.whenReady().then(() => setTimeout(() => Social.heartbeat(true), 8000));

// Errori: codice stabile per il renderer (worker_offline / worker_unavailable / premium_required / ...)
const awrap = (fn) => async (...a) => {
  try { return { ok: true, data: await fn(...a) }; }
  catch (e) { return { ok: false, error: (e && (e.code || e.message)) || 'error', ...(e && e.detail ? e.detail : {}) }; }
};
ipcMain.handle('friends:status', awrap(async () => {
  const acc = accounts.current(app);
  return { signedIn: astralApi.isSignedIn(), account: acc ? { uuid: acc.uuid, name: acc.name, type: acc.type } : null };
}));
ipcMain.handle('friends:signin', awrap(async () => { const r = await astralApi.signIn(); Social.heartbeat(true); return r; }));
ipcMain.handle('friends:signout', awrap(() => astralApi.signOut()));
ipcMain.handle('friends:list', awrap(async () => {
  const d = await astralApi.friends();
  // inviti: senza "Accetta inviti" non si mostrano (l'invito resta sul Worker e scade da solo)
  if (settingsStore.load(app).friendsAllowInvites === false) d.invites = [];
  else if (!d.invites.length) { try { d.invites = await astralApi.invites(); } catch { /* elenco inviti nel /v1/friends o non disponibile */ } }
  // i messaggi non letti arrivano già in /v1/social/friends (campo unread di ogni amico)
  return d;
}));
ipcMain.handle('friends:request', awrap((_e, name) => astralApi.request(name)));
ipcMain.handle('friends:accept', awrap((_e, uuid) => astralApi.accept(uuid)));
ipcMain.handle('friends:decline', awrap((_e, uuid) => astralApi.decline(uuid)));
ipcMain.handle('friends:remove', awrap((_e, uuid) => astralApi.remove(uuid)));
ipcMain.handle('friends:dismiss', awrap((_e, id) => astralApi.dismissInvite(id)));
// Invita al MIO server: quello in cui sono adesso (status.json) oppure la destinazione scelta in Home
ipcMain.handle('friends:invite', awrap((_e, uuid) => {
  const s = settingsStore.load(app);
  const g = GameStatus.get();
  const live = g && g.status && g.status.fresh && g.status.state === 'multiplayer' ? g.status.server : '';
  const server = live || serverString(s.server);
  if (!server) throw Object.assign(new Error('no_server'), { code: 'no_server' });
  const prof = settingsStore.currentProfile(s);
  return astralApi.invite(uuid, server, (g && g.mcVersion) || (prof && prof.version) || '');
}));
// Entra nel server dell'invito: lo imposta come destinazione; il renderer avvia il gioco.
// 1.21.11 / 26.4 -> --quickPlayMultiplayer, 1.8.9 -> --server/--port (quickPlayFor)
ipcMain.handle('friends:join', awrap((_e, server, version) => {
  const m = /^([a-z0-9.\-]{1,70})(?::(\d{1,5}))?$/i.exec(String(server || ''));
  if (!m) throw Object.assign(new Error('bad_server'), { code: 'bad_server' });
  const settings = settingsStore.save(app, { server: { name: presenceLib.serverName(m[1]) || m[1], host: m[1], port: Number(m[2]) || 25565 } });
  const prof = settingsStore.currentProfile(settings);
  const v = typeof version === 'string' && ['1.8.9', '1.21.11', '26.4'].includes(version) ? version : null;
  return { settings, versionMismatch: v && prof && prof.version !== v ? v : null, mode: quickPlayFor((prof && prof.version) || '1.21.11', { host: m[1], port: Number(m[2]) || 25565 }).type };
}));
ipcMain.handle('chat:messages', awrap((_e, uuid, after) => astralApi.messages(uuid, after)));
ipcMain.handle('chat:send', awrap((_e, uuid, body) => astralApi.send(uuid, body)));
ipcMain.handle('chat:read', awrap((_e, uuid, lastId) => astralApi.markRead(uuid, lastId)));
ipcMain.handle('game:status', () => GameStatus.snapshot());
ipcMain.handle('privacy:apply', () => { Social.heartbeat(true); return true; });

// ---------------- Benchmark FPS ----------------
const benchDir = () => app.getPath('userData');
let benchRunning = false;
function waitForClose() {
  let fn; const promise = new Promise((resolve) => { fn = resolve; closeWaiters.push(fn); });
  return { promise, cancel: () => { const i = closeWaiters.indexOf(fn); if (i >= 0) closeWaiters.splice(i, 1); } };
}
async function runOneBenchmark({ profileId, version, fpsOn, seconds, step, steps, profileOverride = null, used = null, onLaunched = null, extra = {} }) {
  const s = settingsStore.load(app);
  const profile = profileById(s, profileId);
  const prefs = perfmods.cleanPrefs(profile.fpsBoost);
  const bench = { seconds, versionOverride: version, ...(fpsOn === null || fpsOn === undefined ? {} : { fpsBoostOverride: { ...prefs, on: fpsOn } }), ...(profileOverride ? { profileOverride } : {}) };
  send('bench:progress', { phase: 'launch', step, steps, fpsOn, version, ...extra });
  const closed = waitForClose();
  const r = await launchGame({ profileId: profile.id, bench });
  if (!r.ok) { closed.cancel(); throw Object.assign(new Error(r.error || 'launch_failed'), { code: r.error || 'launch_failed' }); }
  let launched = null;
  if (onLaunched) { try { launched = onLaunched(r); } catch (e) { launched = { error: e.code || e.message }; } }
  send('bench:progress', { phase: 'measuring', step, steps, fpsOn, version, seconds, ...extra });
  const c = await closed.promise;
  if (launched && launched.error) throw Object.assign(new Error(launched.error), { code: launched.error, launched });
  // solo il file scritto dalla mod in QUESTO avvio (dopo startedAt, mai uno già usato): niente numeri riciclati
  const res = benchmarkLib.findResult(c.gameDir, c.startedAt, used);
  if (!res) throw Object.assign(new Error('bench_no_result'), { code: 'bench_no_result', exitCode: c.code, launched });
  if (used) used.add(res.file);
  return launched ? { ...res, launched } : res;
}
ipcMain.handle('bench:history', awrap(() => ({ items: benchmarkLib.readHistory(benchDir()), seconds: benchmarkLib.DEFAULT_SECONDS })));
ipcMain.handle('bench:remove', awrap((_e, id) => ({ items: benchmarkLib.removeHistory(benchDir(), String(id)) })));
ipcMain.handle('bench:run', awrap(async (_e, q) => {
  if (benchRunning || gameState !== 'idle') throw Object.assign(new Error('already_running'), { code: 'already_running' });
  const s = settingsStore.load(app);
  const profile = profileById(s, q && q.profileId);
  const version = ['1.8.9', '1.21.11', '26.4'].includes(q && q.version) ? q.version : profile.version;
  if (!profile.useFabric) throw Object.assign(new Error('bench_needs_fabric'), { code: 'bench_needs_fabric' });
  const mode = q && q.mode === 'compare' ? 'compare' : 'single';
  const seconds = benchmarkLib.DEFAULT_SECONDS;
  benchRunning = true;
  try {
    if (mode === 'compare') {
      // due avvii: prima senza FPS Boost, poi con; lo stato salvato del profilo non viene mai toccato
      const off = await runOneBenchmark({ profileId: profile.id, version, fpsOn: false, seconds, step: 1, steps: 2 });
      const on = await runOneBenchmark({ profileId: profile.id, version, fpsOn: true, seconds, step: 2, steps: 2 });
      const item = benchmarkLib.addHistory(benchDir(), { mode, mcVersion: version, profileName: profile.name, off, on, compare: benchmarkLib.compare(off, on) });
      return { item };
    }
    const fpsOn = !!(profile.fpsBoost && profile.fpsBoost.on);
    const result = await runOneBenchmark({ profileId: profile.id, version, fpsOn: null, seconds, step: 1, steps: 1 });
    const item = benchmarkLib.addHistory(benchDir(), { mode, mcVersion: version, profileName: profile.name, fpsBoost: fpsOn, result });
    return { item };
  } finally {
    benchRunning = false;
    send('bench:progress', { phase: 'done' });
  }
}));
// ---------------- v1.6.1 Confronto mod (Test A vs Test B) ----------------
const modsInfoOf = (modsDir) => {
  // id Fabric (fabric.mod.json) e nomi dei jar realmente presenti in mods/ durante l'avvio
  const jars = compatLib.scan(modsDir);
  return { ids: jars.filter((j) => j.mod).map((j) => j.mod.id), mods: jars.map((j) => (j.mod ? `${j.mod.name} ${j.mod.version}` : j.file)) };
};
ipcMain.handle('bench:modcompareInfo', awrap(async (_e, q) => {
  const s = settingsStore.load(app);
  const profile = profileById(s, q && q.profileId);
  const version = ['1.8.9', '1.21.11', '26.4'].includes(q && q.version) ? q.version : profile.version;
  const vk = await vulkanFor(version);
  const loader = loaderFor(version);
  const presets = modCompare.presetsFor(version, vk);
  const p = { ...profile, version };
  return {
    version, presets, vulkan: vk, loader,
    base: modCompare.configFromProfile(p),
    configs: Object.fromEntries(presets.map((k) => [k, modCompare.presetConfigs(k, p)])),
    // interruttori per "Personalizzato": mod del catalogo per questo loader (non Sodium/VulkanMod/Astral HUD), FPS Boost opzionali, mod aggiunte
    catalog: Object.keys(require('./src/lib/mods').CATALOG).filter((k) => require('./src/lib/mods').CATALOG[k].loaders.includes(loader) && !modCompare.SODIUM_FAMILY.includes(k) && k !== 'vulkanmod'),
    perf: perfmods.forUi(perfList(), version, loader, profile.fpsBoost).mods.filter((m) => m.optional && !modCompare.SODIUM_FAMILY_IDS.includes(m.modrinthId)).map((m) => ({ id: m.modrinthId, name: m.name, enabled: !!m.enabled })),
    extra: (profile.extraMods || []).map((m) => ({ id: String(m.projectId || m.slug || m.filename || ''), name: String(m.title || m.slug || m.filename || m.projectId || '') })).filter((m) => m.id)
  };
}));
// Copie rimaste da un confronto interrotto: ripristino della cartella mods al prossimo avvio del launcher
function recoverModCompare() {
  try {
    const s = settingsStore.load(app); const root = gameRoot(s);
    const dirs = new Set();
    for (const p of s.profiles) for (const v of ['1.8.9', '1.21.11', '26.4']) { try { dirs.add(inst.instanceDir(root, { ...p, version: v })); } catch {} }
    for (const gd of dirs) for (const b of modCompare.pendingBackups(gd)) {
      const r = modCompare.restore(gd, b);
      console.warn('[Astral] Confronto mod interrotto: cartella mods ripristinata', path.basename(gd), r.ok ? 'ok' : r.diff.join(','));
    }
  } catch (e) { console.warn('modcompare recover', e.message); }
}
app.whenReady().then(() => setTimeout(() => { if (gameState === 'idle' && !benchRunning) recoverModCompare(); }, 2000));
ipcMain.handle('bench:modcompare', awrap(async (_e, q) => {
  if (benchRunning || gameState !== 'idle') throw Object.assign(new Error('already_running'), { code: 'already_running' });
  const s = settingsStore.load(app);
  const profile = profileById(s, q && q.profileId);
  const version = ['1.8.9', '1.21.11', '26.4'].includes(q && q.version) ? q.version : profile.version;
  if (!profile.useFabric) throw Object.assign(new Error('bench_needs_fabric'), { code: 'bench_needs_fabric' });
  const vkNeeded = [q && q.a, q && q.b].some((c) => c && c.vulkanmod === true);
  const vk = vkNeeded ? await vulkanFor(version) : null;
  let plan = modCompare.planRuns(q && q.a, q && q.b, q && q.first);
  if (plan.needsChoice) throw Object.assign(new Error('modcompare_choose_first'), { code: 'modcompare_choose_first' });
  const runs = [['a', plan.a], ['b', plan.b]].map(([k, c]) => [k, modCompare.forVersion(c, version, vk)]);
  const labels = { a: String((q && q.labelA) || 'A').slice(0, 40), b: String((q && q.labelB) || 'B').slice(0, 40) };
  const p = { ...profile, version };
  const gameDir = inst.instanceDir(gameRoot(s), p);
  fs.mkdirSync(gameDir, { recursive: true });
  try { require('./src/lib/polyfrost').quarantine(gameDir); } catch {}
  const seconds = benchmarkLib.DEFAULT_SECONDS;
  // configurazione reale delle mod salvata prima del primo avvio, rimessa al suo posto dopo il secondo (anche dopo un errore)
  const saved = modCompare.backup(gameDir);
  benchRunning = true;
  const out = {}; const used = new Set();
  let restore = null;
  try {
    for (const [i, [k, cfg]] of runs.entries()) {
      try {
        const res = await runOneBenchmark({ profileId: profile.id, version, fpsOn: null, seconds, step: i + 1, steps: 2, used,
          profileOverride: modCompare.toOverride(cfg, p), extra: { test: k, label: labels[k] },
          onLaunched: (r) => {
            const info = modsInfoOf(path.join(r.gameDir || gameDir, 'mods'));
            // VulkanMod o Sodium chiesti ma non installati (es. senza internet o build mancante): il risultato non sarebbe di questo test
            const bad = modCompare.verifyRun(cfg, info.ids);
            return bad ? { error: 'modcompare_' + bad, mods: info.mods } : info;
          } });
        const { launched, ...result } = res;
        out[k] = { result, mods: launched ? launched.mods : [] };
      } catch (e) {
        // nessun numero per questo test: errore e basta (niente risultati vecchi o stimati)
        out[k] = { result: null, error: e.code || e.message || 'launch_failed', mods: (e.launched && e.launched.mods) || [] };
      }
    }
  } finally {
    try { restore = modCompare.restore(gameDir, saved.dir); } catch (e) { restore = { ok: false, error: e.message, diff: [] }; }
    benchRunning = false;
    send('bench:progress', { phase: 'done' });
  }
  const a = modCompare.testEntry(labels.a, runs[0][1], out.a);
  const b = modCompare.testEntry(labels.b, runs[1][1], out.b);
  const both = !!(a.result && b.result);
  const item = benchmarkLib.addHistory(benchDir(), {
    mode: 'modcompare', mcVersion: version, profileName: profile.name, profileId: profile.id, split: plan.split || null,
    a, b, compare: both ? benchmarkLib.compare(a.result, b.result) : null, recommendation: both ? modCompare.recommend(a.result, b.result) : null,
    restored: !!(restore && restore.ok)
  });
  return { item, restore: { ok: !!(restore && restore.ok), diff: (restore && restore.diff) || [] } };
}));
// "Usa questa configurazione": salva nel profilo la configurazione vincente (solo su richiesta dell'utente)
ipcMain.handle('bench:applyConfig', awrap(async (_e, q) => {
  if (gameState !== 'idle' || benchRunning) throw Object.assign(new Error('already_running'), { code: 'already_running' });
  const it = benchmarkLib.readHistory(benchDir()).find((x) => x.id === String(q && q.id) && x.mode === 'modcompare');
  if (!it) throw Object.assign(new Error('bench_not_found'), { code: 'bench_not_found' });
  const which = q && q.which === 'a' ? 'a' : 'b';
  if (!it.recommendation || !it[which] || !it[which].result) throw Object.assign(new Error('bench_no_result'), { code: 'bench_no_result' });
  const s = settingsStore.load(app);
  const profile = s.profiles.find((x) => x.id === it.profileId);
  if (!profile) throw Object.assign(new Error('bench_profile_gone'), { code: 'bench_profile_gone' });
  const cfg = modCompare.cleanConfig(it[which].config);
  if (cfg.vulkanmod) {
    const vk = await vulkanFor(profile.version);
    if (!vk.available) throw Object.assign(new Error('vulkan_' + (vk.reason || 'no_build')), { code: 'vulkan_' + (vk.reason || 'no_build') });
  }
  const upd = modCompare.profileUpdate(cfg, profile);
  const settings = settingsStore.upsertProfile(app, { id: profile.id, ...upd });
  return { settings, renderer: upd.renderer };
}));
// Immagine condivisibile (PNG disegnato dal renderer su canvas): salva su file o copia negli appunti
function pngFromDataUrl(dataUrl) {
  const m = /^data:image\/png;base64,([A-Za-z0-9+/=]+)$/.exec(String(dataUrl || ''));
  if (!m) throw Object.assign(new Error('bad_image'), { code: 'bad_image' });
  const buf = Buffer.from(m[1], 'base64');
  if (buf.length > 8 * 1024 * 1024 || buf.subarray(0, 8).toString('hex') !== '89504e470d0a1a0a') throw Object.assign(new Error('bad_image'), { code: 'bad_image' });
  return buf;
}
ipcMain.handle('bench:savePng', awrap(async (_e, dataUrl, name) => {
  const buf = pngFromDataUrl(dataUrl);
  const safe = String(name || 'astral-benchmark').replace(/[^\w.\-]+/g, '-').slice(0, 60) + '.png';
  const r = await dialog.showSaveDialog(mainWindow, { defaultPath: path.join(app.getPath('pictures'), safe), filters: [{ name: 'PNG', extensions: ['png'] }] });
  if (r.canceled || !r.filePath) return { saved: false };
  fs.writeFileSync(r.filePath, buf);
  return { saved: true, file: path.basename(r.filePath) };
}));
ipcMain.handle('bench:copyPng', awrap((_e, dataUrl) => {
  const img = nativeImage.createFromBuffer(pngFromDataUrl(dataUrl));
  if (img.isEmpty()) throw Object.assign(new Error('bad_image'), { code: 'bad_image' });
  clipboard.writeImage(img); return true;
}));

// ---------------- Hypixel: stato delle mod (elenco curato con fonti) ----------------
ipcMain.handle('hypixel:list', () => hypixelLib.forUi());

// ---------------- v1.6 Compatibilità delle mod (controllo pre-avvio, dialogo, ripristino, renderer) ----------------
const compatLib = require('./src/lib/compat');
const CompatCheck = (() => {
  let last = null;   // { profileId, gameDir, env, groups, fromCrash }
  const envFor = ({ profile, mcVersion, javaPath, customId }) => ({
    minecraft: mcVersion, java: modcheck.javaMajor(javaPath), fabricloader: modcheck.loaderVersionOf(customId), renderer: profile.renderer || 'sodium'
  });
  const forUi = (o) => ({ profileId: o.profileId, mcVersion: o.env.minecraft, java: o.env.java, renderer: o.env.renderer, groups: o.groups });
  function run(o) {
    const env = envFor(o);
    const jars = compatLib.scan(path.join(o.gameDir, 'mods'));
    const r = compatLib.analyze(jars, env);
    last = { profileId: o.profile.id, gameDir: o.gameDir, env, groups: r.groups, fromCrash: false };
    if (r.groups.length) console.warn('[Astral] compat:', r.issues.map((i) => `${i.type}:${i.file || i.a + '+' + i.b}`).join(', '));
    return { groups: r.groups, astralMissing: compatLib.astralMissing(r.issues), forUi: forUi(last) };
  }
  function fromLog(o) {
    const parsed = compatLib.parseFabricError(o.logText) || [];
    for (const id of compatLib.parseCrashBlame(o.logText)) parsed.push({ type: 'crash', id, name: id });
    if (!parsed.length) return null;
    const env = envFor(o);
    const jars = compatLib.scan(path.join(o.gameDir, 'mods'));
    const r = compatLib.issuesFromFabric(parsed, jars, env);
    last = { profileId: o.profile.id, gameDir: o.gameDir, env, groups: r.groups, fromCrash: true };
    return { groups: r.groups, forUi: forUi(last) };
  }
  // Applica le scelte: SPOSTA i jar (mai cancellati), imposta Java e renderer del profilo
  function apply({ profileId, decisions, auto }) {
    if (!last || last.profileId !== profileId) throw Object.assign(new Error('compat_stale'), { code: 'compat_stale' });
    const plan = compatLib.planFrom(last.groups, auto ? {} : (decisions || {}));
    if (auto) {   // a cascata: chi dipendeva da una mod disattivata
      const jars = compatLib.scan(path.join(last.gameDir, 'mods')).filter((j) => !plan.disable.includes(j.file));
      const more = compatLib.autoResolve(jars, { ...last.env, ...(plan.javaMajor ? { java: plan.javaMajor } : {}), ...(plan.renderer ? { renderer: plan.renderer } : {}) });
      for (const f of more.disable) if (!plan.disable.includes(f)) plan.disable.push(f);
      if (more.javaMajor) plan.javaMajor = Math.max(plan.javaMajor || 0, more.javaMajor);
    }
    // v1.6.3: regola fissa, mai disattivare Astral HUD o una sua dipendenza obbligatoria (anche se una scelta la nominasse)
    { const req = compatLib.requiredFiles(path.join(last.gameDir, 'mods')); plan.disable = plan.disable.filter((f) => !req.has(f) && !/^astral-hud-/i.test(f)); }
    const names = new Map();
    for (const g of last.groups) for (const it of [...(g.items || []), ...(g.hub ? [g.hub] : [])]) if (it.file) names.set(it.file, { name: it.name, kind: g.kind });
    const moved = compatLib.disableMods(last.gameDir, plan.disable.map((f) => ({ file: f, name: (names.get(f) || {}).name, reason: (names.get(f) || {}).kind || 'conflict' })), { mcVersion: last.env.minecraft });
    const patch = { id: profileId };
    if (plan.javaMajor) patch.javaMajor = plan.javaMajor;
    if (plan.renderer) patch.renderer = plan.renderer;
    const settings = settingsStore.upsertProfile(app, patch);
    last = null;
    return { moved: moved.map((m) => ({ file: m.file, name: m.name })), javaMajor: plan.javaMajor, renderer: plan.renderer, settings };
  }
  return { run, fromLog, apply };
})();
const awrapC = (fn) => async (...a) => { try { return { ok: true, data: await fn(...a) }; } catch (e) { return { ok: false, error: (e && (e.code || e.message)) || 'error' }; } };
ipcMain.handle('compat:apply', awrapC((_e, q) => CompatCheck.apply({ profileId: String(q && q.profileId), decisions: q && q.decisions, auto: !!(q && q.auto) })));
ipcMain.handle('compat:disabled', awrapC((_e, q) => {
  const { root, profile } = currentCtx(q && q.profileId);
  return { items: compatLib.readManifest(inst.instanceDir(root, profile)).map((i) => ({ file: i.file, name: i.name, reason: i.reason, at: i.at, mcVersion: i.mcVersion })) };
}));
ipcMain.handle('compat:restore', awrapC((_e, q) => {
  const { root, profile } = currentCtx(q && q.profileId);
  const files = (Array.isArray(q && q.files) ? q.files : []).map(String).slice(0, 200);
  const restored = compatLib.restoreMods(inst.instanceDir(root, profile), files);
  return { restored: restored.map((r) => r.file) };
}));

// Renderer del profilo: Sodium (consigliato) o VulkanMod (sperimentale, solo dove esiste una build per quella versione)
const vkCache = new Map();
async function vulkanFor(version) {
  if (loaderFor(version) !== 'fabric') return { supported: false, available: false, reason: 'legacy' };
  const hit = vkCache.get(version);
  if (hit && Date.now() - hit.at < 3600e3) return hit.v;
  let v;
  try {
    const best = await modrinth.bestVersion('vulkanmod', version, 'mod', 'fabric');
    v = best ? { supported: true, available: true, version: best.version_number } : { supported: true, available: false, reason: 'no_build' };
  } catch { v = { supported: true, available: false, reason: 'offline' }; }
  if (v.reason !== 'offline') vkCache.set(version, { at: Date.now(), v });
  return v;
}
ipcMain.handle('fpsboost:renderers', awrapC(async (_e, q) => {
  const { profile } = currentCtx(q && q.profileId);
  return { renderer: profile.renderer || 'sodium', version: profile.version, vulkan: await vulkanFor(profile.version) };
}));
// Cambio renderer: le mod che non vanno con il renderer scelto si SPOSTANO in mods-disabled-conflicts/ (e tornano indietro)
const vkIncompatible = (m) => compatLib.SODIUM_FAMILY.includes(m.id) || compatLib.KNOWN.some((k) => k.a === 'vulkanmod' && k.b === m.id)
  || 'vulkanmod' in (m.breaks || {}) || 'sodium' in (m.depends || {}) || 'iris' in (m.depends || {});
ipcMain.handle('fpsboost:renderer', awrapC(async (_e, q) => {
  const { root, profile } = currentCtx(q && q.profileId);
  const want = q && q.renderer === 'vulkanmod' ? 'vulkanmod' : 'sodium';
  if (want === 'vulkanmod') {
    const vk = await vulkanFor(profile.version);
    if (!vk.available) throw Object.assign(new Error('vulkan_' + (vk.reason || 'no_build')), { code: 'vulkan_' + (vk.reason || 'no_build') });
  }
  const gameDir = inst.instanceDir(root, profile);
  let moved = []; let restored = [];
  try {
    const jars = compatLib.scan(path.join(gameDir, 'mods')).filter((j) => j.mod);
    if (want === 'vulkanmod') {
      restored = compatLib.restoreMods(gameDir, { reason: 'renderer-sodium' });
      moved = compatLib.disableMods(gameDir, jars.filter((j) => vkIncompatible(j.mod)).map((j) => ({ file: j.file, name: j.mod.name, reason: 'renderer-vulkanmod' })), { mcVersion: profile.version });
    } else {
      restored = compatLib.restoreMods(gameDir, { reason: 'renderer-vulkanmod' });
      moved = compatLib.disableMods(gameDir, jars.filter((j) => j.mod.id === 'vulkanmod').map((j) => ({ file: j.file, name: j.mod.name, reason: 'renderer-sodium' })), { mcVersion: profile.version });
    }
  } catch (e) { console.warn('renderer switch', e.message); }
  const settings = settingsStore.upsertProfile(app, { id: profile.id, renderer: want });
  return { renderer: want, moved: moved.map((m) => m.name || m.file), restored: restored.map((r) => r.name || r.file), settings };
}));
