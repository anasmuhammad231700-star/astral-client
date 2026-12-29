// node test/astralApi.test.js - v1.6 Worker API client (fetch mocked) against work/ASTRAL_API_v1.6.md:
// certificate-proof sign-in (primary), Mojang handshake fallback, /v1/social/* routes, offline handling, crash upload
const assert = require('assert');
const crypto = require('crypto');
const api = require('../src/lib/astralApi');
const ok = (m) => console.log('ok  ' + m);
const UUID = '069a79f444e94726a5befca90e38aaf5';
const F1 = '11111111111111111111111111111111';
const res = (status, body, headers = {}) => ({ status, ok: status >= 200 && status < 300, headers: { get: (k) => headers[k.toLowerCase()] || null }, json: async () => { if (body === undefined) throw new Error('no body'); return body; } });
const { privateKey, publicKey } = crypto.generateKeyPairSync('rsa', { modulusLength: 1024 });
const CERT = { keyPair: { privateKey: privateKey.export({ type: 'pkcs8', format: 'pem' }), publicKey: publicKey.export({ type: 'spki', format: 'pem' }) },
  publicKeySignatureV2: 'U0lH', expiresAt: new Date(Date.now() + 864e5).toISOString() };
function mk(routes, acc = { uuid: UUID, name: 'Notch', type: 'microsoft' }) {
  const calls = [];
  const fetchImpl = async (url, opt = {}) => {
    const body = opt.body && opt.body !== '{}' ? JSON.parse(opt.body) : undefined; calls.push({ url, method: opt.method || 'GET', body, auth: opt.headers && opt.headers.authorization });
    for (const [re, fn] of routes) if (re.test(url)) return fn(url, body, opt);
    return res(404, { error: 'not_found' });
  };
  const c = api.create({ getAccount: () => acc, getMinecraftToken: async () => 'MC_ACCESS_TOKEN', fetchImpl, base: 'https://w.test' });
  return { c, calls };
}
const path = (u) => u.replace(/^https:\/\/[^/]+/, '');
const finishOk = (tok, method) => res(200, { token: tok, expiresAt: Date.now() + 7 * 864e5, profile: { uuid: UUID, name: 'Notch' }, method, importedFriends: 0 });
const certRoutes = (tok = 'ast1.T') => [
  [/player\/certificates$/, () => res(200, CERT)],
  [/\/v1\/auth\/finish$/, (_u, b) => (b && b.proof ? finishOk(tok, 'certificate') : res(400, { error: 'invalid_request' }))]
];
(async () => {
  // ---- certificate proof (primary) ----
  let { c, calls } = mk([...certRoutes(), [/\/v1\/social\/friends$/, () => res(200, {
    me: { uuid: UUID, name: 'Notch', rank: 'user' },
    friends: [{ uuid: F1, name: 'Alex', rank: 'staff', since: 5, unread: 2, presence: { status: 'in-game', mcVersion: '1.8.9', server: 'mc.hypixel.net', updatedAt: 1 } },
      { uuid: '22222222222222222222222222222222', name: 'Steve', rank: null, unread: 0, presence: null }, { uuid: 'bad', name: 'x' }],
    incoming: [{ uuid: '33333333333333333333333333333333', name: 'Bob', rank: 'user', since: 1 }], outgoing: [], notifications: 1,
    poll: { heartbeatSec: 60 } })]]);
  const d = await c.friends();
  assert.deepStrictEqual(calls.slice(0, 3).map((x) => path(x.url)), ['/player/certificates', '/v1/auth/finish', '/v1/social/friends']);
  const proof = calls[1].body.proof; assert.ok(/^astral1\./.test(proof));
  const pj = JSON.parse(Buffer.from(proof.slice(8), 'base64').toString());
  assert.strictEqual(pj.uuid, UUID);
  assert.ok(crypto.verify('sha256', Buffer.from(`astral1|${UUID}|${pj.ts}`), publicKey, Buffer.from(pj.sig, 'base64')));
  assert.ok(!JSON.stringify(calls.filter((x) => /w\.test/.test(x.url))).includes('MC_ACCESS_TOKEN')); ok('sign-in: certificate proof -> POST /v1/auth/finish {proof} (MC token only to Mojang, signature valid)');
  assert.strictEqual(calls[2].auth, 'Bearer ast1.T'); ok('social calls use the Astral session token');
  assert.strictEqual(d.friends.length, 2);
  assert.deepStrictEqual(d.friends[0], { uuid: F1, name: 'Alex', online: true, state: 'multiplayer', version: '1.8.9', server: 'mc.hypixel.net', rank: 'staff', unread: 2, since: 5 });
  assert.strictEqual(d.friends[1].online, false); assert.strictEqual(d.incoming[0].name, 'Bob'); assert.strictEqual(d.notifications, 1);
  ok('GET /v1/social/friends normalised (presence, unread, rank, bad uuid dropped)');
  await c.friends(); assert.strictEqual(calls.filter((x) => /auth\/finish/.test(x.url)).length, 1); ok('session reused (no second sign-in)');

  // ---- fallback: proof refused -> handshake start/join/finish ----
  ({ c, calls } = mk([
    [/player\/certificates$/, () => res(200, CERT)],
    [/\/v1\/auth\/start$/, () => res(200, { serverId: '572e1fcec8670051baa6068ef8a6bbd997a748a7', expiresAt: Date.now() + 3e5 })],
    [/session\/minecraft\/join$/, () => res(204)],
    [/\/v1\/auth\/finish$/, (_u, b) => (b.proof ? res(401, { error: 'invalid_proof' }) : finishOk('ast1.H', 'mojang'))]]));
  const s = await c.signIn();
  assert.deepStrictEqual(calls.map((x) => path(x.url)), ['/player/certificates', '/v1/auth/finish', '/v1/auth/start', '/session/minecraft/join', '/v1/auth/finish']);
  assert.deepStrictEqual(calls[3].body, { accessToken: 'MC_ACCESS_TOKEN', selectedProfile: UUID, serverId: '572e1fcec8670051baa6068ef8a6bbd997a748a7' });
  assert.deepStrictEqual(calls[4].body, { name: 'Notch', serverId: '572e1fcec8670051baa6068ef8a6bbd997a748a7' });
  assert.strictEqual(s.uuid, UUID); ok('invalid_proof -> handshake fallback (start -> Mojang join -> finish {name, serverId})');

  // ---- 401 -> fresh sign-in once, presence body + hideServer ----
  let n = 0; ({ c, calls } = mk([...certRoutes('ast1.NEW'), [/\/v1\/social\/presence$/, () => (n++ > 0 ? res(200, { ok: true, counts: { unread: 0 } }) : res(401, { error: 'unauthorized' }))]]));
  await c.presence({ state: 'multiplayer', mcVersion: '1.21.11', server: 'Play.Example.org:25566' });
  let pres = calls.filter((x) => /presence$/.test(x.url)).pop();
  assert.deepStrictEqual(pres.body, { status: 'in-game', hideServer: false, mcVersion: '1.21.11', server: 'play.example.org' });
  assert.strictEqual(calls.filter((x) => /auth\/finish/.test(x.url)).length, 2); ok('401 -> re-sign-in once and retry; presence: in-game + hostname only (port stripped)');
  await c.presence({ state: 'multiplayer', mcVersion: '1.21.11', server: 'play.example.org' }, { hideServer: true });
  pres = calls.filter((x) => /presence$/.test(x.url)).pop();
  assert.deepStrictEqual(pres.body, { status: 'in-game', hideServer: true, mcVersion: '1.21.11' }); ok('hideServer setting: flag sent, server never sent');
  await c.presence({ state: 'multiplayer', server: '192.168.1.5' });
  assert.strictEqual(calls.filter((x) => /presence$/.test(x.url)).pop().body.server, undefined); ok('IP literal never sent as presence server');
  await c.presence({ state: 'launcher' });
  assert.deepStrictEqual(calls.filter((x) => /presence$/.test(x.url)).pop().body, { status: 'online', hideServer: false }); ok('launcher open -> status online');
  await c.presence(null);
  assert.strictEqual(calls.filter((x) => /presence$/.test(x.url)).pop().method, 'DELETE'); ok('invisible -> DELETE /v1/social/presence');

  // ---- offline / Worker unavailable ----
  ({ c } = mk([[/./, () => { throw new Error('getaddrinfo ENOTFOUND'); }]]));
  await assert.rejects(c.friends(), (e) => e.code === 'worker_offline' || e.code === 'mojang_unreachable'); ok('network down -> error, no fake data');
  ({ c } = mk([[/player\/certificates$/, () => res(200, CERT)], [/\/v1\/auth\/finish$/, () => res(404, { error: 'not_found' })]]));
  await assert.rejects(c.friends(), (e) => e.code === 'worker_unavailable'); ok('route missing -> worker_unavailable');
  ({ c } = mk([[/player\/certificates$/, () => res(200, CERT)], [/\/v1\/auth\/finish$/, () => res(503, { error: 'auth_unavailable' })]]));
  await assert.rejects(c.signIn(), (e) => e.code === 'worker_unavailable'); ok('Worker 503 auth_unavailable -> worker_unavailable');
  ({ c } = mk([[/player\/certificates$/, () => res(401, {})], [/\/v1\/auth\/start$/, () => res(200, { serverId: 'abc' })], [/mojang/, () => res(403, { error: 'ForbiddenOperationException' })]]));
  await assert.rejects(c.signIn(), (e) => e.code === 'session_expired'); ok('Mojang 401/403 -> session_expired');
  ({ c } = mk([[/player\/certificates$/, () => res(200, CERT)], [/\/v1\/auth\/finish$/, () => res(429, { error: 'rate_limited' }, { 'retry-after': '42' })]]));
  await assert.rejects(c.signIn(), (e) => e.code === 'rate_limited' && e.detail.retryAfter === 42); ok('429 -> rate_limited with Retry-After');
  let offCalls; ({ c, calls: offCalls } = mk(certRoutes(), { uuid: UUID, name: 'Off', type: 'offline' }));
  await assert.rejects(c.friends(), (e) => e.code === 'premium_required'); assert.strictEqual(offCalls.length, 0); ok('offline account -> premium_required (no request sent)');

  // ---- friend requests, chat, invites, crash ----
  ({ c, calls } = mk([...certRoutes(),
    [/\/v1\/social\/friends\/request$/, (_u, b) => res(b.name === 'Bob_' ? 201 : 200, b.name === 'Bob_' ? { ok: true, status: 'pending', friend: { uuid: F1, name: 'Bob_' } } : { ok: true, status: 'accepted' })],
    [/\/v1\/social\/friends\/accept$/, () => res(200, { ok: true, status: 'accepted' })],
    [/\/v1\/social\/chat\/1{32}\?limit=50$/, () => res(200, { messages: [{ id: 5, from: UUID, text: 'hi', createdAt: 1 }, { id: 6, from: F1, text: 'yo', createdAt: 2 }], friendLastReadId: 5, pollSec: 5 })],
    [/\/v1\/social\/chat\/1{32}\?after=6&limit=50$/, () => res(200, { messages: [], friendLastReadId: 6 })],
    [/\/v1\/social\/chat\/1{32}$/, (_u, b) => res(201, { ok: true, message: { id: 7, from: UUID, text: b.text, createdAt: 3 } })],
    [/\/v1\/social\/invite$/, () => res(201, { ok: true, id: 42, expiresAt: 9 })],
    [/\/v1\/social\/notifications$/, () => res(200, { notifications: [{ id: 42, type: 'invite', from: { uuid: F1, name: 'Alex' }, server: 'mc.example.com:25566', mcVersion: '1.21.11', createdAt: 5, expiresAt: 9 }] })],
    [/\/v1\/social\/notifications\/dismiss$/, () => res(200, { ok: true })],
    [/\/v1\/crash$/, (_u, b, o) => res(201, { ok: true, id: o.headers.authorization ? 'WRONG' : 'k3v9m2x7p4qa', expiresAt: 1 })]]));
  assert.deepStrictEqual(await c.request('Bob_'), { friend: false, pending: true, already: false });
  assert.deepStrictEqual(await c.request('Carol'), { friend: true, pending: false, already: false }); ok('friend request: pending vs accepted');
  await c.accept(F1); assert.deepStrictEqual(calls.filter((x) => /accept$/.test(x.url)).pop().body, { uuid: F1 }); ok('accept by uuid');
  const m = await c.messages(F1);
  assert.deepStrictEqual(m.messages.map((x) => [x.id, x.mine, x.body]), [[5, true, 'hi'], [6, false, 'yo']]); assert.strictEqual(m.friendLastReadId, 5); ok('chat history (mine/theirs, friendLastReadId)');
  await c.messages(F1, 6); ok('chat poll with ?after=');
  const sent = await c.send(F1, '  ciao\u0007  '); assert.strictEqual(sent.body, 'ciao'); assert.strictEqual(sent.mine, true);
  assert.deepStrictEqual(calls.filter((x) => /chat\/1{32}$/.test(x.url)).pop().body, { text: 'ciao' }); ok('send message as {text} (trimmed, control chars removed)');
  await assert.rejects(c.send(F1, '   '), (e) => e.code === 'empty_message'); ok('empty message refused locally');
  await c.invite(F1, 'mc.example.com:25566', '1.21.11');
  assert.deepStrictEqual(calls.filter((x) => /invite$/.test(x.url)).pop().body, { uuid: F1, server: 'mc.example.com:25566', mcVersion: '1.21.11' }); ok('invite (port allowed)');
  const inv = await c.invites(); assert.deepStrictEqual(inv[0], { id: '42', from: F1, name: 'Alex', server: 'mc.example.com:25566', version: '1.21.11', t: 5 }); ok('GET /v1/social/notifications normalised');
  await c.dismissInvite('42'); assert.deepStrictEqual(calls.filter((x) => /dismiss$/.test(x.url)).pop().body, { id: 42 }); ok('dismiss notification');
  await assert.rejects(c.invite(F1, 'not a host!'), (e) => e.code === 'no_server'); ok('invite needs a valid server');
  assert.deepStrictEqual(await c.sendCrash({ launcherVersion: '1.6.0', mcVersion: '1.21.11', os: 'Linux', javaVersion: '21', log: 'x' }), { id: 'k3v9m2x7p4qa' });
  assert.strictEqual(calls.filter((x) => /crash$/.test(x.url)).pop().body.consent, true); ok('crash sent anonymously (no token), consent:true, report id returned');
  console.log('astralApi: all ok');
})().catch((e) => { console.error(e); process.exit(1); });
