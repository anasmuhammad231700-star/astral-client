import sys, json; sys.path.insert(0,'.')
from wear import *
from gen_geometry import md_table, md_faces
from capes import CAPES
from emotes import E, PART_ORDER
from anim import ANIMS
import wings as WG

cape_rows='\n'.join(f"| `{cid}` | {en} | {it} | `cosmetics/capes/{cid}.png` → `assets/astralclient/textures/cape/{cid}.png` | 256×128 |" for cid,_,en,it in CAPES)
anim_rows='\n'.join(f"| `{aid}` | {dict((c[0],c[2]) for c in CAPES)[aid.replace('_animated','')]} (Animated) | {dict((c[0],c[3]) for c in CAPES)[aid.replace('_animated','')]} (Animata) | `cosmetics/capes/{aid}.png` (+ `.png.mcmeta`) | 256×{128*n} = {n} frames × 256×128 | {ft} ticks ({20/ft:g} fps), loop {n*ft/20:g} s |" for aid,_,n,ft in ANIMS)
def emo_table(e):
    L=[f"| part | keyframes `(t s → pitch°, yaw°, roll°)` |","|---|---|"]
    for p in PART_ORDER:
        if p in e['keys']:
            L.append(f"| {p} | " + ' · '.join(f"{r[0]:g}s→({r[1]:g}, {r[2]:g}, {r[3]:g})" for r in e['keys'][p]) + ' |')
    return '\n'.join(L)
emotes_md='\n\n'.join(f"#### `{e['id']}` — {e['en']} / {e['it']}\nduration **{e['dur']} s**, loop **{str(e['loop']).lower()}**, 1.21 glyph `{''.join(ch if ord(ch)<128 else chr(92)+'u%04x'%ord(ch) for ch in e['glyph'])}`, 1.8.9 icon `\"{e['icon']}\"`\n\n"+emo_table(e) for e in E)

hats='\n'.join(f"| `{k}` | {v['en']} | {v['it']} | `cosmetics/headwear/{k}.png` → `assets/astralclient/textures/cosmetic/hat/{k}.png` |" for k,v in {**BANDANAS,**CAPS}.items())
bodies='\n'.join(f"| `{k}` | {v['en']} | {v['it']} | `cosmetics/bodywear/{k}.png` → `assets/astralclient/textures/cosmetic/body/{k}.png` |" for k,v in {**PACKS,**NECKS}.items())

