// node src1/test/polyfrost.test.js  - v1.5 urgent fix: OneConfig / Polyfrost / OneClient never installed, removed at launch
const assert = require('assert'); const fs = require('fs'); const os = require('os'); const path = require('path');
const AdmZip = require('adm-zip');
const pf = require('../src/lib/polyfrost');
const bundles = require('../src/lib/bundles');
const res = (code, body) => ({ ok: code === 200, status: code, json: async () => body });

(async () => {
  // 1) shipped pack data + sanitized catalog: zero Polyfrost/OneConfig entries on every version (incl. 1.8.9, 1.21.11, 26.4)
  const raw = JSON.parse(fs.readFileSync(path.join(__dirname, '..', 'src', 'lib', 'astral-bundles.json'), 'utf8'));
  for (const v of ['1.8.9', '1.21.11', '26.4']) assert.ok(raw.versions[v], `pack data for ${v}`);
  for (const [v, x] of Object.entries(raw.versions)) for (const a of x.bundles) {
    assert.ok(!/oneclient|polyfrost|oneconfig/i.test(a.name), `pack name ${a.name}`);
    for (const f of a.files) {
      assert.notStrictEqual(f.project, pf.ONECONFIG_ID, `${v}: OneConfig in data`);
      assert.ok(!pf.BLOCKED_IDS.has(f.project) && !pf.isBlockedBundleFile(f), `${v}: ${f.path}`);
    }
  }
  assert.ok(!fs.existsSync(path.join(__dirname, '..', 'src', 'lib', 'oneclient-bundles.json')));
  console.log('ok  pack data: no OneConfig/Polyfrost file or OneClient name on any version');

  // 2) even if the data were regenerated with Polyfrost entries, sanitize() drops them and their dependents
  const dirty = { fetchedAt: 'x', versions: { '1.21.11': { loader: 'fabric', bundles: [{ id: 1, name: 'OneClient 1.21.11 Fabric [HUD]', category: 'HUD', files: [
    { project: 'AibBIVmj', path: 'mods/OneConfig-1.21.11.jar', url: 'https://cdn.modrinth.com/data/AibBIVmj/x.jar' },
    { project: 'S1v2ASLQ', path: 'mods/freelook-oneconfig.jar', url: 'https://cdn.modrinth.com/data/S1v2ASLQ/x.jar' },   // requires OneConfig
    { path: 'mods/autotext-0.1.2.jar', url: 'https://github.com/Polyfrost/AutoText/releases/download/0.1.2/autotext.jar' },
    { project: 'NNAgCjsB', path: 'mods/entityculling.jar', url: 'https://cdn.modrinth.com/data/NNAgCjsB/x.jar' }] },
  { id: 2, name: 'OneClient [OneConfig]', category: 'Polyfrost', files: [{ project: 'AibBIVmj', path: 'mods/OneConfig.jar' }] }] } } };
  dirty.versions['1.21.11'].bundles[0].files.push({ id: 'betterhurtcam', project: 'DQKdq5re', path: 'mods/BetterHurtCam-1.15.3+mc1.8.9-ornithe.jar', url: 'https://cdn.modrinth.com/data/DQKdq5re/versions/LkOyvGps/BetterHurtCam-1.15.3%2Bmc1.8.9-ornithe.jar', sha1: '54784110a28d29189e03514a8558e628800621b3' });   // fabric.mod.json requires oneconfig
  const clean = bundles.sanitize(dirty);
  assert.deepStrictEqual(clean.versions['1.21.11'].bundles.map((b) => [b.name, b.files.map((f) => f.project)]), [['Astral HUD', ['NNAgCjsB']]]);
  console.log('ok  sanitize: OneConfig, OneConfig dependents and Polyfrost GitHub jars dropped, empty packs removed, renamed "Astral <cat>"');

  // 3) install plan never contains them (also from an old cached catalog)
  const cat = { bundles: [{ key: 'HUD', files: [
    { pkg: 'AibBIVmj', project: 'AibBIVmj', enabled: true, hidden: true, folder: 'mods', file: { filename: 'OneConfig.jar', url: 'https://cdn.modrinth.com/data/AibBIVmj/x.jar', sha1: 'a' } },
    { pkg: 'NNAgCjsB', project: 'NNAgCjsB', enabled: true, hidden: false, folder: 'mods', file: { filename: 'entityculling.jar', url: 'https://cdn.modrinth.com/x.jar', sha1: 'b' } }] }] };
  const plan = bundles.installPlan(cat, ['HUD|NNAgCjsB']);
  assert.deepStrictEqual(plan.exact.map((f) => f.project), ['NNAgCjsB']);
  console.log('ok  installPlan: hidden OneConfig library from a stale cache is not installed');

  // 4) Modrinth/CurseForge/browser/FPS Boost filters
  const mr = require('../src/lib/modrinth');
  assert.ok(mr.isBlockedProject({ id: 'AibBIVmj', slug: 'oneconfig', title: 'OneConfig' }));
  assert.ok(mr.isBlockedProject({ project_id: 'KRkUREPv', slug: 'polyzoom', title: 'PolyZoom' }));
  assert.ok(mr.isBlockedProject({ slug: 'some-mod', title: 'Some mod', author: 'Polyfrost' }));
  assert.ok(mr.isBlockedProject({ slug: 'x', title: 'X', organization: pf.POLYFROST_ORG }));
  assert.ok(!mr.isBlockedProject({ slug: 'sodium', title: 'Sodium', author: 'jellysquid3' }));
  assert.ok(pf.requiresBlocked({ dependencies: [{ dependency_type: 'required', project_id: 'AibBIVmj' }] }));
  assert.ok(!pf.requiresBlocked({ dependencies: [{ dependency_type: 'optional', project_id: 'AibBIVmj' }] }));
  global.fetch = async (u) => {
    u = String(u);
    if (u.includes('/search')) return res(200, { hits: [{ project_id: 'AibBIVmj', slug: 'oneconfig', title: 'OneConfig', author: 'Polyfrost', project_type: 'mod' },
      { project_id: 'zzzzzzzz', slug: 'fine-mod', title: 'Fine', author: 'someone', project_type: 'mod' }], total_hits: 2 });
    if (u.endsWith('/project/needsoc')) return res(200, { id: 'needsoc', slug: 'needs-oc', title: 'Needs OC', description: '' });
    if (u.includes('/project/needsoc/version')) return res(200, [{ id: 'v1', project_id: 'needsoc', version_type: 'release', files: [{ primary: true, filename: 'n.jar', url: 'https://cdn.modrinth.com/n.jar', hashes: { sha1: 'a' } }], dependencies: [{ dependency_type: 'required', project_id: 'AibBIVmj' }] }]);
    return res(404, {});
  };
  for (const v of ['1.8.9', '1.21.11', '26.4']) {
    const r = await mr.search({ query: '', mcVersion: v });
    assert.deepStrictEqual(r.hits.map((h) => h.slug), ['fine-mod'], `search ${v}`);
    await assert.rejects(() => mr.plan({ projectId: 'needsoc', mcVersion: v }), /blocked_polyfrost/);
  }
  console.log('ok  mod browser: OneConfig hidden from search and mods requiring it refused on 1.8.9 / 1.21.11 / 26.4');
  const perf = require('../src/lib/perfmods').parse({ '26.4': [{ name: 'OneConfig', modrinthId: 'AibBIVmj', loader: 'fabric' }, { name: 'Sodium', modrinthId: 'AANobbMI', loader: 'fabric' }] });
  assert.deepStrictEqual(perf['26.4'].map((m) => m.modrinthId), ['AANobbMI']);
  console.log('ok  FPS Boost list: OneConfig entry ignored');

  // 5) launch-time dependency resolution: OneConfig (and anything requiring it) never downloaded
  const { resolveWithDeps } = require('../src/lib/mods');
  global.fetch = async (u) => {
    u = String(u);
    const ver = (pid, deps = []) => [{ id: 'v' + pid, project_id: pid, name: pid, version_type: 'release', game_versions: ['1.21.11'],
      files: [{ primary: true, filename: `${pid}.jar`, url: `https://cdn.modrinth.com/${pid}.jar`, hashes: { sha1: 'a', sha512: 'b' } }], dependencies: deps }];
    if (u.includes('/project/goodmod0/version')) return res(200, ver('goodmod0'));
    if (u.includes('/project/usesoc00/version')) return res(200, ver('usesoc00', [{ dependency_type: 'required', project_id: 'AibBIVmj' }]));
    if (u.includes('/project/AibBIVmj/version')) return res(200, ver('AibBIVmj'));
    return res(404, {});
  };
  const files = await resolveWithDeps(['goodmod0', 'usesoc00', 'AibBIVmj'], '1.21.11');
  assert.deepStrictEqual(files.map((f) => f.filename), ['goodmod0.jar']);
  console.log('ok  resolveWithDeps: OneConfig and its dependents dropped at launch');

  // 6) quarantine at launch: Polyfrost jars moved to backup, user mods untouched
  const game = fs.mkdtempSync(path.join(os.tmpdir(), 'astral-pf-'));
  const mods = path.join(game, 'mods'); fs.mkdirSync(mods);
  const jar = (name, fmj) => { const z = new AdmZip(); if (fmj) z.addFile('fabric.mod.json', Buffer.from(JSON.stringify(fmj))); z.writeZip(path.join(mods, name)); };
  jar('OneConfig-1.21.11-fabric-1.11.3.jar', { id: 'oneconfig', name: 'OneConfig', authors: ['Polyfrost'] });
  jar('zoomer.jar', { id: 'polyzoom', name: 'PolyZoom', authors: [{ name: 'Polyfrost' }] });
  jar('my-freelook.jar', { id: 'freelook', name: 'Freelook', authors: ['someone'], depends: { oneconfig: '*', minecraft: '*' } });
  jar('sodium-0.8.15.jar', { id: 'sodium', name: 'Sodium', authors: ['jellysquid3'], depends: { minecraft: '*' } });
  jar('user-own-mod.jar', { id: 'usermod', name: 'My mod', authors: ['me'] });
  jar('astral-hud-0.5.0-mc26.4.jar', { id: 'astralclient', name: 'Astral HUD', authors: ['Astral Client Team'], depends: { fabricloader: '*' } });
  fs.writeFileSync(path.join(mods, 'notes.txt'), 'keep');
  const moved = pf.quarantine(game).sort();
  assert.deepStrictEqual(moved, ['OneConfig-1.21.11-fabric-1.11.3.jar', 'my-freelook.jar', 'zoomer.jar']);
  assert.deepStrictEqual(fs.readdirSync(mods).sort(), ['astral-hud-0.5.0-mc26.4.jar', 'notes.txt', 'sodium-0.8.15.jar', 'user-own-mod.jar']);
  assert.deepStrictEqual(fs.readdirSync(path.join(game, 'mods-disabled-polyfrost')).sort(), moved);
  assert.deepStrictEqual(pf.quarantine(game), [], 'idempotent');
  assert.deepStrictEqual(pf.quarantine(path.join(game, 'missing')), [], 'no mods folder is fine');
  console.log('ok  quarantine: OneConfig, Polyfrost and OneConfig-dependent jars moved to mods-disabled-polyfrost/, user mods + Astral HUD kept');
})().catch((e) => { console.error(e); process.exit(1); });
