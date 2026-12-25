# Astral Client — Developer Handover (state: v1.1.0, 25 Dec 2026)

This document is written so that another developer (or AI agent) can pick the project up cold.
Read it top to bottom once; afterwards use the section headings as a reference.

---------------------------------------------------------------------------------------------------
## 1. What the project is

Astral Client is a free, Lunar-style Minecraft Java client for Windows, made of four parts:

| Part | Where | What it is |
|---|---|---|
| **Launcher** | `src1/` | Electron 33 app (Node/JS, no framework). Official Microsoft login (`msmc`), legal game download from Mojang (`minecraft-launcher-core`), Fabric/Legacy Fabric setup, performance mods from Modrinth, friends/presence, RAM selector, self-updating from GitHub Releases. UI language: Italian + English (`src1/src/i18n/`). |
| **In-game mod "Astral HUD"** | `hud-1.8.9/`, `hud-1.21.11/`, `hud-26.4/` | One Fabric mod per Minecraft version (same feature set, three code bases): ~70 HUD/PvP/visual/utility modules, Right-Shift home/menu, HUD editor, cosmetics (capes, wings, halo, hats, bodywear, auras, pet "Mini-Me", emotes), share codes, bug report. Jar names: `astral-hud-0.5.0-mc<MC>.jar`. |
| **Cosmetics/social backend** | `worker/` | Cloudflare Worker `astral-cosmetics` + KV namespace `COSMETICS`. Public URL `https://astral-cosmetics.anasmuhammad231700.workers.dev`. |
| **Installer + website** | `installer/`, `site/` | NSIS installer (`astral.nsi`), static landing page (GitHub Pages, served from branch `main`). |

Supporting material: `cosmetics/` (art + machine-readable spec), `branding/v1.1/` (logo, icons, generators), many `*.md` change notes at the root.

GitHub repo: `https://github.com/anasmuhammad231700-star/astral-client` (public).

### Branches — IMPORTANT
* **`main`** = GitHub Pages site. It contains ONLY `index.html` (live website), `api.json`, `README.md`, `worker/worker.js` (copy).
  **Do not replace or delete `main`'s content.** The in-game mods fetch
  `https://anasmuhammad231700-star.github.io/astral-client/api.json` (`{"api":"https://astral-cosmetics…workers.dev"}`)
  to discover the backend URL (`CosmeticsSync.CONFIG_URL`). This indirection lets the backend move without a mod update.
  The website on `main` (`index.html`, v1.0.1 banner) is **newer** than `site/index.html` in the source branch (v0.8.1 banner);
  treat `main:index.html` as the canonical site.
* **`source`** = full source code (this branch). Tag **`source-v1.1.0`** marks the source state that produced release v1.1.0.
* Release tags `v0.6.0-beta … v1.1.0` were created by the release script with `target_commitish: main`, so they point at
  `main` (site) commits, not at source commits. Do not move them (they back the published releases).

---------------------------------------------------------------------------------------------------
## 2. Repository layout (branch `source`)

```
src1/                 Launcher (Electron app root that gets packed into app.asar)
  package.json        version (drives updates!), deps, "astralUpdate": {"repo": "anasmuhammad231700-star/astral-client"}
  bootstrap.js        entry point: boots the newest downloaded app-<ver>.asar from <userData>/updates, with rollback
  main.js             main process: windows, splash/update check, accounts, launch, IPC, presence
  preload.js          IPC bridge
  src/index.html, renderer.js, styles.css, splash.html, i18n/ (it/en, identical key sets)
  src/lib/            updater.js, accounts.js, mods.js (mod sync, Astral jar selection), fabric.js, java.js, modrinth.js,
                      social.js (friends API), settings.js, versions.js, bundles.js, ...
  tools/make-update.js  writes update.json (version, notes, sha256/size of app.asar, sha256 of each astral-hud jar)
  assets/             icon.ico/png, logo/, fonts/ (Inter)
hud-1.8.9/            Legacy Fabric (MC 1.8.9, Java 8 target). BUILD_NOTES.md = module list + history. verify/ = mixin audit
hud-1.21.11/          Fabric (MC 1.21.11, Mojang mappings, Java 21 target)
hud-26.4/             Fabric (MC 26.4 unobfuscated, Java 25 target). PORT_NOTES.md = API differences vs 1.21.11
remap121/             old helper project used once to remap the 0.4.0 1.21.1 jar (historical)
worker/               worker.js (live code), meta.json (upload metadata: KV binding), ns.json (KV namespace info),
                      worker.prev*.js (previous versions, rollback reference)
installer/            astral.nsi + astral.ico, wizard.bmp, header.bmp, license.txt
site/                 older copy of the landing page (see "Branches")
cosmetics/            COSMETICS_SPEC.md (single source of truth), geometry.json, textures, src/*.py generators, previews/
branding/v1.1/        logo SVG masters, PNG/ICO exports, installer art, src/ generators, src/exe-icon/patch.mjs (exe icon patch)
tools/                up-release.sh (GitHub release upload), g.sh (Gradle wrapper), audit/MixinAudit.java
make-release.sh       builds the release payload (see §5)
audit121.sh, audit264.sh  mixin audits for the 1.21.11 / 26.4 jars
polish2/, redesign189/, v11home/, v11menu/, *.py at root   one-off patch/screenshot scripts from past passes (history)
RELEASE_v1.1.0.md, CHANGES_v1.1_*.md, DESIGN_SYSTEM.md, FEATURES_*.md, GUI_*.md, NEW_MODULES*.md, SHARE_CODE_FORMAT.md   notes
```

