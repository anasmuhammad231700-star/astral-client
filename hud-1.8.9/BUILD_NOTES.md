# Astral HUD for 1.8.9 (Legacy Fabric): Gradle source

Source was rebuilt from astral-hud-0.4.0-mc1.8.9.jar: tiny-remapper 0.13 (intermediary to Legacy Yarn 1.8.9+build.604, --mixin), then decompiled with Vineflower and fixed by hand. The fixes were (X)(Object)this casts in mixins and final loop copies for anonymous classes.

## Build
    ./g.sh build          # Gradle 9.4.0 (tools/), Legacy Looming 1.16.1, JDK 21 at ../tools/jdk21 (read-only)
    -> /tmp/build189/libs/astral-hud-<mod_version>.jar   (build dir, Gradle home and project cache are kept in /tmp on purpose)
Versions are in gradle.properties: MC 1.8.9, yarn build 604, loader 0.18.3, legacy-fabric-api 1.13.5+1.8.9. The manifest matches the original
(static mixin remap, no refmap).

## Verify
    verify/audit.sh <jar>                  # mixin target audit against the 1.8.9 intermediary game jar (FAIL / SOFT(require=0))
    python3 verify/compare_jars.py A.jar B.jar   # structural jar diff (resources byte-equal, members, MC refs)
tools-src/make_icons.py redraws the 0.5.0 module icons.

## 0.5.0 changes
- New mixins are in astralclient.v5.mixins.json (required:false, defaultRequire 0, every injector require = 0).
- Cosmetic injectors (cape/elytra, player renderer features, emote model) are now require = 0.
- Category PERFORMANCE was added and FPS Boost moved into it. FPS Boost gained "cap FPS in menus/unfocused" (default 60).
- Menu: filter tabs are All / Favorites / New / HUD / PvP / Visual / Utility / Performance. Each card has a favorites star,
  saved in the client module as the hidden setting "favorites" (same astral-client.json format).

## Module list (category, id, name)
HUD          armor           Armor Status
HUD          bossbar         Boss Bar
HUD          clock           Clock
HUD          compass         Compass
HUD          cooldowns       Cooldowns
HUD          coords          Coordinates
HUD          cps             CPS
HUD          daycounter      Day Counter
HUD          direction       Direction HUD
HUD          fps             FPS
HUD          itemcounter     Item Counter
HUD          itemtracker     Item Tracker
HUD          keystrokes      Keystrokes
HUD          lightlevel      Light Level  [NEW 0.5.0]
HUD          memory          Memory
HUD          pack            Pack Display
HUD          ping            Ping
HUD          playtime        Playtime
HUD          potioncounter   Potion Counter
HUD          potions         Potion Effects
HUD          saturation      Saturation
HUD          scoreboard      Scoreboard
HUD          server          Server Address
HUD          speed           Speed
HUD          stats           Stats  [NEW 0.5.0]
HUD          stopwatch       Stopwatch
HUD          titles          Titles
HUD          vanillahud      Vanilla HUD  [NEW 0.5.0]
HUD          watermark       Astral Logo
HYPIXEL      autogg          Auto GG
HYPIXEL      autotip         Auto Tip
PERFORMANCE  performance     FPS Boost
PVP          combo           Combo Counter
PVP          crosshair       Custom Crosshair
PVP          hitcolor        Hit Color
PVP          hitdelayfix     Hit Delay Fix  [NEW 0.5.0]
PVP          lowfire         Low Fire
PVP          lowhealth       Low Health Warning  [NEW 0.5.0]
PVP          mousedelayfix   Mouse Delay Fix  [NEW 0.5.0]
PVP          nohurtcam       No Hurt Cam
PVP          oldanimations   1.7 Visuals
PVP          particles       Particles
PVP          reach           Reach Display
PVP          togglesprint    Toggle Sprint/Sneak
UTILITY      autotext        Auto Text Hotkey
UTILITY      borderless      Borderless Fullscreen  [NEW 0.5.0]
UTILITY      chat            Chat Tweaks
UTILITY      client          Client settings
UTILITY      freelook        Freelook
UTILITY      nickhider       Nick Hider
UTILITY      screenshot      Screenshot Helper
UTILITY      scrolltooltips  Scrollable Tooltips
UTILITY      snaplook        Snaplook
UTILITY      tabeditor       Tab Editor
UTILITY      waypoints       Waypoints
UTILITY      zoom            Zoom
VISUAL       blockoutline    Block Outline
VISUAL       chunkborders    Chunk Borders
VISUAL       clearwater      Clear Water  [NEW 0.5.0]
VISUAL       fov             FOV Mod
VISUAL       fullbright      Fullbright
VISUAL       hitbox          Hitbox
VISUAL       itemphysics     Item Physics
VISUAL       items2d         2D Items
VISUAL       menublur        Menu Blur
VISUAL       motionblur      Motion Blur  [NEW 0.5.0]
VISUAL       nametag         NameTags
VISUAL       nopumpkin       No Pumpkin Overlay  [NEW 0.5.0]
VISUAL       novignette      No Vignette  [NEW 0.5.0]
VISUAL       shinypots       Shiny Pots
VISUAL       timechanger     Time Changer
VISUAL       tnttimer        TNT Timer
VISUAL       weatherchanger  Weather Changer
## Menu redesign (2026-12-17, not yet tested in-game)
- AstralMenuScreen Mods tab: centered 620x360 rounded panel with layered soft shadow; header (logo, ASTRAL CLIENT, Mods/Settings/Cosmetics
  segmented tabs with a sliding accent pill, search box, close); left sidebar with the 8 filter categories (icon, name, count, sliding
  selection) + profiles; card grid (icon tile, name, 2-line description, status dot, NEW pill, star, gear -> settings page, eased switch);
  bottom bar (Edit HUD layout, enabled/total count, version). Settings/Cosmetics tabs keep their old bodies inside the new chrome.
