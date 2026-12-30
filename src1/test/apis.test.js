// node test/apis.test.js - v1.6.3 fix: false "Mod per un'altra versione di Minecraft" on Legacy Fabric API (1.6.2, 1.8.9),
// "Risolvi automaticamente" disabled the API Astral requires -> endless loop. Uses the REAL bundled API jars
// (bundled-apis/: legacy-fabric-api 1.13.5, fabric-api 0.141.7+1.21.11, fabric-api 0.170.1+26.4.1). No network.
const assert = require('assert'); const fs = require('fs'); const os = require('os'); const path = require('path');
const AdmZip = require('adm-zip');
const c = require('../src/lib/compat');
const D = require('../src/lib/astraldeps');
const ok = (m) => console.log('ok  ' + m);
const BUNDLED = path.join(__dirname, '..', '..', 'bundled-apis');
const LFA = 'legacy-fabric-api-1.13.5.jar', F121 = 'fabric-api-0.141.7+1.21.11.jar', F264 = 'fabric-api-0.170.1+26.4.1.jar';
if (![LFA, F121, F264].every((f) => fs.existsSync(path.join(BUNDLED, f)))) { console.log('skip apis.test: bundled-apis/ not present'); process.exit(0); }
const jar = (fmj) => { const z = new AdmZip(); z.addFile('fabric.mod.json', Buffer.from(JSON.stringify(fmj))); return z.toBuffer(); };
const astral = (mc, api, mcr, java) => ({ file: `astral-hud-0.7.1-mc${mc}.jar`, buf: jar({ schemaVersion: 1, id: 'astralclient', name: 'Astral Client', version: `0.7.1-mc${mc}`, depends: { fabricloader: '>=0.16.0', [api]: '*', minecraft: mcr, java } }) });
const A189 = astral('1.8.9', 'legacy-fabric-api', '1.8.9', '>=8'), A121 = astral('1.21.11', 'fabric-api', '~1.21.11', '>=21'), A264 = astral('26.4', 'fabric-api', '~26.4', '>=25');
const tmp = () => fs.mkdtempSync(path.join(os.tmpdir(), 'astral-apis-'));
function instance(files) {
  const gd = tmp(); const md = path.join(gd, 'mods'); fs.mkdirSync(md);
  for (const f of files) { if (typeof f === 'string') fs.copyFileSync(path.join(BUNDLED, f), path.join(md, f)); else fs.writeFileSync(path.join(md, f.file), f.buf); }
  return gd;
}
const CASES = [['1.8.9', LFA, A189, 8], ['1.21.11', F121, A121, 21], ['26.4', F264, A264, 25]];
(async () => {
  // 1) zero issues for the real API jars on their own version (with and without Astral), every nested group checked
  for (const [mc, api, a, java] of CASES) {
    const env = { minecraft: mc, java, fabricloader: '0.20.1', renderer: 'sodium' };
    for (const withAstral of [true, false]) {
      const jars = c.scan(path.join(instance(withAstral ? [api, a] : [api]), 'mods'));
      const r = c.analyze(jars, env);
      assert.deepStrictEqual(r.issues, [], `${api} on ${mc}: ${JSON.stringify(r.issues)}`); assert.deepStrictEqual(r.groups, []);
      assert.deepStrictEqual(c.autoResolve(jars, env).disable, []);
    }
    ok(`${api} (real jar) on ${mc}: zero issues, zero groups, nothing to auto-resolve`);
  }
  { // the exact 1.6.2 false positive: same version, different "+mc" build metadata, both declared
    const t = c.fromTree(c.treeFromZip(new AdmZip(path.join(BUNDLED, LFA))));
    const base = t.nested.filter((n) => n.id === 'legacy-fabric-api-base').map((n) => n.version).sort();
    assert.deepStrictEqual(base, ['1.2.2+1.7.10', '1.2.2+1.8.9']); ok('real legacy-fabric-api 1.13.5 nests legacy-fabric-api-base 1.2.2+1.7.10 AND 1.2.2+1.8.9 (Fabric picks 1.8.9)');
  }
  // 2) hard rule: a dialog choice can never disable a jar that provides an Astral hard dependency
  { const breaker = { file: 'bad-mod-1.0.jar', buf: jar({ schemaVersion: 1, id: 'badmod', name: 'Bad Mod', version: '1.0', breaks: { 'legacy-fabric-api': '*' } }) };
    const gd = instance([LFA, A189, breaker]); const jars = c.scan(path.join(gd, 'mods'));
    const env = { minecraft: '1.8.9', java: 8, fabricloader: '0.20.1' };
    const r = c.analyze(jars, env);
    assert.ok(r.groups.length && r.groups.every((g) => g.choices.every((ch) => !ch.disable.includes(LFA))));
    const auto = c.autoResolve(jars, env);
    assert.deepStrictEqual(auto.disable, ['bad-mod-1.0.jar']); ok('conflict with the API: only "keep the API" is offered, autoResolve disables the other mod');
    // a Fabric log blaming the API (the 1.6.2 dialog text) maps to no disable choice
    const fx = c.issuesFromFabric([{ type: 'mc', id: 'legacy-fabric-api-base', name: 'Legacy Fabric API', version: '1.2.2+1.7.10', need: '>=1.3 <=1.7.10', have: '1.8.9' }], jars, env);
    assert.ok(fx.groups.every((g) => g.choices.every((ch) => !ch.disable.includes(LFA)))); assert.deepStrictEqual(c.planFrom(fx.groups).disable, []);
    ok('Fabric error naming a nested API module: never turned into "disable Legacy Fabric API"');
    assert.deepStrictEqual(c.disableMods(gd, [{ file: LFA }, { file: A189.file }]), []); assert.ok(fs.existsSync(path.join(gd, 'mods', LFA)));
    ok('disableMods refuses the API jar and Astral HUD (file stays in mods/)');
  }
  // 3) self-heal: API left in mods-disabled-conflicts/ by 1.6.2 + block lists -> restored and unblocked
  { const gd = instance([A189]);
    const dis = path.join(gd, c.DISABLED_DIR); fs.mkdirSync(dis);
    fs.copyFileSync(path.join(BUNDLED, LFA), path.join(dis, LFA));
    fs.writeFileSync(path.join(dis, '.astral-disabled.json'), JSON.stringify({ schema: 1, items: [{ file: LFA, stored: LFA, name: 'Legacy Fabric API', reason: 'mc' }, { file: 'other.jar', stored: 'other.jar', reason: 'pair' }] }));
    fs.writeFileSync(path.join(gd, '.astral-modcheck.json'), JSON.stringify({ blocked: { [LFA]: { reason: 'x' }, 'other.jar': { reason: 'y' } } }));
    assert.ok(c.blockedFiles(gd).has(LFA));
    const h = await D.healRequired({ gameDir: gd, mcVersion: '1.8.9', bundledDirs: [], online: false });
    assert.deepStrictEqual(h.restored, [LFA]); assert.ok(fs.existsSync(path.join(gd, 'mods', LFA)) && !fs.existsSync(path.join(dis, LFA)));
    assert.ok(!c.blockedFiles(gd).has(LFA) && c.blockedFiles(gd).has('other.jar'));
    assert.deepStrictEqual(Object.keys(JSON.parse(fs.readFileSync(path.join(gd, '.astral-modcheck.json'), 'utf8')).blocked), ['other.jar']);
    assert.deepStrictEqual(c.analyze(c.scan(path.join(gd, 'mods')), { minecraft: '1.8.9', java: 8 }).issues, []);
    ok('self-heal: Legacy Fabric API moved back from mods-disabled-conflicts/, removed from both block lists, other entries untouched');
  }
  { const gd = instance([A121]); const d = path.join(gd, 'mods', '.astral-disabled'); fs.mkdirSync(d); fs.copyFileSync(path.join(BUNDLED, F121), path.join(d, F121));
    const h = await D.healRequired({ gameDir: gd, mcVersion: '1.21.11', bundledDirs: [], online: false });
    assert.deepStrictEqual(h.restored, [F121]); ok('self-heal: Fabric API restored from mods/.astral-disabled');
  }
  // 4) API for the wrong version -> REPLACED (bundled, sha256 manifest), never disabled
  { const gd = instance([A264, F121]);
    const B = tmp(); fs.copyFileSync(path.join(BUNDLED, F264), path.join(B, F264)); fs.copyFileSync(path.join(__dirname, '..', 'src', 'lib', 'astral-apis.json'), path.join(B, 'astral-apis.json'));
    const jars = c.scan(path.join(gd, 'mods'));
    const r = c.analyze(jars, { minecraft: '26.4', java: 25 });
    assert.deepStrictEqual(r.groups, []); assert.deepStrictEqual(c.astralMissing(r.issues).map((x) => `${x.dep}:${!!x.replace}`), ['fabric-api:true']);
    const h = await D.healRequired({ gameDir: gd, mcVersion: '26.4', bundledDirs: [B], online: false });
    assert.deepStrictEqual(h.replaced, [{ from: F121, to: F264, source: 'bundled' }]);
    assert.deepStrictEqual(fs.readdirSync(path.join(gd, 'mods')).sort(), [A264.file, F264].sort());
    assert.ok(!fs.existsSync(path.join(gd, c.DISABLED_DIR))); ok('Fabric API 1.21.11 on 26.4: no dialog group, auto-replaced with bundled 0.170.1+26.4.1 (nothing disabled)');
    const again = await D.healRequired({ gameDir: gd, mcVersion: '26.4', bundledDirs: [B], online: false });
    assert.deepStrictEqual(again, { restored: [], unblocked: [], replaced: [] }); ok('second launch: self-heal is a no-op');
  }
  { // Modrinth first when online (stub), wrong jar replaced
    const gd = instance([A189]); fs.writeFileSync(path.join(gd, 'mods', 'legacy-fabric-api-old.jar'), jar({ schemaVersion: 1, id: 'legacy-fabric-api', name: 'Legacy Fabric API', version: '1.0.0', depends: { minecraft: '1.12.2' } }));
    const resolve = async (dep, mc, dir) => { fs.copyFileSync(path.join(BUNDLED, LFA), path.join(dir, LFA)); return { file: LFA }; };
    const h = await D.healRequired({ gameDir: gd, mcVersion: '1.8.9', bundledDirs: [], online: true, resolve });
    assert.deepStrictEqual(h.replaced, [{ from: 'legacy-fabric-api-old.jar', to: LFA, source: 'modrinth' }]); ok('online: wrong Legacy Fabric API replaced from Modrinth first');
  }
  // 5) legacy modcheck never drops the API
  { const gd = instance([A189, LFA]);
    const removed = require('../src/lib/modcheck').checkMods({ gameDir: gd, mcVersion: '1.8.9', javaPath: null, customId: 'fabric-loader-0.16.14-1.8.9' });
    assert.ok(!removed.some((x) => x.file === LFA) && fs.existsSync(path.join(gd, 'mods', LFA))); ok('modcheck: API never removed');
  }
  console.log('apis.test: all passed');
})().catch((e) => { console.error(e); process.exit(1); });
