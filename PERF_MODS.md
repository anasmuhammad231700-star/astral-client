# perf-mods.json — recommended performance mods (schema 1)

**EN** — `perf-mods.json` (repo root) lists the third-party performance mods that the **launcher** may download from Modrinth for
each Minecraft version Astral supports. It is generated from the Modrinth API v2 by `tools/perf/perf_resolve.py`
(`python3 tools/perf/perf_resolve.py > perf-mods.json`); every entry was resolved against the real API on the date in `generated`,
and each jar was downloaded once to check its sha512 and the `depends.minecraft` range in its `fabric.mod.json`.

**IT** — `perf-mods.json` (radice del repo) elenca le mod di performance di terze parti che il **launcher** può scaricare da Modrinth
per ogni versione di Minecraft supportata. È generato dall'API Modrinth v2 con `tools/perf/perf_resolve.py`; ogni voce è stata
risolta sull'API reale alla data di `generated` e ogni jar è stato scaricato una volta per verificare sha512 e l'intervallo
`depends.minecraft` del suo `fabric.mod.json`.

## Schema

```jsonc
{
  "schema": 1,                       // bump on breaking changes; launchers must ignore unknown schema numbers
  "generated": "2026-12-28T16:53:56Z",
  "source": "https://api.modrinth.com/v2",
  "doc": "PERF_MODS.md",
  "versions": {
    "<mc version>": {                // "1.21.11" | "26.4" | "1.8.9"
      "loader": "fabric",            // "fabric" (1.21.11, 26.4) or "legacy-fabric" (1.8.9)
      "unavailable": ["modernfix"],  // candidates with no build for this MC version (informational)
      "mods": [
        {
          "slug": "sodium",          // Modrinth slug (stable, human readable)
          "projectId": "AANobbMI",   // Modrinth project id
          "title": "Sodium",
          "versionId": "YDluZZCl",   // exact Modrinth version pinned for this MC version
          "versionNumber": "mc1.21.11-0.8.15-fabric",
          "versionType": "release",  // release | beta | alpha (releases are preferred by the resolver)
          "published": "2026-12-08T00:29:00Z",
          "file": {
            "name": "sodium-fabric-0.8.15+mc1.21.11.jar",   // file name to save under mods/
            "url":  "https://cdn.modrinth.com/data/...",     // Modrinth CDN, the ONLY download source
            "size": 1915377,
            "sha1": "…", "sha512": "…"                       // verify sha512 before moving the file into mods/
          },
          "license": { "id": "LicenseRef-Polyform-Shield-1.0.0", "url": "…" },
          "redistributionAllowed": false, // false = never bundle/re-host; download from file.url on the user's PC only
          "source": "modrinth",
          "clientSide": "required",
          "category": "rendering",    // rendering | logic | memory | power | network | lighting | system | dependency
          "defaultEnabled": true,     // "recommended" flag only (see rule below)
          "description": { "en": "…", "it": "…" },   // one line, single language each
          "dependencies": ["fabric-api"],              // required deps (slugs); each one is also an entry of this list
          "requiredBy": ["entityculling"]              // only on entries added as dependencies
        }
      ]
    }
  }
}
```

## Rules for the launcher / Regole per il launcher

1. **Download only from `file.url`** and verify `file.sha512` (or at least `sha1`) before placing the jar in `mods/`; write to
   `*.part` and rename. / Scaricare solo da `file.url` e verificare `sha512` prima di metterlo in `mods/`.
2. **Never bundle** an entry with `redistributionAllowed: false` (Sodium — Polyform Shield; Entity Culling — tr7zw Protective
   License; FPS Plus LF — custom licence) inside the installer, the portable zip, `bundled-mods/` or a GitHub release. The
   other licences (MIT, Apache-2.0, ISC, LGPL/GPL-3.0, MPL-2.0) allow redistribution with their notice, but downloading from
   Modrinth is still the default for every entry. / Non includere mai nei pacchetti le voci con `redistributionAllowed: false`.
3. **No automatic FPS profiles** (standing product rule): `defaultEnabled` only marks the mods we recommend. Show the list with
   the `description` in the UI language and let the player choose; do not silently switch presets. / Nessun profilo FPS
   automatico: `defaultEnabled` indica solo i consigliati; è il giocatore a scegliere.
