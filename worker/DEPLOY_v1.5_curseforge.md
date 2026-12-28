# Worker change v1.5 - CurseForge proxy `/cf/*` (NOT DEPLOYED)

Status: code ready in `worker/worker.js` (on top of the still-undeployed v1.4 badges code; the live Worker is
`worker/worker.prev3.js`). Nothing was deployed and no CurseForge key exists anywhere in the repo or the launcher.
Until this is deployed **and** the secret is set, the launcher shows CurseForge as "not available yet" and uses Modrinth.

## What it does
* `GET /cf/v1/mods/search`, `/cf/v1/mods/{id}`, `/cf/v1/mods/{id}/description`, `/cf/v1/mods/{id}/files`,
  `/cf/v1/mods/{id}/files/{fileId}`, `/cf/v1/mods/{id}/files/{fileId}/download-url`, and `POST /cf/v1/mods`,
  `POST /cf/v1/mods/files` (batch, max 50 ids) are forwarded to `https://api.curseforge.com` with header
  `x-api-key: <CF_API_KEY>` added **server side**. Any other path or method -> 404 (never forwarded).
* Search is forced to `gameId=432` (Minecraft), `pageSize` <= 50, unknown query params dropped.
* No secret -> `503 {"error":"cf_unavailable"}`; upstream 401/403 (bad key) -> 503 `cf_unavailable`; rate limit 90/min/IP;
  GET responses edge-cached 5 min (`cache.astral.internal/cf1/...`).

## Deploy
1. Get a CurseForge API key (console.curseforge.com -> API keys). Never commit it.
2. Set it as a Worker **secret** (encrypted, not visible in code or in the dashboard after saving):
   ```bash
   npx wrangler secret put CF_API_KEY --name astral-cosmetics        # paste the key when prompted
   # or with the Cloudflare API:
   curl -X PUT "https://api.cloudflare.com/client/v4/accounts/$CF_ACCOUNT_ID/workers/scripts/astral-cosmetics/secrets" \
     -H "Authorization: Bearer $CF_API_TOKEN" -H "Content-Type: application/json" \
     --data "{\"name\":\"CF_API_KEY\",\"text\":\"$CF_API_KEY\",\"type\":\"secret_text\"}"
   ```
3. Upload the script (also deploys the v1.4 badge routes). `worker/meta.json` now has `"keep_bindings": ["secret_text"]`
   so a script upload does **not** wipe the secret:
   ```bash
   cp worker/worker.prev3.js /tmp/worker.live-backup.js            # rollback copy of what is live today
   curl -X PUT "https://api.cloudflare.com/client/v4/accounts/$CF_ACCOUNT_ID/workers/scripts/astral-cosmetics" \
     -H "Authorization: Bearer $CF_API_TOKEN" \
     -F "metadata=@worker/meta.json;type=application/json" \
     -F "worker.js=@worker/worker.js;type=application/javascript+module"
   ```
4. Verify:
   ```bash
   curl https://astral-cosmetics.anasmuhammad231700.workers.dev/v1/health
   curl "https://astral-cosmetics.anasmuhammad231700.workers.dev/cf/v1/mods/search?classId=6&gameVersion=1.21.11&modLoaderType=4&pageSize=3"
   curl -i https://astral-cosmetics.anasmuhammad231700.workers.dev/cf/v1/games     # must be 404
   ```
   The launcher picks CurseForge up automatically (it re-checks availability; no launcher update needed).
5. Copy the deployed file to `main:worker/worker.js` for reference.

## Tests
`node worker/test/cf-proxy.test.mjs` (fetch/cache mocked): no secret -> 503, key header added server side, gameId forced,
allow-list enforced, batch ids sanitised, upstream 403 -> 503, existing routes untouched. `node worker/test/badges.test.mjs` still passes.
