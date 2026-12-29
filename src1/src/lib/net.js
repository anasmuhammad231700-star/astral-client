// Utility di rete: JSON e download con verifica SHA1, tutto da fonti ufficiali.
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');

const UA = 'AstralClient/1.5.1 (github.com/anasmuhammad231700-star/astral-client)';

async function getJson(url, tries = 3) {
  const r = await fetch(url, { headers: { 'User-Agent': UA } });
  // Modrinth: troppe richieste -> aspetta il reset indicato e riprova
  if (r.status === 429 && tries > 1) {
    const wait = Math.min(20, Math.max(1, Number(r.headers.get('x-ratelimit-reset')) || 3));
    await new Promise((res) => setTimeout(res, wait * 1000));
    return getJson(url, tries - 1);
  }
  if (!r.ok) throw new Error(`HTTP ${r.status} ${url}`);
  return r.json();
}

function sha1File(file) {
  return crypto.createHash('sha1').update(fs.readFileSync(file)).digest('hex');
}
const hashOf = (algo, buf) => crypto.createHash(algo).update(buf).digest('hex');
// true se il contenuto corrisponde a TUTTI gli hash noti (sha1 e, se c'è, sha512 di Modrinth)
function hashesMatch(buf, sha1, sha512) {
  if (sha1 && hashOf('sha1', buf) !== String(sha1).toLowerCase()) return false;
  if (sha512 && hashOf('sha512', buf) !== String(sha512).toLowerCase()) return false;
  return true;
}

// sha512 (facoltativo): verifica più forte usata da FPS Boost e dal browser mod per i file Modrinth
async function download(url, dest, sha1, sha512) {
  if (fs.existsSync(dest)) {
    if (!sha1 && !sha512) return false;
    if (hashesMatch(fs.readFileSync(dest), sha1, sha512)) return false;
  }
  fs.mkdirSync(path.dirname(dest), { recursive: true });
  const r = await fetch(url, { headers: { 'User-Agent': UA } });
  if (!r.ok) throw new Error(`HTTP ${r.status} ${url}`);
  const buf = Buffer.from(await r.arrayBuffer());
  if (!hashesMatch(buf, sha1, sha512)) throw new Error(`checksum ${url}`);
  fs.writeFileSync(dest + '.part', buf);
  fs.renameSync(dest + '.part', dest);
  return true;
}

// Esegue i lavori con N download in parallelo
async function pool(items, limit, worker) {
  let i = 0;
  const run = async () => { while (i < items.length) { const idx = i++; await worker(items[idx], idx); } };
  await Promise.all(Array.from({ length: Math.min(limit, items.length) }, run));
}

module.exports = { getJson, download, pool, hashesMatch, UA };
