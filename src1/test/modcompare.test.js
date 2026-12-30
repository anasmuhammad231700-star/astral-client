// node test/modcompare.test.js - v1.6.1 "Confronto mod": presets, Sodium/VulkanMod conflict, in-memory override,
// mods folder backup/restore, recommendation rule, history compatibility (temp dirs + fixtures, no network, no game)
const assert = require('assert'); const fs = require('fs'); const os = require('os'); const path = require('path');
const mc = require('../src/lib/modcompare');
const b = require('../src/lib/benchmark');
const ok = (m) => console.log('ok  ' + m);
const clone = (x) => JSON.parse(JSON.stringify(x));

// ---- presets: "Sodium vs VulkanMod" only where VulkanMod has a build ----
assert.deepStrictEqual(mc.presetsFor('1.21.11', { supported: true, available: true }), ['sodium-vs-vulkan', 'fpsboost', 'custom']);
assert.deepStrictEqual(mc.presetsFor('1.8.9', { supported: false, available: false, reason: 'legacy' }), ['fpsboost', 'custom']);
assert.deepStrictEqual(mc.presetsFor('1.8.9', { available: true }), ['fpsboost', 'custom']);   // legacy Fabric: never, whatever the lookup says
assert.deepStrictEqual(mc.presetsFor('26.4', { supported: true, available: false, reason: 'no_build' }), ['fpsboost', 'custom']);
assert.deepStrictEqual(mc.presetsFor('1.21.11', { supported: true, available: false, reason: 'offline' }), ['fpsboost', 'custom']);
assert.deepStrictEqual(mc.presetsFor('26.4', null), ['fpsboost', 'custom']);
ok('presets: Sodium vs VulkanMod hidden on 1.8.9 and 26.4 (and when the build lookup fails), shown on 1.21.11 with a build');

const profile = { id: 'p1', name: 'Main', version: '1.21.11', renderer: 'sodium', useFabric: true,
  mods: { 'astral-hud': true, 'fabric-api': true, sodium: true, iris: true, lithium: true, 'sodium-extra': true, vulkanmod: true },
  fpsBoost: { on: true, mods: { moreculling: false } }, extraMods: [{ projectId: 'AAAAAAAA', slug: 'xaeros-minimap', title: 'Xaero' }, { projectId: 'YL57xq9U', slug: 'iris', title: 'Iris' }] };
const frozen = clone(profile);

// ---- FPS Boost preset = existing comparison (only FPS Boost differs) ----
{
  const p = mc.presetConfigs('fpsboost', profile);
  assert.strictEqual(p.a.fpsBoost, false); assert.strictEqual(p.b.fpsBoost, true);
  assert.deepStrictEqual({ ...p.a, fpsBoost: true }, p.b); ok('preset FPS Boost off vs on: identical sets except FPS Boost');
  const sv = mc.presetConfigs('sodium-vs-vulkan', profile);
  assert.deepStrictEqual([sv.a.sodium, sv.a.vulkanmod, sv.b.sodium, sv.b.vulkanmod], [true, false, false, true]); ok('preset Sodium vs VulkanMod: A = Sodium only, B = VulkanMod only');
}

