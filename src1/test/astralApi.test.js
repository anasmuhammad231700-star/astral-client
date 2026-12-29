// node test/astralApi.test.js - v1.6 Worker API client (fetch mocked): Mojang join flow, session reuse, offline handling
const assert = require('assert');
const api = require('../src/lib/astralApi');
const ok = (m) => console.log('ok  ' + m);
const UUID = '069a79f444e94726a5befca90e38aaf5';
const res = (status, body) => ({ status, ok: status >= 200 && status < 300, json: async () => { if (body === undefined) throw new Error('no body'); return body; } });
function mk(routes, acc = { uuid: UUID, name: 'Notch', type: 'microsoft' }) {
  const calls = [];
  const fetchImpl = async (url, opt = {}) => {
    const body = opt.body ? JSON.parse(opt.body) : undefined; calls.push({ url, method: opt.method || 'GET', body, auth: opt.headers && opt.headers.authorization });
    for (const [re, fn] of routes) if (re.test(url)) return fn(url, body, opt);
    return res(404, { error: 'not_found' });
  };
  const c = api.create({ getAccount: () => acc, getMinecraftToken: async () => 'MC_ACCESS_TOKEN', fetchImpl, base: 'https://w.test' });
  return { c, calls };
}
const authRoutes = (tok = 'ast1.T') => [
  [/\/v1\/auth\/challenge$/, () => res(200, { serverId: 'abc123def' })],
  [/sessionserver\.mojang\.com\/session\/minecraft\/join$/, () => res(204)],
  [/\/v1\/auth\/session$/, (_u, b) => res(200, { token: tok, expiresAt: Date.now() + 7 * 864e5, uuid: UUID, name: b.name })]
];
(async () => {
  let { c, calls } = mk([...authRoutes(), [/\/v1\/friends$/, () => res(200, {
    me: { uuid: UUID, name: 'Notch' },
    friends: [{ uuid: '11111111111111111111111111111111', name: 'Alex', presence: { status: 'in-game', mcVersion: '1.8.9', server: 'mc.hypixel.net' }, unread: 2 },
      { uuid: '22222222222222222222222222222222', name: 'Steve', presence: null }, { uuid: 'bad', name: 'x' }],
    incoming: [{ uuid: '33333333333333333333333333333333', name: 'Bob' }], outgoing: [] })]]);
  const d = await c.friends();
  assert.deepStrictEqual(calls.slice(0, 3).map((x) => x.url.replace(/^https:\/\/[^/]+/, '')), ['/v1/auth/challenge', '/session/minecraft/join', '/v1/auth/session']);
  assert.deepStrictEqual(calls[1].body, { accessToken: 'MC_ACCESS_TOKEN', selectedProfile: UUID, serverId: 'abc123def' });
  assert.ok(!JSON.stringify(calls.filter((x) => /w\.test/.test(x.url))).includes('MC_ACCESS_TOKEN')); ok('join flow: challenge -> Mojang join (MC token only to Mojang) -> session token');
  assert.strictEqual(calls[3].auth, 'Bearer ast1.T'); ok('Worker calls use the Astral session token');
  assert.strictEqual(d.friends.length, 2); assert.deepStrictEqual({ ...d.friends[0], since: undefined }, { uuid: '11111111111111111111111111111111', name: 'Alex', online: true, state: 'multiplayer', version: '1.8.9', server: 'mc.hypixel.net', rank: null, unread: 2, since: undefined });
  assert.strictEqual(d.friends[1].online, false); assert.strictEqual(d.incoming[0].name, 'Bob'); ok('friend list normalised (presence in-game + server, offline, bad uuid dropped)');
  await c.friends(); assert.strictEqual(calls.filter((x) => /challenge/.test(x.url)).length, 1); ok('session reused (no second Mojang handshake)');

  // 401 -> one fresh sign-in, then retry
  let n = 0; ({ c, calls } = mk([...authRoutes('ast1.NEW'), [/\/v1\/presence$/, (_u, _b, o) => (o.headers.authorization === 'Bearer ast1.NEW' && n++ > 0 ? res(200, { ok: true }) : res(401, { error: 'unauthorized' }))]]));
  await c.presence({ state: 'multiplayer', mcVersion: '1.21.11', server: 'Play.Example.org' });
  const pres = calls.filter((x) => /\/v1\/presence$/.test(x.url)).pop();
  assert.deepStrictEqual(pres.body, { status: 'in-game', activity: 'multiplayer', mcVersion: '1.21.11', server: 'play.example.org' }); ok('401 -> re-sign-in once and retry; presence body (in-game + server)');

  // Worker not deployed / offline / Mojang refusing
  ({ c } = mk([[/./, () => { throw new Error('getaddrinfo ENOTFOUND'); }]]));
  await assert.rejects(c.friends(), (e) => e.code === 'worker_offline'); ok('network down -> worker_offline (no fake data)');
  ({ c } = mk([[/\/v1\/auth\/challenge$/, () => res(404, { error: 'not_found' })]]));
  await assert.rejects(c.friends(), (e) => e.code === 'worker_unavailable'); ok('route missing (old/undeployed Worker) -> worker_unavailable');
  ({ c } = mk([[/\/v1\/auth\/challenge$/, () => res(503, { error: 'auth_unavailable' })]]));
  await assert.rejects(c.signIn(), (e) => e.code === 'worker_unavailable'); ok('Worker 503 -> worker_unavailable');
  ({ c } = mk([[/\/v1\/auth\/challenge$/, () => res(200, { serverId: 'abc' })], [/mojang/, () => res(403, { error: 'ForbiddenOperationException' })]]));
  await assert.rejects(c.signIn(), (e) => e.code === 'session_expired'); ok('Mojang 403 -> session_expired');
  ({ c } = mk(authRoutes(), { uuid: UUID, name: 'Off', type: 'offline' }));
  await assert.rejects(c.friends(), (e) => e.code === 'premium_required'); ok('offline account -> premium_required (no request sent)');

  // chat + invites + crash
  ({ c, calls } = mk([...authRoutes(),
    [/\/v1\/chat\/1{32}\?after=0$/, () => res(200, { messages: [{ id: 5, from: UUID, body: 'hi', createdAt: 1 }, { id: 6, sender: '11111111111111111111111111111111', body: 'yo', createdAt: 2 }] })],
    [/\/v1\/chat\/1{32}$/, (_u, b) => res(200, { message: { id: 7, from: UUID, body: b.body, createdAt: 3 } })],
    [/\/v1\/invites$/, (_u, b, o) => (o.method === 'POST' ? res(200, { ok: true }) : res(200, { invites: [{ id: 9, sender: '11111111111111111111111111111111', payload: { name: 'Alex', server: 'mc.hypixel.net', mcVersion: '1.8.9' }, createdAt: 5 }] }))],
    [/\/v1\/crash$/, (_u, b, o) => res(200, { id: o.headers.authorization ? 'WRONG' : 'cr_8f2k' })]]));
  const m = await c.messages('11111111111111111111111111111111');
  assert.deepStrictEqual(m.messages.map((x) => [x.id, x.mine, x.body]), [[5, true, 'hi'], [6, false, 'yo']]); ok('chat history (mine/theirs)');
  const sent = await c.send('11111111111111111111111111111111', '  ciao\u0007  '); assert.strictEqual(sent.body, 'ciao'); assert.strictEqual(sent.mine, true); ok('send message (trimmed, control chars removed)');
  await assert.rejects(c.send('11111111111111111111111111111111', '   '), (e) => e.code === 'empty_message'); ok('empty message refused locally');
  const inv = await c.invites(); assert.deepStrictEqual(inv[0], { id: '9', from: '11111111111111111111111111111111', name: 'Alex', server: 'mc.hypixel.net', version: '1.8.9', t: 5 }); ok('invites normalised from stored notifications');
  await assert.rejects(c.invite('11111111111111111111111111111111', 'not a host!'), (e) => e.code === 'no_server'); ok('invite needs a valid server');
  assert.deepStrictEqual(await c.sendCrash({ schema: 1 }), { id: 'cr_8f2k' }); ok('crash report sent anonymously (no session token), report id returned');
})().catch((e) => { console.error(e); process.exit(1); });
