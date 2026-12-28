// Game Boost (v1.5, solo Windows, disattivato di default).
// All'avvio del gioco il launcher propone di chiudere le app utente non essenziali che stanno girando.
// Regole di sicurezza:
//   * si propongono SOLO processi con una finestra visibile, nella sessione dell'utente, fuori dalle cartelle di
//     sistema, e che non sono nella lista di esclusione (sistema, sicurezza, driver/periferiche, il launcher, Java);
//   * nulla viene chiuso senza la conferma esplicita dell'utente, e prima si chiede alla finestra di chiudersi
//     (come cliccare la X); la chiusura forzata è un secondo passaggio, di nuovo solo su conferma;
//   * priorità Alta per il processo javaw di Minecraft; piano energetico "Prestazioni elevate" facoltativo,
//     ripristinato alla chiusura del gioco (e al riavvio del launcher se si fosse chiuso male).
const fs = require('fs');
const path = require('path');
const os = require('os');
const { execFile } = require('child_process');

// ---------- Regole (pure, testate) ----------
const norm = (n) => String(n || '').toLowerCase().replace(/\.exe$/, '').trim();

// Mai proposti: Windows, shell, servizi
const DENY_SYSTEM = ['system', 'idle', 'registry', 'smss', 'csrss', 'wininit', 'winlogon', 'services', 'lsass', 'lsaiso', 'svchost',
  'explorer', 'dwm', 'fontdrvhost', 'sihost', 'taskhostw', 'ctfmon', 'runtimebroker', 'searchhost', 'searchapp', 'searchui',
  'searchindexer', 'startmenuexperiencehost', 'shellexperiencehost', 'textinputhost', 'applicationframehost', 'systemsettings',
  'lockapp', 'logonui', 'dllhost', 'wmiprvse', 'smartscreen', 'conhost', 'spoolsv', 'audiodg', 'taskmgr', 'mmc', 'regedit',
  'cmd', 'powershell', 'pwsh', 'windowsterminal', 'wt', 'openconsole', 'useroobebroker', 'widgets', 'widgetservice',
  'phoneexperiencehost', 'gamebar', 'gamebarftserver', 'gamebarpresencewriter', 'xboxpcappft', 'crossdeviceresume',
  'msedgewebview2', 'backgroundtaskhost', 'compattelrunner', 'wudfhost', 'dashost', 'sgrmbroker', 'securityhealthservice',
  'securityhealthsystray', 'msmpeng', 'mpdefendercoreservice', 'nissrv', 'mpcmdrun', 'secureSystem'.toLowerCase(), 'memory compression',
  'trustedinstaller', 'tiworker', 'msiexec', 'consent', 'werfault', 'wermgr', 'usocoreworker', 'musnotification', 'onedrive.sync.service'];
// Antivirus e sicurezza (sottostringhe del nome processo)
const DENY_SECURITY = ['defender', 'mcui', 'mcapexe', 'mfevtps', 'mfemms', 'modulecoreservice', 'mbamtray', 'avastsvc', 'avast', 'avg', 'avira', 'kaspersky', 'avp', 'norton', 'nortonsecurity', 'mcafee', 'mcshield', 'mfe',
  'bitdefender', 'bdagent', 'vsserv', 'eset', 'egui', 'ekrn', 'malwarebytes', 'mbam', 'sophos', 'trend', 'pccnt', 'webroot', 'wrsa',
  'panda', 'psanhost', 'f-secure', 'fsecure', 'comodo', 'cis', 'zonealarm', 'gdata', 'avgui', 'crowdstrike', 'csfalcon', 'sentinel',
  'cylance', 'carbonblack', 'cb', 'hitmanpro', 'emsisoft', 'a2guard', 'adaware', 'totalav', 'surfshark', 'nordvpn', 'protonvpn',
  'expressvpn', 'openvpn', 'wireguard', 'glasswire', 'keepass', '1password', 'bitwarden', 'dashlane', 'lastpass'];
// Driver, audio, GPU e periferiche: chiuderli può togliere audio, tastiera RGB, mouse, controller
const DENY_DRIVERS = ['nvidia', 'nvcontainer', 'nvdisplay', 'nvsphelper', 'nvoawrapper', 'nvbackend', 'amd', 'radeon', 'atiesrxx', 'atieclxx',
  'igfx', 'intel', 'igcc', 'realtek', 'rtkaud', 'rtkngui', 'ravbg', 'waves', 'maxxaudio', 'nahimic', 'dolby', 'sonic', 'audiodg',
  'lghub', 'logitech', 'lcore', 'razer', 'synapse', 'rzsdk', 'icue', 'corsair', 'steelseries', 'gg', 'hyperx', 'ngenuity', 'armoury',
  'asus', 'msi', 'dragoncenter', 'gigabyte', 'aorus', 'alienware', 'omen', 'lenovo', 'vantage', 'dell', 'hp', 'synaptics', 'elan',
  'tobii', 'wacom', 'ds4windows', 'x360ce', 'vigem', 'displayfusion', 'wallpaper', 'wallpaperengine', 'wallpaper32', 'wallpaper64',
  'msiafterburner', 'rtss', 'rivatuner', 'hwinfo', 'throttlestop', 'fancontrol', 'openrgb', 'signalrgb', 'touchpad', 'bluetooth', 'btservice'];