// ---- conflict: Sodium (family/Iris) + VulkanMod in the same test ----
{
  const both = { ...mc.configFromProfile(profile), sodium: true, vulkanmod: true };
  assert.ok(mc.hasConflict(both));
  assert.deepStrictEqual(mc.planRuns(both, both), { needsChoice: true }); ok('conflict: Sodium + VulkanMod -> asks which to test first');
  const plan = mc.planRuns(both, both, 'vulkanmod');
  assert.deepStrictEqual([plan.a.vulkanmod, plan.a.sodium, plan.b.vulkanmod, plan.b.sodium], [true, false, false, true]);
  const plan2 = mc.planRuns(both, mc.presetConfigs('fpsboost', profile).b, 'sodium');   // only A conflicts: A = first, B = swap of A
  assert.deepStrictEqual([plan2.a.sodium, plan2.a.vulkanmod, plan2.b.sodium, plan2.b.vulkanmod, plan2.split], [true, false, false, true, 'a']);
  ok('conflict: first run keeps the chosen renderer, second run swaps (one disabled per run)');
  const oa = mc.toOverride(plan.a, profile); const ob = mc.toOverride(plan.b, profile);
  assert.strictEqual(oa.renderer, 'vulkanmod'); assert.strictEqual(oa.mods.vulkanmod, true);
  for (const k of mc.SODIUM_FAMILY) assert.strictEqual(oa.mods[k], false, k);
  for (const id of mc.SODIUM_FAMILY_IDS) assert.strictEqual(oa.fpsBoost.mods[id], false, id);
  assert.ok(!oa.extraMods.some((m) => m.slug === 'iris') && oa.extraMods.some((m) => m.slug === 'xaeros-minimap'));
  assert.strictEqual(ob.renderer, 'sodium'); assert.strictEqual(ob.mods.vulkanmod, false); assert.strictEqual(ob.mods.sodium, true);
  ok('override VulkanMod run: whole Sodium family off (catalog, FPS Boost, added mods); Sodium run: VulkanMod off');
  assert.throws(() => mc.toOverride(both, profile), /modcompare_conflict/); ok('override refuses an unresolved Sodium+VulkanMod set');
  assert.strictEqual(oa.mods['astral-hud'], true); ok('Astral HUD always on in a benchmark run (it writes the result)');
}

// ---- override is in memory only (nothing saved to the profile) ----
{
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'astral-mc-set-'));
  const app = { getPath: () => dir };
  const settings = require('../src/lib/settings');
  settings.upsertProfile(app, { ...profile, id: undefined, name: 'Main' });
  const before = fs.readFileSync(path.join(dir, 'settings.json'), 'utf8');
  const saved = settings.load(app).profiles.find((p) => p.name === 'Main');
  const savedCopy = clone(saved);
  const o = mc.toOverride(mc.presetConfigs('sodium-vs-vulkan', saved).b, saved);
  const launchProfile = { ...saved, version: '1.21.11', ...o };   // same merge as launchGame({ bench: { profileOverride } })
  assert.strictEqual(launchProfile.renderer, 'vulkanmod');
  assert.deepStrictEqual(saved, savedCopy); assert.strictEqual(fs.readFileSync(path.join(dir, 'settings.json'), 'utf8'), before);
  assert.deepStrictEqual(profile, frozen);
  ok('override: profile object and settings.json unchanged after building the launch profile');
  // main.js: the comparison handler never writes settings; only the explicit "Use this configuration" handler does
  const main = fs.readFileSync(path.join(__dirname, '..', 'main.js'), 'utf8');
  const h = main.slice(main.indexOf("ipcMain.handle('bench:modcompare'"), main.indexOf("ipcMain.handle('bench:applyConfig'"));
  assert.ok(h.length > 500 && !/upsertProfile|settingsStore\.save|saveProfile/.test(h));
  assert.ok(/profileOverride: modCompare\.toOverride/.test(h));
  const ap = main.slice(main.indexOf("ipcMain.handle('bench:applyConfig'"), main.indexOf('// Immagine condivisibile'));
  assert.ok(/upsertProfile/.test(ap) && /recommendation/.test(ap));
  ok('main.js: bench:modcompare never saves the profile; bench:applyConfig saves only on the user click');
  const upd = mc.profileUpdate(mc.presetConfigs('sodium-vs-vulkan', saved).b, saved);
  assert.strictEqual(upd.renderer, 'vulkanmod'); assert.strictEqual(upd.mods['astral-hud'], saved.mods['astral-hud']);
  ok('apply: winner config -> renderer/mods/FPS Boost for the profile (Astral HUD left as the user had it)');
}

