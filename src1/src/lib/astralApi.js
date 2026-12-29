// v1.6 Tutte le chiamate al Worker Astral in un unico modulo (contratto: work/ASTRAL_API_v1.6.md).
// Accesso: si dimostra di possedere l'account Minecraft e si riceve un token di sessione Astral (ast1.…, 7 giorni).
//   principale: prova del certificato giocatore Mojang -> POST /v1/auth/finish { proof: "astral1.…" } (Mojang blocca gli IP Cloudflare)
//   riserva:    POST /v1/auth/start { name } -> { serverId } ; sessionserver.mojang.com/session/minecraft/join ;
//               POST /v1/auth/finish { name, serverId } -> { token, expiresAt, profile:{uuid,name}, method }
// Il token Microsoft/Minecraft non lascia mai il PC (va solo a Mojang). Al Worker arriva solo il token Astral.
// Worker non raggiungibile / non pubblicato: ogni funzione lancia ApiError('worker_offline' | 'worker_unavailable'),
// mai dati inventati.
const API_BASE = 'https://astral-cosmetics.anasmuhammad231700.workers.dev';
const MOJANG_JOIN = 'https://sessionserver.mojang.com/session/minecraft/join';
const UA = 'AstralClient/1.6.0 (github.com/anasmuhammad231700-star/astral-client)';

class ApiError extends Error {
  constructor(code, status = 0, detail) { super(code); this.code = code; this.status = status; if (detail) this.detail = detail; }
}

const noDash = (u) => String(u || '').replace(/-/g, '').toLowerCase();
const isUuid = (u) => /^[0-9a-f]{32}$/.test(noDash(u));
const NAME_RE = /^[A-Za-z0-9_]{2,16}$/;
const HOST_RE = /^[a-z0-9.\-]{1,80}(:\d{1,5})?$/i;
const STATES = ['launcher', 'menu', 'singleplayer', 'multiplayer', 'game'];

// ---- normalizzazione delle risposte (il renderer vede sempre la stessa forma) ----
function normPresence(p) {
  if (!p || typeof p !== 'object') return { online: false, state: null, version: '', server: '' };
  const status = String(p.status || p.state || '');
  const online = p.online === true || status === 'online' || status === 'in-game' || STATES.includes(status) || status === 'game';
  let state = null;
  if (online) {
    if (STATES.includes(p.activity)) state = p.activity;
    else if (STATES.includes(status)) state = status;
    else if (status === 'in-game' || status === 'game') state = p.server ? 'multiplayer' : 'game';   // il Worker non distingue menu/singleplayer
    else state = 'launcher';
  }
  const server = typeof p.server === 'string' && HOST_RE.test(p.server) ? p.server.toLowerCase() : '';
  const version = String(p.mcVersion || p.version || '').slice(0, 16);
  return { online, state, version: online ? version : '', server: online ? server : '' };
}
function normFriend(f) {
  if (!f || !isUuid(f.uuid)) return null;
  const pres = normPresence(f.presence || f);
  return { uuid: noDash(f.uuid), name: NAME_RE.test(f.name) ? f.name : '?', ...pres, rank: typeof f.rank === 'string' ? f.rank : null,
    unread: Number.isInteger(f.unread) && f.unread > 0 ? f.unread : 0, since: Number(f.since || f.createdAt) || null };
}
function normFriends(d) {
  const list = (a) => (Array.isArray(a) ? a.map(normFriend).filter(Boolean) : []);
  return {
    me: d && d.me ? { uuid: noDash(d.me.uuid), name: d.me.name || '' } : null,
    friends: list(d && d.friends), incoming: list(d && (d.incoming || d.requests && d.requests.incoming)),
    outgoing: list(d && (d.outgoing || d.requests && d.requests.outgoing)),
    invites: normInvites(d && Array.isArray(d.invites) ? d.invites : []),
    notifications: Number(d && d.notifications) || 0
  };
}
function normInvites(a) {
  return (Array.isArray(a) ? a : []).map((n) => {
    const p = n && (n.payload && typeof n.payload === 'object' ? { ...n, ...n.payload } : n);
    if (!p) return null;
    const from = noDash((p.from && typeof p.from === 'object' ? p.from.uuid : p.from) || p.sender || p.fromUuid);
    const server = String(p.server || '').toLowerCase();
    if (!isUuid(from) || !HOST_RE.test(server)) return null;
    return { id: p.id != null ? String(p.id) : `${from}:${p.t || p.createdAt || ''}`, from, name: (() => { const n = (p.from && typeof p.from === 'object' && p.from.name) || p.name || p.fromName; return NAME_RE.test(n) ? n : '?'; })(),
      server, version: String(p.mcVersion || p.version || '').slice(0, 16), t: Number(p.t || p.createdAt) || Date.now() };
  }).filter(Boolean);
}
function normMessage(m, me) {
  if (!m || typeof m.body !== 'string' && typeof m.text !== 'string') return null;
  const from = noDash(m.from || m.sender);
  return { id: Number(m.id) || 0, from, mine: !!me && from === me, body: String(m.body ?? m.text).slice(0, 1000), at: Number(m.createdAt || m.at || m.t) || 0 };
}

