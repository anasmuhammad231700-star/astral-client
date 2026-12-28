// Astral Client - cosmetics sync Worker (Cloudflare Workers + KV binding "COSMETICS")
const MC_PROFILE = "https://api.minecraftservices.com/minecraft/profile";
const CAPES = new Set(["none","starry","nebula","aurora","gradient","logo","italy","violet","italia","synthwave",
  // Astral Collection (see cosmetics/COSMETICS_SPEC.md)
  "eclipse","comet_trail","royal_crest","ember","glacier","sakura_night","circuit","astral_monogram",
  "comet_trail_animated","ember_animated",
  "midnight_tide","solar_flare","emerald_rune","frost_star"]);
const HATS = new Set(["none","bandana_paisley","bandana_onyx","bandana_bluecamo","bandana_tricolore","snapback_nightfall","snapback_sandstone"]);
const BODIES = new Set(["none","backpack_trailblazer","backpack_nebula","necklace_star"]);
const AURAS = new Set(["none","aura_stardust","aura_ember"]);
const INDEX_KEY = "index:v1";
// ---------- Rank badges (v1.4) ----------
// Single place where ranks are edited: ranks.json on the GitHub Pages site (branch main).
// Ranks are only ever returned for verified accounts (in the certificate-verified index, or with a verified presence).
const RANKS_URL = "https://anasmuhammad231700-star.github.io/astral-client/ranks.json";
const RANK_IDS = new Set(["user", "beta", "plus", "creator", "staff", "founder"]);
const RANKS_FALLBACK = { "72856044167848e8b44fd14baabff204": "founder" };
let ranksMem = null, ranksAt = 0;
async function loadRanks(ctx) {
  if (ranksMem && Date.now() - ranksAt < 300000) return ranksMem;
  let out = null;
  try {
    const r = await fetch(RANKS_URL, { cf: { cacheTtl: 300, cacheEverything: true }, headers: { "user-agent": "astral-cosmetics" } });
    const d = r.ok ? await r.json().catch(() => null) : null;
    if (d && d.ranks && typeof d.ranks === "object") {
      out = {};
      for (const [k, v] of Object.entries(d.ranks)) {
        const u = normUuid(k), rk = String(v || "").toLowerCase();
        if (u && RANK_IDS.has(rk)) out[u] = rk;
      }
    }
  } catch (e) { out = null; }
  if (out) { ranksMem = Object.assign({}, RANKS_FALLBACK, out); ranksAt = Date.now(); }
  else if (!ranksMem) { ranksMem = Object.assign({}, RANKS_FALLBACK); ranksAt = Date.now() - 240000; } // retry in ~1 min
  return ranksMem;
}
const rankOf = (ranks, u) => (u && ranks[u]) || "user";
const TTL_MS = 30 * 24 * 3600 * 1000;
const hits = new Map();
let mem = null, memAt = 0;