// Il gioco e il launcher stesso
const DENY_SELF = ['astral client', 'astralclient', 'astral-client', 'electron', 'java', 'javaw', 'minecraft', 'minecraftlauncher'];
// Comunicazione vocale: proposti solo se l'utente lo sceglie (Discord facoltativo)
const OPTIONAL_VOICE = ['discord', 'discordptb', 'discordcanary'];

// App utente note (etichetta e categoria per il dialogo). Tutto il resto, se passa i filtri, è "altra app".
const KNOWN = {
  chrome: ['Google Chrome', 'browser'], msedge: ['Microsoft Edge', 'browser'], firefox: ['Firefox', 'browser'], opera: ['Opera', 'browser'],
  opera_gx: ['Opera GX', 'browser'], brave: ['Brave', 'browser'], vivaldi: ['Vivaldi', 'browser'], arc: ['Arc', 'browser'],
  spotify: ['Spotify', 'media'], vlc: ['VLC', 'media'], itunes: ['iTunes', 'media'], applemusic: ['Apple Music', 'media'],
  steam: ['Steam', 'launcher'], steamwebhelper: ['Steam', 'launcher'], epicgameslauncher: ['Epic Games Launcher', 'launcher'],
  battle_net: ['Battle.net', 'launcher'], 'battle.net': ['Battle.net', 'launcher'], eadesktop: ['EA app', 'launcher'], origin: ['Origin', 'launcher'],
  ubisoftconnect: ['Ubisoft Connect', 'launcher'], upc: ['Ubisoft Connect', 'launcher'], goggalaxy: ['GOG Galaxy', 'launcher'],
  riotclientux: ['Riot Client', 'launcher'], riotclientservices: ['Riot Client', 'launcher'], lunarclient: ['Lunar Client', 'launcher'],
  teams: ['Microsoft Teams', 'chat'], 'ms-teams': ['Microsoft Teams', 'chat'], slack: ['Slack', 'chat'], zoom: ['Zoom', 'chat'],
  skype: ['Skype', 'chat'], telegram: ['Telegram', 'chat'], whatsapp: ['WhatsApp', 'chat'], signal: ['Signal', 'chat'],
  discord: ['Discord', 'voice'], discordptb: ['Discord PTB', 'voice'], discordcanary: ['Discord Canary', 'voice'],
  winword: ['Word', 'office'], excel: ['Excel', 'office'], powerpnt: ['PowerPoint', 'office'], outlook: ['Outlook', 'office'],
  onenote: ['OneNote', 'office'], acrobat: ['Adobe Acrobat', 'office'], acrord32: ['Adobe Reader', 'office'], notion: ['Notion', 'office'],
  obs64: ['OBS Studio', 'media'], code: ['Visual Studio Code', 'dev'], devenv: ['Visual Studio', 'dev'], idea64: ['IntelliJ IDEA', 'dev'],
  photoshop: ['Photoshop', 'creative'], premiere: ['Premiere Pro', 'creative'], 'adobe premiere pro': ['Premiere Pro', 'creative'],
  afterfx: ['After Effects', 'creative'], blender: ['Blender', 'creative'], davinci: ['DaVinci Resolve', 'creative'], resolve: ['DaVinci Resolve', 'creative'],
  qbittorrent: ['qBittorrent', 'download'], utorrent: ['uTorrent', 'download'], bittorrent: ['BitTorrent', 'download'],
  epicwebhelper: ['Epic Games Launcher', 'launcher'], onedrive: ['OneDrive', 'sync'], dropbox: ['Dropbox', 'sync'], googledrivefs: ['Google Drive', 'sync']
};
// Processi della stessa app con eseguibili diversi: una riga sola nel dialogo
const ALIAS = { steamwebhelper: 'steam', epicwebhelper: 'epicgameslauncher', riotclientservices: 'riotclientux', upc: 'ubisoftconnect',
  'ms-teams': 'teams', 'battle_net': 'battle.net', 'opera_gx': 'opera_gx' };
const SYSTEM_DIRS = [/^[a-z]:\\windows\\/i, /^[a-z]:\\program files( \(x86\))?\\windows defender/i, /^[a-z]:\\program files( \(x86\))?\\common files\\/i,
  /^[a-z]:\\programdata\\microsoft\\windows defender/i, /\\windowsapps\\microsoft\.(windows|xbox|gaming|desktopappinstaller)/i];