// ---- mods folder backup + restore ----
{
  const gd = fs.mkdtempSync(path.join(os.tmpdir(), 'astral-mc-gd-'));
  const w = (rel, data) => { fs.mkdirSync(path.dirname(path.join(gd, rel)), { recursive: true }); fs.writeFileSync(path.join(gd, rel), data); };
  w('mods/sodium-fabric-0.8.15.jar', 'sodium'); w('mods/lithium.jar', 'lithium'); w('mods/astral-hud-0.7.0-mc1.21.11.jar', 'hud'); w('mods/sub/readme.txt', 'x');
  w('mods-disabled-conflicts/cwb.jar', 'cwb'); w('mods-disabled-conflicts/manifest.json', '{"items":[{"file":"cwb.jar"}]}');
  const fpMods = mc.fingerprint(path.join(gd, 'mods')); const fpDis = mc.fingerprint(path.join(gd, 'mods-disabled-conflicts'));
  const bk = mc.backup(gd, 'test1');
  // what a benchmark launch does: syncMods removes/adds jars, a jar changes, the disabled jar comes back
  fs.unlinkSync(path.join(gd, 'mods', 'sodium-fabric-0.8.15.jar')); w('mods/vulkanmod-0.6.jar', 'vk'); w('mods/lithium.jar', 'lithium-other');
  fs.renameSync(path.join(gd, 'mods-disabled-conflicts', 'cwb.jar'), path.join(gd, 'mods', 'cwb.jar'));
  assert.deepStrictEqual(mc.pendingBackups(gd), [bk.dir]);
  const r = mc.restore(gd, bk.dir);
  assert.deepStrictEqual(r, { ok: true, diff: [] });
  assert.deepStrictEqual(mc.fingerprint(path.join(gd, 'mods')), fpMods); assert.deepStrictEqual(mc.fingerprint(path.join(gd, 'mods-disabled-conflicts')), fpDis);
  assert.ok(!fs.existsSync(bk.dir)); assert.deepStrictEqual(mc.pendingBackups(gd), []);
  ok('restore: mods/ identical by sha256 (removed jar back, extra jar gone, changed jar reverted), disabled jars moved back, backup removed');
  // folder that did not exist before stays absent
  const gd2 = fs.mkdtempSync(path.join(os.tmpdir(), 'astral-mc-gd2-'));
  const bk2 = mc.backup(gd2, 't2'); fs.mkdirSync(path.join(gd2, 'mods')); fs.writeFileSync(path.join(gd2, 'mods', 'x.jar'), 'x');
  assert.strictEqual(mc.restore(gd2, bk2.dir).ok, true); assert.ok(!fs.existsSync(path.join(gd2, 'mods'))); ok('restore: a mods folder created by the benchmark is removed again');
  assert.strictEqual(mc.restore(gd2, path.join(gd2, 'nope')).ok, false); ok('restore: missing backup reported, nothing deleted');
}

// ---- verification of what really launched ----
{
  assert.strictEqual(mc.verifyRun({ sodium: false, vulkanmod: true }, ['vulkanmod', 'lithium']), null);
  assert.strictEqual(mc.verifyRun({ sodium: false, vulkanmod: true }, ['sodium', 'lithium']), 'vulkan_missing');
  assert.strictEqual(mc.verifyRun({ sodium: true, vulkanmod: false }, ['sodium', 'vulkanmod']), 'vulkan_unexpected');
  assert.strictEqual(mc.verifyRun({ sodium: true, vulkanmod: false }, ['lithium']), 'sodium_missing');
  assert.strictEqual(mc.verifyRun({ sodium: false, vulkanmod: false }, ['iris']), 'sodium_unexpected');
  ok('verifyRun: a run whose mods folder does not match its test is rejected (no mislabeled numbers)');
  assert.throws(() => mc.forVersion({ vulkanmod: true }, '26.4', { available: false, reason: 'no_build' }), /vulkan_no_build/);
  const leg = mc.forVersion({ sodium: true, vulkanmod: true, fpsBoost: true }, '1.8.9', null);
  assert.deepStrictEqual([leg.sodium, leg.vulkanmod, leg.fpsBoost], [false, false, true]); ok('forVersion: 1.8.9 has no Sodium/VulkanMod; VulkanMod without a build refused');
}