Not in git (see `.gitignore`): `node_modules/`, Gradle caches/`build/`/`run/`, `out/` (built jars, zips, exe), `*.jar`, `*.exe`,
`*.asar`, `*.zip`, `bak/`, `app/` (Electron runtime), JDKs/Gradle distributions, `__pycache__`.

**Hard-coded paths:** most scripts (`make-release.sh`, `tools/*.sh`, `audit*.sh`, `hud-1.8.9/g.sh`, `v11*/…`, branding/py scripts)
set `W=/workspace/projects/ae56835d-bceb-41a7-bcd9-ff1433e71267/work` — the original workspace root. On a new machine, replace
that path (one `sed` over the repo) or create a symlink with that path to your checkout.

---------------------------------------------------------------------------------------------------
## 3. Toolchain

| Tool | Version used | Notes |
|---|---|---|
| JDK 21 | Temurin 21 | runs Gradle for 1.8.9 (`hud-1.8.9/g.sh`), compiles 1.21.11 (`release = 21`) |
| JDK 25 | Temurin 25 | needed for 26.4 (`release = 25`); `tools/g.sh` runs Gradle on JDK 25 for both 1.21.11 and 26.4 |
| Gradle | 9.9.4 (1.21.11, 26.4) / 9.4.0 (1.8.9) | no Gradle wrapper is committed; download the distribution into `tools/gradle-9.9.4/` and `hud-1.8.9/tools/gradle-9.4.0/` or use a system Gradle of those versions |
| Fabric Loom | 1.20.2 (`fabric-loom-remap` for 1.21.11, `fabric-loom` for 26.4) | Legacy Looming 1.16.1 for 1.8.9 |
| Node.js | 22.x | for asar packing, `make-update.js`, worker tests |
| Electron | 33.4.11 (Windows x64 runtime) | not built from source; see §4.2 |
| NSIS | makensis 3.x (`apt install nsis`) | installer |
| 7-Zip | `7zz` | `make-release.sh` uses `/tmp/arm/7zz` (an arm64 build was used; any 7zz/zip works) |
| Python 3 + Pillow | | cosmetics/branding generators only |

Mod versions (gradle.properties):
* 1.8.9: yarn build 604, loader 0.18.3, legacy-fabric-api 1.13.5+1.8.9
* 1.21.11: loader 0.20.1, fabric-api 0.141.7+1.21.11, Mojang official mappings
* 26.4: loader 0.20.1, fabric-api 0.169.4+26.4, no mappings (unobfuscated), access widener namespace `official`

---------------------------------------------------------------------------------------------------
## 4. How to build each part

### 4.1 Astral HUD mods (Gradle)

**GRADLE_USER_HOME workaround:** the original workspace was on a FUSE filesystem where Gradle could not load its native
libraries (and was very slow). Always put `GRADLE_USER_HOME` and the project cache dir on a local disk (`/tmp/...`).
On a normal local disk this is not necessary, but keep the caches out of the repo either way.

