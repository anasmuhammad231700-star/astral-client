// node test/offline.test.js - offline (alt) profiles: premium gate, password lock, local mods for offline profiles,
// -Dastral.account=offline, online features gated, C2ME default (no Electron, no network)
const assert = require('assert'); const fs = require('fs'); const os = require('os'); const path = require('path');
const ok = (m) => console.log('ok  ' + m);
const tmp = fs.mkdtempSync(path.join(os.tmpdir(), 'astral-offline-'));
const app = { getPath: () => tmp };
const accounts = require('../src/lib/accounts');
const accFile = path.join(tmp, 'accounts.json');
const safeStorage = { isEncryptionAvailable: () => false };

// ---- premium gate ----
assert.deepStrictEqual(accounts.addOffline(app, 'AltOne', 'pass1'), { ok: false, error: 'offline_locked' });
assert.strictEqual(accounts.publicList(app).offlineUnlocked, false); ok('no Microsoft account -> offline profiles locked');
fs.writeFileSync(accFile, JSON.stringify({ selected: null, list: [{ uuid: 'x', name: 'Fake', type: 'microsoft' }] }));
assert.strictEqual(accounts.addOffline(app, 'AltOne', 'pass1').error, 'offline_locked'); ok('hand-written "microsoft" entry without a stored token does not unlock');
fs.writeFileSync(accFile, JSON.stringify({ selected: null, list: [{ uuid: 'y', name: 'Alt', type: 'offline', pwSalt: '00', pwHash: '00' }] }));
assert.strictEqual(accounts.addOffline(app, 'AltTwo', 'pass1').error, 'offline_locked'); ok('existing offline accounts alone do not unlock');
fs.unlinkSync(accFile);
accounts.upsert(app, safeStorage, { uuid: '069a79f444e94726a5befca90e38aaf5', name: 'Notch', refreshToken: 'R' });   // main.js calls this only after the ownership check
const r = accounts.addOffline(app, 'AltOne', 'pass1');
assert.ok(r.ok && r.account.type === 'offline'); ok('after a verified Microsoft account -> offline profile can be added');
assert.strictEqual(accounts.addOffline(app, 'AltOne', 'wrong').error, 'offline_wrongpw'); ok('re-adding with a wrong password refused');
assert.strictEqual(accounts.needsOfflinePassword(app, r.account.uuid), true);
assert.ok(accounts.checkOfflinePassword(app, r.account.uuid, 'pass1') && !accounts.checkOfflinePassword(app, r.account.uuid, 'nope')); ok('password lock (scrypt hash) checked');
assert.ok(!JSON.stringify(JSON.parse(fs.readFileSync(accFile, 'utf8'))).includes('pass1')); ok('password never stored in clear');

