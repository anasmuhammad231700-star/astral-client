// node src1/test/modsources.test.js  - mod browser: source switching Modrinth <-> CurseForge (network mocked)
const assert = require('assert');
const ms = require('../src/lib/modsources');
const res = (code, body) => ({ ok: code >= 200 && code < 300, status: code, json: async () => body });

(async () => {
  // 1) pure helpers
  assert.strictEqual(ms.normalizeSource('curseforge'), 'curseforge');
  for (const x of ['modrinth', undefined, '', 'evil', null]) assert.strictEqual(ms.normalizeSource(x), 'modrinth');
  assert.strictEqual(ms.sourceOf({ projectId: 'cf:238222' }), 'curseforge');
  assert.strictEqual(ms.sourceOf({ projectId: 'AANobbMI' }), 'modrinth');
  assert.strictEqual(ms.sourceOf({ projectId: 'x', source: 'curseforge' }), 'curseforge');
  console.log('ok  normalizeSource / sourceOf');

  // 2) launch split: Modrinth = roots (re-resolved per version), CurseForge = pinned files only for their version
  const extra = [
    { projectId: 'AANobbMI', slug: 'sodium', title: 'Sodium', filename: 'sodium.jar', source: 'modrinth' },
    { projectId: 'P7dR8mSH', slug: 'fabric-api', title: 'Fabric API', filename: '', dependency: true },
    { projectId: 'cf:1', source: 'curseforge', filename: 'a.jar', url: 'https://edge.forgecdn.net/a.jar', sha1: 'a'.repeat(40), mcVersion: '1.21.11', slug: 'a', title: 'A' },
    { projectId: 'cf:2', source: 'curseforge', filename: 'b.jar', url: 'https://edge.forgecdn.net/b.jar', sha1: 'b'.repeat(40), mcVersion: '26.4', slug: 'b', title: 'B' },
    { projectId: 'XRAY0001', slug: 'xray-ultimate', title: 'Xray', source: 'modrinth' }
  ];
  const isBlocked = require('../src/lib/modrinth').isBlocked;
  let sp = ms.splitForLaunch(extra, '1.21.11', isBlocked);
  assert.deepStrictEqual(sp.modrinthRoots, ['AANobbMI', 'P7dR8mSH']);
  assert.deepStrictEqual(sp.cfFiles.map((f) => f.filename), ['a.jar']);
  sp = ms.splitForLaunch(extra, '26.4', isBlocked);
  assert.deepStrictEqual(sp.cfFiles.map((f) => f.filename), ['b.jar']);
  assert.deepStrictEqual(ms.splitForLaunch(extra, '1.8.9', isBlocked).cfFiles, []);
  console.log('ok  splitForLaunch: per-version CurseForge pins, cheat mods dropped');

  // 3) merge after install: provided libraries kept as Modrinth deps, update replaces record, stale file reported
  const items = [
    { projectId: 'cf:1', cfId: 1, slug: 'a', title: 'A', filename: 'a-2.jar', url: 'https://edge.forgecdn.net/a-2.jar', sha1: 'c'.repeat(40), fileId: 9, source: 'curseforge', dependency: false },
    { projectId: 'P7dR8mSH', slug: 'fabric-api', title: 'Fabric API', source: 'modrinth', dependency: true, provided: true, filename: '' }
  ];
  const merged = ms.mergeExtra(extra.slice(0, 3), items, '1.21.11');
  const a = merged.find((m) => m.projectId === 'cf:1');
  assert.strictEqual(a.filename, 'a-2.jar'); assert.strictEqual(a.fileId, 9); assert.strictEqual(a.mcVersion, '1.21.11');
  assert.strictEqual(merged.filter((m) => m.projectId === 'P7dR8mSH').length, 1);
  assert.deepStrictEqual(ms.staleFiles(extra, items.filter((i) => !i.provided)), ['a.jar']);
  console.log('ok  mergeExtra / staleFiles');

  // 4) CurseForge proxy down (today: Worker without /cf -> 404) => unavailable, search throws cf_unavailable
  let calls = [];
  let s = ms.create({ fetchImpl: async (u) => { calls.push(u); return res(404, { error: 'not_found' }); } });
  assert.deepStrictEqual(await s.status(), { modrinth: true, curseforge: false });
  await assert.rejects(() => s.get('curseforge').search({ query: 'x', mcVersion: '1.21.11', loader: 'fabric' }), /cf_unavailable/);
  assert.ok(calls.every((u) => u.startsWith('https://astral-cosmetics.anasmuhammad231700.workers.dev/cf/')), 'only our Worker is called');
  console.log('ok  CurseForge unavailable when the proxy is missing (graceful)');
  s = ms.create({ fetchImpl: async () => { throw new Error('offline'); } });
  assert.strictEqual((await s.status()).curseforge, false);
  console.log('ok  CurseForge unavailable when offline');

  // 5) CurseForge via proxy: search mapping, version + Fabric filter, no key in the client
  calls = [];
  const cfMod = (id, extra = {}) => ({ id, name: `Mod ${id}`, slug: `mod-${id}`, summary: 'Nice mod', downloadCount: 1234.6,
    authors: [{ name: 'Dev' }], logo: { thumbnailUrl: `https://media.forgecdn.net/avatars/${id}.png` }, categories: [{ name: 'Utility' }],
    links: { websiteUrl: `https://www.curseforge.com/minecraft/mc-mods/mod-${id}` }, ...extra });
  const fileOf = (id, mods = [], extra = {}) => ({ id: id * 10, fileName: `mod-${id}.jar`, displayName: `Mod ${id} 1.0`, releaseType: 1,
    fileDate: '2026-12-01T00:00:00Z', downloadUrl: `https://edge.forgecdn.net/files/${id}/mod-${id}.jar`, isAvailable: true,
    gameVersions: ['1.21.11', 'Fabric'], hashes: [{ value: 'd'.repeat(40), algo: 1 }, { value: 'e'.repeat(32), algo: 2 }],
    dependencies: mods.map((m) => ({ modId: m, relationType: 3 })).concat([{ modId: 999, relationType: 2 }]), ...extra });
  const db = { 100: cfMod(100), 200: cfMod(200), 300: cfMod(300, { name: 'Killaura Pro', slug: 'killaura-pro' }), 400: cfMod(400) };
  const files = { 100: [fileOf(100, [200, 306612])], 200: [fileOf(200, [], { releaseType: 2 }), fileOf(200, [], { id: 2001, fileName: 'mod-200-old.jar', fileDate: '2025-01-01T00:00:00Z' })], 400: [fileOf(400, [], { downloadUrl: null })] };
  const cfFetch = async (u, init) => {
    calls.push({ u, init });
    const url = new URL(u); const p = url.pathname.replace(/^\/cf/, '');
    if (p === '/v1/mods/search') return res(200, { data: [db[100], db[300], db[200]], pagination: { totalCount: 3 } });
    let m = /^\/v1\/mods\/(\d+)$/.exec(p); if (m) return db[m[1]] ? res(200, { data: db[m[1]] }) : res(404, {});
    m = /^\/v1\/mods\/(\d+)\/files$/.exec(p); if (m) return res(200, { data: files[m[1]] || [] });
    return res(404, {});
  };
  s = ms.create({ fetchImpl: cfFetch });
  const cf = s.get('curseforge');
  const r = await cf.search({ query: 'mod', mcVersion: '1.21.11', loader: 'fabric', sort: 'downloads' });
  const q = new URL(calls[0].u).searchParams;
  assert.strictEqual(q.get('gameVersion'), '1.21.11'); assert.strictEqual(q.get('modLoaderType'), '4'); assert.strictEqual(q.get('classId'), '6'); assert.strictEqual(q.get('sortField'), '6');
  assert.ok(!JSON.stringify(calls[0].init.headers).toLowerCase().includes('x-api-key'), 'client never sends an API key');
  assert.deepStrictEqual(r.hits.map((h) => h.id), ['cf:100', 'cf:200'], 'cheat mod filtered');
  assert.deepStrictEqual({ src: r.hits[0].source, dl: r.hits[0].downloads, author: r.hits[0].author, icon: !!r.hits[0].icon }, { src: 'curseforge', dl: 1235, author: 'Dev', icon: true });
  console.log('ok  CurseForge search via proxy: version + Fabric filter, icon/author/downloads, no key, cheats blocked');

  // 6) plan: required deps recursive, Fabric API marked as provided (no duplicate jar), release preferred
  const plan = await cf.plan({ projectId: 'cf:100', mcVersion: '1.21.11', loader: 'fabric' });
  assert.deepStrictEqual(plan.map((i) => [i.projectId, i.dependency, !!i.provided]), [['cf:100', false, false], ['cf:200', true, false], ['P7dR8mSH', true, true]]);
  assert.strictEqual(plan[1].filename, 'mod-200-old.jar', 'release file preferred over newer beta');
  assert.strictEqual(plan[0].sha1, 'd'.repeat(40));
  await assert.rejects(() => cf.plan({ projectId: 'cf:400', mcVersion: '1.21.11' }), /cf_no_download/);
  await assert.rejects(() => cf.plan({ projectId: 'cf:300', mcVersion: '1.21.11' }), /blocked_mod/);
  await assert.rejects(() => cf.plan({ projectId: 'cf:200', mcVersion: '26.4' }), /no_compatible_version/);
  console.log('ok  CurseForge plan: deps, provided Fabric API, release first, no-download / blocked / incompatible errors');

  // 7) untrusted download host or missing sha1 is refused
  assert.throws(() => cf.fileInfo({ fileName: 'x.jar', downloadUrl: 'https://evil.example/x.jar', hashes: [{ algo: 1, value: 'a'.repeat(40) }] }), /no_compatible_version/);
  assert.throws(() => cf.fileInfo({ fileName: 'x.jar', downloadUrl: 'https://edge.forgecdn.net/x.jar', hashes: [] }), /no_compatible_version/);
  assert.throws(() => cf.fileInfo({ fileName: '../x.jar', downloadUrl: 'https://edge.forgecdn.net/x.jar', hashes: [{ algo: 1, value: 'a'.repeat(40) }] }), /no_compatible_version/);
  console.log('ok  CurseForge file: only forgecdn hosts, sha1 required, safe file names');

  // 8) Modrinth path (global fetch mocked): loader + version facets, same hit shape as CurseForge
  const seen = [];
  global.fetch = async (u) => { seen.push(String(u)); return res(200, { hits: [{ project_id: 'AANobbMI', slug: 'sodium', title: 'Sodium', description: 'fast', author: 'jelly', downloads: 10, icon_url: 'https://cdn.modrinth.com/x.png', project_type: 'mod', display_categories: ['optimization', 'fabric'] }], total_hits: 1 }); };
  const mr = await s.get('modrinth').search({ query: 'so', mcVersion: '1.8.9', loader: 'legacy-fabric', sort: 'updated', category: 'optimization' });
  const facets = JSON.parse(new URL(seen[0]).searchParams.get('facets'));
  assert.deepStrictEqual(facets, [['project_type:mod'], ['versions:1.8.9'], ['categories:legacy-fabric'], ['categories:optimization']]);
  assert.strictEqual(new URL(seen[0]).searchParams.get('index'), 'updated');
  assert.deepStrictEqual(Object.keys(mr.hits[0]).sort(), Object.keys(r.hits[0]).filter((k) => k !== 'cfId').sort(), 'same hit shape for both sources');
  assert.deepStrictEqual(mr.hits[0].categories, ['optimization']);
  console.log('ok  Modrinth search: version + loader facets for 1.8.9/legacy-fabric, sort, category; uniform hit shape');
  for (const v of ['1.21.11', '26.4']) {
    seen.length = 0; await s.get('modrinth').search({ query: '', mcVersion: v, loader: 'fabric' });
    assert.ok(seen[0].includes(encodeURIComponent(`versions:${v}`)));
  }
  console.log('ok  all three versions filtered (1.8.9, 1.21.11, 26.4)');
})().catch((e) => { console.error(e); process.exit(1); });