```bash
# 1.21.11 and 26.4 (JDK 25 runs Gradle; local caches)
export JAVA_HOME=$PWD/tools/jdk25; export PATH=$JAVA_HOME/bin:$PATH
export GRADLE_USER_HOME=/tmp/gh
cd hud-1.21.11 && ../tools/gradle-9.9.4/bin/gradle --console=plain --project-cache-dir /tmp/pc-hud-1.21.11 build -x test
#   -> hud-1.21.11/build/libs/astral-hud-0.5.0-mc1.21.11.jar
cd ../hud-26.4  && ../tools/gradle-9.9.4/bin/gradle --console=plain --project-cache-dir /tmp/pc-hud-26.4 build -x test
#   -> hud-26.4/build/libs/astral-hud-0.5.0-mc26.4.jar
# (equivalent helper: v11menu/g-local.sh hud-26.4 build -x test)

# 1.8.9 (Legacy Looming; JDK 21; build dir is forced to /tmp/build189 in build.gradle)
cd hud-1.8.9 && ./g.sh build          # uses ../tools/jdk21, tools/gradle-9.4.0, GRADLE_USER_HOME=/tmp/gh189
#   -> /tmp/build189/libs/astral-hud-0.5.0-mc1.8.9.jar
```
Then copy the three jars to `out/astral-hud-0.5.0-mc{1.8.9,1.21.11,26.4}.jar` (that is where `make-release.sh` reads them).

Mixin audits (catch broken injection targets without starting the game):
`./audit121.sh`, `./audit264.sh 500` (need the Loom caches in `/tmp/gradle-home` or adjust the paths) and
`hud-1.8.9/verify/audit.sh <jar>`. Expected result: `FAIL=0`.

`fabric.mod.json` gets `${version}` from `mod_version`. **Keep the file names at `0.5.0`** (see §5, "why the jar names never change").

### 4.2 Launcher (Electron)

There is no Electron build step: the launcher is the prebuilt Electron 33.4.11 Windows runtime (`app/`, not in git) plus
`resources/app.asar` packed from `src1/`.

* `app/` = `Astral Client.exe` (renamed `electron.exe`, icon patched with `branding/v1.1/src/exe-icon/patch.mjs` via `resedit`),
  Chromium DLLs/paks, `resources/elevate.exe`, `resources/bundled-mods/`. Easiest way to get it on a new machine:
  download `AstralClient-Windows.zip` from the latest release and extract the `AstralClient-<ver>/` folder as `app/`
  (it is exactly `app/` + the current `app.asar` + bundled mods). Alternatively take the official
  `electron-v33.4.11-win32-x64.zip`, rename `electron.exe` to `Astral Client.exe` and patch its icon.
* Dependencies: `src1/node_modules` is not committed and is packed into the asar. Installed versions:
  `adm-zip 0.4.16`, `minecraft-launcher-core 3.18.2`, `msmc 5.0.5` (+ `node-fetch 2.7.0` transitively).
  `cd src1 && npm install --omit=dev` (no lockfile exists — pin these exact versions), or, for a byte-identical tree,
  extract `node_modules` from the released `app.asar`: `npx @electron/asar extract app.asar /tmp/x && cp -r /tmp/x/node_modules src1/`.
* Pack: `npx --yes @electron/asar pack src1 <dest>/resources/app.asar`.
* Quick checks used so far: `node --check src1/main.js src1/preload.js src1/src/renderer.js`, `node idcheck.js`
  (no element id lost in index.html), headless Chromium screenshots with mocked IPC (harness lived in `shots/`, not committed).
  Electron itself has never been run in the dev sandbox (Linux, no Windows) — real testing happens on Windows.

### 4.3 Installer (NSIS)
```bash
makensis -DVER=1.1.0 -DOUTFILE=$W/out/AstralClient-Setup-1.1.0.exe -DSRC=/tmp/rel/AstralClient-1.1.0 installer/astral.nsi
```
Solid LZMA takes ~6 minutes; in a sandbox with a 120 s command limit run it detached (`setsid nohup … &`) and poll.
Installs per-user into `%LOCALAPPDATA%\Programs\Astral Client` (no admin), kills a running launcher first, wipes
`$INSTDIR\resources` (so old bundled mods/asar never linger), registers an uninstaller under HKCU, desktop + Start shortcuts.
User data (`%APPDATA%\Astral Client`: accounts, settings, instances, `updates/`) survives install/uninstall.

### 4.4 Cloudflare Worker
See §8.

### 4.5 Art generators
`cosmetics/src/*.py` (wings, halo, capes, geometry, spec) and `branding/v1.1/src/build.py` regenerate the art. After changing a
cosmetic texture copy it into the three `src/main/resources/assets/astralclient/textures/cosmetic/` folders.