/**
 * create({ getAccount, getMinecraftToken, store, fetchImpl, base })
 *   getAccount()            -> { uuid, name, type } | null   (account selezionato nel launcher)
 *   getMinecraftToken(acc)  -> access token Minecraft (msmc) ; lancia 'premium_required' / 'offline'
 *   store                   -> { get(): {uuid,token,expiresAt}|null, set(v), clear() } (token Astral, cifrato da main.js)
 */
function create({ getAccount, getMinecraftToken, store, fetchImpl, base = API_BASE } = {}) {
  const f = fetchImpl || ((...a) => fetch(...a));
  let session = null; let authing = null;
  const st = store || { get: () => session, set: (v) => { session = v; }, clear: () => { session = null; } };

  async function raw(path, { method = 'GET', body, token, timeoutMs = 10000 } = {}) {
    let r;
    try {
      r = await f(base + path, {
        method,
        headers: { 'user-agent': UA, accept: 'application/json', ...(body !== undefined ? { 'content-type': 'application/json' } : {}), ...(token ? { authorization: `Bearer ${token}` } : {}) },
        ...(body !== undefined ? { body: JSON.stringify(body) } : {}),
        signal: AbortSignal.timeout(timeoutMs)
      });
    } catch (e) { throw new ApiError('worker_offline', 0); }
    const d = await r.json().catch(() => null);
    if (r.ok) return d || {};
    const code = d && typeof d.error === 'string' ? d.error : '';
    // route mancante (Worker vecchio / non pubblicato), errori del server e Cloudflare "1042/530" -> non disponibile
    if (r.status === 404 && (!code || code === 'not_found')) throw new ApiError('worker_unavailable', 404);
    if (r.status >= 500 || r.status === 0) throw new ApiError(code === 'auth_unavailable' || code === 'db_unavailable' ? 'worker_unavailable' : (code || 'worker_unavailable'), r.status);
    const ra = Number((r.headers && typeof r.headers.get === 'function' && r.headers.get('retry-after')) || (d && d.retryAfter)) || 0;
    throw new ApiError(code || `http_${r.status}`, r.status, ra ? { retryAfter: ra } : undefined);
  }

  function currentAccount() {
    const acc = getAccount && getAccount();
    if (!acc) throw new ApiError('no_account');
    if (acc.type === 'offline') throw new ApiError('premium_required');
    return acc;
  }

  // Prova del certificato giocatore Mojang (percorso principale: Mojang blocca le chiamate hasJoined dai server Cloudflare).
  // Il launcher chiede a api.minecraftservices.com la coppia di chiavi firmata da Mojang e firma "astral1|<uuid>|<ts>";
  // il Worker verifica offline la firma di Mojang. Il token Minecraft va solo a Mojang, mai al Worker.
  async function certProof(acc, mcToken) {
    const crypto = require('crypto');
    let r;
    try { r = await f('https://api.minecraftservices.com/player/certificates', { method: 'POST', headers: { authorization: `Bearer ${mcToken}`, 'content-type': 'application/json', 'user-agent': UA }, body: '{}', signal: AbortSignal.timeout(10000) }); }
    catch { throw new ApiError('mojang_unreachable'); }
    if (r.status === 401 || r.status === 403) throw new ApiError('session_expired', r.status);
    if (!r.ok) throw new ApiError('mojang_unavailable', r.status);
    const d = await r.json();
    const pem = (x) => String(x).replace(/-----[A-Z ]+-----/g, '').replace(/\s/g, '');
    const key = crypto.createPrivateKey({ key: Buffer.from(pem(d.keyPair.privateKey), 'base64'), format: 'der', type: 'pkcs8' });
    const uuid = noDash(acc.uuid); const ts = Date.now();
    const sig = crypto.sign('sha256', Buffer.from(`astral1|${uuid}|${ts}`), key).toString('base64');
    const a = { uuid, name: acc.name || '', exp: Date.parse(d.expiresAt), ts, pub: pem(d.keyPair.publicKey), psig: String(d.publicKeySignatureV2).replace(/\s/g, ''), sig };
    return 'astral1.' + Buffer.from(JSON.stringify(a)).toString('base64');
  }
  // Handshake Mojang (join / hasJoined): solo di riserva, oggi Mojang risponde 403 al Worker
  async function handshake(acc, mcToken) {
    const name = acc.name;
    const ch = await raw('/v1/auth/start', { method: 'POST', body: { name } });
    const serverId = ch && ch.serverId;
    if (!serverId || !/^[A-Za-z0-9-]{1,64}$/.test(serverId)) throw new ApiError('worker_unavailable');
    let jr;
    try {
      jr = await f(MOJANG_JOIN, { method: 'POST', headers: { 'content-type': 'application/json', 'user-agent': UA },
        body: JSON.stringify({ accessToken: mcToken, selectedProfile: noDash(acc.uuid), serverId }), signal: AbortSignal.timeout(10000) });
    } catch { throw new ApiError('mojang_unreachable'); }
    if (jr.status === 403 || jr.status === 401) throw new ApiError('session_expired', jr.status);
    if (jr.status !== 204 && !jr.ok) throw new ApiError('mojang_unavailable', jr.status);
    return raw('/v1/auth/finish', { method: 'POST', body: { name, serverId } });
  }
  async function signIn(force = false) {
    const acc = currentAccount();
    const cur = st.get();
    if (!force && cur && cur.uuid === noDash(acc.uuid) && cur.token && cur.expiresAt > Date.now() + 24 * 3600e3) return cur;
    if (authing) return authing;
    authing = (async () => {
      let mcToken;
      try { mcToken = await getMinecraftToken(acc); } catch (e) { throw new ApiError(e && e.message === 'offline' ? 'offline' : (e && e.message) || 'session_expired'); }
      let s;
      try { s = await raw('/v1/auth/finish', { method: 'POST', body: { proof: await certProof(acc, mcToken) } }); }
      catch (e) {
        // certificato non disponibile (Mojang) o prova rifiutata: si prova il handshake classico
        if (['worker_offline', 'worker_unavailable', 'rate_limited'].includes(e.code)) throw e;
        try { s = await handshake(acc, mcToken); } catch (e2) { throw e.code === 'invalid_proof' ? e2 : e; }
      }
      if (!s || typeof s.token !== 'string') throw new ApiError('worker_unavailable');
      const prof = s.profile || {};
      const v = { uuid: noDash(prof.uuid || acc.uuid), name: prof.name || acc.name, token: s.token, expiresAt: Number(s.expiresAt) || Date.now() + 3600e3, method: s.method || null };
      st.set(v);
      return v;
    })();
    try { return await authing; } finally { authing = null; }
  }

  async function call(path, opts = {}, retry = true) {
    const s = await signIn();
    try { return await raw(path, { ...opts, token: s.token }); }
    catch (e) {
      if (e.status === 401 && retry) { st.clear(); await signIn(true); return call(path, opts, false); }
      throw e;
    }
  }

  const uuidArg = (u) => { if (!isUuid(u)) throw new ApiError('bad_uuid'); return noDash(u); };

  return {
    ApiError,
    base,
    isSignedIn: () => { const s = st.get(); const acc = getAccount && getAccount(); return !!(s && acc && s.uuid === noDash(acc.uuid) && s.expiresAt > Date.now()); },
    signIn: async () => { const s = await signIn(true); return { uuid: s.uuid, name: s.name, expiresAt: s.expiresAt }; },
    signOut: async () => { const s = st.get(); st.clear(); if (s) { try { await raw('/v1/auth/logout', { method: 'POST', body: {}, token: s.token }); } catch { /* già scaduto o offline */ } } },
    health: async () => { const d = await raw('/v1/health', { timeoutMs: 6000 }); return { ok: !!(d && d.ok), version: d && d.version || null, features: (d && d.features) || {} }; },

    // ---- amici ----
    friends: async () => normFriends(await call('/v1/social/friends')),
    request: async (name) => {
      const n = String(name || '').trim();
      if (!NAME_RE.test(n)) throw new ApiError('player_not_found');
      const d = await call('/v1/social/friends/request', { method: 'POST', body: { name: n } });
      return { friend: !!(d && d.status === 'accepted'), pending: !!(d && d.status === 'pending'), already: !!(d && d.already) };
    },
    accept: async (uuid) => call('/v1/social/friends/accept', { method: 'POST', body: { uuid: uuidArg(uuid) } }),
    decline: async (uuid) => call('/v1/social/friends/decline', { method: 'POST', body: { uuid: uuidArg(uuid) } }),
    remove: async (uuid) => call('/v1/social/friends/remove', { method: 'POST', body: { uuid: uuidArg(uuid) } }),

    // ---- presenza (heartbeat, scade dopo 90 s sul Worker) ----
    // p = { state: launcher|menu|singleplayer|multiplayer, mcVersion, server } ; null = appari offline
    presence: async (p, { hideServer = false } = {}) => {
      if (!p) return call('/v1/social/presence', { method: 'DELETE' });
      const inGame = p.state && p.state !== 'launcher';
      // solo hostname (senza porta, senza IP), come vuole il Worker
      const host = String(p.server || '').toLowerCase().replace(/:\d+$/, '');
      const server = inGame && p.state === 'multiplayer' && /^[a-z0-9-]+(\.[a-z0-9-]+)+$/.test(host) && !/^\d+(\.\d+){3}$/.test(host) ? host : undefined;
      const body = { status: inGame ? 'in-game' : 'online', hideServer: !!hideServer };
      if (inGame && p.mcVersion) body.mcVersion = String(p.mcVersion).slice(0, 32);
      if (server && !hideServer) body.server = server;
      return call('/v1/social/presence', { method: 'POST', body });
    },

    // ---- inviti (notifiche salvate sul Worker) ----
    invite: async (uuid, server, mcVersion) => {
      const sv = String(server || '').toLowerCase();
      if (!HOST_RE.test(sv)) throw new ApiError('no_server');
      return call('/v1/social/invite', { method: 'POST', body: { uuid: uuidArg(uuid), server: sv, mcVersion: String(mcVersion || '').slice(0, 32) } });
    },
    invites: async () => { const d = await call('/v1/social/notifications'); return normInvites(d && d.notifications); },
    dismissInvite: async (id) => call('/v1/social/notifications/dismiss', { method: 'POST', body: { id: Number(id) || String(id).slice(0, 80) } }),

    // ---- chat 1:1 (polling; leggere segna come letti) ----
    messages: async (uuid, after = 0) => {
      const u = uuidArg(uuid);
      const a = Math.max(0, Number(after) || 0);
      const d = await call(`/v1/social/chat/${u}?${a ? `after=${a}&` : ''}limit=50`);
      const s = st.get(); const me = s && s.uuid;   // dopo call(): la prima chiamata crea la sessione
      return { messages: (Array.isArray(d && d.messages) ? d.messages : []).map((m) => normMessage(m, me)).filter(Boolean), friendLastReadId: Number(d && d.friendLastReadId) || 0 };
    },
    send: async (uuid, body) => {
      const text = String(body || '').replace(/[\u0000-\u0008\u000b-\u001f]/g, '').trim().slice(0, 500);
      if (!text) throw new ApiError('empty_message');
      const d = await call(`/v1/social/chat/${uuidArg(uuid)}`, { method: 'POST', body: { text } });
      const s = st.get();
      return normMessage(d && d.message ? d.message : { id: d && d.id, from: s && s.uuid, text, createdAt: Date.now() }, s && s.uuid);
    },
    markRead: async () => ({ ok: true }),   // il Worker segna come letti i messaggi quando si leggono

    // ---- crash report (anonimo: nessun token di sessione) ----
    // payload = { launcherVersion, mcVersion, modVersion, os, javaVersion, log } ; consenso obbligatorio
    sendCrash: async (payload) => {
      const d = await raw('/v1/crash', { method: 'POST', body: { ...payload, consent: true }, timeoutMs: 20000 });
      if (!d || typeof d.id !== 'string') throw new ApiError('worker_unavailable');
      return { id: d.id.slice(0, 64) };
    }
  };
}

module.exports = { create, ApiError, normFriends, normPresence, normInvites, normMessage, API_BASE };