function denyReason(name, filePath, { includeVoice = false } = {}) {
  const n = norm(name);
  if (!n) return 'empty';
  if (DENY_SYSTEM.includes(n)) return 'system';
  if (DENY_SELF.some((s) => n === s || n.startsWith(s))) return 'self';
  if (!includeVoice && OPTIONAL_VOICE.includes(n)) return 'voice';
  if (DENY_SECURITY.some((s) => n === s || (s.length >= 4 && n.includes(s)))) return 'security';
  if (DENY_DRIVERS.some((s) => n === s || (s.length >= 4 && n.includes(s)))) return 'driver';
  const p = String(filePath || '');
  if (p && SYSTEM_DIRS.some((re) => re.test(p))) return 'system';
  return null;
}

// procs: [{ pid, name, path, hasWindow, title, memBytes, sessionId }]
// Ritorna le app da proporre, raggruppate per nome eseguibile (Chrome ha decine di processi: una riga sola).
function candidates(procs, { selfPids = [], sessionId = null, includeVoice = false } = {}) {
  const selfSet = new Set(selfPids.map(Number));
  const groups = new Map();
  for (const p of Array.isArray(procs) ? procs : []) {
    if (!p || !p.name || selfSet.has(Number(p.pid))) continue;
    const key = ALIAS[norm(p.name)] || norm(p.name);
    const g = groups.get(key) || { key, name: p.name, pids: [], windowPids: [], memBytes: 0, path: '', title: '', deny: null, session: true };
    g.pids.push(Number(p.pid));
    g.memBytes += Number(p.memBytes) || 0;
    if (p.hasWindow) { g.windowPids.push(Number(p.pid)); if (!g.title && p.title) g.title = String(p.title).slice(0, 80); }
    if (!g.path && p.path) g.path = p.path;
    if (sessionId !== null && p.sessionId !== undefined && Number(p.sessionId) !== Number(sessionId)) g.session = false;
    groups.set(key, g);
  }
  const out = [];
  for (const g of groups.values()) {
    if (!g.windowPids.length || !g.session) continue;           // niente finestra = processo di sfondo/servizio
    if (g.pids.some((pid) => selfSet.has(pid))) continue;
    g.deny = denyReason(g.key, g.path, { includeVoice }) || denyReason(g.name, g.path, { includeVoice });
    if (g.deny) continue;
    const known = KNOWN[g.key];
    out.push({ key: g.key, label: known ? known[0] : prettyName(g.name), category: known ? known[1] : 'other', known: !!known,
      pids: g.pids, windowPids: g.windowPids, memBytes: g.memBytes, title: g.title });
  }
  out.sort((a, b) => (b.known - a.known) || (b.memBytes - a.memBytes));
  return out.slice(0, 40);
}
function prettyName(n) { const s = String(n || '').replace(/\.exe$/i, ''); return s.charAt(0).toUpperCase() + s.slice(1); }

// Conferma dell'utente -> elenco PID da chiudere. Solo chiavi presenti nei candidati (mai un PID arbitrario dal renderer).
function confirmedPids(cands, keys) {
  const want = new Set((Array.isArray(keys) ? keys : []).map(norm));
  return cands.filter((c) => want.has(c.key));
}

// ---------- Windows (effetti reali; exec iniettabile per i test) ----------
const HIGH_PERF = '8c5e7fda-e8bf-4a96-9a85-a6e23a8c635c';
const GUID_RE = /([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})/i;