4. **Dependencies:** when a mod is enabled, also install every slug in its `dependencies` (all of them are listed in the same
   version block). `fabric-api` is listed because Entity Culling and Dynamic FPS require it; if the launcher already installs
   its own Fabric API keep the newer one (26.4 Sodium needs fabric-api ≥ 0.145.1; MoreCulling 26.4 needs > 0.145.2).
5. **Known conflicts:** Sodium breaks VulkanMod, OptiFabric, Embeddium and Canvas (see its `breaks`); do not offer Sodium together
   with VulkanMod. Iris needs Sodium. MoreCulling needs Cloth Config (listed).
6. **1.8.9 (Legacy Fabric):** Sodium/Lithium do not exist for 1.8.9. The list contains Phosphor Legacy (lighting, beta),
   Windows Priority Boost (Windows scheduling; harmless elsewhere) and FPS Plus LF (off by default). Most 1.8.9 gains come from
   Astral's own **Performance** module (see CHANGES_v1.5_mods.md).
7. Refresh: re-run the resolver when a new Astral MC version is added; pin changes go through review (check `breaks` of
   Sodium against the Fabric API version the launcher installs).

## Current content (generated 2026-12-28)

| MC | Mod | Version | Licence | Redistribution | Recommended |
|---|---|---|---|---|---|
| 1.21.11 | sodium | mc1.21.11-0.8.15-fabric | Polyform Shield 1.0.0 | download only | yes |
| 1.21.11 | lithium | mc1.21.11-0.21.4-fabric | LGPL-3.0 | allowed | yes |
| 1.21.11 | ferrite-core | 8.2.0-fabric | MIT | allowed | yes |
| 1.21.11 | immediatelyfast | 1.14.5+1.21.11-fabric | LGPL-3.0+ | allowed | yes |
| 1.21.11 | entityculling | 1.12.3 | tr7zw Protective | download only | yes |
| 1.21.11 | moreculling | 1.6.2 | GPL-3.0 | allowed | no |
| 1.21.11 | dynamic-fps | 3.11.6 | MIT | allowed | yes |
| 1.21.11 | badoptimizations | 3.0.1 | ISC | allowed | no |
| 1.21.11 | krypton | 0.2.10 | LGPL-3.0 | allowed | no |
| 1.21.11 | fabric-api (dep) | 0.141.7+1.21.11 | Apache-2.0 | allowed | dep |
| 1.21.11 | cloth-config (dep) | 21.11.169+fabric | LGPL-3.0 | allowed | dep |
| 26.4 | sodium | mc26.4-0.9.4-fabric | Polyform Shield 1.0.0 | download only | yes |
| 26.4 | lithium | mc26.4-0.27.1-fabric | LGPL-3.0 | allowed | yes |
| 26.4 | ferrite-core | 9.0.0-fabric | MIT | allowed | yes |
| 26.4 | immediatelyfast | 1.18.1+26.4.1-fabric (mc 26.4.x) | LGPL-3.0+ | allowed | yes |
| 26.4 | entityculling | 1.12.3 | tr7zw Protective | download only | yes |
| 26.4 | moreculling | 1.10.0-beta.1 | GPL-3.0 | allowed | no |
| 26.4 | dynamic-fps | 3.11.11 | MIT | allowed | yes |
| 26.4 | badoptimizations | 3.0.2 | ISC | allowed | no |
| 26.4 | krypton | 0.3.3 | LGPL-3.0 | allowed | no |
| 26.4 | fabric-api (dep) | 0.170.1+26.4.1 (mc ~26.4) | Apache-2.0 | allowed | dep |
| 26.4 | cloth-config (dep) | 26.4.173+fabric | LGPL-3.0 | allowed | dep |
| 1.8.9 | phosphor-legacy | 0.1.5 (beta) | LGPL-3.0 | allowed | yes |
| 1.8.9 | windows-priority-boost | 1.0.0 | MIT | allowed | yes |
| 1.8.9 | fpspluslf | Ver-D | custom ("free use") | download only (conservative) | no |

ModernFix has no Fabric build for 1.21.11 or 26.4 on Modrinth (listed under `unavailable`).
