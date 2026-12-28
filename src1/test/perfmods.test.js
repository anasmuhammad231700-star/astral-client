// node src1/test/perfmods.test.js  - FPS Boost: parsing of perf-mods.json and per-version selection
const assert = require('assert'); const fs = require('fs'); const os = require('os'); const path = require('path');
const pm = require('../src/lib/perfmods');

// 1) schema parsing, tolerant to junk
const parsed = pm.parse({
  _comment: 'ignored', $schema: 'x',
  '1.8.9': [{ name: 'Ksyxis', modrinthId: '2ecVyZ49', loader: 'legacy-fabric', optional: false, defaultOn: true },
    { name: 'Bad id', modrinthId: 'has spaces!', loader: 'legacy-fabric' }, null, 'str',
    { name: 'Forge one', modrinthId: 'AAAAAAAA', loader: 'forge' },
    { name: 'Dup', modrinthId: '2ECVYZ49', loader: 'legacy_fabric' }],
  '1.21.11': [{ name: 'Sodium', modrinthId: 'AANobbMI', loader: 'fabric', optional: false, defaultOn: false },
    { name: 'C2ME', modrinthId: 'VSNURh3q', loader: 'fabric', optional: true, defaultOn: false },
    { name: 'Dynamic FPS', modrinthId: 'LQ3K71Q1', loader: 'Fabric', optional: true, defaultOn: true }],
  '26.4': 'not an array', 'latest': [{ modrinthId: 'AANobbMI' }]
});
assert.deepStrictEqual(Object.keys(parsed), ['1.8.9', '1.21.11']);
assert.strictEqual(parsed['1.8.9'].length, 1, 'bad id, forge loader, duplicates and non-objects dropped');
assert.strictEqual(parsed['1.21.11'][0].defaultOn, true, 'non-optional mods are always on');
assert.strictEqual(parsed['1.21.11'][2].loader, 'fabric');
console.log('ok  parse: schema, junk keys/entries ignored, duplicates removed, loader normalised');

// 2) never throws on broken input
for (const bad of [undefined, null, 42, '[]', '{not json', [], { '1.21.11': {} }]) assert.deepStrictEqual(pm.parse(bad), {});
console.log('ok  parse: broken input -> {}');

// 3) missing file tolerated, bundled file loaded
const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'astral-perf-'));
assert.deepStrictEqual(pm.load(dir), {});
fs.writeFileSync(path.join(dir, 'perf-mods.json'), '{ broken');
assert.deepStrictEqual(pm.load(dir), {});
const res = fs.mkdtempSync(path.join(os.tmpdir(), 'astral-res-'));
fs.writeFileSync(path.join(res, 'perf-mods.json'), JSON.stringify({ '26.4': [{ name: 'Sodium', modrinthId: 'AANobbMI', loader: 'fabric' }] }));
assert.strictEqual(pm.load(dir, res)['26.4'].length, 1, 'falls back to resources/perf-mods.json');
console.log('ok  load: missing/broken file tolerated, resources fallback');

// 4) the bundled launcher file covers all three versions with valid entries
const bundled = pm.load(path.join(__dirname, '..'));
for (const v of ['1.8.9', '1.21.11', '26.4']) assert.ok(bundled[v] && bundled[v].length, `bundled perf-mods has ${v}`);
assert.ok(bundled['1.8.9'].every((m) => m.loader === 'legacy-fabric'));
assert.ok(bundled['26.4'].every((m) => m.loader === 'fabric'));
console.log('ok  bundled src1/perf-mods.json: 1.8.9 (legacy-fabric), 1.21.11, 26.4 (fabric)');

// 5) selection: off -> nothing; on -> required + optional by pref/defaultOn; loader filter
const list = pm.forVersion(parsed, '1.21.11', 'fabric');
assert.deepStrictEqual(pm.selected(list, undefined), []);
assert.deepStrictEqual(pm.selected(list, { on: false }), []);
assert.deepStrictEqual(pm.selected(list, { on: true }).map((m) => m.name), ['Sodium', 'Dynamic FPS']);
assert.deepStrictEqual(pm.selected(list, { on: true, mods: { VSNURh3q: true, LQ3K71Q1: false, AANobbMI: false } }).map((m) => m.name), ['Sodium', 'C2ME'],
  'required mods cannot be switched off individually');