---------------------------------------------------------------------------------------------------
## 5. Release process (step by step)

The version in **`src1/package.json`** is the launcher version and the update trigger. Mod jars do not carry the release number.

1. **Build and audit the three mods** (§4.1); copy the jars to `out/astral-hud-0.5.0-mc{1.8.9,1.21.11,26.4}.jar`.
2. **Bump** `src1/package.json` `"version"` to `x.y.z` (semver-ish; `-beta` suffixes compare lower than numeric parts).
3. **Build the payload:**
   ```bash
   V=x.y.z NOTES="Italian release notes shown in the launcher" bash make-release.sh
   ```
   It: copies `app/` to `/tmp/rel/AstralClient-$V/`; packs `src1` into `resources/app.asar`; puts the 3 jars into
   `resources/bundled-mods/` (removing the old 0.4.0 1.8.9 jar); creates `out/update-$V/` with `app.asar` + 3 jars and runs
   `src1/tools/make-update.js` to write `out/update-$V/update.json`; zips `/tmp/rel/AstralClient-$V` into
   `out/AstralClient-Windows-$V.zip` (on slow/FUSE disks build the zip in /tmp and copy it).
4. **Build the installer** (§4.3) → `out/AstralClient-Setup-$V.exe`.
5. **Upload** with `tools/up-release.sh` (token injected on the wire; never put it in the script):
   ```bash
   V=x.y.z BODY="notes" DRY=1 bash tools/up-release.sh                 # checks the 9 files exist + update.json version
   V=x.y.z BODY="notes" ONLY="AstralClient-Setup-x.y.z.exe" bash tools/up-release.sh   # creates the DRAFT release, uploads
   V=x.y.z ONLY="AstralClient-Setup.exe" bash tools/up-release.sh
   V=x.y.z ONLY="AstralClient-Windows-x.y.z.zip AstralClient-Windows.zip" bash tools/up-release.sh
   V=x.y.z ONLY="app.asar astral-hud-0.5.0-mc1.8.9.jar astral-hud-0.5.0-mc1.21.11.jar astral-hud-0.5.0-mc26.4.jar" bash tools/up-release.sh
   V=x.y.z ONLY="update.json" PUBLISH=1 bash tools/up-release.sh        # LAST: manifest, then publish + make_latest
   ```
   Chunking with `ONLY` keeps each call under ~120 s; reruns replace an asset of the same name.
6. **Verify publicly:** `GET /repos/…/releases/latest` returns the new tag; download `update.json` and check `version`;
   sha256 of `app.asar` and the 3 jars match; `https://github.com/…/releases/latest/download/AstralClient-Setup.exe` and
   `…/AstralClient-Windows.zip` return 200.
7. **Website:** update the version pill/links in `index.html` on branch `main` (GitHub Pages), commit to `main`.
8. Commit the source to branch `source` and tag it `source-vX.Y.Z`. Write `RELEASE_vX.Y.Z.md`.

### The 9 release assets and why each exists
| Asset | Why |
|---|---|
| `app.asar` | The launcher code update. Installed launchers download it into `<userData>/updates/app-<ver>.asar`; `bootstrap.js` boots it. |
| `update.json` | The manifest the updater reads: `version`, `notes`, `app {file, sha256, size}`, `mods [{file, sha256}]`. A release **without** `update.json` is ignored, which is why it is uploaded **last**: clients never see a manifest that points to assets not uploaded yet. |
| `astral-hud-0.5.0-mc1.8.9.jar`, `…-mc1.21.11.jar`, `…-mc26.4.jar` | Mod updates. The updater re-downloads a jar whenever its sha256 differs from the manifest — so mods update even when the launcher version does not change. |
| `AstralClient-Setup-<ver>.exe` | Versioned installer (history, direct links). |
| `AstralClient-Setup.exe` | Same file, unversioned name, so the website can always link `releases/latest/download/AstralClient-Setup.exe`. |
| `AstralClient-Windows-<ver>.zip` | Portable build (no installer), versioned. |
| `AstralClient-Windows.zip` | Same, unversioned for the stable `latest/download` link. |

**Draft then publish:** the release is created as a draft (`draft: true`). Drafts are invisible to `releases/latest`, so
no launcher can pick up a half-uploaded release. Publishing with `make_latest: "true"` flips it live in one step.

