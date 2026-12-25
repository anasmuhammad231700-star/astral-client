# Astral Client 1.1.0 — published Dec 24 2026 (~17:48 CET)
Release: https://github.com/anasmuhammad231700-star/astral-client/releases/tag/v1.1.0 (id 496368993), marked latest.
Assets (9): app.asar, astral-hud-0.5.0-mc{1.8.9,1.21.11,26.4}.jar, update.json, AstralClient-Setup-1.1.0.exe (+ AstralClient-Setup.exe), AstralClient-Windows-1.1.0.zip (+ AstralClient-Windows.zip).
Built: src1/package.json 1.0.1 -> 1.1.0; `V=1.1.0 bash make-release.sh` (asar + update-1.1.0 + bundled jars);
zip redone in /tmp (fuse write too slow for the 120s limit); installer: `makensis -DVER=1.1.0 -DOUTFILE=... -DSRC=/tmp/rel/AstralClient-1.1.0 installer/astral.nsi`
(nsis installed with apt; solid LZMA takes ~6 min, run detached with setsid nohup).
Upload: tools/up-release.sh (draft first, assets in chunks with ONLY=..., update.json last, PUBLISH=1 to publish).
Update flow: launcher polls GitHub releases/latest -> update.json (no Cloudflare endpoint involved; worker unchanged).
Mods keep the 0.5.0 file names: the updater re-downloads a jar whenever its sha256 differs, and updates/mods wins over bundled-mods at equal version.
Verified publicly: latest = v1.1.0, update.json version 1.1.0, app.asar + 3 jars sha256 match, Setup/ZIP /latest/download links 200.
