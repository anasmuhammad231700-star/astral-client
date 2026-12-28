// node src1/test/gameboost.test.js  - Game Boost: strict allow/deny list, confirmation-only closing, power plan restore
const assert = require('assert'); const fs = require('fs'); const os = require('os'); const path = require('path');
const gb = require('../src/lib/gameboost');

// 1) deny list: Windows/system, security, drivers/peripherals, the launcher and the game are never offered
const never = ['System', 'svchost.exe', 'explorer', 'dwm', 'csrss', 'lsass', 'winlogon', 'MsMpEng', 'SecurityHealthSystray', 'taskmgr',
  'avastui', 'AvastSvc', 'bdagent', 'ekrn', 'mbamtray', 'NortonSecurity', 'McUICnt', 'Kaspersky', 'NVIDIA Share', 'nvcontainer',
  'RadeonSoftware', 'RtkAudUService64', 'lghub', 'Razer Synapse 3', 'iCUE', 'SteelSeriesGG', 'Astral Client', 'javaw', 'java', 'electron',
  'MinecraftLauncher', 'powershell', 'cmd', 'msedgewebview2', 'NordVPN', 'WallpaperEngine', 'MSIAfterburner', 'RTSS', 'KeePass', 'Bitwarden'];
for (const n of never) assert.ok(gb.denyReason(n, ''), `${n} must be denied`);
assert.strictEqual(gb.denyReason('anything', 'C:\\Windows\\System32\\foo.exe'), 'system');
assert.strictEqual(gb.denyReason('SystemSettings', 'C:\\Windows\\ImmersiveControlPanel\\SystemSettings.exe'), 'system');
console.log(`ok  deny list: ${never.length} system/security/driver/self processes never offered, Windows dir blocked`);

// 2) Discord is optional (off by default), normal apps allowed
assert.strictEqual(gb.denyReason('Discord', ''), 'voice');
assert.strictEqual(gb.denyReason('Discord', '', { includeVoice: true }), null);
for (const n of ['chrome', 'Spotify', 'steam', 'EpicGamesLauncher', 'Teams', 'obs64', 'qbittorrent', 'SomeGame'])
  assert.strictEqual(gb.denyReason(n, `C:\\Program Files\\${n}\\${n}.exe`), null, `${n} allowed`);
console.log('ok  Discord only when opted in; user apps allowed');