function limited(key, max, windowMs) {
  const now = Date.now();
  let h = hits.get(key);
  if (!h || now - h.s > windowMs) { h = { s: now, n: 0 }; hits.set(key, h); }
  h.n++;
  if (hits.size > 5000) hits.clear();
  return h.n > max;
}
function json(obj, status = 200, extra = {}) {
  return new Response(status === 204 ? null : JSON.stringify(obj), {
    status,
    headers: Object.assign({
      "content-type": "application/json; charset=utf-8",
      "access-control-allow-origin": "*",
      "access-control-allow-headers": "authorization, content-type",
      "access-control-allow-methods": "GET, POST, OPTIONS"
    }, extra)
  });
}
function normUuid(u) {
  u = String(u || "").toLowerCase().replace(/-/g, "");
  return /^[0-9a-f]{32}$/.test(u) ? u : null;
}
function clean(c) {
  c = c && typeof c === "object" ? c : {};
  return {
    cape: CAPES.has(c.cape) ? c.cape : "none",
    wings: !!c.wings, wingsColor: (c.wingsColor | 0),
    halo: !!c.halo, haloColor: (c.haloColor | 0),
    hat: HATS.has(c.hat) ? c.hat : "none",
    body: BODIES.has(c.body) ? c.body : "none",
    pet: c.pet === true,
    aura: AURAS.has(c.aura) ? c.aura : "none"
  };
}
async function sha256(s) {
  const d = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(s));
  return [...new Uint8Array(d)].map(b => b.toString(16).padStart(2, "0")).join("");
}
async function offlineUuid(name) {
  const d = new Uint8Array(await crypto.subtle.digest("MD5", new TextEncoder().encode("OfflinePlayer:" + name)));
  d[6] = (d[6] & 0x0f) | 0x30; d[8] = (d[8] & 0x3f) | 0x80;
  return [...d].map(b => b.toString(16).padStart(2, "0")).join("");
}
// Server offline: i giocatori premium hanno l'UUID offline (md5 del nome), non quello vero.
// Mappa UUID offline -> voce premium, cosi' anche li' i cosmetici dei premium si vedono.
let offMap = null, offFor = null;
async function offlineMap(idx) {
  if (offFor === idx && offMap) return offMap;
  const m = {};
  for (const [u, r] of Object.entries(idx)) if (r && r.name) m[await offlineUuid(r.name)] = Object.assign({ _id: u }, r);
  offMap = m; offFor = idx;
  return m;
}
async function loadIndex(env, fresh) {
  if (!fresh && mem && Date.now() - memAt < 20000) return mem;
  const v = await env.COSMETICS.get(INDEX_KEY, fresh ? { type: "json" } : { type: "json", cacheTtl: 60 });
  mem = v && typeof v === "object" ? v : {};
  memAt = Date.now();
  return mem;
}
// Microsoft/Mojang bloccano le richieste dai Worker Cloudflare (403), quindi il token non si puo' verificare qui.
// Il client usa il certificato giocatore firmato da Mojang (api.minecraftservices.com/player/certificates):
// firma "astral1|<uuid>|<ts>" con la sua chiave privata; qui verifichiamo la firma Mojang sul certificato
// (chiavi pubbliche Mojang incluse sotto) e poi la firma del client. Nessun token lascia il PC del giocatore.
const MOJANG_CERT_KEYS = ["MIICIjANBgkqhkiG9w0BAQEFAAOCAg8AMIICCgKCAgEAylB4B6m5lz7jwrcFz6Fd/fnfUhcvlxsTSn5kIK/2aGG1C3kMy4VjhwlxF6BFUSnfxhNswPjh3ZitkBxEAFY25uzkJFRwHwVA9mdwjashXILtR6OqdLXXFVyUPIURLOSWqGNBtb08EN5fMnG8iFLgEJIBMxs9BvF3s3/FhuHyPKiVTZmXY0WY4ZyYqvoKR+XjaTRPPvBsDa4WI2u1zxXMeHlodT3lnCzVvyOYBLXL6CJgByuOxccJ8hnXfF9yY4F0aeL080Jz/3+EBNG8RO4ByhtBf4Ny8NQ6stWsjfeUIvH7bU/4zCYcYOq4WrInXHqS8qruDmIl7P5XXGcabuzQstPf/h2CRAUpP/PlHXcMlvewjmGU6MfDK+lifScNYwjPxRo4nKTGFZf/0aqHCh/EAsQyLKrOIYRE0lDG3bzBh8ogIMLAugsAfBb6M3mqCqKaTMAf/VAjh5FFJnjS+7bE+bZEV0qwax1CEoPPJL1fIQjOS8zj086gjpGRCtSy9+bTPTfTR/SJ+VUB5G2IeCItkNHpJX2ygojFZ9n5Fnj7R9ZnOM+L8nyIjPu3aePvtcrXlyLhH/hvOfIOjPxOlqW+O5QwSFP4OEcyLAUgDdUgyW36Z5mB285uKW/ighzZsOTevVUG2QwDItObIV6i8RCxFbN2oDHyPaO5j1tTaBNyVt8CAwEAAQ==", "MIICIjANBgkqhkiG9w0BAQEFAAOCAg8AMIICCgKCAgEAt4t9NPuu7cktclnaH7eZj0omkLcJHeLz5MKsyJEntHZ0INtuBjSSul3Pp3pBeJN8k3ADdcdBLUN90bcAi7WsQqTx3Ft363q3W7TbM8j2iTEdp/0uVspoRt/DP1tkaWFs/w2WwUv9jbVoBUzfUc4pSTIxRwdjmqjZQfvjwKNDbOx3IhP2H0WXodbISejPi1wBZqNW4m1rnZAXp/EpUguxA8mobCa4vUCBkyFDyXdl69/wUSJHyCPmgcMJ364OlAhIqtwVPShBZObvrK/f0BYk6ShJD3N7TFDatSYsIIdcTKRknaIm91s+EsMrdB9U4Yw+ZJ/pyCB4S3vk8zfDCnb0DWIxYH3/EMzaxl77djmTmMzi/JDITup5z3jfWtRZmrAhU2/+W5IO5hEpo3/bCS9PXIY5xb41Lmp2ZO8dXKtyD66Chchy0W129n8vPl2GIruOdrxsjZAHnneyAb9jm0uaGaphwnEnuecX/qgHY6ZMtayvLLsPst8PO6R1vufMy8WqjK+j7LnC1krL7CPDg0NEhyQTmw5l+NCNjSlvB1juM9V4PARg0bYCOkGXm7ydRCjSSH8CJXZpwnd5cBB5WKAX3KPzutRgMi/LFwNSMZzFuUyXaYOZPpD259yqph1LmGqegEdDriACVU+dVEONFMm8eIuBofe7ljmsAFKW9BINwK0CAwEAAQ=="];
let mojangKeys = null;
const b64d = (b) => Uint8Array.from(atob(b), c => c.charCodeAt(0));
async function loadMojangKeys() {
  if (mojangKeys) return mojangKeys;
  mojangKeys = await Promise.all(MOJANG_CERT_KEYS.map(k => crypto.subtle.importKey("spki", b64d(k), { name: "RSASSA-PKCS1-v1_5", hash: "SHA-1" }, false, ["verify"])));
  return mojangKeys;
}
async function verifyToken(tok, ctx) {
  try {
    if (!tok.startsWith("astral1.")) return null;
    const a = JSON.parse(new TextDecoder().decode(b64d(tok.slice(8))));
    const uuid = normUuid(a.uuid);
    const exp = Number(a.exp), ts = Number(a.ts), now = Date.now();
    if (!uuid || !(exp > now) || !(Math.abs(now - ts) < 300000)) return null;
    const name = /^[A-Za-z0-9_]{1,16}$/.test(a.name || "") ? a.name : "";
    const pub = b64d(a.pub);
    // payload firmato da Mojang: uuid (16 byte) + scadenza ms (8 byte big-endian) + chiave pubblica DER
    const buf = new Uint8Array(24 + pub.length);
    for (let i = 0; i < 16; i++) buf[i] = parseInt(uuid.substr(i * 2, 2), 16);
    new DataView(buf.buffer).setBigInt64(16, BigInt(exp));
    buf.set(pub, 24);
    const psig = b64d(a.psig);
    let okCert = false;
    for (const k of await loadMojangKeys()) if (await crypto.subtle.verify("RSASSA-PKCS1-v1_5", k, psig, buf)) { okCert = true; break; }
    if (!okCert) return null;
    const pk = await crypto.subtle.importKey("spki", pub, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["verify"]);
    const msg = new TextEncoder().encode("astral1|" + uuid + "|" + ts);
    if (!(await crypto.subtle.verify("RSASSA-PKCS1-v1_5", pk, b64d(a.sig), msg))) return null;
    return { id: uuid, name };
  } catch (e) { return null; }
}

