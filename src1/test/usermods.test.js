// node test/usermods.test.js - v1.6.4: jar aggiunti a mano in mods/ restano a ogni avvio (no rete: nessuna mod da scaricare)
const assert = require('assert'); const fs = require('fs'); const os = require('os'); const path = require('path');
const AdmZip = require('adm-zip');
const ok = (m) => console.log('ok  ' + m);
const mods = require('../src/lib/mods');
const mkJar = (file, id) => { const z = new AdmZip(); z.addFile('fabric.mod.json', Buffer.from(JSON.stringify({ schemaVersion: 1, id, version: '1.0.0', name: id }))); z.writeZip(file); };

(async () => {
  const gameDir = fs.mkdtempSync(path.join(os.tmpdir(), 'astral-usermods-'));
  const modsDir = path.join(gameDir, 'mods'); fs.mkdirSync(modsDir);
  mkJar(path.join(modsDir, 'usermod-1.0.jar'), 'usermod');

  // 1) primo avvio 1.6.4 (nessun registro): il jar dell'utente resta, il registro viene creato
  await mods.syncMods({ gameDir, mcVersion: '1.21.11', enabled: {}, bundledDir: [] });
  assert.ok(fs.existsSync(path.join(modsDir, 'usermod-1.0.jar'))); ok('user jar kept on first launch without registry (1.6.3 deleted it)');
  assert.deepStrictEqual(JSON.parse(fs.readFileSync(path.join(modsDir, mods.MANAGED_FILE), 'utf8')).files, []); ok('registry written, user jar not in it');
  assert.deepStrictEqual(mods.userJars(gameDir), ['usermod-1.0.jar']); ok('userJars lists the manual jar');

  // 2) jar messo dal launcher in passato e non più voluto: si toglie; quello dell'utente resta (anche al 2o/3o avvio)
  mkJar(path.join(modsDir, 'oldmanaged-2.0.jar'), 'oldmanaged');
  fs.writeFileSync(path.join(modsDir, mods.MANAGED_FILE), JSON.stringify({ version: 1, files: ['oldmanaged-2.0.jar'] }));
  assert.deepStrictEqual(mods.userJars(gameDir), ['usermod-1.0.jar']); ok('managed jar not listed as user jar');
  await mods.syncMods({ gameDir, mcVersion: '1.21.11', enabled: {}, bundledDir: [] });
  await mods.syncMods({ gameDir, mcVersion: '1.21.11', enabled: {}, bundledDir: [] });
  assert.ok(!fs.existsSync(path.join(modsDir, 'oldmanaged-2.0.jar'))); ok('launcher-managed jar no longer wanted is removed');
  assert.ok(fs.existsSync(path.join(modsDir, 'usermod-1.0.jar'))); ok('user jar survives repeated launches');

  // 3) jar dell'utente aggiunto dopo il registro: resta
  mkJar(path.join(modsDir, 'later.jar'), 'later');
  await mods.syncMods({ gameDir, mcVersion: '1.21.11', enabled: {}, bundledDir: [] });
  assert.ok(fs.existsSync(path.join(modsDir, 'later.jar'))); ok('jar dropped after the registry exists is kept');

  // 4) senza rete: syncLocalAstral tocca solo Astral HUD
  const b = fs.mkdtempSync(path.join(os.tmpdir(), 'astral-bundled-'));
  mkJar(path.join(b, 'astral-hud-0.7.2-mc1.21.11.jar'), 'astralhud');
  mkJar(path.join(modsDir, 'astral-hud-0.7.1-mc1.21.11.jar'), 'astralhud');
  mods.syncLocalAstral({ gameDir, mcVersion: '1.21.11', enabled: { 'astral-hud': true }, bundledDir: [b] });
  assert.ok(!fs.existsSync(path.join(modsDir, 'astral-hud-0.7.1-mc1.21.11.jar')) && fs.existsSync(path.join(modsDir, 'astral-hud-0.7.2-mc1.21.11.jar'))); ok('offline: old Astral HUD replaced');
  assert.ok(fs.existsSync(path.join(modsDir, 'usermod-1.0.jar')) && fs.existsSync(path.join(modsDir, 'later.jar'))); ok('offline: user jars untouched');
  assert.deepStrictEqual(mods.modIdsOf(path.join(modsDir, 'later.jar')), ['later']); ok('modIdsOf reads fabric.mod.json');
  console.log('usermods: all passed');
})().catch((e) => { console.error(e); process.exit(1); });
