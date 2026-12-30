#!/usr/bin/env python3
"""Resolves perf-mods.json (Astral Client) from the Modrinth API v2. Re-run to refresh pinned versions:
   python3 perf_resolve.py > perf-mods.json"""
import json,urllib.request,urllib.parse,time,datetime,sys
UA={"User-Agent":"astral-client/perf-mods-resolver (github.com/anasmuhammad231700-star/astral-client)"}
def get(u):
    for i in range(4):
        try: return json.load(urllib.request.urlopen(urllib.request.Request(u,headers=UA),timeout=30))
        except Exception:
            if i==3: raise
            time.sleep(2+i*2)
PC={}
def project(pid):
    if pid not in PC: PC[pid]=get("https://api.modrinth.com/v2/project/"+pid)
    return PC[pid]
def best(pid,gv,loader):
    q="?game_versions="+urllib.parse.quote(json.dumps([gv]))+"&loaders="+urllib.parse.quote(json.dumps([loader]))
    vs=get(f"https://api.modrinth.com/v2/project/{pid}/version"+q)
    for t in ("release","beta","alpha"):
        c=[v for v in vs if v["version_type"]==t]
        if c: return sorted(c,key=lambda v:v["date_published"],reverse=True)[0]
    return None
# licences whose terms allow redistributing the jar unchanged (with licence/notice). Everything else: download-only from Modrinth.
REDIST_OK={"MIT","Apache-2.0","LGPL-3.0-only","LGPL-3.0-or-later","GPL-3.0-only","GPL-3.0-or-later","MPL-2.0","ISC","CC0-1.0","BSD-3-Clause","BSD-2-Clause","Zlib","Unlicense"}
LOADER={"1.21.11":"fabric","26.4":"fabric","1.8.9":"legacy-fabric"}
MODERN=[  # slug, default_enabled, category, why (en), why (it)
 ("sodium",True,"rendering","Modern rendering engine: large FPS gains, smoother frame times.","Nuovo motore di rendering: molti più FPS e frame più stabili."),
 ("lithium",True,"logic","Optimises game logic (physics, AI, chunk ticking) without changing behaviour.","Ottimizza la logica di gioco (fisica, IA, chunk) senza cambiare il comportamento."),
 ("ferrite-core",True,"memory","Cuts memory use (block states, models).","Riduce l'uso di memoria (stati dei blocchi, modelli)."),
 ("immediatelyfast",True,"rendering","Faster immediate-mode rendering: HUD, text, entities, maps.","Rendering immediato più veloce: HUD, testo, entità, mappe."),
 ("entityculling",True,"rendering","Skips entities and block entities hidden behind walls.","Non disegna entità e blocchi-entità nascosti dietro i muri."),
 ("moreculling",False,"rendering","Extra block culling (leaves, glass, item frames).","Culling extra dei blocchi (foglie, vetro, cornici)."),
 ("dynamic-fps",True,"power","Lowers FPS when the window is unfocused or minimised (less heat, less battery).","Riduce gli FPS con la finestra non attiva o ridotta (meno calore e batteria)."),
 ("badoptimizations",False,"logic","Small client-side optimisations (lightmap, sky, caching).","Piccole ottimizzazioni lato client (lightmap, cielo, cache)."),
 ("krypton",False,"network","Optimised networking stack.","Stack di rete ottimizzato."),
 # v1.6.2 additions (Modrinth API checked 2026-12-30; builds exist for 1.21.11 and 26.4)
 ("scalablelux",True,"lighting","Multi-threaded, faster light engine (successor of Starlight): smoother chunk loading.","Motore di illuminazione più veloce e multi-thread (erede di Starlight): caricamento dei chunk più fluido."),
 ("c2me-fabric",True,"chunks","Faster chunk loading and generation on all CPU cores. Installed only with Java 25 or newer.","Caricamento e generazione dei chunk più veloci su tutti i core. Installata solo con Java 25 o più recente."),
 ("modernfix-mvus",False,"startup","ModernFix (mVUS build): faster startup and lower memory use.","ModernFix (build mVUS): avvio più rapido e meno memoria."),
 ("sodium-extra",False,"rendering","Extra Sodium options to turn off costly effects (animations, particles, fog).","Opzioni extra di Sodium per spegnere effetti pesanti (animazioni, particelle, nebbia)."),
]
# v1.6.2: per-version overrides of the recommended flag (alpha-only builds are offered but not recommended)
DEFAULT_OVERRIDE={("26.4","scalablelux"):False,("26.4","c2me-fabric"):False}
# v1.6.2: minimum Java for the launcher guard (C2ME only with Java 25+, standing rule)
JAVA_MIN={"c2me-fabric":25}
LEGACY=[
 ("phosphor-legacy",True,"lighting","Faster, correct lighting engine (backport of Phosphor).","Motore di illuminazione più veloce e corretto (backport di Phosphor)."),
 ("windows-priority-boost",True,"system","Registers Minecraft as a game on Windows for better CPU/GPU scheduling.","Registra Minecraft come gioco su Windows per una migliore priorità CPU/GPU."),
 ("fpspluslf",False,"rendering","Legacy Fabric port of FPS Plus (render optimisations).","Port Legacy Fabric di FPS Plus (ottimizzazioni di rendering)."),
]
def entry(slug,gv,loader,default,cat,en,it,dep_of=None):
    p=project(slug); v=best(p["id"],gv,loader)
    if not v: return None,[]
    f=[x for x in v["files"] if x.get("primary")] or v["files"]; f=f[0]
    lic=p["license"]["id"]
    e={"slug":p["slug"],"projectId":p["id"],"title":p["title"],"versionId":v["id"],"versionNumber":v["version_number"],
       "versionType":v["version_type"],"published":v["date_published"],
       "file":{"name":f["filename"],"url":f["url"],"size":f["size"],"sha1":f["hashes"]["sha1"],"sha512":f["hashes"]["sha512"]},
       "license":{"id":lic,"url":p["license"].get("url")},
       "redistributionAllowed":lic in REDIST_OK,"source":"modrinth",
       "clientSide":p["client_side"],"category":cat,"defaultEnabled":default,
       "description":{"en":en,"it":it}}
    if dep_of: e["requiredBy"]=dep_of
    deps=[d for d in v["dependencies"] if d["dependency_type"]=="required" and d.get("project_id")]
    e["dependencies"]=[project(d["project_id"])["slug"] for d in deps]
    return e,e["dependencies"]
