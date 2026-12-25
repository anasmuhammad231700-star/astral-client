# Astral Client v1.1: menu, home screen, RAM, settings (Dec 22 2026)

Scope: hud-1.8.9 (Legacy Fabric, not Forge), hud-1.21.11 and hud-26.4 (Fabric). The cosmetics agent's classes and assets were not touched.
No publish or push. No in-game testing. Automatic FPS profiles were not added (excluded).

## Right Shift bug ("shows only 2 things"): two causes found and fixed
1. **The Right Shift hub really only had 2 things.** With `menuHub` on (the default), Right Shift opened the HUD editor hub. That hub is a small panel with only **MODS** and **Report bug**. In 1.8.9 and 1.21.11 it also only opened in a world. It is now replaced by the new home screen in all three versions (see below).
2. **The mod grid and the Settings content were blank on 1.21.11 and 26.4.** This happened whenever the menu ran below the GUI scale (`uiK < 1`, which means most screens of 1600x900 or larger with auto GUI scale). `AstralMenuScreen.scissor()` mapped the clip rectangle through the menu scale itself. But `GuiGraphics.enableScissor` (and `GuiGraphicsExtractor.enableScissor` on 26.4) already maps it through the pose (checked in bytecode). The rectangle was therefore transformed twice and the content area was clipped away. Only the header, the sidebar and the footer stayed visible. A headless screenshot of the old code shows exactly this.
   Fix: pass layout coordinates straight to `enableScissor`.
   The same mismatch affected the 3D cosmetics player preview: picture-in-picture entity renders do NOT get the pose applied. Its rectangle and size are now mapped into GUI pixels by hand. This preview fix is **not seen on screen yet**, because it needs a world.
   1.8.9 uses its own GL scissor and did not have this bug.

## 1. Home screen (Lunar style), all three versions
- New `screen/HomeScreen.java`. Right Shift opens it when "Menu key opens the home screen first" (`menuHub`) is on. It now opens in a world and on the title screen. When the setting is off, Right Shift goes straight to the mod menu, as before.
- Layout:
  - Logo with a soft accent glow, a 1.5x **ASTRAL** wordmark with letter-spaced CLIENT, and "Welcome back, <name>".
  - 4 large tiles:
    - **Mods**: "N of M enabled".
    - **Cosmetics**.
    - **Settings**.
    - **Profile**: player face from the skin in a world (person icon otherwise), the username and "Profile: <active config profile>".
  - **Edit HUD layout** (primary) and **Report a bug** buttons.
  - A memory strip: heap used / allocated + %, a usage bar (warning colour from 80 %, danger from 92 %), "X allocated of Y system RAM", version, and key hints.
- Motion:
  - Fade + scale in (0.96 to 1) and out.
  - Tiles enter staggered, 40 ms apart.
  - Hover: an accent wash, an accent hairline, the icon tinted with the accent, the chevron slides right, and an accent underline grows. The pressed state is a touch darker.
  - With Animations off, everything is static.
- Background: the existing blur + dim backdrop (1.21.11/26.4 `drawBackdrop`; 1.8.9 Menu Blur module + dim).
- Keys: Esc or the menu key closes, 1 to 4 open the tiles, E opens Edit HUD.
- Navigation:
  - Tiles fade the home screen out, then open `AstralMenuScreen` on the matching tab (new constructor `AstralMenuScreen(Screen, Tab)`; on 1.8.9 `Tab` was made public).
  - Esc in the menu returns to the home screen. The menu key in the menu closes everything.
  - Profile opens Settings on 1.21.11/26.4, where the sidebar shows the profiles. On 1.8.9 it opens Mods, because 1.8.9 only shows the sidebar there.
- Logo in one constant: `AstralClient.LOGO_PATH = "textures/gui/logo.png"` (`LOGO` is built from it) in every version. To use the new mark from `work/branding/v1.1/ingame/`, either change that one string or overwrite `assets/astralclient/textures/gui/logo.png`.
- Own scale: new `util/MenuScale.java`. It finds the largest whole pixel scale (never above the vanilla GUI scale) at which the layout fits, then applies the Menu size setting. The menu's fit size went from 820x460 to 776x450 (panel 760x440 + margins), so 1600x900 now gets 2x instead of 1x. 1920x1080 is unchanged.
- The mod grid already had search (Ctrl/Cmd F), categories, favourites, settings gear and switches. These were kept.

