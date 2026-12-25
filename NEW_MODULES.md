# Astral HUD 0.5.0 — new modules (same list for 1.8.9 and 1.21.11)

Rules
- Our own code only (Polyfrost/OneClient mods are LGPL/GPL: take the idea and the common name, never copy their code).
- Standard names players already know (as on Lunar/Badlion/OneClient). Each module: id, display name (EN + IT lang keys), category, a 32x32 icon PNG in assets/astralclient/textures/gui/modicons/<id>.png drawn in the same style as the existing icons (white glyph, transparent bg), short description, settings, on/off.
- Every module must be off-by-default safe: if its mixin target is missing it disables itself (require = 0), never crashes.
- Skip a module (and list it as skipped) if it already exists under another name; only add what is missing.

Modules to add (where they make sense on the version)
PvP / HUD
- Motion Blur (strength slider; post-effect / accumulation blend; off by default)
- Menu Blur (blur behind menus/inventories, like PolyBlur)
- Shield Status (shows shield cooldown/blocking state; 1.21.11 only)
- Stats (session stats HUD: kills, deaths, K/D, blocks broken/placed, session time)
- Arrow Counter (arrows in inventory when holding a bow/crossbow)
- Totem Counter (1.21.11)
- Low Health Warning (red vignette pulse under X hearts)
- Hotbar Tweaks / Vanilla HUD (hide or rescale vanilla HUD parts: hotbar, XP number, scoreboard numbers, like VanillaHUD)
- Biome Display, Light Level (HUD text modules)
- Hit Delay Fix (1.8.9) / Mouse Delay Fix (1.8.9) / Raw Input (1.8.9) / Borderless Fullscreen (1.8.9)
Visual
- Clear Water (removes underwater fog tint), No Fog
- No Vignette, No Pumpkin Overlay, No Toasts (1.21.11), Clear Glass (optional)
- Wavy Capes (cape physics for Astral capes)
- Own Nametag in F5 (show your own nametag + Astral logo in third person, like PolyNametag)
- Hit Particles multiplier (sharpness/crit particles always), if not covered by Particles
Performance
- FPS Boost Mode (real, measurable: lower entity render distance for far entities, skip rendering of particles beyond N blocks, cap menu FPS at 60 when in menus/unfocused, disable vanilla "fancy" extras while active). Must not break other mods.

Right-Shift menu (AstralMenuScreen) improvements
- Grid of mod cards: icon + name + small description, clear ON/OFF pill (green/grey) with smooth animation, category tabs (All, HUD, PvP, Visual, Utility, Performance), search bar, favorites star, settings gear per card that opens the module's settings page with slider/toggle/color/keybind widgets, smooth open/close fade + scale animation, rounded panels, Astral logo in the header, consistent clean dark theme with accent color from config.