- Perf: Gfx.beginBatch/flush/endBatch batches fill/gradient quads into one draw (text/texture/matrix/scissor calls flush first);
  the grid draws in 3 passes (quads, icons, text). Hit objects are pooled (AstralScreen); card/filter/tab/profile actions and trimmed
  texts are cached, so the Mods grid allocates nothing per frame once warm.

## 2026-12-18 additions (not yet tested in-game)
- HUD layout share codes: config/LayoutCode.java. Code = "ASTRAL1:" + base64(gzip(JSON {"v":1,"m":{id:{"e":bool,"s":{setting:value}}}})).
  Only HUD modules; settings equal to default are omitted (import resets omitted ones of a listed module); key binds and text
  settings are never exported. Import is strict and all-or-nothing (prefix, <=32k chars, <=24k gzip, <=256k JSON, type checks, no NaN,
  clamped numbers, known ids only; unknown ids ignored), then AstralConfig.save(). UI: Settings tab > HUD, "Export code"/"Import code"
  buttons + bottom toast in AstralMenuScreen (renderToast). Also fixed Settings tab contentHeight (was measured from the blur section).
- PVP matchstats (MatchStatsModule, HUD element, default right-middle): hooks in V5InteractionManagerMixin (attackEntity) and
  KeyBindingMixin (left click). Fight ends 6 s after the last hit / death / opponent death / world change; summary card for N s.
- HYPIXEL hypixelstats (HypixelStatsModule): V5PlayerListHudMixin redirects getPlayerName in PlayerListHud.render and appends
  " [stars] FKDR x.xx" from a cache filled by one daemon thread (api.hypixel.net/v2/player, header API-Key, 1.1 s gap, 10 min TTL,
  403 = key rejected until changed, 429 = 60 s backoff).
- Icons: tools-src/make_icons_v6.py (matchstats, hypixelstats).

## 2026-12-18 Astral Collection cosmetics (spec: ../cosmetics/COSMETICS_SPEC.md; not yet tested in-game)
- Capes: 10 new ids appended to Cosmetics.CAPES (old order kept). Animated strips are sliced once on first use into
  DynamicTextures astralclient:textures/cape/<id>/f<k>; frame = floor((worldTime + partialTick) / 2) mod N (menu: wall clock).
  If slicing fails the static comet_trail / ember cape is used. Works with rigid and wavy capes (same Identifier path).
