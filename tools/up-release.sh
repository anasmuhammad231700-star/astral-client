#!/bin/bash
# Create GitHub release v$V on anasmuhammad231700-star/astral-client and upload the 9 release assets.
# Usage:  V=0.9.0-beta BODY="release notes" bash /tmp/up12.sh
# Auth: NO token here. Run via the shell tool with credentials [{"provider":"astral-gh"}];
#       the credential is injected on the wire for api.github.com / uploads.github.com.
# Optional: ONLY="name1 name2" uploads just those asset names (to split big uploads across
#           several <120s shell calls; the release is reused if it already exists).
# Optional: DRY=1 only lists the assets and checks they exist (no network writes).
set -euo pipefail
: "${V:?set V, e.g. V=0.9.0-beta}"
BODY=${BODY:-"Astral Client $V"}
REPO=anasmuhammad231700-star/astral-client
W=/workspace/projects/ae56835d-bceb-41a7-bcd9-ff1433e71267/work
OUT=${OUT:-$W/out}   # override only for dry runs
U=$OUT/update-$V
API=https://api.github.com/repos/$REPO
H=(-H "Accept: application/vnd.github+json" -H "X-GitHub-Api-Version: 2022-11-28")

# "localfile|asset name" — same 9 assets as v0.8.1-beta
ASSETS=(
  "$OUT/AstralClient-Setup-$V.exe|AstralClient-Setup-$V.exe"
  "$OUT/AstralClient-Setup-$V.exe|AstralClient-Setup.exe"
  "$OUT/AstralClient-Windows-$V.zip|AstralClient-Windows-$V.zip"
  "$OUT/AstralClient-Windows-$V.zip|AstralClient-Windows.zip"
  "$U/app.asar|app.asar"
  "$U/astral-hud-0.5.0-mc1.8.9.jar|astral-hud-0.5.0-mc1.8.9.jar"
  "$U/astral-hud-0.5.0-mc1.21.11.jar|astral-hud-0.5.0-mc1.21.11.jar"
  "$U/astral-hud-0.5.0-mc26.4.jar|astral-hud-0.5.0-mc26.4.jar"
  "$U/update.json|update.json"
)

missing=0
for a in "${ASSETS[@]}"; do
  f=${a%%|*}; n=${a##*|}
  if [ -s "$f" ]; then printf 'asset %-38s %12s  %s\n' "$n" "$(stat -c %s "$f")" "$f"
  else echo "MISSING $n ($f)"; missing=1; fi
done
[ "$missing" = 0 ] || { echo "abort: missing assets"; exit 1; }
grep -q "\"version\": \"$V\"" "$U/update.json" || { echo "abort: update.json version != $V"; exit 1; }
[ "${DRY:-0}" = 1 ] && { echo "DRY=1: nothing uploaded"; exit 0; }

TMP=$(mktemp -d); trap 'rm -rf "$TMP"' EXIT
python3 - "$V" "$BODY" > "$TMP/req.json" <<'PY'
import json,sys
v,body=sys.argv[1],sys.argv[2]
print(json.dumps({"tag_name":"v"+v,"target_commitish":"main","name":"Astral Client "+v,
                  "body":body,"draft":True,"prerelease":False,"make_latest":"true"}))
PY

curl -sS "${H[@]}" "$API/releases?per_page=30" > "$TMP/all.json"
python3 -c "import json;r=[x for x in json.load(open('$TMP/all.json')) if x['tag_name']=='v$V'];json.dump(r[0] if r else {},open('$TMP/rel.json','w'))"
code=$(python3 -c "import json;print(200 if json.load(open('$TMP/rel.json')).get('id') else 404)")
echo "existing release v$V: $code"
if [ "$code" != 200 ]; then
  code=$(curl -sS -o "$TMP/rel.json" -w '%{http_code}' -X POST "${H[@]}" \
       -H "Content-Type: application/json" --data-binary @"$TMP/req.json" "$API/releases")
  echo "create draft release v$V: HTTP $code"
fi
[ "$code" = 201 ] || [ "$code" = 200 ] || { echo "abort: cannot create/get release"; \
  python3 -c "import json;print(json.load(open('$TMP/rel.json')).get('message'))" 2>/dev/null; exit 1; }

RID=$(python3 -c "import json;print(json.load(open('$TMP/rel.json'))['id'])")
echo "release id $RID  $(python3 -c "import json;print(json.load(open('$TMP/rel.json'))['html_url'])")"
# existing asset names -> id (to replace on rerun)
python3 -c "import json;[print(a['name'],a['id']) for a in json.load(open('$TMP/rel.json')).get('assets',[])]" > "$TMP/existing"

fail=0
for a in "${ASSETS[@]}"; do
  f=${a%%|*}; n=${a##*|}
  if [ -n "${ONLY:-}" ] && [[ " $ONLY " != *" $n "* ]]; then continue; fi
  old=$(awk -v n="$n" '$1==n{print $2}' "$TMP/existing")
  if [ -n "$old" ]; then
    dc=$(curl -sS -o /dev/null -w '%{http_code}' -X DELETE "${H[@]}" "$API/releases/assets/$old")
    echo "delete old $n: HTTP $dc"
  fi
  uc=$(curl -sS -o /dev/null -w '%{http_code}' -X POST "${H[@]}" \
        -H "Content-Type: application/octet-stream" --data-binary @"$f" \
        "https://uploads.github.com/repos/$REPO/releases/$RID/assets?name=$n")
  echo "upload $n: HTTP $uc"
  [ "$uc" = 201 ] || fail=1
done
[ "$fail" = 0 ] && echo "ALL REQUESTED ASSETS UPLOADED" || { echo "SOME UPLOADS FAILED"; exit 1; }
if [ "${PUBLISH:-0}" = 1 ]; then
  pc=$(curl -sS -o "$TMP/pub.json" -w '%{http_code}' -X PATCH "${H[@]}" -H "Content-Type: application/json" \
       --data '{"draft":false,"make_latest":"true"}' "$API/releases/$RID")
  echo "publish: HTTP $pc $(python3 -c "import json;d=json.load(open('$TMP/pub.json'));print(d.get('html_url'),d.get('draft'))")"
fi
