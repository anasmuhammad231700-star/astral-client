// node test/crash.test.js - v1.6 crash detection + report building on a temp game dir (no network)
const assert = require('assert'); const fs = require('fs'); const os = require('os'); const path = require('path');
const crash = require('../src/lib/crash');
const ok = (m) => console.log('ok  ' + m);
const root = fs.mkdtempSync(path.join(os.tmpdir(), 'astral-crash-'));
const gameDir = path.join(root, 'instances', '1.21.11');
fs.mkdirSync(path.join(gameDir, 'crash-reports'), { recursive: true });
fs.mkdirSync(path.join(gameDir, 'astral'), { recursive: true });
const old = path.join(gameDir, 'crash-reports', 'crash-2020-01-01_00.00.00-client.txt');
fs.writeFileSync(old, 'old'); const past = (Date.now() - 3600e3) / 1000; fs.utimesSync(old, past, past);
const start = Date.now();
assert.ok(!crash.isCrash(0, crash.findArtifacts({ gameDir, root, sinceMs: start }))); ok('clean exit + only an old crash file -> not a crash');
assert.ok(crash.isCrash(1, {}) && crash.isCrash(-1073740791, {}) && !crash.isCrash(null, {})); ok('non-zero exit is a crash, killed process (null) is not');
fs.writeFileSync(path.join(gameDir, 'crash-reports', 'crash-2026-12-29_14.00.00-client.txt'),
  '---- Minecraft Crash Report ----\nDescription: Rendering overlay\n\njava.lang.IllegalStateException: boom for Steve_123\n\tat a.b(C.java:1)\n-- System Details --\nLaunched Version: 1.21.11\nJava: C:\\Users\\Mario\\.jdks\\java.exe\nSession ID: token:abcdefghijklmnopqrstuvwxyz012345:069a79f444e94726a5befca90e38aaf5\n');
fs.writeFileSync(path.join(root, 'hs_err_pid4242.log'), '#\n# A fatal error has been detected by the Java Runtime Environment:\n#\n#  EXCEPTION_ACCESS_VIOLATION (0xc0000005) at pc=0x00007ffb\n# User dir: /home/mario/.minecraft\n');
fs.writeFileSync(path.join(gameDir, 'astral', 'session.json'), JSON.stringify({ mcVersion: '1.21.11', modVersion: '1.6.0', modules: ['Zoom', 'Keystrokes'], username: 'Steve_123' }));
const a = crash.findArtifacts({ gameDir, root, sinceMs: start });
assert.ok(a.crashReport && /2026-12-29/.test(a.crashReport.name) && a.hsErr && a.hsErr.name === 'hs_err_pid4242.log'); ok('finds the new crash report (instance) and hs_err (root), ignores old file');
assert.ok(crash.isCrash(0, a)); ok('crash file with exit 0 still counts as a crash');
const r = crash.buildReport({ code: 1, gameDir, root, sinceMs: start, logTail: ['[Astral] user Steve_123 at 10.0.0.2', 'Exception in thread "main" java.lang.RuntimeException: x'], mcVersion: '1.21.11', launcherVersion: '1.6.0', platform: 'win32', arch: 'x64', javaPath: 'C:\\Users\\Mario\\java.exe', known: { names: ['Steve_123'], uuids: ['069a79f444e94726a5befca90e38aaf5'] } });
const all = JSON.stringify(r.payload);
assert.ok(!/Steve_123|Mario|mario|10\.0\.0\.2|abcdefghijklmnop|069a79f4/i.test(all)); ok('payload fully redacted (name, user folders, IP, session token, uuid)');
assert.strictEqual(r.payload.session.modVersion, '1.6.0'); assert.ok(!('username' in r.payload.session)); ok('session.json attached without identity keys');
assert.strictEqual(r.summary.description, 'Rendering overlay'); assert.ok(/IllegalStateException/.test(r.summary.exception)); ok('summary: description + first exception');
assert.ok(r.preview.includes(r.payload.crashReport.text) && r.preview.includes(r.payload.hsErr.text) && r.preview.includes('exitCode: 1')); ok('preview shows exactly what is sent');