// ---------- Amici, stato online e party ----------
// KV: fr:<uuid> = { name, friends: [uuid], inc: [uuid], out: [uuid], party: [uuid] }
//     pr:<uuid> = { name, state: "launcher"|"game", version, server, at }  (scade da sola)
const PRES_TTL = 150;
async function getFr(env, u) {
  const v = await env.COSMETICS.get("fr:" + u, { type: "json" });
  return Object.assign({ name: "", friends: [], inc: [], out: [], invites: [] }, v || {});
}
async function putFr(env, u, v) {
  for (const k of ["friends", "inc", "out"]) v[k] = [...new Set(v[k])].slice(0, 300);
  v.invites = (v.invites || []).filter(i => Date.now() - i.t < 10 * 60000).slice(-20);
  await env.COSMETICS.put("fr:" + u, JSON.stringify(v));
}
async function nameToUuid(name, hint) {
  if (!/^[A-Za-z0-9_]{2,16}$/.test(name)) return null;
  if (hint && normUuid(hint)) return { id: normUuid(hint), name }; // risolto dal launcher (Mojang blocca i Worker)
  try {
    const r = await fetch("https://playerdb.co/api/player/minecraft/" + encodeURIComponent(name), { headers: { "user-agent": "AstralClient/1.0" } });
    const p = r.ok ? await r.json().catch(() => null) : null;
    const pl = p && p.data && p.data.player;
    return pl && pl.raw_id ? { id: normUuid(pl.raw_id), name: pl.username } : null;
  } catch (e) { return null; }
}
const without = (a, x) => a.filter(y => y !== x);
async function friendsApi(req, env, ctx, url, ip) {
  if (limited("f:" + ip, 90, 60000)) return json({ error: "rate_limited" }, 429);
  const auth = req.headers.get("authorization") || "";
  const tok = auth.startsWith("Bearer ") ? auth.slice(7).trim() : "";
  if (!tok || tok.length > 4096) return json({ error: "unauthorized" }, 401);
  const prof = await verifyToken(tok, ctx);
  const me = prof && normUuid(prof.id);
  if (!me) return json({ error: "unauthorized" }, 401);
  let body = {};
  if (req.method === "POST") {
    const raw = await req.text();
    if (raw.length > 2048) return json({ error: "too_large" }, 413);
    try { body = raw ? JSON.parse(raw) : {}; } catch (e) { return json({ error: "bad_json" }, 400); }
  }
  const s = (v, n) => String(v == null ? "" : v).slice(0, n);
  const mine = await getFr(env, me);
  if (prof.name && mine.name !== prof.name) { mine.name = prof.name; }

  if (url.pathname === "/v1/presence" && req.method === "POST") {
    const st = ["launcher", "game"].includes(body.state) ? body.state : "launcher";
    const pres = { name: prof.name, state: st, version: s(body.version, 16), server: s(body.server, 80), at: Date.now() };
    await env.COSMETICS.put("pr:" + me, JSON.stringify(pres), { expirationTtl: PRES_TTL, metadata: { s: st } });
    if (!mine.seen) { mine.seen = 1; await putFr(env, me, mine); }
    return json({ ok: true });
  }
  if (url.pathname === "/v1/friends" && req.method === "GET") {
    const ids = [...new Set([...mine.friends, ...mine.inc, ...mine.out])].slice(0, 300);
    const ranks = await loadRanks(ctx);
    const rows = await Promise.all(ids.map(async u => {
      const [f, p] = await Promise.all([env.COSMETICS.get("fr:" + u, { type: "json" }), env.COSMETICS.get("pr:" + u, { type: "json" })]);
      const verified = !!p || !!(f && f.seen); // presence / seen are only written with a verified certificate
      return { uuid: u, name: (p && p.name) || (f && f.name) || "?", online: !!p, state: p ? p.state : null, version: p ? p.version : "", server: p ? p.server : "",
        rank: verified ? rankOf(ranks, u) : null };
    }));
    const by = Object.fromEntries(rows.map(r => [r.uuid, r]));
    return json({
      me: { uuid: me, name: prof.name, rank: rankOf(ranks, me) },
      friends: mine.friends.map(u => by[u]).filter(Boolean),
      incoming: mine.inc.map(u => by[u]).filter(Boolean),
      outgoing: mine.out.map(u => by[u]).filter(Boolean),
      invites: (mine.invites || []).filter(i => Date.now() - i.t < 10 * 60000)
    });
  }
  if (req.method !== "POST") return json({ error: "method_not_allowed" }, 405);
  if (limited("fw:" + me, 30, 60000)) return json({ error: "rate_limited" }, 429);

  if (url.pathname === "/v1/friends/request") {
    const t = await nameToUuid(s(body.name, 16), body.uuid);
    if (!t || !t.id) return json({ error: "player_not_found" }, 404);
    if (t.id === me) return json({ error: "self" }, 400);
    if (mine.friends.includes(t.id)) return json({ ok: true, already: true });
    const other = await getFr(env, t.id);
    if (!other.name) other.name = t.name;
    if (mine.inc.includes(t.id)) { // l'altro aveva già chiesto: diventate amici
      mine.inc = without(mine.inc, t.id); mine.friends.push(t.id);
      other.out = without(other.out, me); other.friends.push(me);
    } else {
      if (other.inc.length >= 100) return json({ error: "too_many_requests" }, 429);
      mine.out.push(t.id); other.inc.push(me);
    }
    await putFr(env, me, mine); await putFr(env, t.id, other);
    return json({ ok: true, friend: mine.friends.includes(t.id) });
  }
  const target = normUuid(body.uuid);
  if (!target || target === me) return json({ error: "bad_uuid" }, 400);
  const other = await getFr(env, target);
  if (url.pathname === "/v1/friends/accept") {
    if (!mine.inc.includes(target)) return json({ error: "no_request" }, 400);
    mine.inc = without(mine.inc, target); mine.friends.push(target);
    other.out = without(other.out, me); other.friends.push(me);
  } else if (url.pathname === "/v1/friends/decline" || url.pathname === "/v1/friends/remove") {
    for (const k of ["friends", "inc", "out"]) { mine[k] = without(mine[k], target); other[k] = without(other[k], me); }
  } else if (url.pathname === "/v1/friends/invite") {
    // party: inviti un amico a entrare nel tuo stesso server
    if (!mine.friends.includes(target)) return json({ error: "not_friend" }, 403);
    const server = s(body.server, 80);
    if (!/^[a-z0-9.\-]{1,70}(:\d{1,5})?$/i.test(server)) return json({ error: "bad_server" }, 400);
    other.invites = (other.invites || []).filter(i => i.from !== me);
    other.invites.push({ from: me, name: prof.name, server, version: s(body.version, 16), t: Date.now() });
    await putFr(env, target, other);
    return json({ ok: true });
  } else if (url.pathname === "/v1/friends/dismiss") {
    mine.invites = (mine.invites || []).filter(i => i.from !== target);
    await putFr(env, me, mine);
    return json({ ok: true });
  } else return json({ error: "not_found" }, 404);
  await putFr(env, me, mine); await putFr(env, target, other);
  return json({ ok: true });
}

