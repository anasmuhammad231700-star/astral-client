# Astral Client v1.1: premium home screen and menu polish (Dec 22 2026)

Scope: the Right Shift home screen, plus the mod grid / Settings / Cosmetics menu so they stay consistent.
Versions: hud-1.21.11, hud-26.4 and hud-1.8.9.

- Cosmetics rendering classes were not touched.
- No publish or push.
- Nothing was tested in game. The screenshots below come from a real client under Xvfb + Mesa llvmpipe at 1600x900, on the title screen with no world loaded.

## What changed visually

### 1. Smooth font (the biggest fix)
All Astral menu text now uses **Inter** (SIL OFL 1.1) instead of the Minecraft pixel font. The HUD, chat and the rest of the game keep the vanilla font.

- **Weights:** Medium for body text, SemiBold for titles.
- **Font files:**
  - Subset to Latin + Latin-1/Ext-A + punctuation + arrows, about 70 KB per weight.
  - Bundled as `assets/astralclient/font/inter-medium.ttf` and `inter-semibold.ttf`.
  - The license ships next to them as `assets/astralclient/font/inter_ofl_license.txt`. Resource paths must be lowercase, which is why it is not named `Inter-OFL-LICENSE.txt`.

**1.21.11 / 26.4**
- TTF font providers live in the `astralclient` namespace: `font/ui_N.json` and `font/ui_semibold_N.json` for N = 1..6. Each falls back to `minecraft:default`.
- Vanilla samples font textures with NEAREST. So N (the oversample) follows the real number of screen pixels per menu unit, and glyphs are rasterised at exactly the size they appear. Text is crisp at 1x to 6x.
- New `util/UiFont.java` builds one `Font`:
  - Its default font maps to `ui_N`, and `UiFont.SEMIBOLD` maps to `ui_semibold_N`.
  - It is built with the vanilla `Font.Provider`. An accesswidener line was added for `Font.provider`.
- Screens get it through a new `AstralScreen(Component, boolean smoothFont)` constructor (`Screen(Minecraft, Font, Component)`). Layout therefore measures with the same font it draws with.
- Used by `HomeScreen`, `AstralMenuScreen` and `BugReportScreen`. The HUD editor and emote wheel keep the vanilla font.

**1.8.9**
- New `util/AstralFont.java`: a custom `TextRenderer` subclass.
  - Glyph atlases are rendered at runtime from the same TTFs with Java2D (anti-aliased, fractional metrics).
  - There is one atlas per weight and per pixel scale (1..6). Glyphs are drawn 1:1, snapped to the pixel grid.
  - It overrides `draw`, `getStringWidth`, `getCharWidth`, `trimToWidth` (both), `wrapLines`, `drawTrimmed` and `getHeightSplit`, all with float advances.
  - `§l` switches to SemiBold, and colour codes work.
  - Characters missing from the font are drawn with the vanilla renderer.
  - If the TTF cannot load, it falls back to the vanilla font and logs a warning.
- `AstralScreen.init()` swaps `textRenderer` for screens that return `smoothFont() == true` (home, mod menu, bug report).

**New setting in all three versions:** **Smooth menu font** (`client.smoothFont`, default on).
- Turning it off restores the pixel font on the next menu open.
- Lang: en "Smooth menu font", it "Font del menu moderno".

### 2. Wordmark header
The text "ASTRAL / CLIENT" title is replaced by the white wordmark image (`branding/v1.1/png/astral-wordmark-white-256h.png`, cropped).

- It is pre-scaled to `textures/gui/home/wordmark_1..6.png`, 12 units tall at 1..6 px per unit, and drawn 1:1, so there is no resampling blur.
- Header layout:
  - **Home:** a small 12-unit wordmark, with "Welcome back, <name>" below it in muted text.
  - **Mod menu header:** the same wordmark replaces logo + ASTRAL + CLIENT.
- `AstralClient.LOGO_PATH` is now `textures/gui/astral_mark.png`: the new gradient mark, 128 px with a `.mcmeta` blur, in all three versions.
  - This also changes the mark on the title-screen branding, the HUD editor and the in-game **Watermark** module. The old `logo.png` is still in the jar.

### 3. Home layout (all versions identical, 8-unit grid)
- **Cards:** 4 glass cards, 140x116, 16 gap, 16 padding, radius 10. Each card has:
  - Translucent dark fill, a faint top sheen, a 1px light hairline and a soft 6-layer drop shadow.
  - The icon in a 36-unit accent-tinted circle with an accent ring. The Profile card shows the player face in a world.
  - At the bottom, a SemiBold title and one muted subtitle line, ellipsised if needed.
