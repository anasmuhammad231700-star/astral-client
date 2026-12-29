// Scarica in automatico il Java giusto per ogni versione, dai server ufficiali Mojang
// (Java 8 per 1.7-1.16, 17 per 1.18-1.20.4, 21 per 1.20.5+, 25 per 26.x).
// L'utente non deve installare niente.
const fs = require('fs');
const path = require('path');
const { getJson, download, pool } = require('./net');
const { versionJson } = require('./versions');

const RUNTIMES = 'https://launchermeta.mojang.com/v1/products/java-runtime/2ec0cc96c44e5a76b9c8b7c39df7210883d12871/all.json';

function platformKey() {
  if (process.platform === 'win32') return process.arch === 'arm64' ? 'windows-arm64' : 'windows-x64';
  if (process.platform === 'darwin') return process.arch === 'arm64' ? 'mac-os-arm64' : 'mac-os';
  return 'linux';
}

function javaBinary(dir) {
  if (process.platform === 'win32') return path.join(dir, 'bin', 'javaw.exe');
  if (process.platform === 'darwin') return path.join(dir, 'jre.bundle', 'Contents', 'Home', 'bin', 'java');
  return path.join(dir, 'bin', 'java');
}

// v1.6: javaMajor (21 | 25) = Java scelto per il profilo (es. 1.21.11 con Java 25 per mod come C2ME natives-math).
// Sempre il runtime ufficiale Mojang: 21 = java-runtime-delta, 25 = java-runtime-epsilon.
const COMPONENT_FOR_MAJOR = { 21: 'java-runtime-delta', 25: 'java-runtime-epsilon' };
async function ensureJava(app, mcVersion, onProgress, offlineOnly = false, javaMajor = null) {
  const override = COMPONENT_FOR_MAJOR[javaMajor] || null;
  const mapKey = override ? `${mcVersion}@${override}` : mcVersion;
  const base = path.join(app.getPath('userData'), 'runtime');
  const cacheFile = path.join(base, 'components.json');
  let map = {};
  try { map = JSON.parse(fs.readFileSync(cacheFile, 'utf8')); } catch {}

  if (offlineOnly) {
    if (map[mapKey] && fs.existsSync(map[mapKey])) return map[mapKey];
    throw new Error('offline_not_installed');
  }

  const vj = await versionJson(mcVersion);
  const component = override || vj.javaVersion?.component || 'jre-legacy';
  const all = await getJson(RUNTIMES);
  let key = platformKey();
  // Apple Silicon: Java 8 esiste solo x64 (gira con Rosetta)
  if (!all[key]?.[component]?.length && key === 'mac-os-arm64') key = 'mac-os';
  const entry = all[key]?.[component]?.[0];
  if (!entry) throw new Error(`java_unavailable_${component}`);

  const dir = path.join(base, component);
  const bin = javaBinary(dir);
  const stamp = path.join(dir, '.version');
  if (fs.existsSync(bin) && fs.existsSync(stamp) && fs.readFileSync(stamp, 'utf8') === entry.version.name) {
    map[mapKey] = bin; fs.writeFileSync(cacheFile, JSON.stringify(map));
    onProgress?.(100); return bin;
  }

  const manifest = await getJson(entry.manifest.url);
  const files = Object.entries(manifest.files);
  const toGet = [];
  for (const [rel, info] of files) {
    const target = path.join(dir, rel);
    if (info.type === 'directory') fs.mkdirSync(target, { recursive: true });
    else if (info.type === 'file') toGet.push([target, info]);
    else if (info.type === 'link' && process.platform !== 'win32') toGet.push([target, info]);
  }
  let done = 0;
  await pool(toGet, 8, async ([target, info]) => {
    if (info.type === 'link') {
      fs.mkdirSync(path.dirname(target), { recursive: true });
      try { fs.symlinkSync(info.target, target); } catch {}
    } else {
      await download(info.downloads.raw.url, target, info.downloads.raw.sha1);
      if (info.executable && process.platform !== 'win32') fs.chmodSync(target, 0o755);
    }
    onProgress?.(Math.round((++done / toGet.length) * 100));
  });
  fs.writeFileSync(stamp, entry.version.name);
  fs.mkdirSync(base, { recursive: true });
  map[mapKey] = bin; fs.writeFileSync(cacheFile, JSON.stringify(map));
  return bin;
}

module.exports = { ensureJava, COMPONENT_FOR_MAJOR };