// ---- recommendation rule (real mod 0.7.0 fixture as the base result) ----
{
  const base = b.parseResult(fs.readFileSync(path.join(__dirname, 'fixtures', 'mod070-benchmark.json'), 'utf8'));
  const R = (avgFps, low1) => ({ ...base, avgFps, low1 });
  assert.deepStrictEqual(mc.recommend(R(100, 50), R(101, 55)), { winner: 'b', by: 'low1', pct: 10 });
  assert.deepStrictEqual(mc.recommend(R(140, 60), R(100, 50)).winner, 'a');
  ok('recommend: winner by 1% low first (even against a higher average)');
  assert.deepStrictEqual(mc.recommend(R(100, 50), R(110, 51)), { winner: 'b', by: 'avg', pct: 10 });
  assert.deepStrictEqual(mc.recommend(R(100, 50), R(90, 50.5)), { winner: 'a', by: 'avg', pct: -10 });
  ok('recommend: 1% low within 3% -> average FPS decides');
  assert.strictEqual(mc.recommend(R(100, 50), R(102, 51)).by, 'tooSmall'); assert.strictEqual(mc.recommend(R(100, 50), R(102, 51)).winner, null);
  assert.strictEqual(mc.recommend(R(100, 50), R(102.9, 51.4)).winner, null); assert.strictEqual(mc.recommend(R(100, 50), R(100, 51.5)).winner, 'b');
  ok('recommend: under 3% on both -> "difference too small" (3% boundary)');
  assert.deepStrictEqual(mc.recommend(R(100, null), R(120, null)), { winner: 'b', by: 'avg', pct: 20 }); ok('recommend: no 1% low in the file -> average');
  assert.strictEqual(mc.recommend(null, R(100, 50)), null); assert.strictEqual(mc.recommend(R(100, 50), null), null);
  ok('recommend: a failed test (no result) -> no recommendation');
  const c = b.compare(R(100, 50), R(110, 51));
  assert.deepStrictEqual(Object.keys(c), ['avgFps', 'low1', 'low01', 'min', 'max', 'frameTimeMs']); assert.strictEqual(c.max.delta, 0);
  ok('compare() reused: avg, 1% low, 0.1% low, min, max, frame time with delta and %');
}

// ---- findResult never reuses a file already used by test A ----
{
  const gd = fs.mkdtempSync(path.join(os.tmpdir(), 'astral-mc-fr-'));
  const bd = path.join(gd, 'astral', 'benchmarks'); fs.mkdirSync(bd, { recursive: true });
  const start = Date.now();
  fs.copyFileSync(path.join(__dirname, 'fixtures', 'mod070-benchmark.json'), path.join(bd, 'a.json'));
  const used = new Set(['a.json']);
  assert.strictEqual(b.findResult(gd, start, used), null); assert.strictEqual(b.findResult(gd, start).file, 'a.json');
  ok('findResult(exclude): test B without its own file -> no result (A\'s file is not reused)');
}

