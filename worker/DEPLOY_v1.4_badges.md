# Worker change v1.4 - rank badges (NOT DEPLOYED YET)

Status: code ready in `worker/worker.js` (previous live code kept as `worker/worker.prev3.js`).
Deploy was blocked: no Cloudflare API token in this environment. The launcher and mods work without it
(fallback chain below), so the deploy can happen any time.

## What changed
* `GET /v1/cosmetics?uuids=...` - each returned user now carries `"rank"` (`user|beta|plus|creator|staff|founder`).
  Users only appear here if they published with a Mojang-verified certificate, so ranks are only ever attached to
  verified accounts. Offline-mode UUIDs map back to the premium UUID for the rank. Edge-cache key bumped to `get2/`.
* `GET /v1/badges?uuids=a,b,...` (max 100, no auth) - `{ "badges": { "<uuid>": "<rank>" } }`, only for UUIDs in the
  verified index or with a live verified presence (`pr:<uuid>`). Used by the launcher.
* `GET /v1/friends` - each row has `rank` (only for friends with a verified presence / `seen`), `me.rank`.
* Ranks come from **one place**: `ranks.json` on GitHub Pages
  (`https://anasmuhammad231700-star.github.io/astral-client/ranks.json`, file on branch `main`), cached 5 min.
  Built-in fallback: founder UUID only.

## Deploy
```bash
cp worker/worker.js worker/worker.prev4.js   # keep rollback copy of what is live first if it differs
curl -X PUT "https://api.cloudflare.com/client/v4/accounts/$CF_ACCOUNT_ID/workers/scripts/astral-cosmetics" \
  -H "Authorization: Bearer $CF_API_TOKEN" \
  -F "metadata=@worker/meta.json;type=application/json" \
  -F "worker.js=@worker/worker.js;type=application/javascript+module"
curl https://astral-cosmetics.anasmuhammad231700.workers.dev/v1/health
curl "https://astral-cosmetics.anasmuhammad231700.workers.dev/v1/badges?uuids=72856044167848e8b44fd14baabff204"
```
Token scopes: Workers Scripts:Edit (+ account id). Never commit the token. Copy the deployed file to `main:worker/worker.js`.

## Tests
`node worker/test/badges.test.mjs` (KV/cache/fetch mocked): ranks attached only to verified accounts.

## Client fallback while the Worker is old
Mods: worker `rank` field -> ranks.json -> `config/astralclient/ranks-cache.json` -> built-in founder -> white.
Launcher: `/v1/badges` -> ranks.json -> `userData/badges-cache.json` -> built-in founder -> white.
