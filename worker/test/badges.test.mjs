// node worker/test/badges.test.mjs  - offline test of the v1.4 rank badge paths (KV, cache and fetch mocked)
import assert from "node:assert";
const store = new Map();
globalThis.caches = { default: { match: async () => undefined, put: async () => {} } };
const FOUNDER = "72856044167848e8b44fd14baabff204", STAFF = "11111111111111111111111111111111", NOBODY = "22222222222222222222222222222222", LAUNCHER = "33333333333333333333333333333333";
let ranksOk = true;
globalThis.fetch = async (u) => {
  if (String(u).includes("ranks.json")) {
    if (!ranksOk) return new Response("nope", { status: 404 });
    return new Response(JSON.stringify({ ranks: { [STAFF]: "staff", [NOBODY]: "staff", bad: "staff", [LAUNCHER]: "creator", "44444444444444444444444444444444": "hacker" } }));
  }
  throw new Error("unexpected fetch " + u);
};
store.set("index:v1", JSON.stringify({ [FOUNDER]: { name: "Founder", cosmetics: {}, t: Date.now() }, [STAFF]: { name: "Staffer", cosmetics: {}, t: Date.now() } }));
store.set("pr:" + LAUNCHER, JSON.stringify({ name: "L", state: "launcher" }));
const env = { COSMETICS: {
  get: async (k, o) => { const v = store.get(k); return v == null ? null : (o && (o.type === "json" || o === "json") ? JSON.parse(v) : v); },
  getWithMetadata: async (k) => ({ value: store.get(k) ?? null, metadata: null }),
  put: async (k, v) => store.set(k, v), list: async () => ({ keys: [], list_complete: true })
} };
const ctx = { waitUntil() {} };
const w = (await import("../worker.js")).default;
const get = async (p) => (await w.fetch(new Request("https://x" + p), env, ctx)).json();

let d = await get(`/v1/cosmetics?uuids=${FOUNDER},${STAFF},${NOBODY}`);
assert.equal(d.users[FOUNDER].rank, "founder");
assert.equal(d.users[STAFF].rank, "staff");
assert.equal(d.users[NOBODY], undefined, "unverified uuid must not appear even if listed in ranks.json");
d = await get(`/v1/badges?uuids=${FOUNDER},${STAFF},${NOBODY},${LAUNCHER}`);
assert.deepEqual(d.badges, { [FOUNDER]: "founder", [STAFF]: "staff", [LAUNCHER]: "creator" });
console.log("ok: ranks attached only to verified accounts");
