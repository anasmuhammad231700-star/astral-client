# Astral Client launcher v1.5.0 — changes / modifiche (branch `v1.5-launcher`)

Base: branch `badges` (source-v1.4.0). Only `src1/` and `worker/` touched. No release, no `update.json`, no push, Worker not deployed.
Solo `src1/` e `worker/`. Nessuna release, nessun `update.json`, nessun push, Worker non pubblicato.

---------------------------------------------------------------------------------------------------
## 0. URGENT FIX — OneClient (Polyfrost) opening instead of Astral / FIX URGENTE — si apriva OneClient

**EN — Cause.** The mod-pack data (`src1/src/lib/oneclient-bundles.json`) came from Polyfrost's OneClient catalog. Its packs
installed **OneConfig** (Modrinth `AibBIVmj`, hidden library in every pack) plus ~30 Polyfrost mods and ~30 mods that require
OneConfig. OneConfig takes over **Right Shift** and shows its OneClient/OneConfig UI instead of Astral's menu.

**Fix (all three versions 1.8.9 / 1.21.11 / 26.4):**
1. **Never installed.** New `src1/src/lib/polyfrost.js`: blocks OneConfig, every project of the Polyfrost organization on Modrinth
   (`ej1CryYY`, 32 projects), every project in the catalog that *requires* OneConfig/Polyfrost (31, verified against the Modrinth
   API on 2026-12-28), any slug/title/author matching polyfrost/oneconfig/oneclient/polyui, and Polyfrost GitHub downloads.
   Applied in: pack catalog (filtered at load, plus a defensive filter in `installPlan` and in `syncMods`; disk cache bumped to
   `bundles-cache-v3.json` so stale cached catalogs are ignored), launch-time dependency resolver (OneConfig and anything requiring
   it is dropped, dependents fall in cascade), mod browser search/plan (Modrinth and CurseForge), FPS Boost list.
2. **Removed at every launch.** Before mods are synced, `polyfrost.quarantine(gameDir)` scans the instance `mods/` folder (file
   name + `fabric.mod.json` id/authors/contact/depends) and **moves** OneConfig/Polyfrost/OneConfig-dependent jars to
   `<instance>/mods-disabled-polyfrost/` (never deleted). Other jars, user mods and Astral HUD are not touched. The user gets a
   toast ("Removed N OneConfig-based mods...").
3. **No OneClient wording.** Data file renamed to `src1/src/lib/astral-bundles.json` and stripped of all Polyfrost entries;
   packs are named "Astral HUD / Performance / QoL / Utility / SkyBlock". UI/i18n: tab "Pacchetti Astral" / "Astral packs",
   all subtitles/toasts rewritten (it + en). No "OneClient" string is left in UI, i18n or pack data.
4. **Test:** `src1/test/polyfrost.test.js` (7 checks: shipped data clean on every version, sanitize drops OneConfig + dependents +
   Polyfrost GitHub jars, stale-cache install plan, browser search/plan on 1.8.9/1.21.11/26.4, FPS Boost list, launch resolver,
   quarantine moves only Polyfrost jars).
Effect on content: the 1.8.9 packs shrink a lot (Polyfrost made most 1.8.9 Ornithe mods): HUD 3, Performance 13, QoL 9, Utility 4.

**IT — Causa e fix.** I dati dei pacchetti venivano dal catalogo OneClient di Polyfrost e installavano OneConfig (che si prende
Right Shift e mostra OneClient). Ora OneConfig, le mod Polyfrost e quelle che le richiedono non si installano mai (pacchetti,
browser, FPS Boost, dipendenze), a ogni avvio i loro jar vengono spostati in `mods-disabled-polyfrost/` (mai cancellati, le mod
dell'utente restano), i pacchetti si chiamano "Pacchetti Astral" e non resta nessuna scritta OneClient. Test: `test/polyfrost.test.js`.

**Follow-up (29 Dec 2026).** Opening every jar of the pack catalog (all versions) found one more file that requires OneConfig in its
`fabric.mod.json` while Modrinth's metadata does not say so: BetterHurtCam 1.15.3+mc1.8.9-ornithe (QoL 1.8.9, now 8 mods). Removed
from the data and blocked by sha1 in `polyfrost.js` (`BLOCKED_FILE_SHA1`). / Aprendo tutti i jar del catalogo è emerso un altro file
che richiede OneConfig (BetterHurtCam 1.8.9 Ornithe): tolto dai dati e bloccato per sha1.

---------------------------------------------------------------------------------------------------
## 1. Mod browser (Mod > Esplora / Explore)

* Source selector **Modrinth / CurseForge**. Modrinth via the public API. CurseForge only through our Worker proxy
  (`/cf/*`, key in Worker secret `CF_API_KEY`, see `worker/DEPLOY_v1.5_curseforge.md`). No key in the launcher or repo.
  If the proxy is missing/failing (today: Worker not deployed) the tab shows "CurseForge non è ancora disponibile / not available
  yet" with a "Browse Modrinth" button and a "Presto/Soon" tag on the source.
* Results filtered by the profile's **game version and loader** (Fabric / Legacy Fabric) on all three versions; a compact version
  switcher (1.8.9 / 1.21.11 / 26.4) sits in the toolbar (changes the profile version, like Home).
* Real data only: icon, title, author, description, downloads, last update, categories come from the live APIs.
  Sort (relevance, most downloaded, recently updated, newest), category filter (Modrinth), "Load more" pagination.
* Detail dialog: stats, description, compatibility line with the exact version number that will be installed, "What gets
  installed" (mod + required dependencies; Fabric API required by CurseForge mods is marked "Included" and taken from Modrinth
  to avoid duplicate jars), open on Modrinth/CurseForge, install/uninstall/update.
