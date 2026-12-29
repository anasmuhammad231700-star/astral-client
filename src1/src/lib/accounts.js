// Account Microsoft salvati in locale. Il refresh token è cifrato con il
// portachiavi del sistema operativo (Electron safeStorage). Nessuna password salvata.
const fs = require('fs');
const path = require('path');

const file = (app) => path.join(app.getPath('userData'), 'accounts.json');

function read(app) {
  try { return JSON.parse(fs.readFileSync(file(app), 'utf8')); }
  catch { return { selected: null, list: [] }; }
}
function write(app, data) {
  fs.mkdirSync(path.dirname(file(app)), { recursive: true });
  fs.writeFileSync(file(app), JSON.stringify(data, null, 2));
}
const crypto = require('crypto');
const toPublic = (a) => ({ uuid: a.uuid, name: a.name, type: a.type === 'offline' ? 'offline' : 'microsoft', verifiedAt: a.verifiedAt });
// Sbloccato quando su questo PC e' stato verificato almeno una volta un account Microsoft premium.
// Solo upsert() (chiamato dopo il controllo "possiede Minecraft Java", mai per account demo) scrive type 'microsoft' e offlineUnlocked.
const hasPremium = (d) => d.offlineUnlocked === true || (Array.isArray(d.list) && d.list.some((a) => a && a.type !== 'offline' && typeof a.secret === 'string' && a.secret.length > 0));

// UUID offline standard (come il server vanilla): md5("OfflinePlayer:" + nome), versione 3.
function offlineUuid(name) {
  const h = crypto.createHash('md5').update('OfflinePlayer:' + name).digest();
  h[6] = (h[6] & 0x0f) | 0x30; h[8] = (h[8] & 0x3f) | 0x80;
  const x = h.toString('hex');
  return `${x.slice(0, 8)}-${x.slice(8, 12)}-${x.slice(12, 16)}-${x.slice(16, 20)}-${x.slice(20)}`;
}

// true se l'account offline ha una password (va chiesta una volta per sessione prima di giocare)
function needsOfflinePassword(app, uuid) { const a = read(app).list.find((x) => x.uuid === uuid && x.type === 'offline'); return !!(a && a.pwHash); }
// Account offline: si sblocca SOLO se sul PC c'e' almeno un account Microsoft che possiede Minecraft.
// Password dell'account offline: salvata solo come hash scrypt con sale, mai in chiaro.
function hashPw(pw, salt) { return crypto.scryptSync(String(pw), Buffer.from(salt, 'hex'), 32).toString('hex'); }
function checkOfflinePassword(app, uuid, pw) {
  const a = read(app).list.find((x) => x.uuid === uuid && x.type === 'offline');
  if (!a) return false;
  if (!a.pwHash) return true; // account offline creati prima della password
  const h = Buffer.from(hashPw(pw || '', a.pwSalt), 'hex');
  return crypto.timingSafeEqual(h, Buffer.from(a.pwHash, 'hex'));
}
function addOffline(app, name, password) {
  const d = read(app);
  if (!hasPremium(d)) return { ok: false, error: 'offline_locked' };
  name = String(name || '').trim();
  if (!/^[A-Za-z0-9_]{3,16}$/.test(name)) return { ok: false, error: 'offline_badname' };
  if (String(password || '').length < 4) return { ok: false, error: 'offline_badpw' };
  const uuid = offlineUuid(name);
  const old = d.list.find((a) => a.uuid === uuid && a.type === 'offline');
  if (old && old.pwHash && !checkOfflinePassword(app, uuid, password)) return { ok: false, error: 'offline_wrongpw' };
  const pwSalt = crypto.randomBytes(16).toString('hex');
  d.list = d.list.filter((a) => a.uuid !== uuid).concat({ uuid, name, type: 'offline', pwSalt, pwHash: hashPw(password, pwSalt), verifiedAt: Date.now() });
  d.selected = uuid; write(app, d);
  return { ok: true, account: toPublic(d.list[d.list.length - 1]) };
}

function upsert(app, safeStorage, { uuid, name, refreshToken }) {
  const data = read(app);
  const enc = safeStorage.isEncryptionAvailable()
    ? { secret: safeStorage.encryptString(refreshToken).toString('base64'), encrypted: true }
    : { secret: Buffer.from(refreshToken).toString('base64'), encrypted: false };
  const acc = { uuid, name, type: 'microsoft', ...enc, verifiedAt: Date.now() };
  data.list = data.list.filter((a) => a.uuid !== uuid).concat(acc);
  data.selected = uuid;
  data.offlineUnlocked = true;
  write(app, data);
  return toPublic(acc);
}

function getRefreshToken(app, safeStorage, uuid) {
  const acc = read(app).list.find((a) => a.uuid === uuid);
  if (!acc) throw new Error('no_account');
  const buf = Buffer.from(acc.secret, 'base64');
  return acc.encrypted ? safeStorage.decryptString(buf) : buf.toString();
}

function publicList(app) {
  const d = read(app);
  return { selected: d.selected, list: d.list.map(toPublic), offlineUnlocked: hasPremium(d) };
}
function select(app, uuid) { const d = read(app); d.selected = uuid; write(app, d); return publicList(app); }
function remove(app, uuid) {
  const d = read(app);
  d.list = d.list.filter((a) => a.uuid !== uuid);
  if (!d.list.some((a) => a.uuid === d.selected)) d.selected = d.list[0]?.uuid || null;
  write(app, d); return publicList(app);
}
function current(app) {
  const d = read(app);
  const a = d.list.find((x) => x.uuid === d.selected);
  return a ? toPublic(a) : null;
}

module.exports = { needsOfflinePassword, addOffline, checkOfflinePassword, offlineUuid, hasPremium: (app) => hasPremium(read(app)), upsert, getRefreshToken, publicList, select, remove, current };
