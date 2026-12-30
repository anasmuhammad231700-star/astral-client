#!/bin/bash
# Build the Astral Client Windows release set (no network, no publishing, no tags).
# Usage (from the repo root of a release-X.Y.Z worktree):
#   V=1.6.0 MODVER=0.7.0 PREV_ZIP=<previous AstralClient-Windows-*.zip> MODS=<dir with astral-hud-$MODVER-*.jar> \
#   NODE_MODULES=<src1/node_modules to bundle> OUT=<output dir> NOTES="..." bash make-release.sh [stage]
# stage: all (default) | prep (asar + runtime tree + zip + source zip) | nsis | finish (update.json + SHA256SUMS)
# makensis takes ~6 min: run "nsis" detached (setsid nohup) if your shell has a time limit.
# Needs: node/npx, 7z (p7zip-full), makensis (nsis), git.
# API jars listed in src1/src/lib/astral-apis.json are copied into resources/bundled-mods from APIS_DIR (default bundled-apis/,
# untracked: *.jar is gitignored); a missing jar is fetched from its Modrinth CDN url and always sha256-verified.
set -euo pipefail
: "${V:?set V, e.g. V=1.6.0}"
MODVER=${MODVER:-0.7.1}
: "${PREV_ZIP:?set PREV_ZIP to the previous AstralClient-Windows-*.zip (Electron runtime tree)}"
: "${MODS:?set MODS to the dir holding astral-hud-$MODVER-mc*.jar}"
: "${OUT:?set OUT to the output dir}"
NOTES=${NOTES:-"Astral Client $V"}
NODE_MODULES=${NODE_MODULES:-src1/node_modules}
REPO_URL=https://github.com/anasmuhammad231700-star/astral-client/releases/download/v$V/
ROOT=$(git rev-parse --show-toplevel)
STAGE=${1:-all}
B=${BUILD:-/tmp/rel-$V}
R=$B/AstralClient-$V
JARS=(astral-hud-$MODVER-mc1.8.9.jar astral-hud-$MODVER-mc1.21.11.jar astral-hud-$MODVER-mc26.4.jar)
mkdir -p "$OUT"

