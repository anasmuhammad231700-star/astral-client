# Astral Collection — Cosmetics Spec (v1.1)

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
{
  "cape": "<cape id>|none",
  "wings": false, "wingsColor": 0, "halo": false, "haloColor": 0,
  "hat":  "<hat id>|none",
  "body": "<body id>|none",
  "pet":  false,
  "aura": "<aura id>|none"
}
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
| `eclipse` | Eclipse | Eclissi | `cosmetics/capes/eclipse.png` → `assets/astralclient/textures/cape/eclipse.png` | 256×128 |
| `comet_trail` | Comet Trail | Scia di Cometa | `cosmetics/capes/comet_trail.png` → `assets/astralclient/textures/cape/comet_trail.png` | 256×128 |
| `royal_crest` | Royal Crest | Stemma Reale | `cosmetics/capes/royal_crest.png` → `assets/astralclient/textures/cape/royal_crest.png` | 256×128 |
| `ember` | Ember | Brace | `cosmetics/capes/ember.png` → `assets/astralclient/textures/cape/ember.png` | 256×128 |
| `glacier` | Glacier | Ghiacciaio | `cosmetics/capes/glacier.png` → `assets/astralclient/textures/cape/glacier.png` | 256×128 |
| `sakura_night` | Sakura Night | Notte di Sakura | `cosmetics/capes/sakura_night.png` → `assets/astralclient/textures/cape/sakura_night.png` | 256×128 |
| `circuit` | Circuit | Circuito | `cosmetics/capes/circuit.png` → `assets/astralclient/textures/cape/circuit.png` | 256×128 |
| `astral_monogram` | Astral Monogram | Monogramma Astral | `cosmetics/capes/astral_monogram.png` → `assets/astralclient/textures/cape/astral_monogram.png` | 256×128 |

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
| `comet_trail_animated` | Comet Trail (Animated) | Scia di Cometa (Animata) | `cosmetics/capes/comet_trail_animated.png` (+ `.png.mcmeta`) | 256×1536 = 12 frames × 256×128 | 2 ticks (10 fps), loop 1.2 s |
| `ember_animated` | Ember (Animated) | Brace (Animata) | `cosmetics/capes/ember_animated.png` (+ `.png.mcmeta`) | 256×1280 = 10 frames × 256×128 | 2 ticks (10 fps), loop 1 s |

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
| `bandana_paisley` | Paisley Bandana | Bandana Paisley | `cosmetics/headwear/bandana_paisley.png` → `assets/astralclient/textures/cosmetic/hat/bandana_paisley.png` |
| `bandana_onyx` | Onyx Bandana | Bandana Onice | `cosmetics/headwear/bandana_onyx.png` → `assets/astralclient/textures/cosmetic/hat/bandana_onyx.png` |
| `bandana_bluecamo` | Blue Camo Bandana | Bandana Mimetica Blu | `cosmetics/headwear/bandana_bluecamo.png` → `assets/astralclient/textures/cosmetic/hat/bandana_bluecamo.png` |
| `bandana_tricolore` | Tricolore Bandana | Bandana Tricolore | `cosmetics/headwear/bandana_tricolore.png` → `assets/astralclient/textures/cosmetic/hat/bandana_tricolore.png` |
| `snapback_nightfall` | Nightfall Snapback | Snapback Nightfall | `cosmetics/headwear/snapback_nightfall.png` → `assets/astralclient/textures/cosmetic/hat/snapback_nightfall.png` |
| `snapback_sandstone` | Sandstone Snapback | Snapback Sabbia | `cosmetics/headwear/snapback_sandstone.png` → `assets/astralclient/textures/cosmetic/hat/snapback_sandstone.png` |

Render: follows **head**; render type `entityCutoutNoCull(tex)`; hidden when the head equipment slot is not empty
(helmet, skull, carved pumpkin) and when the player is invisible. Light = the player's packed light.

### 3.1 Bandana — geometry (shared by all 4 colourways)
Declared UV texture **32×32** units → PNG **64×64**.

| cube | follows | pivot (x,y,z) | rotation deg (x,y,z) | box origin (x,y,z) | size (w,h,d) | texOffs (u,v) | inflate |
|---|---|---|---|---|---|---|---|
| `band` | head | 0, 0, 0 | 0, 0, 0 | -4, -7.6, -4 | 8, 3, 8 | 0, 0 | 0.55 |
| `knot` | head | 0, 0, 0 | 0, 0, 0 | -1, -7.1, 4.1 | 2, 2, 1 | 0, 12 | 0.45 |
| `tail_right` | head | -0.6, -5.4, 5.3 | 18, 0, 16 | -1.5, 0, 0 | 3, 6, 0 | 8, 12 | 0 |
| `tail_left` | head | 0.6, -5.4, 5.3 | 18, 0, -16 | -1.5, 0, 0 | 3, 6, 0 | 14, 12 | 0 |

