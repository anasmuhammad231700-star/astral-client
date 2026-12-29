// node test/compat.test.js - v1.6 pre-launch mod compatibility check, with the REAL fabric.mod.json of the mods from the
// user's 1.21.11 crash (fixtures extracted from the Modrinth jars, incl. nested META-INF/jars). Jars are rebuilt with adm-zip.
const assert = require('assert'); const fs = require('fs'); const os = require('os'); const path = require('path');
const AdmZip = require('adm-zip');
const c = require('../src/lib/compat');
const ok = (m) => console.log('ok  ' + m);
const FX = path.join(__dirname, 'fixtures', 'compat');
const fx = (id) => JSON.parse(fs.readFileSync(path.join(FX, `${id}.json`), 'utf8'));
function jarOf(tree) {
  const z = new AdmZip();
  const fmj = { ...tree['fabric.mod.json'] };
  if (tree.nested && tree.nested.length) fmj.jars = tree.nested.map((n) => ({ file: n.path }));
  z.addFile('fabric.mod.json', Buffer.from(JSON.stringify(fmj)));
  for (const n of tree.nested || []) z.addFile(n.path, jarOf(n));
  return z.toBuffer();
}
function instance(ids, extra = {}) {
  const gd = fs.mkdtempSync(path.join(os.tmpdir(), 'astral-compat-'));
  fs.mkdirSync(path.join(gd, 'mods'));
  for (const id of ids) { const f = fx(id); fs.writeFileSync(path.join(gd, 'mods', f.file), jarOf(f)); }
  for (const [name, buf] of Object.entries(extra)) fs.writeFileSync(path.join(gd, 'mods', name), buf);
  return gd;
}
const F = Object.fromEntries(['sodium', 'vulkanmod', 'resourcify', 'cwb', 'gnetum', 'c2me', 'macos_input_fixes_helper', 'fabric-api', 'fabric-language-kotlin'].map((id) => [id, fx(id).file]));

// ---- versioni (regole Fabric) ----
assert.ok(c.satisfies('1.21.11', '>=1.21.11 <=1.21.11') && c.satisfies('1.21.11', '=1.21.11') && c.satisfies('1.21.11', '1.21.11') && !c.satisfies('1.21.11', '>=26.1'));
assert.ok(c.satisfies('1.21.11', '<26.1') && c.satisfies('1.21.11', '>=1.21.5-beta.1') && !c.satisfies('1.21.5-beta.1', '>=1.21.5') && c.satisfies('26.4', '>=1.21.11 <27'));
assert.ok(c.satisfies('1.21.11', '1.21.x') && !c.satisfies('1.20.4', '1.21.x') && c.satisfies('0.8.15+mc1.21.11', '>=0.8.0') && !c.satisfies('0.8.15+mc1.21.11', '<0.8.0'));
assert.ok(c.satisfies('1.21.11', ['1.20.1', '1.21.11']) && c.satisfies('0.4.2', '~0.4.1') && !c.satisfies('0.5.0', '~0.4.1') && c.satisfies('1.9.0', '^1.2') && !c.satisfies('2.0.0', '^1.2'));
assert.ok(c.satisfies('21', '>=21') && !c.satisfies('21', '>=25') && c.satisfies('25', '>=25') && c.satisfies('1.10.8', '>1.10.7') && !c.satisfies('1.10.7', '>1.10.7'));
assert.strictEqual(c.cmpVer('1.17+26.3', '1.17+1.21.11'), 0); assert.ok(c.cmpVer('1.0.0-rc.1', '1.0.0') < 0 && c.cmpVer('1.0.0-alpha.10', '1.0.0-alpha.9') > 0); ok('Fabric semver + version ranges (AND, OR, ~, ^, x, prerelease, build metadata ignored)');

