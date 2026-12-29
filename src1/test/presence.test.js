// node test/presence.test.js - v1.6 status.json parsing, Discord activity, friend presence (no network)
const assert = require('assert'); const fs = require('fs'); const path = require('path');
const p = require('../src/lib/presence');
const ok = (m) => console.log('ok  ' + m);
const now = 1767016800000;
assert.deepStrictEqual(p.parseStatus({ state: 'multiplayer', server: 'MC.Hypixel.net:25565', mcVersion: '1.8.9', updatedAt: now - 5000 }, now), { state: 'multiplayer', server: 'mc.hypixel.net', mcVersion: '1.8.9', updatedAt: now - 5000, fresh: true }); ok('parse: multiplayer, host normalised, :25565 dropped');
assert.strictEqual(p.parseStatus(JSON.stringify({ state: 'singleplayer', server: 'x.y', updatedAt: new Date(now).toISOString() }), now).server, ''); ok('parse: ISO date, server only in multiplayer');
assert.strictEqual(p.parseStatus({ state: 'menu', updatedAt: Math.floor(now / 1000) - 10 }, now).fresh, true); ok('parse: updatedAt in seconds accepted');
assert.strictEqual(p.parseStatus({ state: 'menu', updatedAt: now - 10 * 60e3 }, now).fresh, false); ok('parse: stale file flagged');
assert.strictEqual(p.parseStatus({ state: 'hacking' }, now), null); assert.strictEqual(p.parseStatus('nope', now), null); assert.strictEqual(p.parseStatus({ state: 'multiplayer', server: 'bad host!' }, now).server, ''); ok('parse: invalid state/json/host rejected');
assert.strictEqual(p.serverName('mc.hypixel.net'), 'Hypixel'); assert.strictEqual(p.serverName('play.example.org:25570'), 'example.org'); ok('server display names');
const dicts = Object.fromEntries(['it', 'en'].map((l) => [l, JSON.parse(fs.readFileSync(path.join(__dirname, '..', 'src', 'i18n', `${l}.json`), 'utf8'))]));
const tf = (l) => (k, a = {}) => { assert.ok(k in dicts[l], `missing ${l} ${k}`); return dicts[l][k].replace(/\{(\w+)\}/g, (_, x) => a[x] ?? ''); };
const st = p.parseStatus({ state: 'multiplayer', server: 'mc.hypixel.net', mcVersion: '1.8.9', updatedAt: now }, Date.now() > now ? now : Date.now());
const live = { ...st, fresh: true };
let a = p.activityFor({ status: live, gameRunning: true, launcherVersion: '1.6.0', showServer: true, startedAt: now, joinUrl: 'https://discord.gg/xtnah3SAXJ' }, tf('it'));
assert.strictEqual(a.state, 'Gioca su Hypixel'); assert.strictEqual(a.details, 'Astral Client 1.6.0 · Minecraft 1.8.9');
assert.deepStrictEqual(a.buttons, [{ label: 'Unisciti al Discord', url: 'https://discord.gg/xtnah3SAXJ' }]); assert.strictEqual(a.assets.large_image, 'astral_logo'); assert.strictEqual(a.timestamps.start, now / 1000); ok('activity IT: "Gioca su Hypixel", version, Discord button, assets');
a = p.activityFor({ status: live, gameRunning: true, launcherVersion: '1.6.0', showServer: true }, tf('en'));
assert.strictEqual(a.state, 'Playing on Hypixel'); assert.ok(!/Gioca|Unisciti/.test(JSON.stringify(a))); ok('activity EN: "Playing on Hypixel", no Italian text');
a = p.activityFor({ status: live, gameRunning: true, launcherVersion: '1.6.0', showServer: false }, tf('it'));
assert.strictEqual(a.state, 'In multiplayer'); assert.ok(!/hypixel/i.test(a.state + a.details)); ok('activity: server hidden when the user turns it off');
assert.strictEqual(p.activityFor({ gameRunning: false, launcherVersion: '1.6.0' }, tf('en')).state, 'In the launcher'); assert.strictEqual(p.activityFor({ status: { ...live, state: 'menu', server: '' }, gameRunning: true, launcherVersion: '1.6.0' }, tf('it')).state, 'Nel menu'); ok('activity: launcher / menu');
assert.ok(p.activityFor({ gameRunning: false, launcherVersion: '1.6.0', joinUrl: 'https://x' }, tf('it')).buttons[0].label.length <= 32); ok('button label within Discord limit');
assert.deepStrictEqual(p.friendPresence({ status: live, gameRunning: true }, { showOnline: true, showServer: false }), { state: 'multiplayer', mcVersion: '1.8.9', server: '' });
assert.strictEqual(p.friendPresence({ status: live, gameRunning: true }, { showOnline: false }), null);
assert.deepStrictEqual(p.friendPresence({ gameRunning: false }, {}), { state: 'launcher', mcVersion: '', server: '' }); ok('friend presence honours privacy (hide server / appear offline)');
{ // real status.json from Astral HUD 0.7.0 + showServer:false
  const fx = JSON.parse(require('fs').readFileSync(require('path').join(__dirname, 'fixtures', 'mod070-status.json'), 'utf8'));
  const s = p.parseStatus(fx, fx.updatedAt + 1000);
  assert.deepStrictEqual(s, { state: 'singleplayer', server: '', mcVersion: '1.21.11', updatedAt: fx.updatedAt, fresh: true });
  assert.strictEqual(p.parseStatus({ schema: 1, state: 'multiplayer', server: 'play.hypixel.net', showServer: false, mcVersion: '1.8.9', updatedAt: now }, now).server, '');
  ok('status.json from mod 0.7.0 parsed; showServer:false hides the server');
}
