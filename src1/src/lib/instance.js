// Percorsi delle istanze, screenshot, log di avvio e riparazione.
// Ogni percorso viene verificato: deve restare dentro la cartella del gioco.
const fs = require('fs');
const path = require('path');
const AdmZip = require('adm-zip');
const { pathToFileURL } = require('url');

function isInside(root, target) {
  const rel = path.relative(path.resolve(root), path.resolve(target));
  return rel === '' || (!!rel && !rel.startsWith('..') && !path.isAbsolute(rel));
}
function assertInside(root, target) {
  if (!isInside(root, target)) throw new Error('path_outside_root');
  return target;
}

// Profilo migrato: instances/<versione> (mondi esistenti conservati). Nuovi profili: instances/<id>
function instanceDir(root, profile) {
  const name = profile.perVersionInstance ? profile.version : `profile-${profile.id}`;
  if (!/^[\w.\-]+$/.test(name)) throw new Error('bad_instance');
  return assertInside(root, path.join(root, 'instances', name));
}

// ---------- Screenshot ----------
function screenshotsDir(root, profile) { return path.join(instanceDir(root, profile), 'screenshots'); }
function listScreenshots(root, profile) {
  const dir = screenshotsDir(root, profile);
  if (!fs.existsSync(dir)) return { dir, items: [] };
  const items = fs.readdirSync(dir)
    .filter((f) => /\.png$/i.test(f))
    .map((f) => {
      const full = path.join(dir, f);
      const st = fs.statSync(full);
      return { name: f, url: pathToFileURL(full).href, size: st.size, mtime: st.mtimeMs };
    })
    .sort((a, b) => b.mtime - a.mtime);
  return { dir, items };
}
// Accetta SOLO un nome file .png, mai un percorso
function screenshotPath(root, profile, name) {
  if (typeof name !== 'string' || name !== path.basename(name) || !/\.png$/i.test(name)) throw new Error('bad_name');
  const dir = screenshotsDir(root, profile);
  return assertInside(dir, path.join(dir, name));
}

// ---------- Resource pack ----------
function resourcepacksDir(root, profile) { return path.join(instanceDir(root, profile), 'resourcepacks'); }
function listResourcepacks(root, profile) {
  const dir = resourcepacksDir(root, profile);
  if (!fs.existsSync(dir)) return [];
  return fs.readdirSync(dir).filter((f) => /\.zip$/i.test(f)).sort();
}
function resourcepackPath(root, profile, name) {
  if (typeof name !== 'string' || name !== path.basename(name) || !/\.zip$/i.test(name)) throw new Error('bad_name');
  const dir = resourcepacksDir(root, profile);
  return assertInside(dir, path.join(dir, name));
}

// ---------- Log di avvio ----------
function logsDir(root) { return path.join(root, 'astral-logs'); }
function newLogFile(root, profile) {
  const dir = logsDir(root);
  fs.mkdirSync(dir, { recursive: true });
  // tiene solo gli ultimi 20 log
  const old = fs.readdirSync(dir).filter((f) => f.endsWith('.log')).sort();
  for (const f of old.slice(0, Math.max(0, old.length - 19))) { try { fs.unlinkSync(path.join(dir, f)); } catch {} }
  const stamp = new Date().toISOString().replace(/[:.]/g, '-');
  return path.join(dir, `launch-${stamp}-${profile.version}.log`);
}

// ---------- Ripara ----------
function isValidZip(file) {
  try { new AdmZip(file).getEntries(); return true; } catch { return false; }
}
function rm(target, root) {
  if (!isInside(root, target) || !fs.existsSync(target)) return false;
  fs.rmSync(target, { recursive: true, force: true });
  return true;
}
function walkJars(dir, out = []) {
  if (!fs.existsSync(dir)) return out;
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    const p = path.join(dir, e.name);
    if (e.isDirectory()) walkJars(p, out);
    else if (e.name.endsWith('.jar')) out.push(p);
  }
  return out;
}
// Cancella profilo Fabric, jar di libreria corrotti, jar della versione se corrotto e natives.
async function repair(root, mcVersion, customId, onProgress) {
  const report = { removed: 0 };
  if (customId && /^[\w.\-+]+$/.test(customId)) {
    if (rm(path.join(root, 'versions', customId), root)) report.removed++;
    if (rm(path.join(root, 'natives', customId), root)) report.removed++;
  }
  if (/^[\w.\-]+$/.test(mcVersion)) {
    if (rm(path.join(root, 'versions', `.astral-${mcVersion}.json`), root)) report.removed++;
    if (rm(path.join(root, 'natives', mcVersion), root)) report.removed++;
    const vjar = path.join(root, 'versions', mcVersion, `${mcVersion}.jar`);
    if (fs.existsSync(vjar) && !isValidZip(vjar) && rm(vjar, root)) report.removed++;
  }
  const jars = walkJars(path.join(root, 'libraries'));
  let i = 0;
  for (const j of jars) {
    if (!isValidZip(j) && rm(j, root)) report.removed++;
    if (++i % 10 === 0) { onProgress?.(Math.round((i / jars.length) * 100)); await new Promise((r) => setImmediate(r)); }
  }
  onProgress?.(100);
  return report;
}

module.exports = {
  isInside, assertInside, instanceDir, screenshotsDir, listScreenshots, screenshotPath,
  resourcepacksDir, listResourcepacks, resourcepackPath, logsDir, newLogFile, repair
};
