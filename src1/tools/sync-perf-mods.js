// node src1/tools/sync-perf-mods.js  - copies the repo-root perf-mods.json (maintained on branch v1.5-mods)
// into src1/perf-mods.json, the copy that gets packed into app.asar. Validates it with the launcher parser first.
const fs = require('fs');
const path = require('path');
const { parse } = require('../src/lib/perfmods');
const src = path.join(__dirname, '..', '..', 'perf-mods.json');
const dest = path.join(__dirname, '..', 'perf-mods.json');
if (!fs.existsSync(src)) { console.log('perf-mods.json not found at repo root: keeping', path.relative(process.cwd(), dest)); process.exit(0); }
const raw = fs.readFileSync(src, 'utf8');
let parsed;
try { JSON.parse(raw); parsed = parse(raw); } catch (e) { console.error('invalid JSON in', src, e.message); process.exit(1); }
const versions = Object.keys(parsed);
for (const v of ['1.8.9', '1.21.11', '26.4']) if (!versions.includes(v)) console.warn(`warning: no valid performance mods for ${v}`);
fs.writeFileSync(dest, raw.endsWith('\n') ? raw : raw + '\n');
console.log(`synced perf-mods.json: ${versions.map((v) => `${v}=${parsed[v].length}`).join(', ')}`);
