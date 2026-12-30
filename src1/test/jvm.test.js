// node test/jvm.test.js - v1.6.2: JVM flags per Java version, sane -Xmx, FPS Boost options (V-Sync off, unlimited FPS),
// Java 25 by default on 1.21.11 (C2ME guard), perf-mods.json javaMin
const assert = require('assert'); const fs = require('fs'); const os = require('os'); const path = require('path');
const j = require('../src/lib/jvm'); const st = require('../src/lib/settings'); const pm = require('../src/lib/perfmods');
const ok = (m) => console.log('ok  ' + m);
// flags
for (const v of [8, 17, 21]) { const f = j.optimizedJvmArgs(v); assert.ok(f.includes('-XX:+UseG1GC') && !f.includes('-XX:+UseCompactObjectHeaders') && !f.some((x) => /ZGC|Shenandoah/.test(x))); }
assert.ok(j.optimizedJvmArgs(25).includes('-XX:+UseCompactObjectHeaders') && j.optimizedJvmArgs(26).includes('-XX:+UseCompactObjectHeaders'));
assert.ok(!j.optimizedJvmArgs(0).includes('-XX:+UseCompactObjectHeaders')); ok('G1 on every Java; Compact Object Headers only on a Java 25+ that was actually detected');
// heap
const GB = 1024 ** 3;
assert.deepStrictEqual(j.saneHeapGb(4, 16 * GB), { gb: 4, capped: false });
assert.deepStrictEqual(j.saneHeapGb(12, 8 * GB), { gb: 6, capped: true });
assert.deepStrictEqual(j.saneHeapGb(4, 4 * GB), { gb: 2, capped: true });
assert.deepStrictEqual(j.saneHeapGb(undefined, 0), { gb: 4, capped: false });
assert.deepStrictEqual(j.heapArgs(4), { xmx: '4096M', xms: '2048M' }); assert.deepStrictEqual(j.heapArgs(1.5), { xmx: '1536M', xms: '1024M' });
ok('-Xmx = chosen RAM capped at system RAM - 2 GB (min 2 GB); -Xms = half (max 2 GB)');
// FPS Boost options
const modern = 'version:4671\nenableVsync:true\nmaxFps:120\nrenderDistance:16\n';
let r = j.applyFpsBoostText(modern, {}, '1.21.11');
assert.ok(/^enableVsync:false$/m.test(r.text) && /^maxFps:260$/m.test(r.text) && /^renderDistance:12$/m.test(r.text) && /^version:4671$/m.test(r.text));
assert.strictEqual(j.applyFpsBoostText('enableVsync:true\n', {}, '26.4'), null);
const legacy = j.applyFpsBoostText('enableVsync:true\nmaxFps:60\n', {}, '1.8.9');
assert.ok(/^enableVsync:false$/m.test(legacy.text) && /^maxFps:260$/m.test(legacy.text) && /^useVbo:true$/m.test(legacy.text) && /^renderClouds:fast$/m.test(legacy.text));
// user changed V-Sync back on after we set it: respected
r = j.applyFpsBoostText(r.text.replace('enableVsync:false', 'enableVsync:true'), r.applied, '1.21.11');
assert.ok(/^enableVsync:true$/m.test(r.text)); ok('FPS Boost: V-Sync off + unlimited FPS (260) on 1.8.9/1.21.11/26.4; a later manual change is kept');
const tmp = fs.mkdtempSync(path.join(os.tmpdir(), 'astral-jvm-')); fs.writeFileSync(path.join(tmp, 'options.txt'), modern);
assert.strictEqual(j.applyFpsBoost(tmp, '1.21.11'), true); assert.ok(fs.readFileSync(path.join(tmp, 'options.txt'), 'utf8').includes('maxFps:260')); fs.rmSync(tmp, { recursive: true });
assert.ok(j.fpsBoostOptionsOn({ mods: { 'fps-boost-mode': true } }) && j.fpsBoostOptionsOn({ mods: {}, fpsBoost: { on: true } }) && !j.fpsBoostOptionsOn({ mods: { 'fps-boost-mode': false }, fpsBoost: { on: false } }));
ok('options applied with the old switch or with FPS Boost on');
// Java 25 default on 1.21.11, manual choice kept, C2ME guard
assert.strictEqual(st.effectiveJavaMajor({ version: '1.21.11', javaMajor: null }), 25);
assert.strictEqual(st.effectiveJavaMajor({ version: '1.21.11', javaMajor: 21 }), 21);
assert.strictEqual(st.effectiveJavaMajor({ version: '1.8.9', javaMajor: null }), null);
assert.strictEqual(st.effectiveJavaMajor({ version: '26.4', javaMajor: null }), null);
assert.strictEqual(st.c2meAllowed({ mods: { 'c2me-fabric': false } }, st.effectiveJavaMajor({ version: '1.21.11' })), true);
assert.strictEqual(st.c2meAllowed({ mods: { 'c2me-fabric': false } }, 21), false);
ok('1.21.11 uses managed Java 25 unless the profile chose 21; C2ME only with Java 25+ (or switched on by hand)');
// perf-mods.json v1.6.2
const map = pm.load(path.join(__dirname, '..'));
const ids = (v) => map[v].map((m) => m.modrinthId);
for (const v of ['1.21.11', '26.4']) for (const id of ['Ps1zyz6x', 'VSNURh3q', 'TjSm1wrD', 'PtjYWJkn']) assert.ok(ids(v).includes(id), v + ' ' + id);
const c2 = map['1.21.11'].find((m) => m.modrinthId === 'VSNURh3q'); assert.strictEqual(c2.javaMin, 25);
const prefs = { on: true, mods: {} };
assert.ok(pm.roots(map['1.21.11'], prefs, { javaMajor: 25 }).some((r) => (r.id || r) === 'VSNURh3q'));
assert.ok(!pm.roots(map['1.21.11'], prefs, { javaMajor: 21 }).some((r) => (r.id || r) === 'VSNURh3q'));
assert.ok(!pm.roots(map['1.21.11'], prefs, { javaMajor: 0 }).some((r) => (r.id || r) === 'VSNURh3q'));
assert.ok(pm.roots(map['1.21.11'], prefs, { javaMajor: 25 }).some((r) => (r.id || r) === 'Ps1zyz6x'));
const raw = JSON.parse(fs.readFileSync(path.join(__dirname, '..', 'perf-mods.json'), 'utf8'));
for (const [v, b] of Object.entries(raw.versions)) for (const m of b.mods) assert.ok(/^[A-Za-z0-9]{8}$/.test(m.versionId) && /^[0-9a-f]{128}$/.test(m.file.sha512) && m.file.url.startsWith('https://cdn.modrinth.com/'), v + ' ' + m.slug);
assert.ok(!JSON.stringify(raw).match(/oneconfig|polyfrost/i));
ok('perf-mods.json: ScalableLux, C2ME (javaMin 25), ModernFix-mVUS, Sodium Extra on 1.21.11 + 26.4; pinned, sha512, Modrinth CDN, no Polyfrost');
