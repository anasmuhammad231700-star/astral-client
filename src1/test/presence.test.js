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
assert.deepStrictEqual(a.buttons, [{ label: 'Unisciti al Discord', url: 'https://discord.gg/xtnah3SAXJ' }]); assert.strictEqual(a.assets.large_image, p.LOGO_URL); assert.strictEqual(a.timestamps.start, now / 1000); ok('activity IT: "Gioca su Hypixel", version, Discord button, assets');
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
{ // v1.6.2 Discord payload: image from an https URL (no Developer Portal asset keys), state follows status.json on 1.8.9/1.21.11/26.4
  const RAW = /^https:\/\/raw\.githubusercontent\.com\/anasmuhammad231700-star\/astral-client\/[0-9a-f]{40}\/[\w\/.-]+\.png$/;
  assert.ok(RAW.test(p.LOGO_URL), 'logo URL pinned to a commit'); ok('large image = https PNG pinned to a commit of the public repo');
  for (const lang of ['it', 'en']) {
    for (const v of ['1.8.9', '1.21.11', '26.4']) {
      const base = { gameRunning: true, launcherVersion: '1.6.2', mcVersion: v, showServer: true, startedAt: now, joinUrl: 'https://discord.gg/xtnah3SAXJ' };
      // the game just started: no status.json yet
      let x = p.activityFor({ ...base, status: null }, tf(lang));
      assert.strictEqual(x.state, dicts[lang]['rpc.starting']);
      // exact files written by the mod's StatusFile (same format on the three versions; 1.8.9 writes server:null in menu)
      const file = (state, server) => JSON.stringify({ schema: 1, state, server, showServer: true, mcVersion: v, modVersion: `0.7.1-mc${v}`, updatedAt: now });
      const seq = [['menu', null, 'rpc.menu'], ['singleplayer', null, 'rpc.singleplayer'], ['multiplayer', 'mc.hypixel.net', 'rpc.playingOn'], ['menu', null, 'rpc.menu']];
      for (const [state, server, key] of seq) {
        x = p.activityFor({ ...base, status: p.parseStatus(file(state, server), now + 2000) }, tf(lang));
        assert.strictEqual(x.state, dicts[lang][key].replace('{server}', 'Hypixel'), `${lang} ${v} ${state}`);
        assert.strictEqual(x.details, `Astral Client 1.6.2 · Minecraft ${v}`);
        // only URL images or nothing: never an asset key Discord does not know (that is what showed "?")
        for (const k of ['large_image', 'small_image']) if (x.assets[k] !== undefined) assert.ok(/^https:\/\//.test(x.assets[k]), k);
        assert.ok(x.assets.large_image === p.LOGO_URL && x.assets.small_image === undefined);
        assert.ok(x.details.length <= 128 && x.state.length <= 128 && x.assets.large_text.length <= 128);
      }
      // stale file (game frozen / closed without cleanup) falls back to "starting", never to a wrong state
      x = p.activityFor({ ...base, status: p.parseStatus(file('multiplayer', 'mc.hypixel.net'), now + 10 * 60e3) }, tf(lang));
      assert.strictEqual(x.state, dicts[lang]['rpc.starting']);
    }
  }
  ok('payload IT/EN on 1.8.9, 1.21.11, 26.4: starting -> menu -> singleplayer -> playing on -> menu, URL image only');
  // single-language rule for every rpc.* string: IT has no English sentence words, EN no Italian ones
  const EN_W = /\b(the|game|playing|starting|join|in the|menu is|on Discord)\b/i, IT_W = /\b(gioco|nel|gioca|unisciti|avvio|giocatore|singolo|spento|collegat)\w*/i;
  for (const k of Object.keys(dicts.it).filter((k) => k.startsWith('rpc.'))) {
    const it = dicts.it[k].replace(/"Astral Client"|Discord Rich Presence|Discord|Minecraft|Astral Client|\{\w+\}/g, '');
    const en = dicts.en[k].replace(/"Astral Client"|Discord Rich Presence|Discord|Minecraft|Astral Client|\{\w+\}/g, '');
    assert.ok(!EN_W.test(it), 'IT contains English: ' + k); assert.ok(!IT_W.test(en), 'EN contains Italian: ' + k);
  }
  ok('rpc.* strings: Italian only in IT, English only in EN');
}