// ---- il crash reale dell'utente su 1.21.11 (Java 21, renderer Sodium) ----
const all = ['sodium', 'vulkanmod', 'resourcify', 'cwb', 'gnetum', 'c2me', 'macos_input_fixes_helper', 'fabric-api', 'fabric-language-kotlin'];
const gd = instance(all);
const jars = c.scan(path.join(gd, 'mods'));
assert.strictEqual(jars.length, 9); assert.ok(jars.every((j) => j.mod)); ok('scan: 9 real jars read, nested META-INF/jars included');
const env = { minecraft: '1.21.11', java: 21, fabricloader: '0.20.1', renderer: 'sodium' };
const r = c.analyze(jars, env);
const pairs = r.issues.filter((i) => i.type === 'conflict').map((i) => [i.aId, i.bId].sort().join('+') + ':' + i.source).sort();
assert.deepStrictEqual(pairs, ['cwb+vulkanmod:known', 'gnetum+vulkanmod:known', 'resourcify+vulkanmod:declared', 'sodium+vulkanmod:declared']); ok('(a) breaks: Sodium/VulkanMod + Resourcify/VulkanMod (declared), VulkanMod + Cubes Without Borders / Gnetum (known list)');
const mc = r.issues.find((i) => i.type === 'mc');
assert.strictEqual(mc.file, F.macos_input_fixes_helper); assert.strictEqual(mc.nested.version, '1.17+26.3'); assert.strictEqual(mc.range, '>=26.1'); assert.strictEqual(mc.have, '1.21.11'); ok('(b) wrong Minecraft: MacOS Input Fixes 1.17+26.3 (needs >=26.1) on 1.21.11, found inside the nested jars');
const jv = r.issues.find((i) => i.type === 'java');
assert.strictEqual(jv.file, F.c2me); assert.strictEqual(jv.nested.id, 'c2me-opts-natives-math'); assert.strictEqual(jv.range, '>=25'); assert.strictEqual(jv.have, '21'); ok('(c) Java too old: C2ME c2me-opts-natives-math needs Java >=25, 1.21.11 runs Java 21');
assert.ok(!r.issues.some((i) => i.type === 'missing')); ok('(d) no false "missing dependency" (fabric-api / kotlin / nested Fabric API modules provided)');
assert.strictEqual(r.issues.length, 6); ok('exactly the 6 problems of the crash list, nothing else');

// gruppi del dialogo (renderer Sodium)
const g = Object.fromEntries(r.groups.map((x) => [x.id, x]));
assert.deepStrictEqual(Object.keys(g).sort(), ['java', 'mc', 'renderer']);
assert.strictEqual(g.renderer.kind, 'renderer-sodium'); assert.ok(g.renderer.sodium);
assert.deepStrictEqual(g.renderer.items.map((i) => i.id).sort(), ['cwb', 'gnetum', 'resourcify', 'sodium']);
const rec = g.renderer.choices.find((x) => x.recommended); assert.strictEqual(rec.id, 'keep-others'); assert.deepStrictEqual(rec.disable, [F.vulkanmod]); ok('dialog: "Sodium e VulkanMod" group, Sodium recommended (VulkanMod disabled)');
assert.strictEqual(g.java.javaMajor, 25); assert.strictEqual(g.java.choices.find((x) => x.recommended).id, 'use-java'); ok('dialog: Java group recommends the launcher-managed Java 25');
const auto = c.autoResolve(jars, env);
assert.deepStrictEqual(auto.disable.sort(), [F.vulkanmod, F.macos_input_fixes_helper].sort()); assert.strictEqual(auto.javaMajor, 25); assert.strictEqual(auto.renderer, 'sodium'); assert.deepStrictEqual(auto.remaining, []); ok('"Risolvi automaticamente": disable VulkanMod + MacOS Input Fixes, Java 25, nothing left');
const manual = c.planFrom(r.groups, { renderer: 'keep-vulkanmod', java: 'disable' });
assert.deepStrictEqual(manual.disable.sort(), [F.sodium, F.resourcify, F.cwb, F.gnetum, F.c2me, F.macos_input_fixes_helper].sort()); assert.strictEqual(manual.javaMajor, null); ok('manual choices: keep VulkanMod + disable C2ME');

// ---- renderer VulkanMod scelto dall'utente: non consigliare Sodium, elencare cosa va disattivato ----
const rv = c.analyze(jars, { ...env, renderer: 'vulkanmod' });
const gv = rv.groups.find((x) => x.id === 'renderer');
assert.strictEqual(gv.kind, 'renderer-vulkan'); const recv = gv.choices.find((x) => x.recommended);
assert.strictEqual(recv.id, 'keep-vulkanmod'); assert.deepStrictEqual(recv.disable.sort(), [F.sodium, F.resourcify, F.cwb, F.gnetum].sort()); ok('VulkanMod renderer: keep VulkanMod, disable Sodium, Resourcify, Cubes Without Borders, Gnetum');
assert.deepStrictEqual(c.autoResolve(jars, { ...env, renderer: 'vulkanmod' }).remaining, []); ok('VulkanMod renderer: auto-resolve leaves no problem');
// con Java 25 già in uso il problema C2ME sparisce
assert.ok(!c.analyze(jars, { ...env, java: 25 }).issues.some((i) => i.type === 'java')); ok('Java 25 in use: C2ME accepted');
// su 26.4 la variante 26.3 di MacOS Input Fixes è quella giusta (e la 1.21.11 non serve)
assert.ok(!c.analyze(c.scan(path.join(instance(['macos_input_fixes_helper']), 'mods')), { minecraft: '26.4', java: 25 }).issues.length); ok('26.4: MacOS Input Fixes accepted');

