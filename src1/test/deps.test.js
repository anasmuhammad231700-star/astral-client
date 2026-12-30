// node test/deps.test.js - v1.6.2 fix for "Mod 'Astral Client' requires any version of legacy-fabric-api, which is missing"
// (1.6.1, offline/alt profile on 1.8.9). Hard dependencies of the Astral jar are guaranteed before every launch:
// Modrinth when online, the jar bundled with the launcher otherwise; compat sees Astral's missing deps; auto-fix installs.
// No network: Modrinth is replaced by a stub, jars are built with adm-zip (same fabric.mod.json as the real 0.7.1 jars).
const assert = require('assert'); const fs = require('fs'); const os = require('os'); const path = require('path'); const crypto = require('crypto');
const AdmZip = require('adm-zip');
const D = require('../src/lib/astraldeps');
const c = require('../src/lib/compat');
const ok = (m) => console.log('ok  ' + m);
const tmp = () => fs.mkdtempSync(path.join(os.tmpdir(), 'astral-deps-'));
const jar = (fmj) => { const z = new AdmZip(); z.addFile('fabric.mod.json', Buffer.from(JSON.stringify(fmj))); return z.toBuffer(); };
const ASTRAL189 = { schemaVersion: 1, id: 'astralclient', name: 'Astral Client', version: '0.7.1-mc1.8.9', depends: { fabricloader: '>=0.16.0', 'legacy-fabric-api': '*', minecraft: '1.8.9', java: '>=8' } };
const ASTRAL121 = { schemaVersion: 1, id: 'astralclient', name: 'Astral Client', version: '0.7.1-mc1.21.11', depends: { fabricloader: '>=0.16.0', 'fabric-api': '*', minecraft: '~1.21.11', java: '>=21' } };
const LFA = jar({ schemaVersion: 1, id: 'legacy-fabric-api', name: 'Legacy Fabric API', version: '1.13.5', depends: { fabricloader: '>=0.15.11' } });
const FAPI = jar({ schemaVersion: 1, id: 'fabric-api', name: 'Fabric API', version: '0.141.7+1.21.11', depends: { minecraft: '>=1.21.11- <1.21.12-' } });
const sha = (b) => crypto.createHash('sha256').update(b).digest('hex');
function bundled() {   // resources/bundled-mods come nel pacchetto: jar Astral + API + manifest
  const d = tmp();
  fs.writeFileSync(path.join(d, 'astral-hud-0.7.1-mc1.8.9.jar'), jar(ASTRAL189));
  fs.writeFileSync(path.join(d, 'astral-hud-0.7.1-mc1.21.11.jar'), jar(ASTRAL121));
  fs.writeFileSync(path.join(d, 'legacy-fabric-api-1.13.5.jar'), LFA);
  fs.writeFileSync(path.join(d, 'fabric-api-0.141.7+1.21.11.jar'), FAPI);
  fs.writeFileSync(path.join(d, 'astral-apis.json'), JSON.stringify({ files: [
    { mcVersion: '1.8.9', id: 'legacy-fabric-api', file: 'legacy-fabric-api-1.13.5.jar', version: '1.13.5', sha256: sha(LFA) },
    { mcVersion: '1.21.11', id: 'fabric-api', file: 'fabric-api-0.141.7+1.21.11.jar', version: '0.141.7+1.21.11', sha256: sha(FAPI) }] }));
  return d;
}
const noNet = async () => { throw new Error('fetch failed'); };
(async () => {
  // ---- real manifest shipped with the launcher ----
  const real = JSON.parse(fs.readFileSync(path.join(__dirname, '..', 'src', 'lib', 'astral-apis.json'), 'utf8')).files;
  assert.deepStrictEqual(real.map((f) => `${f.mcVersion}:${f.id}`).sort(), ['1.21.11:fabric-api', '1.8.9:legacy-fabric-api', '26.4:fabric-api']);
  assert.ok(real.every((f) => /^[0-9a-f]{64}$/.test(f.sha256) && /^https:\/\/cdn\.modrinth\.com\/data\/(9CJED7xi|P7dR8mSH)\//.test(f.url)));
  assert.strictEqual(real.find((f) => f.id === 'legacy-fabric-api').project, '9CJED7xi'); ok('manifest: legacy-fabric-api (1.8.9) + fabric-api (1.21.11, 26.4) with sha256 from the Modrinth CDN');

  // ---- 1) offline (alt) account on 1.8.9: the no-internet path used to copy only the Astral jar ----
  const B = bundled();
  { const { syncLocalAstral } = require('../src/lib/mods');
    const gd = tmp();
    assert.strictEqual(syncLocalAstral({ gameDir: gd, mcVersion: '1.8.9', enabled: { 'astral-hud': true }, bundledDir: [B] }), 'astral-hud-0.7.1-mc1.8.9.jar');
    const md = path.join(gd, 'mods');
    assert.deepStrictEqual(D.missingDeps(md).map((m) => m.dep), ['legacy-fabric-api']); ok('reproduced: offline profile on 1.8.9 -> mods/ has Astral only, legacy-fabric-api missing');
    const r = await D.ensureDeps({ modsDir: md, mcVersion: '1.8.9', bundledDirs: [B], online: false, only: D.isAstral });
    assert.deepStrictEqual(r.installed.map((x) => `${x.dep}:${x.source}`), ['legacy-fabric-api:bundled']);
    assert.deepStrictEqual(r.missing, []);
    assert.deepStrictEqual(fs.readdirSync(md).sort(), ['astral-hud-0.7.1-mc1.8.9.jar', 'legacy-fabric-api-1.13.5.jar']); ok('offline account on 1.8.9 gets legacy-fabric-api (bundled copy, sha256 checked)');
    const again = await D.ensureDeps({ modsDir: md, mcVersion: '1.8.9', bundledDirs: [B], online: false });
    assert.deepStrictEqual(again.installed, []); ok('second launch: nothing to do (no duplicate API jar)');
  }
  // ---- 2) no internet / Modrinth down: bundled jar is used; online success uses Modrinth ----
  { const md = path.join(tmp(), 'mods'); fs.mkdirSync(md);
    fs.writeFileSync(path.join(md, 'astral-hud-0.7.1-mc1.21.11.jar'), jar(ASTRAL121));
    const r = await D.ensureDeps({ modsDir: md, mcVersion: '1.21.11', bundledDirs: [B], online: true, resolve: noNet });
    assert.deepStrictEqual(r.installed.map((x) => `${x.dep}:${x.file}:${x.source}`), ['fabric-api:fabric-api-0.141.7+1.21.11.jar:bundled']); ok('Modrinth unreachable -> bundled Fabric API 1.21.11 copied');
  }
  { const md = path.join(tmp(), 'mods'); fs.mkdirSync(md);
    fs.writeFileSync(path.join(md, 'astral-hud-0.7.1-mc1.8.9.jar'), jar(ASTRAL189));
    const calls = [];
    const resolve = async (dep, mc, dir) => { calls.push(`${dep}@${mc}`); fs.writeFileSync(path.join(dir, 'legacy-fabric-api-1.13.5.jar'), LFA); return { file: 'legacy-fabric-api-1.13.5.jar' }; };
    const r = await D.ensureDeps({ modsDir: md, mcVersion: '1.8.9', bundledDirs: [B], online: true, resolve });
    assert.deepStrictEqual(calls, ['legacy-fabric-api@1.8.9']); assert.strictEqual(r.installed[0].source, 'modrinth'); ok('online -> downloaded from Modrinth first');
    const md2 = path.join(tmp(), 'mods'); fs.mkdirSync(md2); fs.writeFileSync(path.join(md2, 'astral-hud-0.7.1-mc1.8.9.jar'), jar(ASTRAL189));
    const wrong = async (dep, mc, dir) => { fs.writeFileSync(path.join(dir, 'other.jar'), jar({ id: 'something-else', version: '1' })); return { file: 'other.jar' }; };
    const r2 = await D.ensureDeps({ modsDir: md2, mcVersion: '1.8.9', bundledDirs: [B], online: true, resolve: wrong });
    assert.ok(!fs.existsSync(path.join(md2, 'other.jar')) && r2.installed[0].source === 'bundled'); ok('a download that does not provide the dependency is removed, bundled copy used');
  }
  // ---- bundled jar tampered / absent -> clear error, not a Fabric crash ----
  { const bad = bundled(); fs.writeFileSync(path.join(bad, 'legacy-fabric-api-1.13.5.jar'), jar({ id: 'legacy-fabric-api', version: '0.0.1-evil' }));
    const md = path.join(tmp(), 'mods'); fs.mkdirSync(md); fs.writeFileSync(path.join(md, 'astral-hud-0.7.1-mc1.8.9.jar'), jar(ASTRAL189));
    const r = await D.ensureDeps({ modsDir: md, mcVersion: '1.8.9', bundledDirs: [bad], online: false });
    assert.deepStrictEqual(r.missing.map((m) => m.dep), ['legacy-fabric-api']); assert.ok(D.isAstral(r.missing[0].for)); ok('bundled jar with wrong sha256 refused -> still missing (launcher shows astral_deps_missing)');
  }
  // ---- 3) compat: the pre-launch check sees Astral's missing dep; auto-fix installs any missing hard dep ----
  { const md = path.join(tmp(), 'mods'); fs.mkdirSync(md);
    fs.writeFileSync(path.join(md, 'astral-hud-0.7.1-mc1.8.9.jar'), jar(ASTRAL189));
    const env = { minecraft: '1.8.9', java: 8, fabricloader: '0.20.1' };
    const r = c.analyze(c.scan(md), env);
    assert.deepStrictEqual(c.astralMissing(r.issues).map((m) => m.dep), ['legacy-fabric-api']);
    assert.ok(!r.groups.some((g) => g.kind === 'missing')); ok('compat: Astral jar no longer skipped for missing deps (reported via astralMissing, never "disable Astral")');
    fs.writeFileSync(path.join(md, 'tweak.jar'), jar({ id: 'tweak', name: 'Tweak', version: '1.0', depends: { 'legacy-fabric-api': '*', ksyxis: '*' } }));
    const KSY = jar({ id: 'ksyxis', name: 'Ksyxis', version: '1.3' });
    const resolve = async (dep, mc, dir) => { if (dep !== 'ksyxis') throw new Error('HTTP 404'); fs.writeFileSync(path.join(dir, 'ksyxis-1.3.jar'), KSY); return { file: 'ksyxis-1.3.jar' }; };
    const fix = await D.ensureDeps({ modsDir: md, mcVersion: '1.8.9', bundledDirs: [B], online: true, resolve });   // auto-fix on: all mods
    assert.deepStrictEqual(fix.installed.map((x) => `${x.dep}:${x.source}`).sort(), ['ksyxis:modrinth', 'legacy-fabric-api:bundled']);
    const after = c.analyze(c.scan(md), env);
    assert.deepStrictEqual(after.issues.filter((i) => i.type === 'missing'), []); assert.deepStrictEqual(c.astralMissing(after.issues), []); ok('compat auto-fix: missing deps installed (Modrinth + bundled), check is clean before launch');
    const md3 = path.join(tmp(), 'mods'); fs.mkdirSync(md3); fs.writeFileSync(path.join(md3, 'tweak.jar'), jar({ id: 'tweak', version: '1', depends: { ksyxis: '*' } }));
    const off = await D.ensureDeps({ modsDir: md3, mcVersion: '1.8.9', bundledDirs: [B], online: true, resolve, only: D.isAstral });
    assert.deepStrictEqual(off.installed, []); ok('auto-fix off: only Astral HUD deps are guaranteed, other mods untouched');
  }
  // ---- syncMods: a failed download no longer deletes the API jar already in mods/ ----
  { const src = fs.readFileSync(path.join(__dirname, '..', 'src', 'lib', 'mods.js'), 'utf8');
    assert.ok(/if \(fs\.existsSync\(path\.join\(modsDir, file\.filename\)\)\) keep\.add\(file\.filename\);/.test(src)); ok('syncMods: failed download keeps the existing copy');
    const main = fs.readFileSync(path.join(__dirname, '..', 'main.js'), 'utf8');
    const launch = main.slice(main.indexOf('async function launchGame('), main.indexOf("progress('game', 0);"));
    const iDeps = launch.indexOf('AstralDeps.ensureDeps('); const iCompat = launch.indexOf('CompatCheck.run(');
    assert.ok(iDeps > launch.indexOf('syncLocalAstral(') && iDeps > launch.indexOf('await syncMods(') && iDeps < iCompat); ok('launch: deps ensured after both mod paths (online + offline) and before the compat check');
    assert.ok(/online: !!network/.test(launch) && !/offlineAccount[^\n]*ensureDeps/.test(launch)); ok('launch: independent of account type');
    assert.ok((launch.match(/error: 'astral_deps_missing'/g) || []).length === 2); ok('launch: still missing -> astral_deps_missing instead of a Fabric crash');
    const sh = fs.readFileSync(path.join(__dirname, '..', '..', 'make-release.sh'), 'utf8');
    assert.ok(/astral-apis\.json/.test(sh) && /bundled-apis/.test(sh)); ok('make-release.sh copies the API jars + manifest into bundled-mods');
  }
  console.log('deps tests passed');
})().catch((e) => { console.error(e); process.exit(1); });
