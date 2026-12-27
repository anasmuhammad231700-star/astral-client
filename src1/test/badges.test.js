// node src1/test/badges.test.js  - launcher rank-badge fallback chain (network mocked)
const assert = require('assert'); const os = require('os'); const fs = require('fs'); const path = require('path');
const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'astral-badges-'));
const app = { getPath: () => dir };
const OWN = '11111111111111111111111111111111', FR = '22222222222222222222222222222222', FOUNDER = '72856044167848e8b44fd14baabff204';
const res = (code, body) => ({ ok: code === 200, status: code, json: async () => body });
(async () => {
  // 1) Worker without /v1/badges (today's live Worker) and ranks.json not deployed: founder built in, others white
  let b = require('../src/lib/badges').create(app, { fetchImpl: async () => res(404, {}) });
  let r = await b.resolve([{ uuid: OWN, verified: true }, { uuid: FOUNDER, verified: true }, { uuid: FR, verified: false }]);
  assert.deepStrictEqual(r, { [OWN]: 'user', [FOUNDER]: 'founder' }); console.log('ok  fallback: white default, founder built in, unverified hidden');
  // 2) ranks.json live: directory used and cached to disk
  b = require('../src/lib/badges').create(app, { fetchImpl: async (u) => u.includes('ranks.json') ? res(200, { ranks: { [OWN]: 'staff', [FR]: 'plus' } }) : res(404, {}) });
  r = await b.resolve([{ uuid: OWN, verified: true }, { uuid: FR, verified: false }]);
  assert.deepStrictEqual(r, { [OWN]: 'staff' }); console.log('ok  ranks.json directory; unverified uuid not exposed');
  assert.ok(fs.existsSync(path.join(dir, 'badges-cache.json'))); console.log('ok  directory cached on disk');
  // 3) offline: disk cache still gives the rank
  b = require('../src/lib/badges').create(app, { fetchImpl: async () => { throw new Error('offline'); } });
  r = await b.resolve([{ uuid: OWN, verified: true }]);
  assert.deepStrictEqual(r, { [OWN]: 'staff' }); console.log('ok  offline: cached rank');
  // 4) new Worker: its verified answer wins, garbage ranks dropped
  b = require('../src/lib/badges').create(app, { fetchImpl: async (u) => u.includes('/v1/badges') ? res(200, { badges: { [FR]: 'creator', [OWN]: 'hacker' } }) : res(404, {}) });
  r = await b.resolve([{ uuid: OWN, verified: true }, { uuid: FR, verified: false }]);
  assert.deepStrictEqual(r, { [FR]: 'creator', [OWN]: 'staff' }); console.log('ok  worker /v1/badges');
})().catch((e) => { console.error(e); process.exit(1); });