## 2. RAM
- New `util/SystemInfo.java` (identical in the 3 versions, Java 8 compatible):
  - Heap figures come from `Runtime`, sampled at most every 500 ms.
  - System RAM comes from `com.sun.management.OperatingSystemMXBean`, found by reflection (`getTotalMemorySize`, then `getTotalPhysicalMemorySize`). If it is missing, the result is -1 and the "of Y system RAM" part is hidden.
- The **Memory** HUD module already existed in all versions and was reworked:
  - New Format option: "Used / max" (default, shown as `RAM 1234 / 4096 MB (30%)`), "Used MB", or "Percent".
  - "Show label" option.
  - "Warning colours" option: amber from 80 %, red from 92 %.
- Settings tab gets a new **SYSTEM** card: Memory used / allocated (%), a usage bar, and "X allocated of Y system RAM".

## 3. Settings (Client settings; key `client.*` in astral-client.json; all default-safe for old configs)
- New in all three versions:
  - **Menu size** (`menuScale`: Normal / Small 0.85x / Large 1.2x). On 1.21.11/26.4 it re-lays out the open menu at once; on 1.8.9 at the next tick.
  - **Chroma accent** (`chromaAccent`) and **Chroma speed** (`chromaSpeed`, 0.2 to 5x). The accent cycles through hues; this affects the menus and everything that uses the accent.
  - **HUD text shadow** (`hudTextShadow`). This is a master switch AND-ed with each module's own Text shadow option. It covers `HudModule.text()`, Keystrokes and the watermark; modules that draw text through other paths ignore it.
  - **Reset settings** button next to Reset HUD positions / Open config folder. It needs two clicks ("Click again to reset", within 3 s). It resets the client settings except the menu key(s) and favourites.
  - **Per-module Toggle key**: a "Toggle key" row in the settings of every listed module that has no key option of its own. It is unbound by default; when bound it toggles the module in game and shows "Name: Enabled/Disabled" on the action bar.
    - On 1.21.11/26.4 these keys are KeyMappings that are not registered with vanilla. They don't clutter Controls; vanilla keeps a list per key, so there is no conflict.
    - On 1.8.9 they are KeyBindings removed again from the static `KeyBinding` list (`util/KeyDetach`, by type), because the 1.8.9 key map holds one binding per key. They are polled directly.
    - They are saved in the module config like other keys. Layout share codes never export keys.
- Already present and kept: Background blur on/off, Animations on/off, Accent color.
- New on 1.8.9 only: **Accent color** (`accentColor`, default indigo = the old fixed value). `Theme.ACCENT*` and `ON_ACCENT` are now derived each frame in `AstralScreen.beginFrame`; light accents get dark button text.

## 4. Mods
Everything on the requested list already exists in all three versions, so no module was duplicated: Keystrokes (mouse, CPS, space, pressed colour), CPS, Ping, Armor Status, Potion Effects, Coordinates (with biome + direction), Toggle Sprint/Sneak, Zoom, Fullbright, Crosshair, Hit Color (hidden on 26.4 as before), Saturation, Item Counter, Server Address, Clock.
Improvements:
- Memory (above).
- Per-module toggle keys.
- Global HUD text shadow.

## Files changed (`src/main/java/com/astralclient/` unless noted)
- **All three versions:**
  - New: `screen/HomeScreen.java`, `util/MenuScale.java`, `util/SystemInfo.java`.
  - Changed: `screen/AstralMenuScreen.java`, `AstralClient.java`, `module/Module.java`, `module/Modules.java`, `module/HudModule.java`, `modules/hud/MemoryModule.java`, `modules/hud/KeystrokesModule.java` (shadow switch), `modules/hud/WatermarkModule.java` (shadow switch).
  - Lang files: en_us/it_it.json, or en_US/it_IT.lang on 1.8.9. Edited line by line by `work/v11menu/lang_v11.py`, which does not re-dump the JSON, so concurrent edits are kept.