Face UV rectangles (`u,v w×h`, UV units):

| cube | north (front) | south (back) | west (-x, wearer's right) | east (+x, wearer's left) | up | down |
|---|---|---|---|---|---|---|
| `band` | 8,8 8x3 | 24,8 8x3 | 0,8 8x3 | 16,8 8x3 | 8,0 8x8 | 16,0 8x8 |
| `knot` | 1,13 2x2 | 4,13 2x2 | 0,13 1x2 | 3,13 1x2 | 1,12 2x1 | 3,12 2x1 |
| `tail_right` | 8,12 3x6 | 11,12 3x6 | — | — | — | — |
| `tail_left` | 14,12 3x6 | 17,12 3x6 | — | — | — | — |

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
Declared UV texture **32×32** units → PNG **64×64**.

| cube | follows | pivot (x,y,z) | rotation deg (x,y,z) | box origin (x,y,z) | size (w,h,d) | texOffs (u,v) | inflate |
|---|---|---|---|---|---|---|---|
| `crown` | head | 0, 0, 0 | 0, 0, 0 | -4, -9, -4 | 8, 3, 8 | 0, 0 | 0.55 |
| `dome` | head | 0, 0, 0 | 0, 0, 0 | -3, -10, -3 | 6, 1, 6 | 0, 11 | 0.3 |
| `button` | head | 0, 0, 0 | 0, 0, 0 | -1, -11, -1 | 2, 1, 2 | 24, 11 | -0.2 |
| `brim` | head | 0, 0, 0 | 0, 0, 0 | -4.5, -6, -9.5 | 9, 1, 5 | 0, 18 | 0 |

| cube | north (front) | south (back) | west (-x, wearer's right) | east (+x, wearer's left) | up | down |
|---|---|---|---|---|---|---|
| `crown` | 8,8 8x3 | 24,8 8x3 | 0,8 8x3 | 16,8 8x3 | 8,0 8x8 | 16,0 8x8 |
| `dome` | 6,17 6x1 | 18,17 6x1 | 0,17 6x1 | 12,17 6x1 | 6,11 6x6 | 12,11 6x6 |
| `button` | 26,13 2x1 | 30,13 2x1 | 24,13 2x1 | 28,13 2x1 | 26,11 2x2 | 28,11 2x2 |
| `brim` | 5,23 9x1 | 19,23 9x1 | 0,23 5x1 | 14,23 5x1 | 5,18 9x5 | 14,18 9x5 |

* Flat brim (no tilt) — it's a snapback. Brim `up` = top of the visor with stitching rows; `down` = coloured underbrim.
  Crown north = embroidered 4-point star badge; crown south = open back + strap with three snaps; dome top = six-panel
  seams meeting at the button.
* Static (no animation). Colourways: **Nightfall** (ink crown, violet brim, teal underbrim, cyan star),
  **Sandstone** (cream crown, forest-green brim, brick underbrim).

---------------------------------------------------------------------------------------------------------
## 4. Bodywear (`body`)

| id | EN | IT | file → install path |
|---|---|---|---|
| `backpack_trailblazer` | Trailblazer Backpack | Zaino Trailblazer | `cosmetics/bodywear/backpack_trailblazer.png` → `assets/astralclient/textures/cosmetic/body/backpack_trailblazer.png` |
| `backpack_nebula` | Nebula Backpack | Zaino Nebula | `cosmetics/bodywear/backpack_nebula.png` → `assets/astralclient/textures/cosmetic/body/backpack_nebula.png` |
| `necklace_star` | Star Necklace | Collana Stella | `cosmetics/bodywear/necklace_star.png` → `assets/astralclient/textures/cosmetic/body/necklace_star.png` |

Render: follows **body**; `entityCutoutNoCull(tex)`; hidden when invisible.

### 4.1 Backpack — geometry (both colourways)
Declared UV texture **64×32** units → PNG **128×64**.