// ---------- CurseForge proxy (v1.5) ----------
// The launcher never holds a CurseForge API key. It calls /cf/v1/... here and the Worker adds the key from the
// Worker secret CF_API_KEY (set with `wrangler secret put CF_API_KEY`; never in code or in the repo).
// Only read-only Minecraft (gameId 432) endpoints are forwarded; everything else is 404.
const CF_API = "https://api.curseforge.com";
const CF_GAME = "432";
const CF_ROUTES = [
  /^\/v1\/mods\/search$/,
  /^\/v1\/mods\/\d{1,10}$/,
  /^\/v1\/mods\/\d{1,10}\/description$/,
  /^\/v1\/mods\/\d{1,10}\/files$/,
  /^\/v1\/mods\/\d{1,10}\/files\/\d{1,12}$/,
  /^\/v1\/mods\/\d{1,10}\/files\/\d{1,12}\/download-url$/
];
const CF_QUERY = new Set(["gameId", "classId", "categoryId", "gameVersion", "searchFilter", "sortField", "sortOrder",
  "modLoaderType", "gameVersionTypeId", "slug", "index", "pageSize"]);
function cfRoute(method, path) {
  if (method === "GET") return CF_ROUTES.some((re) => re.test(path));
  return method === "POST" && (path === "/v1/mods" || path === "/v1/mods/files");
}
function cfQuery(path, params) {
  const out = new URLSearchParams();
  for (const [k, v] of params) if (CF_QUERY.has(k) && String(v).length <= 100) out.set(k, String(v));
  if (path === "/v1/mods/search") {
    out.set("gameId", CF_GAME);                       // Minecraft only
    const ps = Math.max(1, Math.min(50, Number(out.get("pageSize")) || 20));
    out.set("pageSize", String(ps));
    const idx = Math.max(0, Math.min(9950, Number(out.get("index")) || 0));
    out.set("index", String(idx));
  }
  if (out.has("pageSize") && path !== "/v1/mods/search") out.set("pageSize", String(Math.max(1, Math.min(50, Number(out.get("pageSize")) || 50))));
  return out;
}
async function cfProxy(req, env, ctx, url, ip) {
  const path = url.pathname.slice(3);                 // strip "/cf"
  if (!cfRoute(req.method, path)) return json({ error: "not_found" }, 404);
  if (!env || !env.CF_API_KEY) return json({ error: "cf_unavailable" }, 503);
  if (limited("cf:" + ip, 90, 60000)) return json({ error: "rate_limited" }, 429);
  const headers = { "x-api-key": env.CF_API_KEY, accept: "application/json", "user-agent": "astral-cosmetics/1.5" };
  let body = null;
  if (req.method === "POST") {
    const raw = await req.text();
    if (raw.length > 4096) return json({ error: "too_large" }, 413);
    let b; try { b = JSON.parse(raw); } catch (e) { return json({ error: "bad_json" }, 400); }
    const key = path === "/v1/mods" ? "modIds" : "fileIds";
    const ids = (Array.isArray(b && b[key]) ? b[key] : []).map(Number).filter((n) => Number.isInteger(n) && n > 0).slice(0, 50);
    if (!ids.length) return json({ error: "bad_request" }, 400);
    body = JSON.stringify(path === "/v1/mods" ? { modIds: ids, filterPcOnly: true } : { fileIds: ids });
    headers["content-type"] = "application/json";
  }
  const qs = cfQuery(path, url.searchParams).toString();
  const target = CF_API + path + (qs ? "?" + qs : "");
  const cache = caches.default;
  const cacheKey = req.method === "GET" ? new Request("https://cache.astral.internal/cf1" + path + "?" + qs) : null;
  if (cacheKey) { const hit = await cache.match(cacheKey); if (hit) return hit; }
  let r;
  try { r = await fetch(target, { method: req.method, headers, body }); }
  catch (e) { return json({ error: "cf_unreachable" }, 502); }
  if (r.status === 403 || r.status === 401) return json({ error: "cf_unavailable" }, 503);   // bad/missing key upstream
  if (r.status === 404) return json({ error: "not_found" }, 404);
  if (!r.ok) return json({ error: "cf_upstream", status: r.status }, 502);
  const data = await r.json().catch(() => null);
  if (!data) return json({ error: "cf_upstream" }, 502);
  const res = json(data, 200, { "cache-control": "public, max-age=300" });
  if (cacheKey) ctx.waitUntil(cache.put(cacheKey, res.clone()));
  return res;
}

