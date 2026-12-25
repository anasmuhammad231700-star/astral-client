#!/bin/bash
set -euo pipefail
cd /workspace/projects/ae56835d-bceb-41a7-bcd9-ff1433e71267/work
V=${V:-0.6.1-beta}
NOTES=${NOTES:-"Astral Client $V"}
R=/tmp/rel/AstralClient-$V
rm -rf /tmp/rel && mkdir -p /tmp/rel
cp -r app "$R"
npx --yes @electron/asar pack src1 "$R/resources/app.asar"
M="$R/resources/bundled-mods"
rm -f "$M"/astral-hud-0.4.0-mc1.8.9.jar
cp out/astral-hud-0.5.0-mc1.8.9.jar out/astral-hud-0.5.0-mc1.21.11.jar out/astral-hud-0.5.0-mc26.4.jar "$M"/
# update payload for GitHub releases
U=out/update-$V; rm -rf "$U"; mkdir -p "$U"
cp "$R/resources/app.asar" out/astral-hud-0.5.0-mc1.8.9.jar out/astral-hud-0.5.0-mc1.21.11.jar out/astral-hud-0.5.0-mc26.4.jar "$U"/
node src1/tools/make-update.js $V "$U" "$NOTES" >/dev/null
rm -f out/AstralClient-Windows-$V.zip
(cd /tmp/rel && /tmp/arm/7zz a -tzip -mx=7 /workspace/projects/ae56835d-bceb-41a7-bcd9-ff1433e71267/work/out/AstralClient-Windows-$V.zip "AstralClient-$V" >/dev/null)
ls -la "$M" out