- **Card hover** eases over ~200 ms:
  - The card lifts 3 units and its shadow grows.
  - An accent glow appears behind it, and the hairline turns accent.
  - A chevron fades and slides in at the top right, and the subtitle brightens.
  - Pressed state: the card settles 1 unit and darkens.
- **Primary button:** one centred **Edit HUD layout** pill (28 high) with a soft accent glow, a top sheen and an icon. It is the only button.
- **Removed:**
  - The 1-4 number badges. The keys 1-4 and E still work.
  - The key-hint footer.
  - The big memory box.
  - The "Report a bug" button.
- **Memory:** a slim pill in the bottom-left corner. It holds a chip icon, used / allocated memory and a 28-unit usage bar (accent, amber from 80 %, red from 92 %). Hovering it shows "X allocated of Y system RAM · N%" above it.
- **Report a bug:** a small bug-icon link in the bottom-right corner, next to the faint version text. Hover adds a pill. A new `I_BUG` line icon was added.
- **Close:** a minimal ✕ in the top-right corner with a circular hover.
- **Backdrop:**
  - A deeper dim gradient, a radial vignette and a faint accent glow from the top.
  - On 1.21.11/26.4 the background blur now also applies on the title screen (panorama), not only in a world.
  - The mod menu uses the same backdrop.
- **Motion:**
  - Open: fade + scale 0.975 to 1.
  - Staggered entrance, ease-out cubic, 45 ms apart, 260 ms each: header, then cards 1-4, then button, then corners. Each element rises 6-10 units as it fades in.
  - Close: 130 ms fade.
  - Everything is static with Animations off.

### 4. Mod grid / Settings / Cosmetics, kept consistent
- **Panel:** glass, radius 12 (was 6), with a wider softer shadow, a top sheen and a light hairline. Panel alpha is 0xDC.
- **Radii:** small 5 (was 4), card 8 (was 5).
- **Mod cards:** translucent-light glass fill with a faint sheen (1.21.11/26.4/1.8.9). On 1.21.11/26.4:
  - Card height is 84 (was 80).
  - Description lines moved down 1-2 units, so a 2-line description no longer touches the Enabled switch.
- **1.8.9 shapes:** `Theme.rect`, `Theme.stroke` and `Theme.shadow` now draw float-precision geometry through the new `util/Vec.java`. Corners are smooth instead of stepped in whole GUI units, so every 1.8.9 screen that uses Theme gets the smoother corners.
  - `Vec` is a 1.8.9 port of the 1.21.11 `Ui` geometry: rounded rects, borders, rings, soft shadows, glass, and the full line-icon set.

## Files (`src/main/java/com/astralclient/` unless noted)
- **1.21.11 + 26.4:**
  - New: `util/UiFont.java`.
  - Changed: `util/Ui.java` (glass/softShadow, wordmark, `I_BUG`, radii, panel), `screen/AstralScreen.java` (smooth-font constructor, backdrop), `screen/HomeScreen.java` (rewritten), `screen/AstralMenuScreen.java` (font, pixel scale, wordmark header, glass cards), `screen/BugReportScreen.java` (font), `config/ClientSettings.java` (`smoothFont`), `AstralClient.java` (`LOGO_PATH`).
  - Resources: `astralclient.accesswidener` (+`Font.provider`).
  - Assets: `assets/astralclient/font/*` (2 TTFs, license, 14 JSONs), `textures/gui/home/wordmark_1..6.png`, `textures/gui/astral_mark.png(.mcmeta)`, lang en/it.
  - 26.4 was ported mechanically from 1.21.11 (GuiGraphicsExtractor, GuiPipeline, `gui.setScreen`, PlayerFaceExtractor, `currentKeyEvent`).
- **1.8.9:**
  - New: `util/AstralFont.java`, `util/Vec.java`.
  - Changed: `util/Theme.java`, `screen/AstralScreen.java`, `screen/HomeScreen.java` (rewritten), `screen/AstralMenuScreen.java`, `screen/BugReportScreen.java`, `modules/util/ClientSettingsModule.java` (`smoothFont`), `AstralClient.java` (`LOGO_PATH`).
  - Assets: TTFs + license, wordmarks, `astral_mark.png(.mcmeta)`, lang.