// ---- history: schema 1 compatibility both ways ----
{
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'astral-mc-h-'));
  const off = b.parseResult({ avgFps: 100, low1: 50, low01: 30, min: 20, frameTimeMs: 10 }); const on = b.parseResult({ avgFps: 150, low1: 75, low01: 30, min: 18, frameTimeMs: 6.67 });
  const v1 = { schema: 1, items: [{ id: 'old2', at: 2000, mode: 'compare', mcVersion: '1.8.9', off, on, compare: b.compare(off, on) }, { id: 'old1', at: 1000, mode: 'single', mcVersion: '26.4', fpsBoost: false, result: off }] };
  fs.writeFileSync(path.join(dir, 'benchmarks.json'), JSON.stringify(v1));
  assert.deepStrictEqual(b.readHistory(dir).map((x) => x.id), ['old2', 'old1']); ok('history: 1.6.0 file (schema 1) read as before');
  const t = (k, cfg, result, error) => mc.testEntry(k, cfg, { result, error, mods: ['Sodium 0.8.15', 'Lithium 0.21.4'] });
  const it = b.addHistory(dir, { mode: 'modcompare', mcVersion: '1.21.11', profileName: 'Main', profileId: 'p1',
    a: t('Sodium', { sodium: true }, off), b: t('VulkanMod', { vulkanmod: true }, on), compare: b.compare(off, on), recommendation: mc.recommend(off, on) });
  const failed = b.addHistory(dir, { mode: 'modcompare', mcVersion: '1.21.11', profileName: 'Main', profileId: 'p1',
    a: t('Sodium', { sodium: true }, off), b: t('VulkanMod', { vulkanmod: true }, null, 'bench_no_result'), compare: null, recommendation: null });
  const file = JSON.parse(fs.readFileSync(path.join(dir, 'benchmarks.json'), 'utf8'));
  assert.strictEqual(file.schema, 2); assert.deepStrictEqual(file.items.map((x) => x.id), ['old2', 'old1']);
  assert.deepStrictEqual(file.modcompare.map((x) => x.id), [failed.id, it.id]);
  // what launcher 1.6.0 does with this file: its reader + the history row (avgOf) must not throw
  const old160 = (Array.isArray(file.items) ? file.items.filter((x) => x && x.id && x.mcVersion) : []);
  assert.doesNotThrow(() => old160.map((x) => (x.mode === 'compare' ? x.on.avgFps : x.result.avgFps)));
  ok('history: modcompare entries kept beside "items", so a 1.6.0 launcher still reads its own entries without crashing');
  const h = b.readHistory(dir);
  assert.deepStrictEqual(h.map((x) => x.id), [failed.id, it.id, 'old2', 'old1']);
  assert.deepStrictEqual(h[1].a.mods, ['Sodium 0.8.15', 'Lithium 0.21.4']); assert.strictEqual(h[1].a.renderer, 'sodium'); assert.strictEqual(h[1].b.renderer, 'vulkanmod');
  assert.strictEqual(h[0].b.result, null); assert.strictEqual(h[0].b.error, 'bench_no_result'); assert.strictEqual(h[0].recommendation, null);
  ok('history: modcompare stores both mod lists + renderer; a failed test keeps its error and no numbers');
  assert.deepStrictEqual(b.removeHistory(dir, it.id).map((x) => x.id), [failed.id, 'old2', 'old1']); ok('history: delete works across both lists');
}

// ---- production code: no demo/sample/estimated data path ----
{
  const v16 = fs.readFileSync(path.join(__dirname, '..', 'src', 'v16.js'), 'utf8');
  const ui = v16.slice(v16.indexOf('// ---- v1.6.1 Confronto mod: risultato'), v16.indexOf('  // ---- avvio ----'));
  const main = fs.readFileSync(path.join(__dirname, '..', 'main.js'), 'utf8');
  const ipc = main.slice(main.indexOf('// ---------------- v1.6.1 Confronto mod'), main.indexOf('// Immagine condivisibile'));
  const src = fs.readFileSync(path.join(__dirname, '..', 'src', 'lib', 'modcompare.js'), 'utf8') + ui + ipc;
  assert.ok(ui.length > 1000 && ipc.length > 1000);
  assert.ok(!/\b(demo|mock|fake|placeholder|sample[A-Z_]|estimat)/i.test(src));
  ok('no demo/sample/estimated data in the comparison code');
}