**Why the jar names never change (0.5.0):** the launcher picks the Astral jar per MC version by the version in the file name
(newest wins; two copies of the mod crash Fabric), and `updates/mods` is listed before `bundled-mods`, so at equal name/version
the downloaded copy wins. Keeping the name fixed means the sha256 alone decides updates and old copies are overwritten, never duplicated.
If you ever bump the jar name version, make sure `make-release.sh` removes older names from `bundled-mods` and remember older
names stay in users' `updates/mods` (the higher version still wins).

---------------------------------------------------------------------------------------------------
## 6. How automatic updates work (end to end)

Code: `src1/bootstrap.js`, `src1/src/lib/updater.js`, `src1/main.js` (`startWithUpdateCheck`, `createWindow`).

1. **Start:** a splash window runs `updater.check()` (waits up to 8 s; if a download is already in progress it waits for it).
2. **Check:** `GET https://api.github.com/repos/anasmuhammad231700-star/astral-client/releases/latest` (repo from
   `package.json → astralUpdate.repo`; no Cloudflare involved). Finds asset `update.json`, downloads it.
3. **Mods first:** for each `mods[]` entry (safe file name, `.jar`) compare sha256 of `<userData>/updates/mods/<file>`;
   if different, download, **verify sha256**, write atomically (`.part` + rename). Effective at the next "Play".
4. **Launcher:** if `meta.version` is newer than both the running version and any already-downloaded one (`updates/current.json`),
   download `app.asar`, verify sha256, save as `updates/app-<ver>.asar`, write `current.json`, delete older `app-*.asar`.
   State becomes `ready`.
5. **Apply:** at start, if ready → splash shows "restarting" and the app relaunches immediately. Later in the session the UI
   shows a **"Riavvia"** (restart) button; it only works while no game is running.
6. **Periodic:** after the main window shows, a check runs (4 s later if the splash did not check) and then **every 30 minutes**,
   only while the game state is idle.
7. **Boot + rollback (`bootstrap.js`):** if `current.json` names a newer asar than the bundled one, boot it. A `booting.json`
   counter is cleared by `markBootOk()` when the window shows; after 2 failed boots the version is written to
   `boot-failed.json` and the bundled version is used. If `require` of the new asar throws, it falls back at once.
8. **What cannot update this way:** the Electron runtime, `Astral Client.exe` and its **icon**, `elevate.exe`, the installer
   art and anything else outside `app.asar`. Those change only when the user **reinstalls** (new Setup exe) or replaces the portable zip.

---------------------------------------------------------------------------------------------------
## 7. Secrets needed (values are NOT in the repo)

| Secret | Scope | Used for |
|---|---|---|
| GitHub token | `repo` scope (contents + releases) on `anasmuhammad231700-star/astral-client` | `tools/up-release.sh`, pushing `main`/`source`. Injected as an Authorization header by the environment; never stored in files. |
| Cloudflare API token | Workers Scripts: Edit, Workers KV Storage: Edit (account-level) + the Cloudflare **account id** | Deploying `worker/worker.js` and reading/writing KV. |

The KV namespace id (`df8caa0f1b8b4740a30c8fda3d6a8088`, in `worker/meta.json`/`ns.json`), the workers.dev URL and the
Mojang public keys inside `worker.js` are not secrets (useless without the account token). No Microsoft/Azure client secret
is used: `msmc` uses the public Minecraft launcher flow. The Hypixel API key in the Bedwars/Hypixel stats modules is typed
by each player in-game; there is no default key.

---------------------------------------------------------------------------------------------------
## 8. Cloudflare Worker (`worker/`)

Role (one Worker, `astral-cosmetics`, KV binding `COSMETICS`):
* `GET/POST /v1/cosmetics` — publish own cosmetics / fetch others' by `uuids=` (max 200). Index in KV key `index:v1`,
  entries expire after 30 days without republish (mods republish every 6 h, fetch every 30 s).
* **Mojang verification:** Microsoft/Mojang block requests from Workers, so the token cannot be checked online. The client signs
  `astral1|<uuid>|<ts>` with its Mojang **player certificate** private key; the Worker verifies Mojang's signature on the
  certificate (Mojang public keys embedded) and then the client signature. Only verified accounts can publish, so only
  Mojang-verified accounts' cosmetics are visible to others. No token leaves the player's PC.
  Offline-mode servers: premium players get offline UUIDs (md5 of name); the Worker maps them back so their cosmetics still show.