| cube | follows | pivot (x,y,z) | rotation deg (x,y,z) | box origin (x,y,z) | size (w,h,d) | texOffs (u,v) | inflate |
|---|---|---|---|---|---|---|---|
| `pack` | body | 0, 0, 0 | 0, 0, 0 | -3, 1, 2 | 6, 8, 3 | 0, 0 | 0.25 |
| `lid` | body | 0, 0, 0 | 0, 0, 0 | -3, 0.8, 2 | 6, 2, 3 | 18, 0 | 0.45 |
| `pocket` | body | 0, 0, 0 | 0, 0, 0 | -2, 5, 5 | 4, 3, 1 | 18, 6 | 0.1 |
| `strap_right_front` | body | 0, 0, 0 | 0, 0, 0 | -3, 0, -2.35 | 1, 8, 0 | 36, 0 | 0 |
| `strap_left_front` | body | 0, 0, 0 | 0, 0, 0 | 2, 0, -2.35 | 1, 8, 0 | 38, 0 | 0 |
| `strap_right_top` | body | 0, 0, 0 | 0, 0, 0 | -3, -0.3, -2.35 | 1, 0, 5 | 40, 0 | 0 |
| `strap_left_top` | body | 0, 0, 0 | 0, 0, 0 | 2, -0.3, -2.35 | 1, 0, 5 | 40, 6 | 0 |

| cube | north (front) | south (back) | west (-x, wearer's right) | east (+x, wearer's left) | up | down |
|---|---|---|---|---|---|---|
| `pack` | 3,3 6x8 | 12,3 6x8 | 0,3 3x8 | 9,3 3x8 | 3,0 6x3 | 9,0 6x3 |
| `lid` | 21,3 6x2 | 30,3 6x2 | 18,3 3x2 | 27,3 3x2 | 21,0 6x3 | 27,0 6x3 |
| `pocket` | 19,7 4x3 | 24,7 4x3 | 18,7 1x3 | 23,7 1x3 | 19,6 4x1 | 23,6 4x1 |
| `strap_right_front` | 36,0 1x8 | 37,0 1x8 | — | — | — | — |
| `strap_left_front` | 38,0 1x8 | 39,0 1x8 | — | — | — | — |
| `strap_right_top` | — | — | — | — | 45,0 1x5 | 46,0 1x5 |
| `strap_left_top` | — | — | — | — | 45,6 1x5 | 46,6 1x5 |

* `pack` south = outer face (zip, side compression straps, piping); `lid` = flap with buckles (Trailblazer) or the
  star badge (Nebula); `pocket` = front pocket with flap + pull; four strap planes (2 over the shoulders, 2 down the
  chest).
* Rules: hidden while an **elytra** is worn; with a **chestplate** worn translate the whole backpack +1 px along +z
  and the chest straps −0.6 px along z (stay outside the armour). Static.

### 4.2 Star necklace — geometry
Declared UV texture **32×16** units → PNG **64×32**.

| cube | follows | pivot (x,y,z) | rotation deg (x,y,z) | box origin (x,y,z) | size (w,h,d) | texOffs (u,v) | inflate |
|---|---|---|---|---|---|---|---|
| `chain_right` | body | -2.2, 0.05, -2.3 | 0, 0, -24 | -0.5, 0, 0 | 1, 4, 0 | 0, 0 | 0 |
| `chain_left` | body | 2.2, 0.05, -2.3 | 0, 0, 24 | -0.5, 0, 0 | 1, 4, 0 | 2, 0 | 0 |
| `chain_top_right` | body | 0, 0, 0 | 0, 0, 0 | -3, -0.32, -2.3 | 1, 0, 4 | 4, 0 | 0 |
| `chain_top_left` | body | 0, 0, 0 | 0, 0, 0 | 2, -0.32, -2.3 | 1, 0, 4 | 4, 5 | 0 |
| `pendant` | body | 0, 3.2, -2.45 | 0, 0, 0 | -2, 0, 0 | 4, 4, 0 | 14, 0 | 0 |

| cube | north (front) | south (back) | west (-x, wearer's right) | east (+x, wearer's left) | up | down |
|---|---|---|---|---|---|---|
| `chain_right` | 0,0 1x4 | 1,0 1x4 | — | — | — | — |
| `chain_left` | 2,0 1x4 | 3,0 1x4 | — | — | — | — |
| `chain_top_right` | — | — | — | — | 8,0 1x4 | 9,0 1x4 |
| `chain_top_left` | — | — | — | — | 8,5 1x4 | 9,5 1x4 |
| `pendant` | 14,0 4x4 | 18,0 4x4 | — | — | — | — |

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

#### `facepalm` — Facepalm / Facepalm
duration **2.6 s**, loop **false**, 1.21 glyph `\u2639`, 1.8.9 icon `"eye"`

