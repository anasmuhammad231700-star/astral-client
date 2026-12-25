# In-game GUI redesign (design system v1 "Obsidian") — Dec 19 2026

Scope: hud-1.21.11 first, then ported to hud-26.4 (git merge-file of the old 1.21.11->26.4 API diff + mechanical renames). Visual/layout only.
Pre-change sources: work/bak/gui-pre-ds/{hud-1.21.11,hud-26.4}/ (screen/, util/, render/ShapeRenderState.java).
Previous jars: work/out/astral-hud-0.5.0-mc1.21.11.prev.jar, -mc26.4.prev.jar.

## Files changed (both versions, same paths under src/main/java/com/astralclient/)
- util/Ui.java: DS_* ARGB tokens, R_SMALL/R_CARD/R_PANEL radii, SPEED (~160 ms), accent()/accentSoft()/onColor(), panel(), card(), button() (primary/secondary/ghost), field(), divider(); new 22x12 toggle (solid accent, white knob); rborder no longer allocates a float[][] per call.
- util/Anim.java: Values(identity) option; get() no longer allocates a capturing lambda per call.
- util/Notice.java: DS toast (surface-2, hairline, success/danger dot), 180 ms fade.
- render/ShapeRenderState.java: one reusable Vector2f instead of one per vertex.
- screen/AstralScreen.java: open 180 ms / close 130 ms, DS backdrop, button() uses Ui.button with eased hover.
- screen/AstralTextBox.java: DS field (hover + accent focus border), cached visible tail/placeholder.
- screen/AstralMenuScreen.java: DS panel + hairline header/footer/sidebar dividers; sidebar rows with accent-soft + 2px accent bar indicator; flat cards (no lift/glow), accent hairline when enabled; segmented control for the 6 cosmetics sections; DS cosmetics cards; module-settings header card; rows as cards; section titles with hairline; all strings, labels, notes, actions cached (no per-frame I18n/Component/lambda/String building).
- screen/HudEditorScreen.java: accent guides, tag chip on hovered module, hub as DS panel, bottom toolbar panel with hint + auto-width buttons (IT strings fit).
- screen/EmoteWheelScreen.java: DS slices, no overshoot scale-in, cached names/fitted labels/hint.
- screen/BugReportScreen.java: DS panel/field/buttons, cached actions.

Kept: own-scale system (uiK), FPS-independent scroll, grid/column logic, all modules visible, config keys, cosmetics ids/sync, all hit regions/actions.
Accent stays the user's `accentColor` setting (default unchanged, 0xFF5EE2FF); DS indigo 0xFF7C8CFF is not a preset, so changing the default was left as a decision.
Builds: both BUILD SUCCESSFUL; audit121 170 checks / 0 errors / 0 warnings; audit264 162 checks / 0 errors / 0 warnings. Not tested in game.