doc=f'''# Astral Collection — Cosmetics Spec (v1.1)

Single source of truth for the **1.8.9** and **1.21.11 / 26.4** integrations. Every number here is generated from
`cosmetics/src/*.py` (the same code that painted the textures), so the art and the spec cannot drift.
Machine-readable copies: `cosmetics/geometry.json` (all cuboids + per-face UVs) and `cosmetics/emotes/emotes.json`.

All art is original, hand-placed pixel art (Python/PIL, pixel by pixel; no image models, no filters, no copied artwork,
logos or names). Lighting is top-left on every item.

---------------------------------------------------------------------------------------------------------
## 0. Conventions (read once, applies to everything)

* **Model space** = vanilla player model space, in model pixels (1 px = 1/16 block): `+x` = wearer's **left**,
  `+y` = **down**, `-z` = **front** (face side). Head part pivot = (0,0,0) (neck); body part pivot = (0,0,0).
  Head box is x −4..4, y −8..0, z −4..4. Body box is x −4..4, y 0..12, z −2..2.
* **"follows"** = the vanilla `ModelPart` whose transform is applied first (`head` or `body`). Render the cosmetic
  right after `parentModel.head.translateAndRotate(ms)` / `body.translateAndRotate(ms)` on 1.21+, or after
  `model.head.preRender(0.0625F)` / `model.body.preRender(0.0625F)` on 1.8.9 (exactly like the existing halo / wings).
  It therefore inherits head turn, sneaking, emote poses, etc.
* **Cuboid** = one vanilla box: `pivot` + `rotation` form the cube's own child `ModelPart` pose
  (`PartPose.offsetAndRotation(px,py,pz, rx,ry,rz)` with degrees→radians; 1.8.9: `setRotationPoint` + rotate angles);
  `origin` / `size` / `inflate` are the `addBox` arguments (`CubeDeformation(inflate)` on 1.21+, the float
  `scaleFactor` argument on 1.8.9). Rotation order is vanilla (Z·Y·X).
* **UV** = vanilla box-UV (`texOffs(u,v)` / `new ModelRenderer(model, u, v)`), `mirror = false`. Face rectangles below are
  in **UV units** (`u,v w×h`). Size-0 axes are deliberate *planes* (straps, tails, chain, pendant): render them
  **double-sided** (`entityCutoutNoCull` on 1.21+, `GlStateManager.disableCull()` on 1.8.9) with alpha cutout.
* **Texel density**: every model cosmetic PNG is painted at **2 px per UV unit**. Declare the UV texture size in
  units (e.g. 32×32) and bind the 2× PNG (64×64): `LayerDefinition.create(mesh, 32, 32)` / `setTextureSize(32, 32)`.
  UVs are normalised by the declared size, so the 2× image maps 1:1 — do **not** declare the PNG size.
* **Capes** use the vanilla 64×32 cape layout authored at **4×** (256×128), the same size as the shipped capes.
  Front art = layout (1,1)–(11,17) → px (4,4)–(44,68); edges, top/bottom, lining (back face, layout (12,1)) and the
  **elytra region** (layout (22,0), so a worn elytra shows the same design) are all painted.
* Texture filtering: nearest (vanilla default). No mipmaps needed.

---------------------------------------------------------------------------------------------------------
## 1. Sync JSON (worker `clean()` — already updated in `worker/worker.js`)

```json
{{
  "cape": "<cape id>|none",
  "wings": false, "wingsColor": 0, "halo": false, "haloColor": 0,
  "hat":  "<hat id>|none",
  "body": "<body id>|none",
  "pet":  false,
  "aura": "<aura id>|none"
}}
```
* Unknown ids → `"none"`; `pet` is `true` only for a JSON boolean `true` (anything else → `false`).
* Whitelists (worker constants `CAPES`, `HATS`, `BODIES`, `AURAS`):
  * new capes: `eclipse, comet_trail, royal_crest, ember, glacier, sakura_night, circuit, astral_monogram, comet_trail_animated, ember_animated`
  * hat: `none, bandana_paisley, bandana_onyx, bandana_bluecamo, bandana_tricolore, snapback_nightfall, snapback_sandstone`
  * body: `none, backpack_trailblazer, backpack_nebula, necklace_star`
  * aura: `none, aura_stardust, aura_ember`
* Client side: add `hat`, `body`, `pet`, `aura` to the publish payload and to `RemoteCosmetics`/`Cosmetics.State`
  (1.21: record `State(cape, wings, wingsColor, halo, haloColor, hat, body, pet, aura)`), as `ModeSetting`s
  (`hat`, `body`, `aura`, default index 0 = `"none"`) and a `BoolSetting("pet", false)`. Old clients ignore the new
  keys; records from old clients come back with the defaults.
* Emotes are not synced (unchanged behaviour).

---------------------------------------------------------------------------------------------------------
## 2. Capes (8 static + 2 animated)

| id | EN | IT | file → install path | PNG |
|---|---|---|---|---|
{cape_rows}

Add the ids to `Cosmetics.CAPES` on both versions (texture path pattern is unchanged: `textures/cape/<id>.png`).
Designs: **Eclipse** (total eclipse with diamond-ring bead over a planet horizon) · **Comet Trail** (feathered comet
tail, dissolving filaments) · **Royal Crest** (gold crown, heater shield with 8-point star, laurels, ribbon, damask
on deep blue, double gold border) · **Ember** (layered flame tongues + rising sparks) · **Glacier** (faceted ice
shards, violet-shifted shadow facets) · **Sakura Night** (blossom branches, moon, pagoda silhouette, falling petals)
· **Circuit** (PCB traces, vias, central chip with star glyph) · **Astral Monogram** (stylised "A": two tapered legs,
the 4-point star is the crossbar, orbit ring passing behind/in front of the legs).

### 2.1 Animated capes

| id | EN | IT | file | PNG | timing |
|---|---|---|---|---|---|
{anim_rows}

* Strip = frames stacked **vertically**, frame *k* occupies px rows `128·k … 128·k+127`, each frame is a complete
  256×128 cape texture (edges, lining and elytra region included). Loops seamlessly (frame N−1 → 0).
* The `.png.mcmeta` next to each strip is the vanilla-style note (`frametime`, `interpolate:false`, `frames` list, plus an `astralclient` block with `frame_count` / `frame_height_px`).
  Vanilla only animates atlas sprites, **not** player cape textures, so the client must animate it itself,
  identically on both versions:
  1. At resource load slice the strip into N textures and register them as
     `astralclient:textures/cape/<id>/f<k>` (1.21+: `NativeImage` sub-copies → `DynamicTexture` → `TextureManager.register`;
     1.8.9: `BufferedImage.getSubimage` → `DynamicTexture` → `TextureManager.registerTexture`).
  2. `capeTexture("<id>")` returns frame `k = floor((worldTicks + partialTick) / frametime) mod N`
     (`worldTicks` = client level game time; comet: frametime 2, N 12; ember: frametime 2, N 10).
  3. `WavyCapesModule.isAstral(tex)` must also accept the `textures/cape/<id>/f<k>` paths.
* Animation content — Comet: stars twinkle on their own phases, side filaments' dashes and a glint scroll along
  the tail, head sparkle pulses every 4 frames. Ember: flame tongues breathe ±10 % with per-tongue phase, sparks rise
  14 px per loop.

### 2.2 Cape interaction rules (both versions)
* With a body cosmetic `backpack_*` equipped the cape (rigid or wavy) is translated **+3.5 px along body +z**
  (behind the backpack) before drawing. Necklace: no change.

---------------------------------------------------------------------------------------------------------
## 3. Headwear (`hat`)

| id | EN | IT | file → install path |
|---|---|---|---|
{hats}

Render: follows **head**; render type `entityCutoutNoCull(tex)`; hidden when the head equipment slot is not empty
(helmet, skull, carved pumpkin) and when the player is invisible. Light = the player's packed light.

### 3.1 Bandana — geometry (shared by all 4 colourways)
Declared UV texture **{BANDANA_TEX[0]}×{BANDANA_TEX[1]}** units → PNG **{BANDANA_TEX[0]*2}×{BANDANA_TEX[1]*2}**.

{md_table(BANDANA_CUBES)}

Face UV rectangles (`u,v w×h`, UV units):

{md_faces(BANDANA_CUBES)}

* `band` top/bottom faces are painted only as a 1-unit rim; their inner area is transparent (it would be inside
  the head). The four side faces form one continuous strip (west→north→east→south) so the pattern wraps seamlessly;
  gathered creases are painted on the south face toward the knot.
* Tails are swallow-tail notched (alpha) and **animated**: `tail.xRot = rad(18 + 4·sin(age·0.09 + φ)) +
  min(rad(40), limbSwingAmount·rad(60))`, φ = 0 (right) / 1.3 (left); `zRot` stays ±16° as in the table.
  `age` = ageInTicks + partialTick. While sneaking add +10° to xRot.
* Colourways: **Paisley** (original teardrop-curl + diamond motif, cream on red), **Onyx** (interlocking chevrons,
  pinstripe edge — no skulls), **Blue Camo** (hand-placed 32 px camo repeat), **Tricolore** (green/white/red bands,
  tails striped lengthwise).

### 3.2 Snapback — geometry (shared by both colourways)
Declared UV texture **{CAP_TEX[0]}×{CAP_TEX[1]}** units → PNG **{CAP_TEX[0]*2}×{CAP_TEX[1]*2}**.

{md_table(CAP_CUBES)}

{md_faces(CAP_CUBES)}

* Flat brim (no tilt) — it's a snapback. Brim `up` = top of the visor with stitching rows; `down` = coloured underbrim.
  Crown north = embroidered 4-point star badge; crown south = open back + strap with three snaps; dome top = six-panel
  seams meeting at the button.
* Static (no animation). Colourways: **Nightfall** (ink crown, violet brim, teal underbrim, cyan star),
  **Sandstone** (cream crown, forest-green brim, brick underbrim).

---------------------------------------------------------------------------------------------------------
## 4. Bodywear (`body`)

| id | EN | IT | file → install path |
|---|---|---|---|
{bodies}

Render: follows **body**; `entityCutoutNoCull(tex)`; hidden when invisible.

### 4.1 Backpack — geometry (both colourways)
Declared UV texture **{PACK_TEX[0]}×{PACK_TEX[1]}** units → PNG **{PACK_TEX[0]*2}×{PACK_TEX[1]*2}**.

{md_table(PACK_CUBES)}

{md_faces(PACK_CUBES)}

* `pack` south = outer face (zip, side compression straps, piping); `lid` = flap with buckles (Trailblazer) or the
  star badge (Nebula); `pocket` = front pocket with flap + pull; four strap planes (2 over the shoulders, 2 down the
  chest).
* Rules: hidden while an **elytra** is worn; with a **chestplate** worn translate the whole backpack +1 px along +z
  and the chest straps −0.6 px along z (stay outside the armour). Static.

### 4.2 Star necklace — geometry
Declared UV texture **{NECK_TEX[0]}×{NECK_TEX[1]}** units → PNG **{NECK_TEX[0]*2}×{NECK_TEX[1]*2}**.

{md_table(NECK_CUBES)}

{md_faces(NECK_CUBES)}

* Gold chain (2-px alternating links) in a V from the collar to a 4-point star pendant with a cyan gem.
* Hidden while a chestplate is worn. Pendant sway: `pendant.xRot = −min(rad(25), limbSwingAmount·rad(30))`
  (swings out from the chest while walking); chain static.

---------------------------------------------------------------------------------------------------------
## 5. Pet — Mini-Me (`pet: true`)

id `mini_me` (only pet; the sync field is the boolean `pet`). EN **Mini-Me** · IT **Mini-Me**. No texture: it renders
the owner's own skin (same `PlayerSkin` texture and model type slim/wide) with a second player model instance
(1.21+: baked from `ModelLayers.PLAYER` / `PLAYER_SLIM`; 1.8.9: `new PlayerEntityModel(0.0F, slim)`).

* **Anchor**: follows **body**. Transform, in order (model px, then blocks = px/16):
  `translate(+6.0, −0.2, 0.0) px` (top of the wearer's left shoulder) → `scale(0.35)` →
  `translate(0, −12, 0) px` (so the mini's hips sit on the shoulder) → render.
* **Pose** (set on the mini model every frame, no vanilla animation): seated —
  `rightLeg.xRot = leftLeg.xRot = −1.40 rad`, `rightLeg.yRot = +0.10`, `leftLeg.yRot = −0.10`; arms resting
  `rightArm.xRot = leftArm.xRot = −0.30 + 0.05·sin(age·0.067)`; head copies the wearer's head `xRot/yRot`
  (relative to the body) multiplied by 0.6.
* **Idle bob**: extra `translate(0, −0.6·|sin(age·0.10)|, 0) px` *before* the scale (a small hop), frozen while the
  wearer is sneaking.
* Draw only the base skin parts + outer layers (hat/jacket/sleeves/pants). No armour, items, cape, cosmetics,
  name tag or shadow. Same packed light and overlay as the wearer.
* Hidden: wearer invisible; first-person camera for the local player (except in the inventory/preview screen);
  while an elytra is gliding.

---------------------------------------------------------------------------------------------------------
## 6. Auras (`aura`)

Client-side particles owned by the cosmetics code (do not register vanilla particle types, so both versions
behave the same). One emitter per player that has an aura, ticked at 20 TPS in the client tick.

| id | EN | IT | sprite strip |
|---|---|---|---|
| `aura_stardust` | Stardust Aura | Aura Polvere di Stelle | `cosmetics/aura/aura_stardust.png` → `assets/astralclient/textures/cosmetic/aura/aura_stardust.png` (32×8 = 4 frames of 8×8) |
| `aura_ember` | Ember Aura | Aura di Brace | `cosmetics/aura/aura_ember.png` → `assets/astralclient/textures/cosmetic/aura/aura_ember.png` (32×8 = 4 frames of 8×8) |

| parameter | aura_stardust | aura_ember |
|---|---|---|
| spawn rate (standing / moving) | 6 /s · 12 /s | 8 /s · 14 /s |
| max alive per player | 40 | 40 |
| spawn volume (around feet centre) | cylinder r 0.55–0.75 blocks, height 0.0–1.9 | cylinder r 0.30–0.60, height 0.0–0.6 |
| initial velocity (blocks/tick) | y +0.010…+0.020; tangential orbit 2°/tick around the player axis | y +0.030…+0.050; xz 0 |
| per-tick motion | velocity ×0.99 | velocity ×0.96; x += 0.01·sin(age·0.6+seed) |
| lifetime | 30–45 ticks | 20–32 ticks |
| sprite frame by life fraction | 0: 0–25 %, 1: 25–55 %, 2: 55–85 %, 3: 85–100 % | 0: 0–30 %, 1: 30–60 %, 2: 60–85 %, 3: 85–100 % |
| quad size (blocks) | 0.10–0.16, × (0.55→1.0 over the first 18 % of life) × (1→0.7 over the last 20 %) (v1.1) | same curve, 0.08–0.12 |
| alpha | fades in over the first 12 %, out over the last 15 % (v1.1); stardust also twinkles ×(0.72 + 0.28·sin((age+pt)·0.9 + seed)) | fade in / out only |
| colour | from sprite (no tint) | from sprite (no tint) |

Palette — stardust: `#ffffff #b9f4ff #6fb8ff #9a74ff`; ember: `#fff0b0 #ffb347 #e2552a #8c1f1a`.
Render camera-facing quads, translucent, **full-bright** (light 15728880), depth-test on, depth-write off.
Hidden for invisible/spectator players and beyond 32 blocks from the camera; local player in first person spawns at
half rate. Particles are positioned in world space (they stay behind when the player walks — intended trail).

---------------------------------------------------------------------------------------------------------
## 7. Emotes (6 new)

Paste-ready code generated from one keyframe table: `cosmetics/emotes/Emote_1.21.11_26.4.java.txt` (enum constants,
`KF_*` tables, `kf()` helper, `case` blocks for `EmoteManager.applyPose`; identical for 1.21.11 and 26.4) and
`cosmetics/emotes/Emotes_1.8.9.java.txt` (enum constants in the 1.8.9 `(id, icon, durationMs)` format, same tables
and helper, `case` blocks for `Emotes.apply` using `set(part, b, x, y, z)`). Lang lines: `cosmetics/emotes/lang_additions.txt`.

* Rows are `(time s, pitch°, yaw°, roll°)` = the part's `(xRot, yRot, zRot)`, smoothstep-interpolated, clamped
  at both ends; the existing blend-in/out (`w` on 1.21+, `b` on 1.8.9) still wraps everything, and the existing
  stop rules (movement, attack, duration) are unchanged.
* Sign conventions are the ones the shipped emotes already use: `xRot<0` lifts an arm forward/up; `rightArm zRot>0`
  lifts it sideways (`leftArm` negative); `rightArm yRot<0` swings it inward (`leftArm` positive); `head xRot>0`
  looks down.
* `salute` already exists on 1.8.9 with an equivalent pose, so the 1.8.9 file adds the other five; 1.21/26.4 gain all
  six. Final ids: `facepalm, victory, salute, shrug, think, cheer` (wave/clap/dab/tpose/dance/bow already exist and
  are untouched).
* The emote wheels must lay out 11–12 entries instead of 6 (check the wheel's slice math).

{emotes_md}

---------------------------------------------------------------------------------------------------------
## 8. Files

```
cosmetics/
  COSMETICS_SPEC.md          this file
  geometry.json              every cuboid + per-face UVs (machine readable)
  capes/<id>.png             8 static capes (256×128)
  capes/<id>_animated.png    2 animated strips + .png.mcmeta
  headwear/<id>.png          4 bandanas + 2 snapbacks (64×64, declared 32×32)
  bodywear/<id>.png          2 backpacks (128×64, declared 64×32), necklace (64×32, declared 32×16)
  aura/<id>.png              particle sprite strips (32×8)
  wings/wings.png, halo.png  v1.1 wings + halo textures (section 9)
  emotes/                    Java snippets (1.21.11/26.4 and 1.8.9), emotes.json, lang lines
  previews/                  8× / 3D mock sheets used for art review (not shipped)
  src/                       the generators (python3 src/build_all.py etc.)
```
Regenerate: `cd cosmetics/src && python3 wings.py && python3 preview_wings.py && python3 preview_capes.py && python3 anim.py && python3 preview_wear.py && python3 build_all.py && python3 emotes.py && python3 gen_geometry.py && python3 gen_spec.py`.

---------------------------------------------------------------------------------------------------------
## 9. Wings and halo (v1.1 redesign)

Generated by `cosmetics/src/wings.py` (textures + numbers) and checked with `cosmetics/src/preview_wings.py`
(same transform chain as the Java code). Java: `cosmetics/WingRenderer.java` on all three versions
(1.21.11 / 26.4: `submitCustomGeometry` + `RenderTypes.entityTranslucent`, 1.8.9: Tessellator `POSITION_TEXTURE_COLOR`).

| asset | file → install path | PNG |
|---|---|---|
| wings | `cosmetics/wings/wings.png` → `assets/astralclient/textures/cosmetic/wings.png` | {WG.TEX}×{WG.TEX}, art in u 0..{WG.ART_W}, v 0..{WG.ART_H} ({WG.DENS} texels per model px) |
| halo | `cosmetics/wings/halo.png` → `assets/astralclient/textures/cosmetic/halo.png` | {WG.HALO_TEX}×{WG.HALO_TEX} |

**Wings** — follow **body**; hidden while an elytra is worn (unchanged). Pearl-greyscale feathers (primaries, secondaries,
greater + lesser coverts with cast shadows, bright leading edge) so `wingsColor` multiplies cleanly; texture alpha is
cut out (alpha < 0.1 discarded). Each side = 2 double-sided quads hinged at x = {WG.HINGE_PX:g} px:

| part | local x (px) | local y (px) | u (texels) | v (texels) |
|---|---|---|---|---|
| inner (arm) panel | 0 .. {WG.HINGE_PX:g} | {WG.TOP_PX:g} .. {WG.BOT_PX:g} | 0 .. {WG.HINGE_T} | 0 .. {WG.ART_H} |
| outer (hand) panel | 0 .. {WG.W_PX - WG.HINGE_PX:g} (after the hinge) | {WG.TOP_PX:g} .. {WG.BOT_PX:g} | {WG.HINGE_T} .. {WG.ART_W} | 0 .. {WG.ART_H} |

Transform, per side `s = ±1` (+1 = wearer's left), after `body.translateAndRotate` / `body.preRender`:
`translate(s·{WG.ROOT[0]:g}, {WG.ROOT[1]:g}, {WG.ROOT[2]:g} [+3.5 with a backpack, else +1.2 with an Astral cape]) px → rotY(s·−yaw) → rotZ(s·−roll) → scale(s,1,1) →`
inner panel → `translate({WG.HINGE_PX:g} px, 0, 0) → rotY(−fold)` → outer panel.
Size: total span ≈ 19.5 px = 1.22 blocks at rest (v1.0: ≈ 32 px = 2.0 blocks → **61 %**). The wing top stays below
the neck line within 4 px of the spine, so it never clips the head.

Animation — per-player smoothed state `(phase, I, sneak)` keyed by entity id, `dt` = render age delta in ticks:
* target intensity `I*`: creative flight 1.0 · airborne (not on ground, not riding, not in water) 0.75 · sprinting 0.55 ·
  walking (limb speed > 0.08) 0.3 · idle 0. `I += (I* − I)·(1 − e^(−{WG.ANIM['ease']}·dt))`; `sneak` eases at twice that rate.
* `phase += dt·({WG.ANIM['speed_idle']} + {WG.ANIM['speed_add']}·I)` (idle ≈ 5.7 s per beat, full flight ≈ 1.1 s).
* `amp = ({WG.ANIM['amp_idle']:g} + {WG.ANIM['amp_add']:g}·I)·(1 − 0.6·sneak)`;
  `yaw = max({WG.ANIM['min_yaw']:g}, {WG.ANIM['rest_yaw']:g} + {WG.ANIM['sneak_yaw']:g}·sneak + amp·sin φ)`;
  `fold = max(0, {WG.ANIM['rest_fold']:g} + {WG.ANIM['sneak_fold']:g}·sneak + 0.6·amp·sin(φ − {WG.ANIM['lag']:g}))` (outer panel lags → wave);
  `roll = {WG.ANIM['roll']:g}·(1 − 0.5·sneak) + 0.5·amp·sin φ`. Sneaking folds the wings back and halves the beat.
* Light: the player's packed light on every version (v1.0 on 1.8.9 drew them full-bright).

**Halo** — follows **head**, full-bright, tinted by `haloColor`. Horizontal quad r = {WG.HALO_R_BLOCK:g} block at
y = −0.68 block + 0.02·sin(age·0.06); wobble rotX 4°·sin(age·0.045), rotZ 4°·cos(age·0.045); spin 1.2°/tick. Texture:
bevelled ring (r {WG.HALO_RING[0]:g}–{WG.HALO_RING[1]:g} texels) with a specular streak, four sparkles and a soft outer/inner glow.
'''
open('../COSMETICS_SPEC.md','w').write(doc)
print(len(doc))
