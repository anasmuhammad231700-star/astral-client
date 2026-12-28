// LIVE=1 node src1/test/live-network.test.js  - REAL network test (no mocks) against the public Modrinth API:
// mod browser search/plan for 1.8.9, 1.21.11, 26.4, and FPS Boost: resolve + download the real performance mods
// from perf-mods.json with SHA-1 + SHA-512 verification into a temp instance (the same code path as "Play").
// Skipped unless LIVE=1 (CI/offline friendly).
if (process.env.LIVE !== '1') { console.log('skip  live network test (set LIVE=1)'); process.exit(0); }
const assert = require('assert'); const fs = require('fs'); const os = require('os'); const path = require('path'); const crypto = require('crypto');
const ms = require('../src/lib/modsources');
const pm = require('../src/lib/perfmods');
const { resolveWithDeps } = require('../src/lib/mods');
const { download } = require('../src/lib/net');
const { loaderFor } = require('../src/lib/versions');
const AdmZip = require('adm-zip');
const out = {};
(async () => {
  const src = ms.create();
  const perf = pm.load(path.join(__dirname, '..'));
  for (const v of ['1.8.9', '1.21.11', '26.4']) {
    const loader = loaderFor(v);
    // browser: real search results with real metadata
    const r = await src.get('modrinth').search({ query: '', mcVersion: v, loader, sort: 'downloads' });
    assert.ok(r.hits.length > 0, `search ${v}`);
    const descs = new Set(r.hits.map((h) => h.description));
    assert.ok(descs.size > Math.min(5, r.hits.length - 1), 'descriptions are distinct real data');
    assert.ok(r.hits.every((h) => h.title && typeof h.downloads === 'number' && h.author));
    assert.ok(!r.hits.some((h) => /oneconfig|polyfrost/i.test(h.slug + h.title + h.author)), 'no Polyfrost in results');
    const top = r.hits[0];
    const plan = await src.get('modrinth').plan({ projectId: top.id, mcVersion: v, loader });
    assert.ok(plan.length && plan[0].sha1 && plan[0].sha512 && /^https:\/\/cdn\.modrinth\.com\//.test(plan[0].url));
    // FPS Boost: real resolution + hash-verified download of every selected mod (+ required deps)
    const sel = pm.roots(pm.forVersion(perf, v, loader), { on: true });   // exactly what Play passes (pinned versions)
    const files = await resolveWithDeps(sel, v);
    const dir = fs.mkdtempSync(path.join(os.tmpdir(), `astral-live-${v}-`));
    for (const f of files) await download(f.url, path.join(dir, f.filename), f.sha1, f.sha512);
    const jars = fs.readdirSync(dir).filter((f) => f.endsWith('.jar'));
    for (const j of jars) {   // each file is a real Fabric mod jar whose hash matches Modrinth
      const buf = fs.readFileSync(path.join(dir, j)); const f = files.find((x) => x.filename === j);
      assert.strictEqual(crypto.createHash('sha512').update(buf).digest('hex'), f.sha512);
      assert.ok(new AdmZip(buf).getEntry('fabric.mod.json'), `${j} is a Fabric mod`);
    }
    out[v] = { top: `${top.title} (${top.downloads} downloads, by ${top.author})`, perfSelected: sel.length, installed: jars };
    assert.ok(jars.length >= sel.length - 1, `${v}: perf mods installed (${jars.length}/${sel.length})`);
    console.log(`ok  ${v} [${loader}]: search top = ${out[v].top}; FPS Boost installed ${jars.length} verified jars: ${jars.join(', ')}`);
  }
  // CurseForge: live proxy status (expected false until the Worker is deployed with CF_API_KEY)
  console.log(`info CurseForge proxy available: ${(await src.status()).curseforge}`);
})().catch((e) => { console.error(e); process.exit(1); });
