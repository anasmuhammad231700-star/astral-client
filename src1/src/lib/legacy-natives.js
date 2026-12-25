// Fix Legacy Fabric (1.7.10 - 1.13.2): il profilo contiene lwjgl-platform solo come
// "natives" (nessun jar principale sul maven). Minecraft-launcher-core lo scaricava
// comunque come jar normale (404 -> file corrotto nel classpath -> ZipException).
// Qui togliamo quelle librerie dal classpath e ne estraiamo i natives giusti per l'OS.
const fs = require('fs');
const path = require('path');
const https = require('https');
const AdmZip = require('adm-zip');

function osKey() {
  if (process.platform === 'win32') return 'windows';
  if (process.platform === 'darwin') return 'osx';
  return 'linux';
}

function download(url, dest, redirects = 5) {
  return new Promise((resolve, reject) => {
    https.get(url, { headers: { 'User-Agent': 'AstralClient' } }, (res) => {
      if ([301, 302, 307, 308].includes(res.statusCode) && res.headers.location && redirects > 0) {
        res.resume();
        return resolve(download(new URL(res.headers.location, url).toString(), dest, redirects - 1));
      }
      if (res.statusCode !== 200) { res.resume(); return reject(new Error(`HTTP ${res.statusCode} ${url}`)); }
      fs.mkdirSync(path.dirname(dest), { recursive: true });
      const tmp = dest + '.part';
      const out = fs.createWriteStream(tmp);
      res.pipe(out);
      out.on('finish', () => out.close(() => { fs.renameSync(tmp, dest); resolve(dest); }));
      out.on('error', reject);
    }).on('error', reject);
  });
}

function isValidZip(file) {
  try { new AdmZip(file).getEntries(); return true; } catch { return false; }
}

function mavenPath(name, classifier) {
  const [group, artifact, version] = name.split(':');
  const file = `${artifact}-${version}${classifier ? '-' + classifier : ''}.jar`;
  return { rel: `${group.replace(/\./g, '/')}/${artifact}/${version}/${file}`, file };
}

// Ritorna la cartella natives da passare a MCLC (overrides.natives) oppure null.
async function prepareLegacyProfile(root, customId) {
  const jsonPath = path.join(root, 'versions', customId, `${customId}.json`);
  if (!fs.existsSync(jsonPath)) return null;
  const profile = JSON.parse(fs.readFileSync(jsonPath, 'utf8'));
  const libs = profile.libraries || [];
  const nativeLibs = libs.filter((l) => l.natives);
  const stash = profile.astralNatives || [];
  const all = [...new Map([...stash, ...nativeLibs].map((l) => [l.name, l])).values()];
  if (!all.length) return null;

  // 1) toglie i natives dal classpath e li ricorda nel profilo
  if (nativeLibs.length) {
    profile.libraries = libs.filter((l) => !l.natives);
    profile.astralNatives = all;
    fs.writeFileSync(jsonPath, JSON.stringify(profile, null, 2));
  }

  // 2) cancella eventuali jar corrotti scaricati dalle versioni precedenti
  const libRoot = path.join(root, 'libraries');
  for (const l of all) {
    const p = path.join(libRoot, mavenPath(l.name).rel);
    if (fs.existsSync(p) && !isValidZip(p)) { try { fs.unlinkSync(p); } catch {} }
  }

  // 3) scarica ed estrae i natives per questo sistema operativo
  const nativesDir = path.join(root, 'natives', customId);
  const done = path.join(nativesDir, '.astral-ok');
  if (fs.existsSync(done)) return nativesDir;
  fs.mkdirSync(nativesDir, { recursive: true });
  for (const l of all) {
    const classifier = l.natives[osKey()];
    if (!classifier) continue;
    const { rel } = mavenPath(l.name, classifier.replace('${arch}', process.arch === 'ia32' ? '32' : '64'));
    const base = (l.url || 'https://maven.legacyfabric.net/').replace(/\/?$/, '/');
    const dest = path.join(libRoot, rel);
    if (!fs.existsSync(dest) || !isValidZip(dest)) await download(base + rel, dest);
    const exclude = (l.extract && l.extract.exclude) || ['META-INF/'];
    for (const e of new AdmZip(dest).getEntries()) {
      if (e.isDirectory || exclude.some((x) => e.entryName.startsWith(x))) continue;
      const out = path.join(nativesDir, e.entryName);
      fs.mkdirSync(path.dirname(out), { recursive: true });
      fs.writeFileSync(out, e.getData());
    }
  }
  fs.writeFileSync(done, new Date().toISOString());
  return nativesDir;
}

module.exports = { prepareLegacyProfile };