// 3) candidates: only windowed, same session, grouped, self pids excluded, known apps first
const procs = [
  { pid: 10, name: 'chrome', path: 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe', hasWindow: true, title: 'YouTube', memBytes: 300e6, sessionId: 1 },
  { pid: 11, name: 'chrome', path: 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe', hasWindow: false, memBytes: 200e6, sessionId: 1 },
  { pid: 20, name: 'steam', path: 'C:\\Program Files (x86)\\Steam\\steam.exe', hasWindow: false, memBytes: 50e6, sessionId: 1 },
  { pid: 21, name: 'steamwebhelper', path: 'C:\\Program Files (x86)\\Steam\\bin\\cef\\steamwebhelper.exe', hasWindow: true, memBytes: 150e6, sessionId: 1 },
  { pid: 30, name: 'OneDrive', path: 'C:\\Users\\u\\AppData\\Local\\Microsoft\\OneDrive\\OneDrive.exe', hasWindow: false, memBytes: 80e6, sessionId: 1 },
  { pid: 40, name: 'Discord', path: 'C:\\Users\\u\\AppData\\Local\\Discord\\app\\Discord.exe', hasWindow: true, memBytes: 400e6, sessionId: 1 },
  { pid: 50, name: 'explorer', path: 'C:\\Windows\\explorer.exe', hasWindow: true, memBytes: 100e6, sessionId: 1 },
  { pid: 60, name: 'MyEditor', path: 'D:\\Tools\\MyEditor.exe', hasWindow: true, memBytes: 900e6, sessionId: 1 },
  { pid: 70, name: 'otheruserapp', path: 'D:\\x.exe', hasWindow: true, memBytes: 1e6, sessionId: 2 },
  { pid: 80, name: 'Astral Client', path: 'C:\\Users\\u\\AppData\\Local\\Programs\\Astral Client\\Astral Client.exe', hasWindow: true, memBytes: 1e6, sessionId: 1 },
  { pid: 90, name: 'javaw', path: 'C:\\x\\javaw.exe', hasWindow: true, memBytes: 2e9, sessionId: 1 },
  { pid: 95, name: 'weird', path: 'D:\\weird.exe', hasWindow: true, memBytes: 1e6, sessionId: 1 }
];
let c = gb.candidates(procs, { selfPids: [95], sessionId: 1 });
assert.deepStrictEqual(c.map((x) => x.key), ['chrome', 'steam', 'myeditor']);
assert.deepStrictEqual(c[0].pids, [10, 11]); assert.deepStrictEqual(c[0].windowPids, [10]); assert.strictEqual(c[0].memBytes, 500e6);
assert.strictEqual(c[1].label, 'Steam'); assert.deepStrictEqual(c[1].pids.sort(), [20, 21]);
assert.strictEqual(c[2].category, 'other');
c = gb.candidates(procs, { sessionId: 1, includeVoice: true });
assert.ok(c.some((x) => x.key === 'discord'));
console.log('ok  candidates: windowed user apps only, grouped (Chrome, Steam), other sessions/self/system excluded');

// 4) confirmation: only keys from the scanned list, never arbitrary pids
c = gb.candidates(procs, { sessionId: 1 });
assert.deepStrictEqual(gb.confirmedPids(c, ['chrome', 'explorer', 'svchost', 'javaw', '4']).map((x) => x.key), ['chrome']);
assert.deepStrictEqual(gb.confirmedPids(c, undefined), []);
console.log('ok  confirmedPids: renderer can only pick from the offered list');

// 5) Windows effects with mocked exec: nothing runs before confirmation; graceful first; power plan restored
const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'astral-gb-'));
const app = { getPath: () => dir };
const cmds = []; let scheme = '381b4222-f694-41f0-9685-ff5bb260df2e'; let alive = new Set([10, 11, 20, 21, 60]);
const exec = async (cmd, args) => {
  cmds.push([cmd, ...args].join(' '));
  if (cmd === 'powershell.exe' && args.join(' ').includes('Get-Process | ForEach-Object')) return JSON.stringify(procs.map((p) => ({ ...p })).concat([{ pid: process.pid, name: 'Astral Client', hasWindow: true, sessionId: 1 }]));
  if (cmd === 'powershell.exe' && args.join(' ').includes('CloseMainWindow')) { alive.delete(10); alive.delete(11); return ''; }   // Chrome closes, Steam hides to tray
  if (cmd === 'taskkill.exe') { const pid = Number(args[1]); alive.delete(pid); return ''; }
  if (cmd === 'powercfg.exe' && args[0] === '/getactivescheme') return `Power Scheme GUID: ${scheme}  (Balanced)`;
  if (cmd === 'powercfg.exe' && args[0] === '/list') return `Power Scheme GUID: 381b4222-f694-41f0-9685-ff5bb260df2e  (Balanced) *\nPower Scheme GUID: ${gb.HIGH_PERF}  (High performance)`;
  if (cmd === 'powercfg.exe' && args[0] === '/setactive') { scheme = args[1]; return ''; }
  throw new Error('unexpected ' + cmd);
};
const kill = (pid, sig) => { if (sig === 0 && alive.has(pid)) return true; throw new Error('ESRCH'); };
const prio = [];
(async () => {
  const off = gb.create({ app, exec, platform: 'linux', kill, setPriority: () => prio.push('x') });
  assert.strictEqual(off.supported, false);
  assert.deepStrictEqual(await off.scan(), []);
  assert.strictEqual(off.boostPriority(123), false);
  assert.strictEqual((await off.enablePowerPlan()).ok, false);
  assert.strictEqual(cmds.length, 0); console.log('ok  non-Windows: feature inert, no command executed');

  const w = gb.create({ app, exec, platform: 'win32', kill, setPriority: (pid, p) => prio.push([pid, p]) });
  const list = await w.scan();
  assert.ok(cmds.every((x) => !/CloseMainWindow|taskkill|setactive/.test(x)), 'scanning closes nothing');
  assert.deepStrictEqual(list.map((x) => x.key), ['chrome', 'steam', 'myeditor', 'weird']);
  let r = await w.closeGracefully(['chrome', 'steam', 'svchost'], { waitMs: 50 });
  assert.deepStrictEqual(r, { closed: ['chrome'], still: ['steam'] });
  assert.ok(!cmds.some((x) => x.startsWith('taskkill')), 'graceful step never force-kills');
  assert.ok(cmds.some((x) => x.includes('@(10,21)')), 'only window pids of confirmed apps');
  r = await w.forceClose(['steam']);
  assert.deepStrictEqual(r, { closed: ['steam'], still: [] });
  assert.ok(alive.has(60), 'unconfirmed app untouched');
  console.log('ok  close: graceful first, force only on second confirmation, unconfirmed apps untouched');

  assert.strictEqual(w.boostPriority(4242), true);
  assert.deepStrictEqual(prio[0], [4242, os.constants.priority.PRIORITY_HIGH]);
  console.log('ok  javaw priority -> High (not Realtime)');

  r = await w.enablePowerPlan();
  assert.strictEqual(r.ok, true); assert.strictEqual(scheme, gb.HIGH_PERF);
  assert.ok(fs.existsSync(path.join(dir, 'gameboost-state.json')), 'previous plan saved for crash recovery');
  assert.strictEqual(await w.restorePowerPlan(), true);
  assert.strictEqual(scheme, '381b4222-f694-41f0-9685-ff5bb260df2e');
  assert.ok(!fs.existsSync(path.join(dir, 'gameboost-state.json')));
  assert.strictEqual(await w.restorePowerPlan(), false, 'nothing to restore twice');
  console.log('ok  power plan: High performance for the session, previous plan restored, state cleared');
})().catch((e) => { console.error(e); process.exit(1); });