assert.deepStrictEqual(pm.forVersion(parsed, '1.8.9', 'fabric'), [], 'loader mismatch filtered');
assert.deepStrictEqual(pm.forVersion(parsed, '1.12.2', 'legacy-fabric'), []);
console.log('ok  selected: off by default, required always, optional per user choice, loader filter');

// 6) prefs cleaning + UI model
assert.deepStrictEqual(pm.cleanPrefs({ on: 'yes', mods: { 'ok_id': true, 'bad id': true, x2: 'true' } }), { on: false, mods: { ok_id: true, x2: false } });
const ui = pm.forUi(parsed, '1.21.11', 'fabric', { on: false, mods: { VSNURh3q: true } });
assert.strictEqual(ui.on, false); assert.strictEqual(ui.available, true);
assert.deepStrictEqual(ui.mods.map((m) => m.enabled), [true, true, true]);
assert.strictEqual(pm.forUi({}, '26.4', 'fabric', null).available, false);
console.log('ok  cleanPrefs + forUi');

// 7) schema 1 of perf-mods.json (branch v1.5-mods): versions/<v>/{loader,mods}, defaultEnabled, pinned versionId, deps hidden
{
  const s1 = pm.parse({ schema: 1, versions: {
    '26.4': { loader: 'fabric', mods: [
      { slug: 'sodium', projectId: 'AANobbMI', title: 'Sodium', versionId: 'Q5eO2uNw', defaultEnabled: true, description: { en: 'Fast', it: 'Veloce' } },
      { slug: 'krypton', projectId: 'fQEb0iXm', title: 'Krypton', versionId: 'bad id!', defaultEnabled: false },
      { slug: 'fabric-api', projectId: 'P7dR8mSH', title: 'Fabric API', defaultEnabled: true, requiredBy: ['entityculling'] },
      { slug: 'oneconfig', projectId: 'AibBIVmj', title: 'OneConfig', defaultEnabled: true }] },
    '1.8.9': { loader: 'legacy-fabric', mods: [{ slug: 'phosphor-legacy', projectId: 'fLCmgUPa', title: 'Phosphor-Legacy', defaultEnabled: true }] } } });
  assert.deepStrictEqual(Object.keys(s1).sort(), ['1.8.9', '26.4']);
  assert.deepStrictEqual(s1['26.4'].map((m) => [m.modrinthId, m.optional, m.defaultOn, m.dependency, m.pinVersion]),
    [['AANobbMI', true, true, false, 'Q5eO2uNw'], ['fQEb0iXm', true, false, false, null], ['P7dR8mSH', true, true, true, null]], 'OneConfig dropped, bad pin ignored');
  assert.strictEqual(s1['1.8.9'][0].loader, 'legacy-fabric');
  assert.deepStrictEqual(pm.roots(s1['26.4'], { on: true }), [{ id: 'AANobbMI', pin: 'Q5eO2uNw' }], 'deps and non-recommended not roots');
  assert.deepStrictEqual(pm.roots(s1['26.4'], { on: true, mods: { fQEb0iXm: true, AANobbMI: false } }), ['fQEb0iXm'], 'player choice wins');
  assert.deepStrictEqual(pm.forUi(s1, '26.4', 'fabric', { on: true }).mods.map((m) => m.modrinthId), ['AANobbMI', 'fQEb0iXm'], 'deps hidden in UI');
  assert.deepStrictEqual(pm.parse({ schema: 2, versions: { '26.4': { mods: [{ projectId: 'AANobbMI' }] } } }), {}, 'unknown schema ignored');
  console.log('ok  schema 1 (v1.5-mods file): recommended/optional, pinned versions, deps hidden, unknown schema ignored');
}