function create({ app, exec, platform = process.platform, kill = process.kill.bind(process), setPriority = os.setPriority } = {}) {
  const run = exec || ((cmd, args, opts = {}) => new Promise((resolve, reject) => {
    execFile(cmd, args, { windowsHide: true, timeout: opts.timeout || 15000, maxBuffer: 8 * 1024 * 1024 }, (err, stdout) => (err ? reject(err) : resolve(String(stdout || ''))));
  }));
  const supported = platform === 'win32';
  const stateFile = () => path.join(app.getPath('userData'), 'gameboost-state.json');
  let lastCands = [];

  const ps = (script, timeout) => run('powershell.exe', ['-NoProfile', '-NonInteractive', '-ExecutionPolicy', 'Bypass', '-Command', script], { timeout });

  async function listProcesses() {
    if (!supported) return [];
    const script = '$ErrorActionPreference="SilentlyContinue";' +
      'Get-Process | ForEach-Object { [pscustomobject]@{ pid=$_.Id; name=$_.ProcessName; path=$_.Path; hasWindow=($_.MainWindowHandle -ne 0); ' +
      'title=$_.MainWindowTitle; memBytes=$_.WorkingSet64; sessionId=$_.SessionId } } | ConvertTo-Json -Compress';
    const raw = await ps(script, 20000);
    let d; try { d = JSON.parse(raw || '[]'); } catch { d = []; }
    return Array.isArray(d) ? d : [d];
  }

  // Candidati per il dialogo (salvati: la chiusura accetta solo chiavi di questo elenco)
  async function scan({ includeVoice = false, selfPids = [] } = {}) {
    if (!supported) return [];
    const procs = await listProcesses();
    const me = procs.find((p) => Number(p.pid) === process.pid);
    lastCands = candidates(procs, { selfPids: [process.pid, process.ppid, ...selfPids], sessionId: me ? me.sessionId : null, includeVoice });
    return lastCands;
  }

  const alive = (pid) => { try { kill(pid, 0); return true; } catch { return false; } };

  // Chiusura gentile: CloseMainWindow (come la X della finestra), l'app può salvare o chiedere conferma.
  async function closeGracefully(keys, { waitMs = 6000 } = {}) {
    if (!supported) return { closed: [], still: [] };
    const targets = confirmedPids(lastCands, keys);
    const pids = targets.flatMap((t) => t.windowPids).filter((p) => Number.isInteger(p) && p > 4);
    if (pids.length) {
      const script = `$ErrorActionPreference="SilentlyContinue"; foreach ($i in @(${pids.join(',')})) { $p = Get-Process -Id $i; if ($p) { [void]$p.CloseMainWindow() } }`;
      try { await ps(script, 15000); } catch { /* alcune app ignorano la richiesta */ }
    }
    const t0 = Date.now();
    while (Date.now() - t0 < waitMs && targets.some((t) => t.windowPids.some(alive))) await new Promise((r) => setTimeout(r, 400));
    const closed = []; const still = [];
    for (const t of targets) (t.windowPids.some(alive) ? still : closed).push(t.key);
    return { closed, still };
  }

  // Chiusura forzata: solo per le app che l'utente ha confermato una SECONDA volta dopo il tentativo gentile
  async function forceClose(keys) {
    if (!supported) return { closed: [], still: [] };
    const targets = confirmedPids(lastCands, keys);
    for (const t of targets) for (const pid of t.pids) { if (pid > 4) { try { await run('taskkill.exe', ['/PID', String(pid), '/T', '/F'], { timeout: 8000 }); } catch { /* già chiuso */ } } }
    await new Promise((r) => setTimeout(r, 600));
    const closed = []; const still = [];
    for (const t of targets) (t.pids.some(alive) ? still : closed).push(t.key);
    return { closed, still };
  }

  // Priorità Alta per il processo del gioco (non "Tempo reale": può bloccare il PC)
  function boostPriority(pid) {
    if (!supported || !Number.isInteger(pid)) return false;
    try { setPriority(pid, os.constants.priority.PRIORITY_HIGH); return true; } catch { return false; }
  }

  // ---- Piano energetico ----
  async function activeScheme() {
    const out = await run('powercfg.exe', ['/getactivescheme']);
    const m = GUID_RE.exec(out); return m ? m[1].toLowerCase() : null;
  }
  async function hasScheme(guid) {
    const out = await run('powercfg.exe', ['/list']);
    return out.toLowerCase().includes(guid);
  }
  function readState() { try { return JSON.parse(fs.readFileSync(stateFile(), 'utf8')); } catch { return null; } }
  function writeState(s) { try { if (s) fs.writeFileSync(stateFile(), JSON.stringify(s)); else fs.unlinkSync(stateFile()); } catch { /* ok */ } }

  // Attiva "Prestazioni elevate" per la sessione; ricorda il piano precedente (anche su disco, per i crash)
  async function enablePowerPlan() {
    if (!supported) return { ok: false, reason: 'unsupported' };
    try {
      const prev = await activeScheme();
      if (!prev) return { ok: false, reason: 'unknown' };
      if (prev === HIGH_PERF) return { ok: true, changed: false };
      if (!(await hasScheme(HIGH_PERF))) return { ok: false, reason: 'missing' };   // es. portatili con solo "Bilanciato"
      writeState({ prevScheme: prev, at: Date.now() });
      await run('powercfg.exe', ['/setactive', HIGH_PERF]);
      return { ok: true, changed: true, prev };
    } catch { return { ok: false, reason: 'failed' }; }
  }
  async function restorePowerPlan() {
    if (!supported) return false;
    const st = readState();
    if (!st || !GUID_RE.test(st.prevScheme || '')) return false;
    try { await run('powercfg.exe', ['/setactive', st.prevScheme]); writeState(null); return true; } catch { return false; }
  }

  return { supported, scan, closeGracefully, forceClose, boostPriority, enablePowerPlan, restorePowerPlan, listProcesses };
}

module.exports = { create, candidates, denyReason, confirmedPids, KNOWN, HIGH_PERF };