| part | keyframes `(t s → pitch°, yaw°, roll°)` |
|---|---|
| head | 0s→(0, 0, 0) · 0.35s→(24, 0, 0) · 0.7s→(26, -9, 0) · 1.05s→(26, 9, 0) · 1.4s→(26, -9, 0) · 1.75s→(26, 7, 0) · 2.1s→(24, 0, 0) |
| body | 0s→(0, 0, 0) · 0.4s→(8, 0, 0) · 2.6s→(8, 0, 0) |
| rightArm | 0s→(0, 0, 0) · 0.35s→(-128, -38, 0) · 2.2s→(-128, -38, 0) · 2.6s→(0, 0, 0) |
| leftArm | 0s→(0, 0, 0) · 0.4s→(-8, 0, -6) · 2.6s→(-8, 0, -6) |

#### `victory` — Victory / Vittoria
duration **2.8 s**, loop **false**, 1.21 glyph `\u270c`, 1.8.9 icon `"crown"`

| part | keyframes `(t s → pitch°, yaw°, roll°)` |
|---|---|
| head | 0s→(0, 0, 0) · 0.3s→(-22, 0, 0) · 2.8s→(-22, 0, 0) |
| rightArm | 0s→(0, 0, 0) · 0.3s→(-10, 0, 152) · 0.6s→(-10, 0, 128) · 0.9s→(-10, 0, 152) · 1.2s→(-10, 0, 128) · 1.5s→(-10, 0, 152) · 2.8s→(-10, 0, 152) |
| leftArm | 0s→(0, 0, 0) · 0.3s→(-10, 0, -152) · 0.6s→(-10, 0, -128) · 0.9s→(-10, 0, -152) · 1.2s→(-10, 0, -128) · 1.5s→(-10, 0, -152) · 2.8s→(-10, 0, -152) |
| rightLeg | 0s→(0, 0, 0) · 0.3s→(0, 0, 8) · 2.8s→(0, 0, 8) |
| leftLeg | 0s→(0, 0, 0) · 0.3s→(0, 0, -8) · 2.8s→(0, 0, -8) |

#### `salute` — Salute / Saluto Militare
duration **2.5 s**, loop **false**, 1.21 glyph `\u2691`, 1.8.9 icon `"flag"`

| part | keyframes `(t s → pitch°, yaw°, roll°)` |
|---|---|
| head | 0s→(0, 0, 0) · 0.25s→(-4, 0, 0) · 2.5s→(-4, 0, 0) |
| rightArm | 0s→(0, 0, 0) · 0.25s→(-146, -12, 22) · 2.1s→(-146, -12, 22) · 2.5s→(0, 0, 0) |
| leftArm | 0s→(0, 0, 0) · 0.25s→(0, 0, -2) · 2.5s→(0, 0, -2) |
| rightLeg | 0s→(0, 0, 0) · 0.25s→(0, 0, 0) |
| leftLeg | 0s→(0, 0, 0) · 0.25s→(0, 0, 0) |

#### `shrug` — Shrug / Boh
duration **2.2 s**, loop **false**, 1.21 glyph `\u00af`, 1.8.9 icon `"arrow"`

| part | keyframes `(t s → pitch°, yaw°, roll°)` |
|---|---|
| head | 0s→(0, 0, 0) · 0.3s→(-6, 0, 13) · 0.8s→(-6, 0, -13) · 1.3s→(-6, 0, 13) · 1.8s→(-6, 0, 0) |
| rightArm | 0s→(0, 0, 0) · 0.3s→(-28, 18, 34) · 1.8s→(-28, 18, 34) · 2.2s→(0, 0, 0) |
| leftArm | 0s→(0, 0, 0) · 0.3s→(-28, -18, -34) · 1.8s→(-28, -18, -34) · 2.2s→(0, 0, 0) |

#### `think` — Think / Pensieroso
duration **3.2 s**, loop **false**, 1.21 glyph `?`, 1.8.9 icon `"chat"`

| part | keyframes `(t s → pitch°, yaw°, roll°)` |
|---|---|
| head | 0s→(0, 0, 0) · 0.4s→(6, -14, 8) · 1.2s→(10, -14, 8) · 1.8s→(4, -14, 8) · 2.4s→(10, -14, 8) · 2.8s→(6, -14, 8) |
| rightArm | 0s→(0, 0, 0) · 0.4s→(-104, -42, 0) · 2.8s→(-104, -42, 0) · 3.2s→(0, 0, 0) |
| leftArm | 0s→(0, 0, 0) · 0.4s→(-42, 34, 0) · 2.8s→(-42, 34, 0) · 3.2s→(0, 0, 0) |

#### `cheer` — Cheer / Tifo
duration **3.0 s**, loop **false**, 1.21 glyph `\u2605`, 1.8.9 icon `"sun"`