* `/v1/friends*`, `/v1/presence` — friends list, requests, invites, party, online status (KV `fr:<uuid>`, `pr:<uuid>` TTL 150 s).
* `POST /v1/bug` — in-game bug reports (KV `bug:<ts>:<id>`). `GET /v1/stats` — counts shown in the launcher and on the site.
* `GET /` or `/v1/health` — health check. In-memory rate limiting per isolate.

Deploy (no wrangler config committed; it was uploaded with the Cloudflare API). Either:
```bash
# Cloudflare API (module worker, metadata = worker/meta.json)
curl -X PUT "https://api.cloudflare.com/client/v4/accounts/$CF_ACCOUNT_ID/workers/scripts/astral-cosmetics" \
  -H "Authorization: Bearer $CF_API_TOKEN" \
  -F "metadata=@worker/meta.json;type=application/json" \
  -F "worker.js=@worker/worker.js;type=application/javascript+module"
```
or create a `wrangler.toml` (`name = "astral-cosmetics"`, `main = "worker.js"`, `compatibility_date = "2026-12-01"`,
`[[kv_namespaces]] binding = "COSMETICS", id = "df8caa0f1b8b4740a30c8fda3d6a8088"`) and `npx wrangler deploy`.
Keep the previous file as `worker.prev.js` before deploying. After deploying, `curl …/v1/health` and `…/v1/stats`.
Adding a cosmetic id requires adding it to the allow-lists at the top of `worker.js` (`CAPES`, `HATS`, `BODIES`, `AURAS`) —
unknown ids are stored as `"none"`. Also copy the deployed file to `main:worker/worker.js` for reference.
Note: the deploy command above is reconstructed from the metadata file; the exact commands used historically were not recorded.

---------------------------------------------------------------------------------------------------
## 9. Known issues / untested items

* **Nothing has been tested in a real game or on real Windows by the developer environment** (Linux sandbox, no display).
  Builds compile and mixin audits pass (`FAIL=0`); UI was checked with screenshots (1.21.11 dev client, headless Chromium for the launcher).
  Details: `CHANGES_v1.1_*.md` sections "Untested", `FEATURES_2026-12-18.md`, `hud-26.4/PORT_NOTES.md`.
* 26.4: Hit Color, Motion Blur, Time Changer are disabled (`Modules.UNSUPPORTED`). Wings may be culled from behind if
  `RenderTypes.entityTranslucent` culls (fix: no-cull variant in `CosRender`).
* 1.8.9: no screenshots of the v1.1 home/menu; Java2D font atlas (AWT) untested in the real launcher JVM — falls back to the vanilla font if it fails.
* Menu size Small/Large text slightly less crisp; remote players' "flying" state unknown → wings use "airborne" intensity.
* Launcher: exe/taskbar icon on Windows, NSIS installer art, `-Xmx/-Xms` passing, macOS free-RAM figure are untested.
  Windows icon cache may show the old icon after an update until a reinstall/cache refresh.
* `DESIGN_SYSTEM.md` still says "In-game: vanilla font", but v1.1 menus use a TTF atlas (Inter).
* `site/index.html` in this branch is stale; the live site is `main:index.html`.
* Reported bug history: motion blur + freelook = black screen on 1.8.9 (fixed in 0.9.2).
* Scripts contain the hard-coded workspace path (§2). No Gradle wrapper, no npm lockfile, no CI.

---------------------------------------------------------------------------------------------------
## 10. Standing rules (product decisions — do not change without the owner)

1. **No cracked accounts.** Only official Microsoft login. "Offline" accounts exist only for offline-mode servers/LAN/single
   player, are unlocked only when a verified premium account is present, and are password-protected per session.
2. **Cosmetics are visible to other players only for Mojang-verified accounts** (certificate-signed publish, §8). Never add a
   path that lets an unverified UUID publish.
3. **No automatic FPS profiles.** Performance settings are chosen by the user; do not auto-apply presets.
4. All art is original (no copied logos/artwork/names). Design language: `DESIGN_SYSTEM.md` ("Obsidian", accent #7C8CFF).
5. Never commit tokens; releases are draft-first with `update.json` last; never modify or delete published releases.
6. User-facing text in Italian and English with identical key sets (launcher `src1/src/i18n`, mods `assets/astralclient/lang/{en_us,it_it}.json`, 1.8.9 `{en_US,it_IT}.lang`).
