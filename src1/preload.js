// Ponte sicuro tra interfaccia e processo principale (contextIsolation attivo)
const { contextBridge, ipcRenderer } = require('electron');
const fs = require('fs');
const path = require('path');

// Traduzioni caricate dai file JSON (src/i18n/*.json): aggiungere una lingua = aggiungere un file
const translations = {};
for (const f of fs.readdirSync(path.join(__dirname, 'src', 'i18n'))) {
  if (f.endsWith('.json')) translations[f.replace('.json', '')] = JSON.parse(fs.readFileSync(path.join(__dirname, 'src', 'i18n', f), 'utf8'));
}
const on = (ch) => (cb) => ipcRenderer.on(ch, (_e, d) => cb(d));
const inv = (ch) => (...a) => ipcRenderer.invoke(ch, ...a);

contextBridge.exposeInMainWorld('astral', {
  translations,
  systemLanguage: (navigator.language || 'en').slice(0, 2),
  platform: process.platform,
  minimize: () => ipcRenderer.send('win:minimize'),
  maximize: () => ipcRenderer.send('win:maximize'),
  close: () => ipcRenderer.send('win:close'),
  onWindowState: on('win:state'),
  onVisibility: on('win:visible'),
  openExternal: inv('open-external'),
  copy: inv('clipboard:write'),
  // impostazioni / profili
  getSettings: inv('settings:get'),
  setSettings: inv('settings:set'),
  pickGameDir: inv('settings:pickGameDir'),
  pickJava: inv('settings:pickJava'),
  resetPath: inv('settings:resetPath'),
  pickBackground: inv('settings:pickBackground'),
  resetBackground: inv('settings:resetBackground'),
  saveProfile: inv('profiles:save'),
  deleteProfile: inv('profiles:delete'),
  listVersions: inv('versions:list'),
  systemInfo: inv('system:info'),
  systemMemory: inv('system:memory'),
  // account
  listAccounts: inv('accounts:list'),
  selectAccount: inv('accounts:select'),
  removeAccount: inv('accounts:remove'),
  addOfflineAccount: inv('accounts:addOffline'),
  unlockOfflineAccount: inv('accounts:unlockOffline'),
  loginMicrosoft: inv('auth:microsoft'),
  pickSkin: inv('skin:pick'),
  uploadSkin: inv('skin:upload'),
  resetSkin: inv('skin:reset'),
  // gioco
  launch: inv('game:launch'),
  repair: inv('game:repair'),
  openLog: inv('logs:open'),
  openLogsFolder: inv('logs:openFolder'),
  onProgress: on('launch:progress'),
  onClosed: on('launch:closed'),
  onCrash: on('launch:crash'),
  onModsFixed: on('launch:modsFixed'),
  onLog: on('launch:log'),
  serverStatus: inv('server:status'),
  astralStats: inv('astral:stats'),
  // aggiornamenti automatici
  updateState: inv('update:state'),
  checkUpdate: inv('update:check'),
  restartToUpdate: inv('update:restart'),
  onUpdate: on('update:state'),
  // screenshot
  listScreens: inv('screens:list'),
  openScreensFolder: inv('screens:openFolder'),
  openScreen: inv('screens:open'),
  deleteScreen: inv('screens:delete'),
  // Esplora Modrinth + resource pack
  searchModrinth: inv('modrinth:search'),
  planInstall: inv('modrinth:plan'),
  install: inv('modrinth:install'),
  uninstall: inv('modrinth:uninstall'),
  listPacks: inv('packs:list'),
  deletePack: inv('packs:delete'),
  openPacksFolder: inv('packs:openFolder'),
  // v1.6.4: cartella mods del profilo + jar aggiunti a mano
  openModsFolder: inv('mods:openFolder'),
  userMods: inv('mods:userList'),
  addModFiles: inv('mods:addFiles'),
  removeUserMod: inv('mods:removeUser'),
  // v1.5: browser mod con più sorgenti (Modrinth / CurseForge via proxy), aggiornamenti
  modSources: inv('mods:sources'),
  modSearch: inv('mods:search'),
  modProject: inv('mods:project'),
  modPlan: inv('mods:plan'),
  modInstall: inv('mods:install'),
  modUninstall: inv('mods:uninstall'),
  modUpdates: inv('mods:updates'),
  // v1.5: FPS Boost (mod di performance da perf-mods.json)
  fpsBoost: { get: inv('fpsboost:get'), set: inv('fpsboost:set'), renderers: inv('fpsboost:renderers'), setRenderer: inv('fpsboost:renderer') },
  // v1.5: Game Boost (solo Windows, opt-in)
  gameBoost: { scan: inv('gameboost:scan'), close: inv('gameboost:close'), onNotice: on('gameboost:notice') },
  // Pacchetti mod
  listBundles: inv('bundles:list'),
  setBundle: inv('bundles:set'),
  // Amici e party
  badges: { resolve: inv('badges:resolve') },
  friends: {
    list: inv('friends:list'), request: inv('friends:request'), accept: inv('friends:accept'),
    decline: inv('friends:decline'), remove: inv('friends:remove'), invite: inv('friends:invite'),
    dismiss: inv('friends:dismiss'), join: inv('friends:join'),
    // v1.6: accesso agli amici con l'account Minecraft (handshake Mojang), privacy
    status: inv('friends:status'), signIn: inv('friends:signin'), signOut: inv('friends:signout'), applyPrivacy: inv('privacy:apply')
  },
  // v1.6: chat 1:1 con gli amici (polling)
  chat: { messages: inv('chat:messages'), send: inv('chat:send'), read: inv('chat:read') },
  // v1.6: crash report (consenso, redazione, invio)
  crash: { send: inv('crash:send'), copy: inv('crash:copy'), openFolder: inv('crash:openFolder'), onSent: on('crash:sent') },
  // v1.6: benchmark FPS
  bench: { history: inv('bench:history'), run: inv('bench:run'), remove: inv('bench:remove'), modcompareInfo: inv('bench:modcompareInfo'), modcompare: inv('bench:modcompare'), applyConfig: inv('bench:applyConfig'), savePng: inv('bench:savePng'), copyPng: inv('bench:copyPng'), onProgress: on('bench:progress') },
  // v1.6: Discord Rich Presence e stato del gioco (status.json)
  rpc: { state: inv('rpc:state'), apply: inv('rpc:apply'), onState: on('rpc:state') },
  gameStatus: inv('game:status'),
  onGameStatus: on('game:status'),
  // v1.6: stato Hypixel delle mod (elenco curato con fonti)
  hypixel: { list: inv('hypixel:list') },
  // v1.6: compatibilità delle mod (dialogo pre-avvio / dopo il crash, ripristino)
  compat: { apply: inv('compat:apply'), disabled: inv('compat:disabled'), restore: inv('compat:restore'), onIssues: on('compat:issues') }
});