- **Dev-only screenshot hooks** (inactive without the system properties):
  - 1.21.11: `HomeShots.java`. Extended with a hover shot (sets the `MouseHandler` position by reflection, dev names only), a mods hover shot, and the shot prefix `astral_v11h_`.
  - 1.8.9: `DevSmokeTest.java` (`-Dastral.smoketest189=true -Dastral.homeshots189=true`).
  - 26.4: `SmokeTest.java` (`-Dastral.homeshots264=true`).
- **Scripts:**
  - `work/v11home/run-shots-121.sh`, `run-shots-189.sh`, `run-shots-264.sh`.
  - `work/v11home/lang_home.py` + `lang_home.json`: line-by-line lang edits, reusing the `v11menu/lang_v11.py` helpers.

## Builds (Dec 22, ~17:53 CET)
All three builds succeeded:
- 1.21.11 and 26.4 with `work/v11menu/g-local.sh` (`GRADLE_USER_HOME=/tmp/gh`).
- 1.8.9 with `hud-1.8.9/g.sh`.

Jars were copied to the names `make-release.sh` expects. The previous jars are kept as `*.pre-v11home.jar`.

| Jar in `work/out/` | Size |
|---|---|
| `astral-hud-0.5.0-mc1.8.9.jar` | 865 KB (was 716) |
| `astral-hud-0.5.0-mc1.21.11.jar` | 1038 KB (was 901) |
| `astral-hud-0.5.0-mc26.4.jar` | 1038 KB (was 901) |

The size increase is the two subset fonts and the wordmark textures.

Mixin audits on the new jars:
- 1.21.11: 170 checks, 0 errors / 0 warnings.
- 26.4: 162 checks, 0 / 0.
- 1.8.9: ok=186, soft-missing=0, FAIL=0.

The jars also contain whatever other agents had in the source tree at build time.

## Screenshots (real client, Xvfb + llvmpipe, 1600x900, title screen, no world): `work/shots/v11home/`
- **1.21.11:**
  - Home: `astral121_v11h_home.png`, `astral121_v11h_home_hover.png` (Cosmetics card hovered), `astral121_v11h_home_large.png` (Menu size Large)
  - Mod grid: `astral121_v11h_mods.png`, `astral121_v11h_mods_hover.png`
  - Settings: `astral121_v11h_settings.png`, `astral121_v11h_settings_scrolled.png`
  - Other: `astral121_v11h_cosmetics.png`, `astral121_v11h_memory_module.png`
- **1.8.9:** `astral189_v11h_home.png`, `astral189_v11h_home_hover.png`, `astral189_v11h_mods.png`, `astral189_v11h_settings.png`, `astral189_v11h_cosmetics.png`
- **26.4:** none.
  - The 26.4 client would not start under Xvfb: Vulkan has no surface, and the OpenGL backend reported "Couldn't find matching GLX visual".
  - 26.4 compiles, packages and passes the mixin audit, and its home/menu code is a mechanical port of the 1.21.11 code. Its visuals are still unverified.

**Fixed after looking at the screenshots:**
- Baseline of the TTF text: shift +0.5 changed to -0.5, so text sits centred in buttons and chips.
- Card height and padding.
- Memory pill padding.
- Hover glow strength.
- The 1.8.9 bug link showed a raw lang key; it now uses `astralclient.bug.title`.
- 2-line mod descriptions crowded the switch.

## Known limits / not verified
- **No in-game testing:** no clicks, no animations seen in motion, nothing over a world. Also not seen: the player-face card, and blur over a world.
- **Small text drawn at reduced scale** (the cosmetics "New/Animated" badges at 0.5x, and the small item names) uses the atlas made for the menu scale. It is slightly rough there, just as the pixel font was.
- **Menu size Small/Large** gives fractional pixel scales. Glyphs then use the nearest raster size (scaled about 0.85x to 1.2x, NEAREST on 1.21.11/26.4), so text is a little less crisp than at Normal (see `astral121_v11h_home_large.png`).
- **The 1.8.9 Java2D atlas** is built on first menu open (well under a second, not measured in game). AWT font rendering in the real 1.8.9 launcher JVM, including on macOS, is untested. If it fails, the menus fall back to the vanilla font.
- **`work/DESIGN_SYSTEM.md`** still says "In-game: vanilla font". It was not edited; update it if this direction is kept.
