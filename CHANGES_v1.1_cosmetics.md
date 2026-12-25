# Astral Client — Cosmetics v1.1 (Dec 22 2026)

The wings were redesigned (smaller, layered feathers, smooth flap that follows what the player is doing). The halo got a new texture and a smoother animation, and the aura particles are softer.
All art is original pixel art made with Python/PIL in `cosmetics/src/wings.py`. Nothing was published or pushed.
**Nothing has been tested in game.** Every visual check was made with the offline Python renderer.

## What changed

### Wings (all 3 versions)
- **Size:** the span at rest is about 19.5 model px (1.22 blocks). v1.0 was about 32 px (2.0 blocks), so the new wings are **61 % as wide**. They are also shorter (11 px tall, no longer reaching above the shoulders). They sit on the shoulder blades, starting 4.5 px below the neck and 2.3 px behind the spine.
  Head clearance was checked with a script across the full flap cycle × 5 intensities × sneak. The worst case goes at most 0.16 px into the head box (sub-pixel, at one corner).
- **Shape and texture:** each side is 2 hinged, double-sided quads: an inner "arm" panel (4 px) and an outer "hand" panel (5 px). The texture is `wings.png`, 64×64, with the art in a 36×44 area at 4 texels per px, the same density as the capes. The art has layered primaries and secondaries, greater and lesser coverts with a 1-texel drop shadow, and a bright leading edge with a crisp dark outline. The palette is pearl greyscale, so the **`wingsColor` tint still works** (vertex colour × texel) and reads cleanly in any colour.
- **Animation:** each player has a smoothed state (phase, intensity, sneak) keyed by entity id and driven by the render-age delta, so speed changes never jump.
  - Target intensity: idle 0 → walking 0.3 → sprinting 0.55 → airborne 0.75 → creative flying 1.0.
  - One beat takes about 5.7 s at idle and about 1.1 s in full flight. The amplitude grows from 4° to 17°.
  - The outer panel lags the inner one by 0.9 rad, so the beat travels through the wing as a wave.
  - Sneaking eases the wings into a folded, swept-back pose (+20° yaw, +14° fold) and cuts the beat by 60 %.
  - The yaw never goes below 6°, so the wings never swing into the body.
- **Lighting:** wings now take the player's packed light on 1.8.9 too (they used to be full-bright there, which made them glow in the dark).
- **Spacing from other cosmetics:** with a backpack the wing root moves +3.5 px back (same rule as the cape). With an Astral cape it moves +1.2 px, so the wings sit outside the cape.
- They are still hidden under an elytra on 1.21.11 and 26.4 (unchanged).

### Halo (all 3 versions)
- New 64×64 texture: a bevelled ring with rim lines, a specular streak, four sparkles, and a soft glow inside and outside. It is tinted by `haloColor`.
- Animation: spin 1.2°/tick (was 1.5), a gentle bob of 0.02·sin(age·0.06), and a slight wobble of ±4° on X/Z. It is full-bright.
- On 1.8.9 the old procedural rings are replaced by this same textured quad, so all three versions look the same.

### Auras (all 3 versions)
- Particles now fade in over the first 12 % of their life (before, they popped in at full alpha) and still fade out over the last 15 %.
- Particle size grows from 0.55 to 1.0 over the first 18 % and shrinks to 0.7 over the last 20 %.
- Stardust twinkles: ×(0.72 + 0.28·sin).
- Spawn rules, sprites and colours are unchanged.

### Not changed (on purpose)
- **Cape sway / physics.** The cape physics live in `modules/visual/WavyCapesModule.java` (and `CapeLayerMixin` / `WavyCapeMixin`). Those are module classes, and another agent is editing modules right now, so I left them alone. A next pass could tune the damping there.
- Hats, bodywear, Mini-Me and emotes are unchanged: art, geometry and animation. Their textures already looked fine at in-game scale (see `cosmetics/previews/cosmetics_v1.1_showcase.png`).
- No settings classes, menu/GUI, registries or HUD modules were touched.

## Files

### New
- `cosmetics/src/wings.py`: paints the wings and halo textures, and holds the geometry and animation constants (the source of truth for the Java code).
- `cosmetics/src/preview_wings.py`: offline 3D previews built from the same transform chain as the Java code.
- `cosmetics/wings/wings.png`, `cosmetics/wings/halo.png`: the generated textures.
- `cosmetics/wings/v1.0_wings_reference.png`, `v1.0_halo_reference.png`: the old textures, extracted from `out/astral-hud-0.5.0-mc1.21.11.jar` for the before/after sheets only. They are not shipped.
- `hud-1.21.11/src/main/java/com/astralclient/cosmetics/WingRenderer.java`
- `hud-26.4/src/main/java/com/astralclient/cosmetics/WingRenderer.java` (same file with `ms.rotate` in place of `mulPose`)
- `hud-1.8.9/src/main/java/com/astralclient/cosmetics/WingRenderer.java` (GlStateManager + Tessellator, `POSITION_TEXTURE_COLOR`)

### Modified (small, localized)
- `hud-1.21.11/.../cosmetics/CosmeticsFeatureRenderer.java`, `hud-26.4/.../cosmetics/CosmeticsFeatureRenderer.java`
  - Two call sites now delegate to `WingRenderer.renderWings(...)` and `WingRenderer.renderHalo(...)`.
  - The old private `renderWings`, `renderHalo` and `vertex` methods were removed.
  - A few imports in these files are now unused (harmless, left to keep the diff small).
