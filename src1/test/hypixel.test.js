// node test/hypixel.test.js - v1.6 Hypixel mod status list: every verdict has an official source, default "unverified"
const assert = require('assert'); const fs = require('fs'); const path = require('path');
const hx = require('../src/lib/hypixel');
const ok = (m) => console.log('ok  ' + m);
const raw = JSON.parse(fs.readFileSync(path.join(__dirname, '..', 'src', 'lib', 'hypixel-mods.json'), 'utf8'));
assert.ok(raw.policy && /^https:\/\/support\.hypixel\.net\/hc\/en-us\/articles\/6472550754962/.test(raw.policy.url)); ok('policy source = Hypixel Allowed Modifications (support.hypixel.net)');
for (const m of raw.mods) {
  assert.ok(['allowed', 'disallowed'].includes(m.status), m.name);
  assert.ok(/^https:\/\/support\.hypixel\.net\//.test(m.source) && m.quote && m.quote.length > 30, `${m.name}: source + quote`);
  assert.ok(['named', 'category'].includes(m.basis), m.name);
  if (m.modrinthId) assert.ok(/^[A-Za-z0-9]{8}$/.test(m.modrinthId), m.name);
}
ok(`${raw.mods.length} entries, each with an official Hypixel URL, a quote and a basis`);
const db = hx.load();
assert.strictEqual(hx.statusFor({ source: 'modrinth', projectId: 'AANobbMI', title: 'Sodium' }).status, 'allowed');
assert.strictEqual(hx.statusFor({ source: 'modrinth', projectId: 'Nv2fQJo5' }).basis, 'named');
assert.strictEqual(hx.statusFor({ source: 'modrinth', slug: 'xaeros-minimap' }).status, 'disallowed');
assert.strictEqual(hx.statusFor({ source: 'curseforge', projectId: 'cf:394468', title: 'Sodium' }).status, 'allowed'); ok('lookup by Modrinth id, slug, and CurseForge title');
for (const m of [{ source: 'modrinth', slug: 'lithium' }, { source: 'modrinth', slug: 'krypton' }, { source: 'modrinth', slug: 'astral-hud' }, { source: 'curseforge', title: 'Some Random Mod' }, {}, null])
  assert.strictEqual(hx.statusFor(m).status, 'unverified');
ok('mods without a source (Lithium, Krypton, Astral HUD, unknown) -> "unverified"');
const fake = hx.parse({ mods: [{ name: 'Evil', status: 'allowed', slug: 'evil', quote: 'trust me bro, this is fine and allowed everywhere' }, { name: 'Blog', status: 'allowed', slug: 'blog', source: 'https://alts.cool/blog', quote: 'a blog says it is allowed on hypixel trust me' }] });
assert.strictEqual(hx.statusFor({ slug: 'evil' }, fake).status, 'unverified'); assert.strictEqual(hx.statusFor({ slug: 'blog' }, fake).status, 'unverified'); ok('entries without an official hypixel.net source are ignored (never "allowed")');
assert.strictEqual(hx.statusFor({ slug: 'x' }, hx.parse('{broken')).status, 'unverified'); ok('broken file -> everything unverified, no crash');
const ui = hx.forUi(db); assert.strictEqual(ui.ids['modrinth:AANobbMI'].s, 'allowed'); assert.ok(ui.slugs['xaerosminimap'].s === 'disallowed'); ok('renderer payload');