- Backpack + cape: WavyCapeMixin @ModifyArg on the cape's first GlStateManager.translate adds 3.5 px along body +z
  (rotated by body pitch, so it follows sneaking); +1 px more with a chestplate (matches the backpack's own chestplate shift).
- Headwear / bodywear: cosmetics/CosmeticModels.java, vanilla box-UV cuboids compiled to display lists once. Size-0 planes emit only
  their two real faces, each 0.01 px out along its normal (double-sided without z-fighting). Hat hidden with anything in the head
  slot; necklace hidden with a chestplate; 1.8.9 has no elytra, so the elytra rules do not apply.
- Mini-Me: cosmetics/MiniMe.java (own PlayerEntityModel wide/slim, pose set by hand, skin = getCapeId() - yarn 604 mislabel).
- Auras: cosmetics/AuraParticles.java, fixed SoA pool (640), 40/player, spec rates, ticked in AstralClient.tick, drawn from
  WorldOverlay.render (renderWorld "hand" point). Own aura hidden in first person unless "hideInFirstPerson" is turned off
  (then half rate). Invisible/spectator players: emitter stops and their particles are removed at once.
- Sync: CosmeticsSync.Remote has hat/body/aura (indices into cosmetics/CosmeticIds) + pet; publish sends the new JSON fields;
  records are also cached by UUID (render thread does no string work). Config keys: hat, body, aura, pet, hideInFirstPerson.
- Emotes: facepalm, victory, shrug, think, cheer (kf() writes into a scratch array). Emote wheel: bigger ring + 0.75-scale labels
  trimmed to the slice width (11 entries).
- Menu Cosmetics tab: categories Capes/Head/Body/Pet/Aura/Emotes (IT: Mantelli/Testa/Corpo/Pet/Aura/Emote), item cards with live 3D
  previews (hats/bodywear/Mini-Me) and animated aura swatches; halo lives in Head, wings in Body; aura sprites in the player preview.

## 2026-12-19 Obsidian GUI restyle (work/DESIGN_SYSTEM.md; visual only, not tested in-game)
- util/Theme.java: in-game tokens (panel 0xE6121318, card 0xFF181A21, hover 0xFF20232C, border 0x12FFFFFF, accent 0xFF7C8CFF, text/muted/faint,
  success/warning/danger), MOTION = 20 (Anim.approach speed, ~150 ms), ENTER_MS 170 / EXIT_MS 130, and allocation-free helpers:
  rect/stroke (true radius 4-6 corners from a precomputed inset table, hairline stroke without overlapping pixels), box, shadow,
  toggle (22x12 pill), dot, searchIcon, cross, chevronLeft, button, microLabel. HUD modules still use Ui (unchanged).
- AstralScreen.button -> Theme.button (primary solid accent / secondary surface-2 + hairline).
- AstralMenuScreen: same layout, hit areas, own-scale, scroll and 5-column grid; Obsidian colours, segmented tabs with a sliding
  surface-3 segment, sidebar active item = accent-soft + 2px accent bar, cards without hover lift, settings rows with dividers,
  chevron mode selector, cosmetics cards share itemCard() + accent check badge. Settings/cosmetics actions are now cached
  (no per-frame Runnable allocation there except the Waypoints list).
- HudEditorScreen, BugReportScreen, EmoteWheelScreen: same behaviour, Obsidian panels, cached strings/actions.

## 2026-12-19 GUI polish pass 2 (visual + allocation only; not tested in-game)
Pre-pass sources: work/redesign189/pass1.orig/ (screen/, Theme, ColorSetting, ModuleTags, WaypointsModule, Compass/DirectionHud, lang).
- Theme: 8x8 line glyph set (gear, star, plus, chevronRight/Down), group() card, microLabelW, PRESSED / ACCENT_PRESS / TILE / ACCENT_TILE,
  button(..., pressed) with a 1px top light on primary. AstralScreen.button: eased hover (keyed by the cached action) + pressed state.
- Mods grid: cards on the 6px inset grid (icon tile, name, 2-line description, star top-right, NEW pill + category bottom-left, gear + toggle
  bottom-right); the redundant "Enabled/Disabled" status text and in-card divider were removed (toggle + accent tile carry the state);
  pressed state; title row = filter name or Results for "q" + live count chip; empty state (icon tile, title, hint, Clear search button;
  Favorites has its own copy); search box focus ring + clear (x) button; panel inner top light; tooltip eases in, wrapped once per module.
- Module settings: rows grouped in cards with micro-labels (General / Appearance (colours + HUD scale/colour/background/opacity/shadow) /
  Controls (keys) / Text), 22px rows, hairlines between rows, values right-aligned; "no settings" note. Settings tab uses the same groups
  (General, Menu blur, HUD with layout share codes, About). Display order only: setting ids/keys untouched. Fixed: row hover and the
  bool/slider value animation shared one Anim key (now separate).
- Cosmetics: item cards get a selected wash + pressed state; category bar widths measured in init.
- HUD editor toolbar: auto-width buttons (ghost/secondary/primary), hint inline when it fits (else a pill above), eased element hover.
- Emote wheel: radial slice gradient, accent rim + inner notch on hover, bordered hint pill.
- Allocation removals: tr()/fit() caches (translations, trimmed text, direct-mapped by source identity + width), setting names, slider
  value text, mode label, key "press a key" label, waypoint rows (cached actions + line text), emote duration + hint, tooltip lines,
  favorites parsing (ModuleTags caches the parsed set), indexed loops in render paths.
- Accent: ColorSetting.INDIGO 0xFF7C8CFF appended to PRESETS (LEGACY_PRESETS = 11 keeps the waypoint colour cycle unchanged);
  Compass and Direction HUD accentColor default = INDIGO. Saved configs/profiles store every setting, so existing values stay.
  Caveat: a layout share code made by an older build omits settings that equalled the old default, so importing one sets those
  accents to indigo.
- New lang keys (en_US + it_IT): astralclient.menu.resultsFor/noResultsHint/noFavorites/noFavoritesHint/clearSearch/noSettings,
  astralclient.group.general/appearance/controls/text.
Build OK; verify/audit.sh: ok=186 soft-missing=0 FAIL=0. out/astral-hud-0.5.0-mc1.8.9.jar (prev in .prev.jar).
