// node worker/test/cf-proxy.test.mjs  - offline test of the v1.5 CurseForge proxy (fetch + cache mocked)
import assert from "node:assert";
globalThis.caches = { default: { match: async () => undefined, put: async () => {} } };
const seen = [];
globalThis.fetch = async (u, init = {}) => {
  seen.push({ u: String(u), init });
  if (String(u).startsWith("https://api.curseforge.com/")) {
    if (init.headers["x-api-key"] === "BAD") return new Response("forbidden", { status: 403 });
    return new Response(JSON.stringify({ data: [{ id: 1, name: "Mod" }], pagination: { totalCount: 1 } }));
  }
  throw new Error("unexpected fetch " + u);
};
const w = (await import("../worker.js")).default;
const ctx = { waitUntil() {} };
const call = (p, env, init) => w.fetch(new Request("https://x" + p, init), env, ctx);

// 1) no secret -> 503 cf_unavailable, nothing forwarded
let r = await call("/cf/v1/mods/search?searchFilter=sodium", {});
assert.equal(r.status, 503); assert.equal((await r.json()).error, "cf_unavailable"); assert.equal(seen.length, 0);
console.log("ok  no CF_API_KEY -> 503 cf_unavailable");
// 2) key added server side, gameId forced to Minecraft, unknown params dropped, pageSize clamped
r = await call("/cf/v1/mods/search?searchFilter=sodium&gameId=1&pageSize=999&evil=1&modLoaderType=4", { CF_API_KEY: "K" });
assert.equal(r.status, 200);
const u = new URL(seen.at(-1).u);
assert.equal(u.searchParams.get("gameId"), "432"); assert.equal(u.searchParams.get("pageSize"), "50");
assert.equal(u.searchParams.get("evil"), null); assert.equal(seen.at(-1).init.headers["x-api-key"], "K");
console.log("ok  search forwarded with key header, gameId=432, pageSize<=50, unknown params dropped");
// 3) routes outside the allow-list are 404 and never forwarded
const before = seen.length;
for (const p of ["/cf/v1/games", "/cf/v1/mods/abc", "/cf/v1/categories", "/cf/v1/mods/search/x", "/cf/v1/mods/1/files/2/../../x"]) {
  r = await call(p, { CF_API_KEY: "K" }); assert.equal(r.status, 404, p);
}
r = await call("/cf/v1/mods/123", { CF_API_KEY: "K" }, { method: "DELETE" }); assert.equal(r.status, 404);
assert.equal(seen.length, before); console.log("ok  non-allow-listed routes/methods -> 404, not forwarded");
// 4) allowed file routes
for (const p of ["/cf/v1/mods/394468", "/cf/v1/mods/394468/files?gameVersion=1.21.11&modLoaderType=4", "/cf/v1/mods/394468/files/555", "/cf/v1/mods/394468/files/555/download-url"]) {
  r = await call(p, { CF_API_KEY: "K" }); assert.equal(r.status, 200, p);
}
console.log("ok  mod / files / file / download-url routes");
// 5) POST batch: ids sanitised
r = await call("/cf/v1/mods", { CF_API_KEY: "K" }, { method: "POST", body: JSON.stringify({ modIds: [1, "2", -3, "x"] }) });
assert.equal(r.status, 200); assert.deepEqual(JSON.parse(seen.at(-1).init.body).modIds, [1, 2]);
console.log("ok  POST /v1/mods batch sanitised");
// 6) upstream rejects the key -> launcher sees cf_unavailable (graceful "not available yet")
r = await call("/cf/v1/mods/search", { CF_API_KEY: "BAD" });
assert.equal(r.status, 503); console.log("ok  upstream 403 -> 503 cf_unavailable");
// 7) existing routes still work
r = await call("/v1/health", {}); assert.equal((await r.json()).ok, true); console.log("ok  /v1/health untouched");
