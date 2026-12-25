// Installa Fabric Loader (1.14+) o Legacy Fabric (1.7.10 - 1.13.2) come
// versione "custom" letta da minecraft-launcher-core. Niente file Mojang ridistribuiti.
const fs = require('fs');
const path = require('path');
const { getJson } = require('./net');
const { loaderFor } = require('./versions');

const META = {
  'fabric': 'https://meta.fabricmc.net/v2',
  'legacy-fabric': 'https://meta.legacyfabric.net/v2'
};

async function installFabric(root, mcVersion, offlineOnly = false) {
  const kind = loaderFor(mcVersion);
  const marker = path.join(root, 'versions', `.astral-${mcVersion}.json`);

  if (offlineOnly) {
    try { return JSON.parse(fs.readFileSync(marker, 'utf8')).id; } catch { return null; }
  }

  const loaders = await getJson(`${META[kind]}/versions/loader/${encodeURIComponent(mcVersion)}`);
  const stable = loaders.find((l) => l.loader.stable) || loaders[0];
  if (!stable) throw new Error('fabric_unavailable');

  const profile = await getJson(
    `${META[kind]}/versions/loader/${encodeURIComponent(mcVersion)}/${stable.loader.version}/profile/json`
  );
  const id = profile.id;
  const dir = path.join(root, 'versions', id);
  fs.mkdirSync(dir, { recursive: true });
  fs.writeFileSync(path.join(dir, `${id}.json`), JSON.stringify(profile, null, 2));
  fs.writeFileSync(marker, JSON.stringify({ id, kind }));
  return id;
}

module.exports = { installFabric };