- **1.21.11 + 26.4:**
  - `config/ClientSettings.java`.
  - `util/Ui.java`: `accent()` now uses `ClientSettings.accentArgb()`; new line icons `I_USER` and `I_CHIP`.
  - `screen/AstralScreen.java`: `restartOpenAnim()`, for a screen instance that is shown again.
- **1.21.11 only (dev only):**
  - New `HomeShots.java`.
  - 4-line hook in `SmokeTest.tick`. It is active only with `-Dastral.smoke=true -Dastral.homeshots=true`.
- **1.8.9:**
  - `modules/util/ClientSettingsModule.java`, `util/Theme.java` (dynamic accent), `screen/AstralScreen.java`.
  - `util/Res.java` + `util/Gfx.java`: fractional menu scale for the scissor (`Res.overrideF`).
  - New `util/KeyDetach.java`.
- The HUD editor hub code (`HudEditorScreen(..., true)`) is still there but no longer used by Right Shift.

## Build results (Dec 22 13:37 CET)
- All three: BUILD SUCCESSFUL.
  - 1.21.11 and 26.4 were built with `work/v11menu/g-local.sh`: the same as `tools/g.sh`, but `GRADLE_USER_HOME=/tmp/gh`. The workspace gradle-home was empty and Gradle cannot load its native library from the fuse mount.
  - 1.8.9 was built with `hud-1.8.9/g.sh`.
- Jars were copied to the names `make-release.sh` expects:
  - `work/out/astral-hud-0.5.0-mc1.8.9.jar`
  - `work/out/astral-hud-0.5.0-mc1.21.11.jar`
  - `work/out/astral-hud-0.5.0-mc26.4.jar`
  - The previous jars are kept as `*.pre-v11menu.jar`.
  - The new jars also contain the cosmetics agent's work as it was at build time (WingRenderer etc.).
- Mixin audits on the new jars:
  - 1.21.11: 170 checks, 0 errors / 0 warnings.
  - 26.4: 162 checks, 0 / 0.
  - 1.8.9: ok=186, soft-missing=0, FAIL=0.
- Version: **not bumped.** `mod_version` in gradle.properties sets both the jar file name and the version shown in game. Changing it to 1.1.0 would rename the jars that `make-release.sh` copies by name (`astral-hud-0.5.0-*`). The bump is easy (3 gradle.properties + make-release.sh), but it is a release decision.

## Headless screenshots (1.21.11 only, real client under Xvfb + Mesa llvmpipe, 1600x900, title screen, no world)
`work/shots/v11menu/`:
- `astral_v11_home.png`, `astral_v11_home_large.png` (Menu size Large)
- `astral_v11_mods.png`, `astral_v11_settings.png`, `astral_v11_settings_scrolled.png` (SYSTEM card)
- `astral_v11_cosmetics.png`, `astral_v11_memory_module.png`

Inspected: the home layout, the tiles, the memory strip, the mod grid (now filled), the Settings rows, the SYSTEM card, and the Memory module page with its Toggle key row.
Things found and fixed from the screenshots:
- The welcome line overlapped the tiles.
- Tile subtitles were cut off; they now wrap to 2 lines.
- The system RAM text was too long; it now shows GB.
- The "Used / allocated" mode label was truncated.

Re-run with `work/v11menu/run-homeshots-121.sh` (needs `onboardAccessibility:false` in `hud-1.21.11/run/options.txt`).

## Untested / not verified
- Nothing has been tested in game: no clicking, key input, animations in motion, or play in a world.
- No screenshots for 26.4 or 1.8.9. They compile and package, but their visuals are unverified. The 1.8.9 home screen is a separate hand port (Gfx/Theme/GL scissor).
- Not seen on screen: the cosmetics 3D preview fix, the player face on the Profile tile, and the home screen over a world (needs a world).
- Toggle keys, Chroma accent, Menu size switching while the menu is open, Reset settings, the 1.8.9 accent setting and `KeyDetach` are all untested at runtime.
- Physical RAM on JVMs without `com.sun.management` is untested; the code is written to fall back and hide the system figure.