out={"schema":1,"generated":datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
     "source":"https://api.modrinth.com/v2","doc":"PERF_MODS.md","versions":{}}
for gv in ("1.21.11","26.4","1.8.9"):
    loader=LOADER[gv]; mods=[]; missing=[]; slugs=set()
    for (slug,d,c,en,it) in (MODERN if loader=="fabric" else LEGACY):
        e,deps=entry(slug,gv,loader,DEFAULT_OVERRIDE.get((gv,slug),d),c,en,it)
        if not e: missing.append(slug); continue
        if slug in JAVA_MIN: e["javaMin"]=JAVA_MIN[slug]
        mods.append(e); slugs.add(e["slug"])
    # required dependencies (fabric-api is installed by the launcher anyway but is listed so the file is self-contained)
    changed=True
    while changed:
        changed=False
        for m in list(mods):
            for dep in m["dependencies"]:
                if dep not in slugs:
                    e,_=entry(dep,gv,loader,True,"dependency","Required library.","Libreria richiesta.",dep_of=[m["slug"]])
                    if e: mods.append(e); slugs.add(dep); changed=True
                    else: missing.append(dep+" (dependency of "+m["slug"]+")")
                else:
                    for x in mods:
                        if x["slug"]==dep and x.get("requiredBy") is not None and m["slug"] not in x["requiredBy"]: x["requiredBy"].append(m["slug"])
    out["versions"][gv]={"loader":loader,"mods":mods,"unavailable":missing}
json.dump(out,sys.stdout,indent=2,ensure_ascii=False); print()