- `hud-1.8.9/.../cosmetics/CosmeticFeatureRenderer.java`
  - The wings/halo block now uses the textured `WingRenderer`.
  - The old procedural `WING` table and the `wings`, `wingShape`, `halo` and `ring` helpers were removed.
  - Imports were left unchanged.
- `hud-1.21.11/.../cosmetics/Auras.java`, `hud-26.4/.../cosmetics/Auras.java`, `hud-1.8.9/.../cosmetics/AuraParticles.java`: only the per-particle alpha and size lines in the render loop changed.
- `hud-{1.8.9,1.21.11,26.4}/src/main/resources/assets/astralclient/textures/cosmetic/wings.png` and `halo.png`: replaced. 1.8.9 had no such files before, because its old wings and halo were untextured.
- `cosmetics/src/gen_spec.py`: aura table rows, new **section 9 "Wings and halo"**, files list, and the regenerate line.
- `cosmetics/src/gen_geometry.py`: adds `wings` and `halo` entries.
- `cosmetics/src/px.py`: `render(..., blend=False)` gets an optional alpha blend so the halo glow previews correctly. The default output is unchanged.
- `cosmetics/COSMETICS_SPEC.md` (regenerated, now v1.1) and `cosmetics/geometry.json` (regenerated, 11 entries). A pre-change regeneration was byte-identical to the old spec, so the diff contains only the v1.1 edits.

## Build result
All three versions **compile and package** (`BUILD SUCCESSFUL`, `compileJava` executed, and the jars contain `WingRenderer.class` and the new `wings.png` / `halo.png`).

To avoid colliding with the other agent's Gradle daemons and build dirs, I built **copies** of the three projects in `/tmp/cb/`:
- 1.21.11: `tools/gradle-9.9.4`, JDK 25, `GRADLE_USER_HOME=/tmp/gh`, `build -x test --offline`
- 26.4: same toolchain as 1.21.11
- 1.8.9: `hud-1.8.9/tools/gradle-9.4.0`, JDK 21, `GRADLE_USER_HOME=/tmp/gh189`, build dir redirected to `/tmp/cb/build189`

Note: the `tools/gradle-home` symlink points to a `/tmp/gradle-home` that no longer exists, so `tools/g.sh` currently fails with "Could not initialize native services". Setting `GRADLE_USER_HOME=/tmp/gh` works.

The first 1.21.11 copy failed on one ambiguous constructor call, `this(parent, null)` in `AstralMenuScreen`, which came from the other agent's in-progress menu work. I patched it **only in the /tmp copy**. The final rebuild (sources re-copied at 13:17) needed no patch, because that code had been fixed in the real tree.

Verification jars (not the release jars; `out/astral-hud-0.5.0-*.jar` were **not** overwritten): `work/out/cosmetics-v1.1-check/astral-hud-0.5.0-mc1.8.9.jar`, `...-mc1.21.11.jar`, `...-mc26.4.jar`. They also contain whatever state the other agent's GUI work was in at 13:17.

## Previews (offline Python renderer, mannequin skin)
- `cosmetics/previews/wings_before_after.png`: v1.0 vs v1.1 from 3 angles (span 32 → 19.5 px, 61 %)
- `cosmetics/previews/wings_states.png`: idle / sprint / flying up / flying down / sneaking. In the sneak tile only the body box is tilted, an artifact of the preview renderer.
- `cosmetics/previews/wings_flap.gif`: one sprint beat (16 frames)
- `cosmetics/previews/wings_tints_halo.png`: white / violet / gold / cyan / pink tints, with the halo
- `cosmetics/previews/halo_before_after.png`
- `cosmetics/previews/cosmetics_v1.1_showcase.png`: wings with capes, backpack, hats and halo
- `cosmetics/previews/wings_halo_textures.png`: the raw textures at 8× and 5×

Regenerate: `cd cosmetics/src && python3 wings.py && python3 preview_wings.py && python3 gen_geometry.py && python3 gen_spec.py`, then copy `cosmetics/wings/{wings,halo}.png` into the three `assets/astralclient/textures/cosmetic/` folders.

## Untested / risks
- Nothing was run in game, on any version.
- 1.21.11 / 26.4:
  - `RenderTypes.entityTranslucent` is assumed to be double-sided (no cull), as the old one-quad wings relied on. If 26.4 culls it, the back of the wings will not show; the fix is the no-cull translucent variant in `CosRender`.
  - Lighting uses a fixed normal (0,-1,0), the same as v1.0.
- Remote players:
  - The intensity comes from `isSprinting()`, `onGround()` and `getAbilities().flying`. For other players the client may not know `flying`, so they fall back to "airborne" (0.75) while in the air.
  - On 1.21+, `walkAnimationSpeed` decides walking vs idle.
- 1.8.9:
  - The wings are drawn with lighting disabled and the player's lightmap. The halo forces the lightmap to 240 and then restores it.
  - The alpha func is set to 0.05 for the wings/halo and restored to 0.1.
  - The 0.2-block sneak offset from v1.0 is kept.
- The animation state map is capped at 256 players (it is cleared when full, which causes a one-frame phase reset).
- The menu/inventory preview uses the same feature renderer, so it shows the new wings. It was not checked visually.
