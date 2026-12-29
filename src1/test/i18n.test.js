// node test/i18n.test.js - single-language invariant: it/en same keys, every key used by the UI exists in both
const assert = require('assert'); const fs = require('fs'); const path = require('path');
const ok = (m) => console.log('ok  ' + m);
const dir = path.join(__dirname, '..', 'src');
const it = JSON.parse(fs.readFileSync(path.join(dir, 'i18n', 'it.json'), 'utf8')); const en = JSON.parse(fs.readFileSync(path.join(dir, 'i18n', 'en.json'), 'utf8'));
assert.deepStrictEqual(Object.keys(it).sort(), Object.keys(en).sort()); ok(`it/en identical key sets (${Object.keys(it).length})`);
for (const [k, v] of Object.entries({ ...it, ...en })) assert.ok(typeof v === 'string' && v.trim(), k);
ok('no empty strings');
const used = new Set();
for (const f of ['v16.js', 'renderer.js', 'lib/../index.html', '../src/lib/presence.js']) {
  const s = fs.readFileSync(path.join(dir, f), 'utf8');
  for (const m of s.matchAll(/\bt\('([a-zA-Z0-9_.]+)'|btn\('([a-zA-Z0-9_.]+)'|data-i18n(?:-placeholder)?="([^"]+)"|'((?:bench|crash|friends|rpc|social|hypixel|chat|api)\.[a-zA-Z0-9_.]+)'/g)) used.add(m[1] || m[2] || m[3] || m[4]);
}
const v16 = [...used].filter((k) => /^(bench|crash|friends|rpc|social|hypixel|chat|api|compat|renderer|nav|settings\.group|about\.cf)\b/.test(k) && !k.endsWith('.'));
const missing = v16.filter((k) => !(k in it) || !(k in en));
assert.deepStrictEqual(missing, []); ok(`${v16.length} v1.6/UI keys present in both languages (no fallback to the other language)`);
// Italian strings of the new features are really Italian (not copies of English sentences)
const same = Object.keys(it).filter((k) => /^(bench|crash|friends\.gate|social|chat|hypixel|compat|renderer)\./.test(k) && it[k] === en[k] && it[k].split(' ').length > 2);
assert.deepStrictEqual(same, []); ok('no untranslated multi-word sentences in the new sections');
