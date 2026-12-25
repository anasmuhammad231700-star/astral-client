// Amici, stato online e party: parla con il Worker Astral.
// Microsoft blocca le verifiche del token dai server Cloudflare, quindi non mandiamo il token:
// prendiamo il certificato giocatore firmato da Mojang e firmiamo ogni richiesta con la sua chiave.
const crypto = require('crypto');
const API = 'https://astral-cosmetics.anasmuhammad231700.workers.dev';
let tokenCache = null; // { uuid, token, at }
let cert = null; // { uuid, key, pub, psig, exp, refresh }

const pemBody = (p) => String(p).replace(/-----[A-Z ]+-----/g, '').replace(/\s/g, '');

function create({ getAccount, resolveAuthorization }) {
  async function mcToken() {
    const acc = getAccount();
    if (!acc || acc.type === 'offline') throw new Error('premium_required');
    if (tokenCache && tokenCache.uuid === acc.uuid && Date.now() - tokenCache.at < 12 * 3600 * 1000) return { acc, tok: tokenCache.token };
    const { authorization, offline } = await resolveAuthorization(acc);
    if (offline || !authorization || !authorization.access_token) throw new Error('offline');
    tokenCache = { uuid: acc.uuid, token: authorization.access_token, at: Date.now() };
    return { acc, tok: tokenCache.token };
  }
  async function authHeader() {
    const { acc, tok } = await mcToken();
    const uuid = String(acc.uuid || '').replace(/-/g, '').toLowerCase();
    const now = Date.now();
    if (!cert || cert.uuid !== uuid || now > cert.refresh) {
      const r = await fetch('https://api.minecraftservices.com/player/certificates', {
        method: 'POST', headers: { authorization: `Bearer ${tok}`, 'content-type': 'application/json', 'user-agent': 'AstralClient' }, body: '{}'
      });
      if (r.status === 401) { tokenCache = null; throw new Error('unauthorized'); }
      if (!r.ok) throw new Error(`cert_${r.status}`);
      const d = await r.json();
      const exp = Date.parse(d.expiresAt);
      cert = {
        uuid,
        key: crypto.createPrivateKey({ key: Buffer.from(pemBody(d.keyPair.privateKey), 'base64'), format: 'der', type: 'pkcs8' }),
        pub: pemBody(d.keyPair.publicKey),
        psig: String(d.publicKeySignatureV2).replace(/\s/g, ''),
        exp,
        refresh: Math.min(d.refreshedAfter ? Date.parse(d.refreshedAfter) : exp - 3600e3, exp - 60e3)
      };
    }
    const ts = Date.now();
    const sig = crypto.sign('sha256', Buffer.from(`astral1|${uuid}|${ts}`), cert.key).toString('base64');
    const a = { uuid, name: acc.name || acc.username || '', exp: cert.exp, ts, pub: cert.pub, psig: cert.psig, sig };
    return 'astral1.' + Buffer.from(JSON.stringify(a)).toString('base64');
  }
  async function call(path, body, retry = true) {
    const tok = await authHeader();
    const r = await fetch(API + path, {
      method: body === undefined ? 'GET' : 'POST',
      headers: { authorization: `Bearer ${tok}`, 'content-type': 'application/json', 'user-agent': 'AstralClient' },
      ...(body === undefined ? {} : { body: JSON.stringify(body) })
    });
    if (r.status === 401 && retry) { tokenCache = null; cert = null; return call(path, body, false); }
    const d = await r.json().catch(() => ({}));
    if (!r.ok) throw new Error(d.error || `http_${r.status}`);
    return d;
  }
  async function lookup(name) {
    // nome -> uuid dal PC del giocatore (Mojang blocca le richieste dal server)
    try {
      const r = await fetch('https://api.mojang.com/users/profiles/minecraft/' + encodeURIComponent(name), { headers: { 'user-agent': 'AstralClient' } });
      if (!r.ok) return null;
      const p = await r.json();
      return p && p.id ? p.id : null;
    } catch { return null; }
  }
  return {
    list: () => call('/v1/friends'),
    request: async (name) => {
      const n = String(name || '').trim();
      const uuid = await lookup(n);
      if (!uuid) throw new Error('player_not_found');
      return call('/v1/friends/request', { name: n, uuid });
    },
    accept: (uuid) => call('/v1/friends/accept', { uuid }),
    decline: (uuid) => call('/v1/friends/decline', { uuid }),
    remove: (uuid) => call('/v1/friends/remove', { uuid }),
    invite: (uuid, server, version) => call('/v1/friends/invite', { uuid, server, version }),
    dismiss: (uuid) => call('/v1/friends/dismiss', { uuid }),
    presence: (p) => call('/v1/presence', p),
    reset: () => { tokenCache = null; cert = null; }
  };
}
module.exports = { create };
