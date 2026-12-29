// node test/benchmark.test.js - v1.6 benchmark parsing, comparison, history (temp dir, no network)
const assert = require('assert'); const fs = require('fs'); const os = require('os'); const path = require('path');
const b = require('../src/lib/benchmark');
const ok = (m) => console.log('ok  ' + m);
const r1 = b.parseResult({ avgFps: 143.27, low1: 88.4, low01: 61, min: 40, frameTimeMs: 6.98, mcVersion: '1.21.11', modVersion: '1.6.0', settings: { renderDistance: 12, vsync: false, 'bad key!': 1 }, perfMods: ['Sodium', { name: 'Lithium' }] });
assert.deepStrictEqual([r1.avgFps, r1.low1, r1.low01, r1.min, r1.frameTimeMs, r1.mcVersion], [143.3, 88.4, 61, 40, 6.98, '1.21.11']);
assert.deepStrictEqual(r1.settings, { renderDistance: 12, vsync: false }); assert.deepStrictEqual(r1.perfMods, ['Sodium', 'Lithium']); ok('parse: mod format, rounding, settings/perfMods cleaned');
const samples = Array.from({ length: 2000 }, (_, i) => (i === 1000 ? 50 : 8));
const r2 = b.parseResult(JSON.stringify({ avgFps: 120, frameTimeMs: samples, mcVersion: '1.8.9' }));
assert.ok(r2.frameTimes.length === 240 && Math.max(...r2.frameTimes) === 50 && r2.low1 === null); ok('parse: frame-time samples downsampled, spikes kept, missing metrics = null');
assert.strictEqual(b.parseResult({ avgFps: 0 }), null); assert.strictEqual(b.parseResult('{bad'), null); assert.strictEqual(b.parseResult({ avgFps: 'fast' }), null); assert.strictEqual(b.parseResult([]), null); ok('parse: invalid files rejected');
assert.strictEqual(b.parseResult({ avgFps: 60 }).frameTimeMs, 16.67); ok('parse: frame time derived from avg FPS when missing');
const off = b.parseResult({ avgFps: 100, low1: 50, low01: 30, min: 20, frameTimeMs: 10 }); const on = b.parseResult({ avgFps: 150, low1: 75, low01: 30, min: 18, frameTimeMs: 6.67 });
const c = b.compare(off, on);
assert.deepStrictEqual(c.avgFps, { off: 100, on: 150, delta: 50, pct: 50 }); assert.strictEqual(c.min.pct, -10); assert.strictEqual(c.low01.pct, 0); assert.strictEqual(c.frameTimeMs.delta, -3.33); ok('compare: deltas and percentages (gain, loss, equal)');
assert.strictEqual(b.compare(off, null), null); ok('compare: missing run -> null');
assert.strictEqual(b.jvmFlag(30), '-Dastral.benchmark=30'); assert.strictEqual(b.jvmFlag('x'), '-Dastral.benchmark=30'); assert.strictEqual(b.jvmFlag(999), '-Dastral.benchmark=120'); ok('JVM flag -Dastral.benchmark=<s> (clamped)');
const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'astral-bench-'));
const gd = path.join(dir, 'game'); fs.mkdirSync(path.join(gd, 'astral', 'benchmarks'), { recursive: true });
const start = Date.now();
fs.writeFileSync(path.join(gd, 'astral', 'benchmarks', 'old.json'), JSON.stringify({ avgFps: 1 })); const past = (start - 3600e3) / 1000; fs.utimesSync(path.join(gd, 'astral', 'benchmarks', 'old.json'), past, past);
assert.strictEqual(b.findResult(gd, start), null); ok('findResult: old file from a previous session ignored');
fs.writeFileSync(path.join(gd, 'astral', 'benchmarks', '1767016800000.json'), JSON.stringify({ avgFps: 210.5, low1: 120, mcVersion: '26.4' }));
assert.strictEqual(b.findResult(gd, start).avgFps, 210.5); ok('findResult: new file read');
const it1 = b.addHistory(dir, { mode: 'single', mcVersion: '26.4', fpsBoost: false, result: r1 });
const it2 = b.addHistory(dir, { mode: 'compare', mcVersion: '1.8.9', off, on, compare: c });
let h = b.readHistory(dir); assert.deepStrictEqual(h.map((x) => x.id), [it2.id, it1.id]); ok('history: newest first, persisted');
h = b.removeHistory(dir, it2.id); assert.deepStrictEqual(h.map((x) => x.id), [it1.id]); ok('history: delete');
// real file written by Astral HUD 0.7.0 (1.21.11): frameTimeMs = avg number, frameTimes = samples
{
  const fx = require('fs').readFileSync(require('path').join(__dirname, 'fixtures', 'mod070-benchmark.json'), 'utf8');
  const m = b.parseResult(fx);
  assert.deepStrictEqual([m.avgFps, m.low1, m.low01, m.min, m.frameTimeMs, m.mcVersion, m.modVersion], [3.7, 1.8, 1.8, 1.8, 263.02, '1.21.11', '0.7.0']);
  assert.ok(Array.isArray(m.frameTimes) && m.frameTimes.length === 37 && m.frameTimes[0] === 462.45); assert.strictEqual(m.settings.renderDistance, 16); assert.deepStrictEqual(m.perfMods, []);
  ok('parse: real mod 0.7.0 file (avgFps, low1, low01, min, frameTimeMs, frameTimes, settings, perfMods)');
  assert.deepStrictEqual(b.jvmFlags(30), ['-Dastral.benchmark=30', '-Dastral.benchmark.quit=true']); ok('launch flags: -Dastral.benchmark=30 -Dastral.benchmark.quit=true');
}