export default {
  async fetch(req, env, ctx) {
    const url = new URL(req.url);
    const ip = req.headers.get("cf-connecting-ip") || "0";
    if (req.method === "OPTIONS") return json({}, 204);
    if (url.pathname === "/" || url.pathname === "/v1/health") return json({ ok: true, service: "astral-cosmetics" });
    if (url.pathname === "/v1/bug" && req.method === "POST") {
      if (limited("b:" + ip, 5, 600000)) return json({ error: "rate_limited" }, 429);
      const raw = await req.text();
      if (raw.length > 4096) return json({ error: "too_large" }, 413);
      let b; try { b = JSON.parse(raw); } catch (e) { return json({ error: "bad_json" }, 400); }
      const s = (v, n) => String(v == null ? "" : v).slice(0, n);
      const rec = { text: s(b.text, 600), mc: s(b.mc, 16), name: s(b.name, 32), mods: s(b.mods, 2000), t: Date.now() };
      if (rec.text.length < 3) return json({ error: "empty" }, 400);
      await env.COSMETICS.put("bug:" + rec.t + ":" + Math.random().toString(36).slice(2, 8), JSON.stringify(rec), { expirationTtl: 90 * 86400 });
      return json({ ok: true });
    }
    if (url.pathname === "/v1/stats" && req.method === "GET") {
      // giocatori Astral online adesso: conteggio reale delle presenze attive (scadono dopo 150 s)
      const cache = caches.default;
      const key = new Request("https://cache.astral.internal/stats/v1");
      const hit = await cache.match(key);
      if (hit) return hit;
      let online = 0, playing = 0, cursor;
      for (let i = 0; i < 20; i++) {
        const l = await env.COSMETICS.list({ prefix: "pr:", cursor, limit: 1000 });
        for (const k of l.keys) { online++; if (k.metadata && k.metadata.s === "game") playing++; }
        if (l.list_complete) break; cursor = l.cursor;
      }
      const res = json({ online, playing, at: Date.now() }, 200, { "cache-control": "public, max-age=60" });
      ctx.waitUntil(cache.put(key, res.clone()));
      return res;
    }
    if (url.pathname.startsWith("/cf/")) return cfProxy(req, env, ctx, url, ip);
    if (url.pathname.startsWith("/v1/friends") || url.pathname === "/v1/presence") {
      return friendsApi(req, env, ctx, url, ip);
    }
    if (url.pathname === "/v1/badges" && req.method === "GET") {
      // { badges: { <uuid>: "user"|"beta"|"plus"|"creator"|"staff"|"founder" } } - only verified Astral accounts appear
      if (limited("bd:" + ip, 120, 60000)) return json({ error: "rate_limited" }, 429);
      const list = [...new Set((url.searchParams.get("uuids") || "").split(",").map(normUuid).filter(Boolean))].slice(0, 100).sort();
      if (!list.length) return json({ badges: {} });
      const cache = caches.default;
      const key = new Request("https://cache.astral.internal/badges/" + await sha256(list.join(",")));
      const hit = await cache.match(key);
      if (hit) return hit;
      const [idx, ranks] = await Promise.all([loadIndex(env, false), loadRanks(ctx)]);
      const badges = {};
      const rest = [];
      for (const u of list) { if (idx[u]) badges[u] = rankOf(ranks, u); else rest.push(u); }
      // launcher-only users: a verified presence (pr:<uuid>, written only with a verified certificate) also counts
      await Promise.all(rest.slice(0, 50).map(async (u) => {
        const meta = await env.COSMETICS.getWithMetadata("pr:" + u);
        if (meta && meta.value) badges[u] = rankOf(ranks, u);
      }));
      const res = json({ badges }, 200, { "cache-control": "public, max-age=60" });
      ctx.waitUntil(cache.put(key, res.clone()));
      return res;
    }
    if (url.pathname !== "/v1/cosmetics") return json({ error: "not_found" }, 404);

    if (req.method === "GET") {
      if (limited("g:" + ip, 120, 60000)) return json({ error: "rate_limited" }, 429);
      const list = [...new Set((url.searchParams.get("uuids") || "").split(",").map(normUuid).filter(Boolean))].slice(0, 200).sort();
      if (!list.length) return json({ users: {} });
      const cache = caches.default;
      const key = new Request("https://cache.astral.internal/get2/" + await sha256(list.join(",")));
      const hit = await cache.match(key);
      if (hit) return hit;
      const [idx, ranks] = await Promise.all([loadIndex(env, false), loadRanks(ctx)]);
      const users = {};
      let off = null;
      for (const u of list) {
        // every entry in the index was published with a Mojang-verified certificate: rank is safe to attach
        if (idx[u]) { users[u] = Object.assign({}, idx[u], { rank: rankOf(ranks, u) }); continue; }
        if (u[12] === "3") {
          off = off || await offlineMap(idx);
          const r = off[u];
          if (r) { const { _id, ...rest } = r; users[u] = Object.assign(rest, { rank: rankOf(ranks, _id) }); }
        }
      }
      const res = json({ users }, 200, { "cache-control": "public, max-age=30" });
      ctx.waitUntil(cache.put(key, res.clone()));
      return res;
    }

    if (req.method === "POST") {
      if (limited("p:" + ip, 20, 60000)) return json({ error: "rate_limited" }, 429);
      const auth = req.headers.get("authorization") || "";
      const tok = auth.startsWith("Bearer ") ? auth.slice(7).trim() : "";
      if (!tok || tok.length > 4096) return json({ error: "unauthorized" }, 401);
      const raw = await req.text();
      if (raw.length > 4096) return json({ error: "too_large" }, 413);
      let body; try { body = JSON.parse(raw); } catch (e) { return json({ error: "bad_json" }, 400); }
      const prof = await verifyToken(tok, ctx);
      if (!prof) return json({ error: "unauthorized" }, 401);
      const uuid = normUuid(prof.id);
      if (!uuid) return json({ error: "unauthorized" }, 401);
      if (body.uuid && normUuid(body.uuid) !== uuid) return json({ error: "forbidden" }, 403);
      if (limited("w:" + uuid, 4, 60000)) return json({ error: "rate_limited" }, 429);
      const rec = { name: prof.name, cosmetics: clean(body.cosmetics), t: Date.now() };
      const idx = Object.assign({}, await loadIndex(env, true));
      const old = idx[uuid];
      const now = Date.now();
      for (const k of Object.keys(idx)) if (!idx[k] || now - (idx[k].t || 0) > TTL_MS) delete idx[k];
      if (old && old.name === rec.name && JSON.stringify(old.cosmetics) === JSON.stringify(rec.cosmetics) && now - (old.t || 0) < 6 * 3600 * 1000) {
        return json({ ok: true, uuid, unchanged: true });
      }
      idx[uuid] = rec;
      await env.COSMETICS.put(INDEX_KEY, JSON.stringify(idx));
      mem = idx; memAt = now;
      return json({ ok: true, uuid });
    }
    return json({ error: "method_not_allowed" }, 405);
  }
};
