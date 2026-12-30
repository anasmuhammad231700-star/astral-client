// Crea update.json per una release GitHub di Astral Client.
// Uso: node tools/make-update.js <versione> <cartella-con-app.asar-e-jar> ["note"]
// Poi carica nella release GitHub (tag v<versione>): update.json, app.asar e i .jar.
// v1.6.3: anche i jar API (Legacy Fabric API / Fabric API) se il nome è sicuro come asset GitHub (niente '+': GitHub lo rinomina).
const fs = require('fs'); const path = require('path'); const crypto = require('crypto');
const [version, dir, notes = ''] = process.argv.slice(2);
if (!version || !dir) { console.error('uso: node tools/make-update.js 0.6.1-beta ./release "note"'); process.exit(1); }
const sha = (f) => crypto.createHash('sha256').update(fs.readFileSync(path.join(dir, f))).digest('hex');
const files = fs.readdirSync(dir);
const meta = { version, notes,
  ...(files.includes('app.asar') ? { app: { file: 'app.asar', sha256: sha('app.asar'), size: fs.statSync(path.join(dir, 'app.asar')).size } } : {}),
  mods: files.filter((f) => /^astral-hud-.*\.jar$/.test(f) || /^(legacy-fabric-api|fabric-api)-[\w.-]+\.jar$/.test(f)).map((f) => ({ file: f, sha256: sha(f) })) };
fs.writeFileSync(path.join(dir, 'update.json'), JSON.stringify(meta, null, 2));
console.log(JSON.stringify(meta, null, 2));
