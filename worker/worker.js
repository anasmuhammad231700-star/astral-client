// Astral Client - cosmetics sync Worker (Cloudflare Workers + KV binding "COSMETICS")
const MC_PROFILE = "https://api.minecraftservices.com/minecraft/profile";
const CAPES = new Set(["none","starry","nebula","aurora","gradient","logo","italy","violet","italia","synthwave"]);
const INDEX_KEY = "index:v1";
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
    halo: !!c.halo, haloColor: (c.haloColor | 0)
  };
}
async function sha256(s) {
  const d = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(s));
  return [...new Uint8Array(d)].map(b => b.toString(16).padStart(2, "0")).join("");
}
async function loadIndex(env, fresh) {
  if (!fresh && mem && Date.now() - memAt < 20000) return mem;
  const v = await env.COSMETICS.get(INDEX_KEY, fresh ? { type: "json" } : { type: "json", cacheTtl: 60 });
  mem = v && typeof v === "object" ? v : {};
  memAt = Date.now();
  return mem;
}
async function verifyToken(tok, ctx) {
  const cache = caches.default;
  const key = new Request("https://cache.astral.internal/tok/" + await sha256(tok));
  const hit = await cache.match(key);
  if (hit) return hit.json();
  const r = await fetch(MC_PROFILE, { headers: { authorization: "Bearer " + tok, accept: "application/json" } });
  if (!r.ok) return null;
  const p = await r.json().catch(() => null);
  if (!p || !p.id || !p.name) return null;
  const prof = { id: p.id, name: p.name };
  ctx.waitUntil(cache.put(key, new Response(JSON.stringify(prof), { headers: { "cache-control": "max-age=600" } })));
  return prof;
}

export default {
  async fetch(req, env, ctx) {
    const url = new URL(req.url);
    const ip = req.headers.get("cf-connecting-ip") || "0";
    if (req.method === "OPTIONS") return json({}, 204);
    if (url.pathname === "/" || url.pathname === "/v1/health") return json({ ok: true, service: "astral-cosmetics" });
    if (url.pathname !== "/v1/cosmetics") return json({ error: "not_found" }, 404);

    if (req.method === "GET") {
      if (limited("g:" + ip, 120, 60000)) return json({ error: "rate_limited" }, 429);
      const list = [...new Set((url.searchParams.get("uuids") || "").split(",").map(normUuid).filter(Boolean))].slice(0, 200).sort();
      if (!list.length) return json({ users: {} });
      const cache = caches.default;
      const key = new Request("https://cache.astral.internal/get/" + await sha256(list.join(",")));
      const hit = await cache.match(key);
      if (hit) return hit;
      const idx = await loadIndex(env, false);
      const users = {};
      for (const u of list) if (idx[u]) users[u] = idx[u];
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