* **Updates:** installed browser mods are compared with the best file for the current version; banner "N updates available ·
  Update all", per-card "Update" tag, update button in Installed. Old file removed when a project moves to a new file.
* Every download is hash-verified: Modrinth sha1 + sha512, CurseForge sha1; CurseForge files only from `*.forgecdn.net`; mods whose
  author forbids third-party download show a clear error. Cheat filter and Polyfrost filter apply to both sources.
* CurseForge files are pinned per version (stored with `mcVersion`): used only when the profile is on that version (shown greyed
  otherwise). Modrinth mods keep re-resolving per version at launch (as before).
* New IPC: `mods:sources|search|project|plan|install|uninstall|updates`. Old `modrinth:*` channels kept (resource packs use them).
* Files: `src1/src/lib/modsources.js`, `src1/src/lib/curseforge.js`, `modrinth.js` (sort/category/project/sha512), `main.js`,
  `preload.js`, `renderer.js`, `index.html`, `styles.css`. Worker: `/cf/*` proxy in `worker/worker.js`, `meta.json` keeps secrets.

## 2. FPS Boost (Mod > FPS Boost, + chip on Home)

* Reads `perf-mods.json` bundled in the app (`src1/perf-mods.json`, synced from the repo-root file of branch `v1.5-mods` with
  `node src1/tools/sync-perf-mods.js`; the current copy is that branch's file generated 2026-12-28). Parser accepts schema 1
  (`versions.<v>.{loader,mods}`, `defaultEnabled`, pinned `versionId`, `description.{en,it}`, dependency entries via
  `requiredBy`) and the flat schema from the brief; missing/broken file = FPS Boost shows "N/D / N/A", no crash.
* **Off by default** (standing rule "no automatic FPS profiles"). When on: recommended mods start selected, each one can be
  switched off, dependency entries (Fabric API, Cloth Config) are not shown and are installed only when needed.
* At Play the selected mods are passed to the existing resolver as roots with their **pinned Modrinth version** (falls back to the
  best compatible version if the pin no longer matches), dependencies included, downloaded from the Modrinth CDN with **sha1 +
  sha512 verification**, placed in the instance `mods/`. With VulkanMod on, Sodium-family mods are skipped (they conflict).
* Mod rows show the real Modrinth icon; description = perf-mods.json text in the UI language, else Modrinth's own description.
* The old "FPS Boost Mode" (options.txt tuning, key `fps-boost-mode`) is kept and shown in the same tab under "Game settings".
* Files: `src1/src/lib/perfmods.js`, `mods.js` (perfRoots, pinned roots, sha512), `net.js` (sha512), `settings.js`
  (`profile.fpsBoost`), `main.js` (`fpsboost:get|set`), renderer/CSS.

## 3. Game Boost (Settings > Game Boost, Windows only, off by default)

* When on, pressing Play first lists the **real running apps** (PowerShell `Get-Process`: only processes with a visible window in the
  user's session, grouped per app, with RAM). Never listed: Windows/system processes and anything under `C:\Windows`, security
  software/VPN/password managers, GPU/audio/peripheral drivers and utilities, the launcher itself, Java/Minecraft; Discord only if
  "Include Discord" is on. Nothing is pre-selected; "Skip"/Esc launches without closing anything.
* Confirmed apps are closed **gracefully** (`CloseMainWindow`, like clicking X). Apps still open after ~6 s are listed and only a
  second explicit confirmation force-closes them (`taskkill /T /F`). The main process accepts only app keys from the last scan,
  never raw PIDs from the UI.
* After the game starts: `javaw` priority -> **High** (`os.setPriority`, never Realtime). Optional "High performance power plan":
  saves the current plan, switches with `powercfg /setactive`, restores it when the game closes, when the launcher quits, and at
  the next start if the launcher crashed (state in `userData/gameboost-state.json`). If the plan does not exist on the PC, it is
  left unchanged and the user is told.
* Hidden on macOS/Linux (settings group, Home chip, palette entry).
* Files: `src1/src/lib/gameboost.js`, `main.js` (`gameboost:scan|close`, launch hooks), `settings.js` (`gameBoost`,
  `gameBoostPowerPlan`, `gameBoostDiscord`), renderer/CSS.

## 4. Discord

* Sidebar button (above the account), Home card under "Quick join", About button in Settings, palette entry; all open
  **https://discord.gg/xtnah3SAXJ**.
* Checked with the Discord API (bot token from the vault, injected by the environment, never printed): invite `xtnah3SAXJ` on guild
  1586376958848270419, channel "benvenuto-welcome", `max_uses 0`, `max_age 0`, `temporary false`, `expires_at null`
  -> permanent and unlimited, so no new invite was created.

## 5. Polish / other
* Home: "FPS Boost" and "Game Boost" (Windows) quick toggles above Play; news card for 1.5.
* Tabs: "Pacchetti Astral", Installed list with icons, source badge (Modrinth/CurseForge), update button.
* Fix: on first run the auto-created "Default" profile is now saved immediately (before, every settings load generated a new id,
  so the first profile action — packs, FPS Boost, mods — created a duplicate profile).
* `package.json` version 1.5.0, `npm test`, `npm run test:live`, `npm run sync-perf-mods` scripts. "Mostra badge Astral" toggle
  and all existing settings/ids/IPC kept (idcheck: 0 ids lost). i18n it/en: 528 keys each, identical sets.

---------------------------------------------------------------------------------------------------
## Verification / Verifica

| What | How | Result |
|---|---|---|
| Unit tests | `cd src1 && npm test` (badges, modsources, perfmods, gameboost, polyfrost) | 37 checks pass |
| Worker tests | `node worker/test/cf-proxy.test.mjs`, `node worker/test/badges.test.mjs` | pass |
| **Real network** (no mocks) | `cd src1 && npm run test:live` | Modrinth search + plan on 1.8.9/1.21.11/26.4; FPS Boost resolved and **downloaded real jars** with sha512 verified, each a real Fabric mod: 1.8.9 = Phosphor Legacy + Windows Priority Boost; 1.21.11 and 26.4 = Sodium, Lithium, FerriteCore, ImmediatelyFast, Entity Culling, Dynamic FPS + Fabric API |
| Real launch path | `syncMods()` called directly with FPS Boost on, 1.8.9 and 26.4, temp instance | real jars installed in `mods/`, stale jar removed |
| Main process smoke | `main.js` loaded under Node with a stubbed `electron`; IPC handlers called | live Modrinth search, FPS Boost get/set, packs catalog (no Polyfrost), OneConfig plan refused, CurseForge = `cf_unavailable` |
| Syntax / ids / i18n | `node --check`, `idcheck.js`, key-set compare | OK |
| UI | headless Chromium screenshots with a preview harness (outside the repo, `work/v15launcher/harness`; browser results fed from a live Modrinth fixture) | 0 page errors |
| app.asar | `npx @electron/asar pack src1 …` -> `work/v15launcher/out/app.asar` (sha256 ae5a455c3f753586…) | builds |

### Untested / Non testato
* **No real Windows run and no real Electron run** (Linux sandbox). Untested: Game Boost process listing/closing/priority/power plan
  on Windows (logic tested with mocked `powershell`/`powercfg`/`taskkill`), the Electron window itself, the Microsoft login, an
  actual Minecraft start with the new mods (jars were downloaded and verified, not loaded by Minecraft).
* **CurseForge end-to-end:** the Worker proxy is not deployed and no API key exists, so CurseForge was tested only with mocked
  responses; the launcher today shows "not available yet". Response mapping follows the public CurseForge API docs.
* Mod icons in the screenshots did not load (sandbox browser had no access to the CDN); they load from `cdn.modrinth.com` /
  `media.forgecdn.net` (allowed in the CSP) in the app.
* `make-release.sh` packs all of `src1/`, so `src1/test/` (with its fixtures) also ends up in `app.asar`. Tests are never
  required by the app. Before a release run `node src1/tools/sync-perf-mods.js` (not wired into `make-release.sh`, which is
  outside `src1/`).
* Game Boost deny list is name/path based: an unusual security or driver tool with an unknown name could still be listed
  (it would still need the user's explicit selection).