| part | keyframes `(t s → pitch°, yaw°, roll°)` |
|---|---|
| head | 0s→(0, 0, 0) · 0.3s→(-14, 0, 8) · 0.6s→(-14, 0, -8) · 0.9s→(-14, 0, 8) · 1.2s→(-14, 0, -8) · 1.5s→(-14, 0, 8) · 1.8s→(-14, 0, -8) · 2.1s→(-14, 0, 8) · 2.4s→(-14, 0, 0) |
| body | 0s→(0, 0, 0) · 0.3s→(0, 6, 0) · 0.6s→(0, -6, 0) · 0.9s→(0, 6, 0) · 1.2s→(0, -6, 0) · 1.5s→(0, 6, 0) · 1.8s→(0, -6, 0) · 2.1s→(0, 6, 0) · 2.4s→(0, 0, 0) |
| rightArm | 0s→(0, 0, 0) · 0.3s→(-8, 0, 172) · 0.6s→(-8, 0, 140) · 0.9s→(-8, 0, 172) · 1.2s→(-8, 0, 140) · 1.5s→(-8, 0, 172) · 1.8s→(-8, 0, 140) · 2.1s→(-8, 0, 172) · 2.4s→(-8, 0, 156) |
| leftArm | 0s→(0, 0, 0) · 0.3s→(-8, 0, -140) · 0.6s→(-8, 0, -172) · 0.9s→(-8, 0, -140) · 1.2s→(-8, 0, -172) · 1.5s→(-8, 0, -140) · 1.8s→(-8, 0, -172) · 2.1s→(-8, 0, -140) · 2.4s→(-8, 0, -156) |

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
| wings | `cosmetics/wings/wings.png` → `assets/astralclient/textures/cosmetic/wings.png` | 64×64, art in u 0..36, v 0..44 (4 texels per model px) |
| halo | `cosmetics/wings/halo.png` → `assets/astralclient/textures/cosmetic/halo.png` | 64×64 |

**Wings** — follow **body**; hidden while an elytra is worn (unchanged). Pearl-greyscale feathers (primaries, secondaries,
greater + lesser coverts with cast shadows, bright leading edge) so `wingsColor` multiplies cleanly; texture alpha is
cut out (alpha < 0.1 discarded). Each side = 2 double-sided quads hinged at x = 4 px:

| part | local x (px) | local y (px) | u (texels) | v (texels) |
|---|---|---|---|---|
| inner (arm) panel | 0 .. 4 | -5 .. 6 | 0 .. 16 | 0 .. 44 |
| outer (hand) panel | 0 .. 5 (after the hinge) | -5 .. 6 | 16 .. 36 | 0 .. 44 |

Transform, per side `s = ±1` (+1 = wearer's left), after `body.translateAndRotate` / `body.preRender`:
`translate(s·0.5, 4.5, 2.3 [+3.5 with a backpack, else +1.2 with an Astral cape]) px → rotY(s·−yaw) → rotZ(s·−roll) → scale(s,1,1) →`
inner panel → `translate(4 px, 0, 0) → rotY(−fold)` → outer panel.
Size: total span ≈ 19.5 px = 1.22 blocks at rest (v1.0: ≈ 32 px = 2.0 blocks → **61 %**). The wing top stays below
the neck line within 4 px of the spine, so it never clips the head.

Animation — per-player smoothed state `(phase, I, sneak)` keyed by entity id, `dt` = render age delta in ticks:
* target intensity `I*`: creative flight 1.0 · airborne (not on ground, not riding, not in water) 0.75 · sprinting 0.55 ·
  walking (limb speed > 0.08) 0.3 · idle 0. `I += (I* − I)·(1 − e^(−0.08·dt))`; `sneak` eases at twice that rate.
* `phase += dt·(0.055 + 0.22·I)` (idle ≈ 5.7 s per beat, full flight ≈ 1.1 s).
* `amp = (4 + 13·I)·(1 − 0.6·sneak)`;
  `yaw = max(6, 20 + 20·sneak + amp·sin φ)`;
  `fold = max(0, 8 + 14·sneak + 0.6·amp·sin(φ − 0.9))` (outer panel lags → wave);
  `roll = 12·(1 − 0.5·sneak) + 0.5·amp·sin φ`. Sneaking folds the wings back and halves the beat.
* Light: the player's packed light on every version (v1.0 on 1.8.9 drew them full-bright).

**Halo** — follows **head**, full-bright, tinted by `haloColor`. Horizontal quad r = 0.28 block at
y = −0.68 block + 0.02·sin(age·0.06); wobble rotX 4°·sin(age·0.045), rotZ 4°·cos(age·0.045); spin 1.2°/tick. Texture:
bevelled ring (r 19.5–26 texels) with a specular streak, four sparkles and a soft outer/inner glow.