// ---- main.js wiring (static: main.js needs Electron) ----
const main = fs.readFileSync(path.join(__dirname, '..', 'main.js'), 'utf8');
const launch = main.slice(main.indexOf('async function launchGame('), main.indexOf('progress(\'game\', 0);'));
assert.ok(/if \(!accounts\.hasPremium\(app\)\) throw Object\.assign\(new Error\('offline_locked'\)/.test(main)); ok('launch gate offline_locked kept');
assert.ok(/offlineAccount: true, network: await hasInternet\(\)/.test(main)); ok('offline account: offline-account flag separate from no-internet');
assert.ok(/if \(network\) \{[\s\S]*?await syncMods\(/.test(launch) && !/if \(!offline\) \{/.test(launch)); ok('mods sync depends on internet, not on account type (offline profiles get Astral, Fabric API, FPS Boost, packs)');
assert.ok(/syncLocalAstral\(\{ gameDir, mcVersion/.test(launch)); ok('no internet: bundled Astral jar still copied');
assert.ok(/offlineAccount \? \['-Dastral\.account=offline'\] : \[\]/.test(launch)); ok('-Dastral.account=offline passed for offline profiles');
assert.ok(/error: 'offline_password', uuid: acc\.uuid/.test(launch)); ok('offline password asked once per session before launch');

// ---- syncLocalAstral ----
const { syncLocalAstral } = require('../src/lib/mods');
const b1 = path.join(tmp, 'b1'); const b2 = path.join(tmp, 'b2'); const gd = path.join(tmp, 'inst');
for (const d of [b1, b2, path.join(gd, 'mods')]) fs.mkdirSync(d, { recursive: true });
fs.writeFileSync(path.join(b1, 'astral-hud-0.6.0-mc1.21.11.jar'), 'old'); fs.writeFileSync(path.join(b2, 'astral-hud-0.7.0-mc1.21.11.jar'), 'new');
fs.writeFileSync(path.join(b2, 'astral-hud-0.7.0-mc1.8.9.jar'), 'other');
fs.writeFileSync(path.join(gd, 'mods', 'astral-hud-0.5.0-mc1.21.11.jar'), 'x'); fs.writeFileSync(path.join(gd, 'mods', 'fabric-api-0.141.7.jar'), 'api');
assert.strictEqual(syncLocalAstral({ gameDir: gd, mcVersion: '1.21.11', enabled: { 'astral-hud': true }, bundledDir: [b1, b2] }), 'astral-hud-0.7.0-mc1.21.11.jar');
assert.deepStrictEqual(fs.readdirSync(path.join(gd, 'mods')).sort(), ['astral-hud-0.7.0-mc1.21.11.jar', 'fabric-api-0.141.7.jar']); ok('offline copy: newest Astral jar, old copy removed, other mods kept');
assert.strictEqual(syncLocalAstral({ gameDir: gd, mcVersion: '1.21.11', enabled: { 'astral-hud': false }, bundledDir: [b2] }), null); ok('Astral HUD switched off -> nothing copied');

// ---- online features gated, single language ----
const it = require('../src/i18n/it.json'); const en = require('../src/i18n/en.json');
assert.strictEqual(it['account.needsVerified'], 'Serve un account Microsoft verificato'); assert.strictEqual(en['account.needsVerified'], 'Requires a verified Microsoft account');
assert.ok(/acc\.type === 'offline' \? 'account\.needsVerified'/.test(fs.readFileSync(path.join(__dirname, '..', 'src', 'v16.js'), 'utf8'))); ok('friends/chat gate for offline profiles uses one string per language');
const api = require('../src/lib/astralApi');
let calls = 0; const c = api.create({ getAccount: () => ({ uuid: r.account.uuid, name: 'AltOne', type: 'offline' }), getMinecraftToken: async () => 'T', fetchImpl: async () => { calls++; return {}; } });
(async () => {
  for (const fn of [() => c.friends(), () => c.presence({ state: 'menu' }), () => c.send('11111111111111111111111111111111', 'hi')]) await assert.rejects(fn(), (e) => e.code === 'premium_required');
  assert.strictEqual(calls, 0); ok('offline profile: friends/presence/chat refused locally, nothing sent to the Worker');

  // ---- C2ME ----
  const st = require('../src/lib/settings');
  assert.strictEqual(st.DEFAULT_MODS['c2me-fabric'], false);
  assert.strictEqual(st.c2meAllowed({ mods: {} }, 21), false); assert.strictEqual(st.c2meAllowed({ mods: {} }, 25), true); assert.strictEqual(st.c2meAllowed({ mods: { 'c2me-fabric': true } }, 21), true); ok('C2ME: off by default, on with Java 25, opt-in kept');
  const plan = { any: true, exact: [{ project: 'VSNURh3q', folder: 'mods', file: { filename: 'c2me-fabric-mc1.21.11-0.4.0-alpha.0.28.jar' } }, { project: 'AANobbMI', folder: 'mods', file: { filename: 'sodium.jar' } }], roots: ['VSNURh3q', 'gvQqBUqZ'] };
  const p2 = st.withoutC2me(plan); assert.deepStrictEqual(p2.exact.map((f) => f.project), ['AANobbMI']); assert.deepStrictEqual(p2.roots, ['gvQqBUqZ']); ok('C2ME removed from the 1.21.11 pack plan');
  const sd = path.join(tmp, 'st'); fs.mkdirSync(sd); const sapp = { getPath: () => sd };
  fs.writeFileSync(path.join(sd, 'settings.json'), JSON.stringify({ schema: 3, profiles: [{ id: 'p1', name: 'A', version: '1.21.11', mods: { 'c2me-fabric': true } }], selectedProfile: 'p1' }));
  const loaded = st.load(sapp); assert.strictEqual(loaded.profiles[0].mods['c2me-fabric'], false); assert.strictEqual(loaded.schema, 4); ok('settings v4 migration clears the automatic C2ME switch-on');
  console.log('offline: all ok');
})().catch((e) => { console.error(e); process.exit(1); });
