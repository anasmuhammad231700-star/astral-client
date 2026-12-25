# Astral Client — Passaggio di consegne (sintesi in italiano, stato v1.1.0, 25 dic 2026)

La versione completa e di riferimento è **HANDOVER.md** (inglese). Qui i punti essenziali.

## Cos'è
* **Launcher** (`src1/`): app Electron 33 (JS). Login Microsoft ufficiale, download legale da Mojang, Fabric, mod di performance, amici, selettore RAM, aggiornamenti automatici da GitHub Releases.
* **Mod in gioco "Astral HUD"** (`hud-1.8.9/`, `hud-1.21.11/`, `hud-26.4/`): una mod Fabric per versione, file `astral-hud-0.5.0-mc<versione>.jar`.
* **Backend** (`worker/`): Cloudflare Worker `astral-cosmetics` + KV `COSMETICS` (cosmetici, amici, presenza, bug report, statistiche).
* **Installer** NSIS (`installer/astral.nsi`) e **sito** (GitHub Pages dal branch `main`).

## Branch
* `main` = sito GitHub Pages (`index.html`, `api.json`, `worker/worker.js`). **Non toccarlo**: le mod leggono `…github.io/astral-client/api.json` per sapere l'indirizzo del Worker. Il sito vero è `main:index.html` (più recente di `site/index.html`).
* `source` = tutto il codice sorgente; tag `source-v1.1.0`. I tag `v*` delle release puntano a `main` e non vanno spostati.

## Build
* Mod 1.21.11 e 26.4: JDK 25, Gradle 9.9.4, `GRADLE_USER_HOME` su disco locale (`/tmp/gh`) — sul workspace FUSE Gradle non carica le librerie native. `gradle build -x test` → `build/libs/…jar`.
* Mod 1.8.9: JDK 21, Gradle 9.4.0, `hud-1.8.9/g.sh build` → `/tmp/build189/libs/…jar`.
* Audit mixin: `audit121.sh`, `audit264.sh`, `hud-1.8.9/verify/audit.sh` (atteso `FAIL=0`).
* Launcher: runtime Electron 33.4.11 Windows (`app/`, non in git: si ricava estraendo `AstralClient-Windows.zip` dell'ultima release) + `app.asar` impacchettato da `src1/` (`npx @electron/asar pack`). Dipendenze: adm-zip 0.4.16, minecraft-launcher-core 3.18.2, msmc 5.0.5.
* Installer: `makensis -DVER=… -DOUTFILE=… -DSRC=/tmp/rel/AstralClient-… installer/astral.nsi` (~6 minuti).
* Gli script contengono il percorso fisso `/workspace/projects/ae56835d-…/work`: va sostituito su un'altra macchina.

## Rilascio
1. Compila le 3 mod e copiale in `out/astral-hud-0.5.0-mc*.jar` (i nomi restano 0.5.0: l'aggiornamento si decide con lo SHA-256).
2. Alza `version` in `src1/package.json`.
3. `V=x.y.z NOTES="note" bash make-release.sh` → `out/update-x.y.z/` (app.asar, 3 jar, update.json) e lo zip Windows.
4. Installer con makensis.
5. `tools/up-release.sh`: release in **bozza**, file a gruppi con `ONLY=…`, **update.json per ultimo**, poi `PUBLISH=1`.
6. Verifica: latest = nuova versione, checksum corretti, link `latest/download` attivi. Aggiorna il sito su `main`.

Perché ogni file: `app.asar` = codice del launcher aggiornato; `update.json` = manifesto con versione e checksum (senza di esso la release viene ignorata, per questo va caricato per ultimo); 3 jar = aggiornamento mod per checksum; Setup e zip con versione = storico; copie senza versione = link fissi `releases/latest/download/…` del sito.

## Aggiornamenti automatici
All'avvio la finestra iniziale controlla `releases/latest` su GitHub (max 8 s), poi ogni 30 minuti a gioco chiuso. Confronta la versione, scarica `app.asar`, verifica lo SHA-256 e riavvia (all'avvio subito, dopo con il pulsante "Riavvia"). Le mod vengono sostituite quando il checksum cambia. Se la nuova versione non parte due volte, si torna a quella inclusa. L'icona dell'exe e il runtime Electron cambiano solo reinstallando.

## Segreti necessari (valori non nel repo)
Token GitHub con scope `repo`; token Cloudflare (Workers Scripts + KV, con account id) per il Worker.

## Da sapere
Nulla è stato provato in gioco o su Windows reale: compilazione e audit OK, schermate solo in ambiente di test. Su 26.4 Hit Color, Motion Blur e Time Changer sono disattivati. Dettagli in HANDOVER.md §9.

## Regole fisse
1. Niente account crackati (solo login Microsoft; gli account offline solo con un account premium verificato).
2. I cosmetici si vedono agli altri solo per account verificati da Mojang.
3. Niente profili FPS automatici.
4. Grafica originale, stile "Obsidian" (`DESIGN_SYSTEM.md`).
5. Mai token nei file; release sempre bozza → update.json per ultimo → pubblica; non modificare le release esistenti.