prep() {
  rm -rf "$B"; mkdir -p "$B/src"
  for j in "${JARS[@]}"; do [ -f "$MODS/$j" ] || { echo "missing $MODS/$j"; exit 1; }; done
  # app.asar: committed src1 minus test/, plus node_modules
  (cd "$ROOT" && git archive HEAD src1) | tar -x -C "$B/src"
  rm -rf "$B/src/src1/test"
  cp -r "$NODE_MODULES" "$B/src/src1/node_modules"
  npx --yes @electron/asar pack "$B/src/src1" "$OUT/app.asar"
  # Electron runtime tree from the previous Windows zip
  7z x -y -bd -o"$B/prev" "$PREV_ZIP" >/dev/null
  mv "$B"/prev/AstralClient-* "$R"; rm -rf "$B/prev"
  cp "$OUT/app.asar" "$R/resources/app.asar"
  M="$R/resources/bundled-mods"
  # replace every older 3-version Astral jar (0.5.x/0.6.x/...) with $MODVER; 0.4.0-mc1.21.1 (legacy profile) is kept
  find "$M" -name 'astral-hud-*-mc1.8.9.jar' -delete
  find "$M" -name 'astral-hud-*-mc1.21.11.jar' -delete
  find "$M" -name 'astral-hud-*-mc26.4.jar' -delete
  for j in "${JARS[@]}"; do cp "$MODS/$j" "$M/"; cp "$MODS/$j" "$OUT/"; done
  # v1.6.2: API richieste da Astral HUD (legacy-fabric-api 1.8.9, fabric-api 1.21.11/26.4) incluse nel launcher:
  # il launcher le copia in mods/ quando Modrinth non è raggiungibile. Versioni + sha256 in src1/src/lib/astral-apis.json.
  APIS_JSON="$ROOT/src1/src/lib/astral-apis.json"; APIS_DIR=${APIS_DIR:-$ROOT/bundled-apis}
  find "$M" \( -name 'fabric-api-*.jar' -o -name 'legacy-fabric-api-*.jar' \) -delete
  # i jar non sono nel repo (*.jar in .gitignore): si prendono da $APIS_DIR, se mancano si scaricano dall'url Modrinth del manifest
  node -e '
    const fs=require("fs"),path=require("path"),crypto=require("crypto"); const [mf,src,dst]=process.argv.slice(1);
    (async () => { fs.mkdirSync(src,{recursive:true});
    for (const f of JSON.parse(fs.readFileSync(mf)).files) {
      const p=path.join(src,f.file);
      if (!fs.existsSync(p)) { const r=await fetch(f.url); if (!r.ok) throw new Error("download "+f.url); fs.writeFileSync(p, Buffer.from(await r.arrayBuffer())); }
      const h=crypto.createHash("sha256").update(fs.readFileSync(p)).digest("hex");
      if (h!==f.sha256) { console.error("sha256 mismatch "+f.file); process.exit(1); }
      fs.copyFileSync(p, path.join(dst,f.file)); console.log("bundled API "+f.mcVersion+" "+f.file+" "+h);
    } })().catch((e) => { console.error(e.message); process.exit(1); });' "$APIS_JSON" "$APIS_DIR" "$M"
  cp "$APIS_JSON" "$M/astral-apis.json"
  rm -f "$OUT/AstralClient-Windows-$V.zip"
  (cd "$B" && 7z a -tzip -mx=7 -bd "$OUT/AstralClient-Windows-$V.zip" "AstralClient-$V" >/dev/null)
  (cd "$ROOT" && git archive --format=zip --prefix=astral-client-source-$V/ HEAD -o "$OUT/astral-client-source-$V.zip")
  ls -la "$M"
}

nsis() {
  (cd "$ROOT/installer" && makensis -V2 -DVER="$V" -DSRC="$R" -DOUTFILE="$OUT/AstralClient-Setup-$V.exe" astral.nsi)
  cp "$OUT/AstralClient-Setup-$V.exe" "$OUT/AstralClient-Setup.exe"
}

finish() {
  U=$B/update; rm -rf "$U"; mkdir -p "$U"
  cp "$OUT/app.asar" "$U/"; for j in "${JARS[@]}"; do cp "$OUT/$j" "$U/"; done
  # v1.6.3: jar API nell'aggiornamento automatico solo con nome sicuro per gli asset GitHub (niente '+', es. fabric-api-0.141.7+1.21.11.jar resta fuori)
  APIJ=()
  for p in "$R/resources/bundled-mods"/*.jar; do
    j=$(basename "$p")
    [[ "$j" =~ ^(legacy-fabric-api|fabric-api)-[A-Za-z0-9._-]+\.jar$ ]] || continue
    cp "$p" "$U/$j"; cp "$p" "$OUT/$j"; APIJ+=("$j")
  done
  node "$ROOT/src1/tools/make-update.js" "$V" "$U" "$NOTES" >/dev/null
  node -e '
    const fs=require("fs"); const [f,base]=process.argv.slice(1); const m=JSON.parse(fs.readFileSync(f));
    m.app.url=base+m.app.file; m.mods.forEach(x=>x.url=base+x.file);
    fs.writeFileSync(f, JSON.stringify(m,null,2));' "$U/update.json" "$REPO_URL"
  cp "$U/update.json" "$OUT/update.json"
  (cd "$OUT" && sha256sum AstralClient-Setup-$V.exe AstralClient-Windows-$V.zip app.asar "${JARS[@]}" "${APIJ[@]}" update.json astral-client-source-$V.zip > SHA256SUMS.txt)
}

case $STAGE in
  prep) prep ;; nsis) nsis ;; finish) finish ;;
  all) prep; nsis; finish ;;
  *) echo "unknown stage $STAGE"; exit 2 ;;
esac