// ---- dipendenze mancanti, doppioni, jar rotto ----
const gd2 = instance(['resourcify', 'gnetum'], { 'broken.jar': Buffer.from('not a zip') });
const r2 = c.analyze(c.scan(path.join(gd2, 'mods')), env);
assert.deepStrictEqual(r2.issues.filter((i) => i.type === 'missing').map((i) => `${i.id}->${i.dep}`).sort(), ['gnetum->fabric-api', 'resourcify->fabric-language-kotlin']);
assert.ok(r2.issues.some((i) => i.type === 'corrupt' && i.file === 'broken.jar')); ok('missing dependencies (fabric-api, fabric-language-kotlin) and corrupt jar detected');
const old = fx('gnetum'); old['fabric.mod.json'] = { ...old['fabric.mod.json'], version: '4.6.0+1.21.11-fabric' };
const r3 = c.analyze(c.scan(path.join(instance(['gnetum', 'fabric-api'], { 'Gnetum-4.6.0.jar': jarOf(old) }), 'mods')), env);
assert.deepStrictEqual(r3.issues.map((i) => [i.type, i.file]), [['duplicate', 'Gnetum-4.6.0.jar']]); ok('duplicate: older copy flagged, newest kept');

// ---- spostamento in mods-disabled-conflicts (mai cancellare) e ripristino ----
const moved = c.disableMods(gd, auto.disable.map((f) => ({ file: f, reason: 'conflict' })), { mcVersion: '1.21.11' });
assert.strictEqual(moved.length, 2); assert.ok(fs.existsSync(path.join(gd, 'mods-disabled-conflicts', F.vulkanmod)) && !fs.existsSync(path.join(gd, 'mods', F.vulkanmod)));
assert.deepStrictEqual([...c.blockedFiles(gd)].sort(), auto.disable.sort()); ok('disable = MOVE to mods-disabled-conflicts/ + manifest (blocked from re-download)');
assert.deepStrictEqual(c.analyze(c.scan(path.join(gd, 'mods')), { ...env, java: 25 }).issues, []); ok('after the fix + Java 25 the instance is clean');
c.restoreMods(gd, [F.vulkanmod]);
assert.ok(fs.existsSync(path.join(gd, 'mods', F.vulkanmod)) && !c.blockedFiles(gd).has(F.vulkanmod)); ok('Ripristina: jar moved back, unblocked');

// ---- output di Fabric "Incompatible mods found!" ----
const log = `[main/ERROR]: Incompatible mods found!
net.fabricmc.loader.impl.FormattedException: Some of your mods are incompatible with the game or each other!
A potential solution has been determined, this may resolve your problem:
\t - Remove mod 'VulkanMod' (vulkanmod) 0.6.8+1.21.11.
More details:
\t - Mod 'Sodium' (sodium) 0.8.15+mc1.21.11 is incompatible with any version of mod 'VulkanMod' (vulkanmod), but a matching version is present: 0.6.8+1.21.11!
\t - Mod 'Resourcify' (resourcify) 1.8.8 is incompatible with any version of mod 'VulkanMod' (vulkanmod), but a matching version is present: 0.6.8+1.21.11!
\t - Mod 'MacOS Input Fixes' (macos_input_fixes) 1.17+26.3 requires version 26.1 or later of minecraft, but only the wrong version is present: 1.21.11!
\t - Mod 'C2ME Natives Math Optimizations' (c2me-opts-natives-math) 0.4.0-alpha.0.28+1.21.11 requires version 25 or later of java, but only the wrong version is present: 21!
\t - Mod 'Gnetum' (gnetum) 4.7.0+1.21.11-fabric requires any version of fabric-api, which is missing!`;
const parsed = c.parseFabricError(log);
assert.deepStrictEqual(parsed.map((p) => p.type), ['conflict', 'conflict', 'mc', 'java', 'missing']);
const fromLog = c.issuesFromFabric(parsed, jars, env);
assert.deepStrictEqual(fromLog.groups.map((x) => x.id).sort(), ['java', 'mc', 'missing', 'renderer']);
assert.strictEqual(fromLog.groups.find((x) => x.id === 'mc').items[0].file, F.macos_input_fixes_helper); assert.strictEqual(fromLog.groups.find((x) => x.id === 'java').items[0].file, F.c2me); ok('Fabric FormattedException parsed into the same dialog groups (ids mapped to jar files, nested ids too)');
assert.strictEqual(c.parseFabricError('[main/INFO]: Loading 40 mods'), null); ok('normal log: no false positive');

// ---- installazione dal browser: blocca una mod che "rompe" una installata ----
const cand = c.checkCandidate(fx('vulkanmod'), c.scan(path.join(instance(['sodium', 'resourcify', 'fabric-api', 'fabric-language-kotlin']), 'mods')), env);
assert.deepStrictEqual(cand.conflicts.map((x) => x.id).sort(), ['resourcify', 'sodium']); ok('browser: installing VulkanMod next to Sodium/Resourcify is flagged before download');
const cand2 = c.checkCandidate(fx('c2me'), [], env); assert.strictEqual(cand2.java.range, '>=25'); ok('browser: Java requirement of a candidate checked');
