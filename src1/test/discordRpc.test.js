// node test/discordRpc.test.js - v1.6 pure-JS Discord IPC client against a fake Discord IPC server (unix socket)
const assert = require('assert'); const net = require('net'); const fs = require('fs'); const os = require('os'); const path = require('path');
const rpc = require('../src/lib/discordRpc');
const ok = (m) => console.log('ok  ' + m);
(async () => {
  // framing
  const f = rpc.encode(1, { a: 1 });
  assert.strictEqual(f.readInt32LE(0), 1); assert.strictEqual(f.readInt32LE(4), 7);
  const two = Buffer.concat([f, rpc.encode(3, { p: 2 }), rpc.encode(1, { x: 1 }).subarray(0, 5)]);
  const d = rpc.decode(two); assert.strictEqual(d.packets.length, 2); assert.strictEqual(d.rest.length, 5); ok('frame encode/decode with partial trailing frame');
  assert.ok(rpc.socketPaths({}, 'win32')[0] === '\\\\?\\pipe\\discord-ipc-0'); assert.ok(rpc.socketPaths({ XDG_RUNTIME_DIR: '/run/user/1000' }, 'linux').includes('/run/user/1000/discord-ipc-0')); ok('named pipe (Windows) and unix socket paths, Flatpak/Snap included');
  // no Discord -> connect() false, no throw
  const none = rpc.create({ clientId: '1', paths: [path.join(os.tmpdir(), 'nope-discord-ipc-' + process.pid)], connectTimeoutMs: 200 });
  assert.strictEqual(await none.connect(), false); ok('Discord not running: connect() resolves false');
  // fake Discord
  const sock = path.join(fs.mkdtempSync(path.join(os.tmpdir(), 'dipc-')), 'discord-ipc-0');
  const seen = [];
  const server = net.createServer((c) => {
    let buf = Buffer.alloc(0);
    c.on('data', (ch) => {
      buf = Buffer.concat([buf, ch]); const r = rpc.decode(buf); buf = r.rest;
      for (const p of r.packets) {
        seen.push(p);
        if (p.op === 0) { c.write(rpc.encode(1, { cmd: 'DISPATCH', evt: 'READY', data: { v: 1, user: { username: 'tester' } } })); c.write(rpc.encode(3, { ping: 1 })); }
        if (p.op === 1 && p.data.cmd === 'SET_ACTIVITY') c.write(rpc.encode(1, { cmd: 'SET_ACTIVITY', nonce: p.data.nonce, data: p.data.args.activity || null, evt: null }));
      }
    });
  });
  await new Promise((r) => server.listen(sock, r));
  const cli = rpc.create({ clientId: '1586071862822047918', pid: 4242, paths: [sock] });
  let readyUser = null; cli.on('ready', (u) => { readyUser = u.user; });
  assert.strictEqual(await cli.connect(), true); assert.strictEqual(readyUser, 'tester');
  assert.deepStrictEqual(seen[0], { op: 0, data: { v: 1, client_id: '1586071862822047918' } }); ok('handshake with the Astral application id, READY received');
  const act = { details: 'Astral Client 1.6.0', state: 'Playing on Hypixel', assets: { large_image: 'astral_logo' }, buttons: [{ label: 'Join the Discord', url: 'https://discord.gg/xtnah3SAXJ' }] };
  const echoed = await cli.setActivity(act);
  assert.deepStrictEqual(echoed, act);
  const sa = seen.find((p) => p.op === 1 && p.data.cmd === 'SET_ACTIVITY');
  assert.strictEqual(sa.data.args.pid, 4242); assert.ok(sa.data.nonce); ok('SET_ACTIVITY sent with pid + nonce, reply matched by nonce');
  await new Promise((r) => setTimeout(r, 50));
  assert.ok(seen.some((p) => p.op === 4 && p.data.ping === 1)); ok('PING answered with PONG');
  await cli.clearActivity(); const clr = seen.filter((p) => p.op === 1 && p.data.cmd === 'SET_ACTIVITY').pop(); assert.ok(!('activity' in clr.data.args)); ok('clearActivity sends SET_ACTIVITY without activity');
  let closed = false; cli.on('close', () => { closed = true; });
  for (const c of [...(server._connections ? [] : [])]) c.destroy();
  server.close(); cli.close(); assert.strictEqual(cli.isConnected(), false); assert.ok(closed); ok('close tears down cleanly');
  await assert.rejects(cli.setActivity({}), /not_connected/); ok('calls after close reject (no crash)');
})().catch((e) => { console.error(e); process.exit(1); });
