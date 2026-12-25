# Launcher polish pass 2 (v0.9.1 visuals) — Dec 19 2026

Baseline screenshots: work/shots/pre091/a-*.png (state after the v0.9.0 redesign).
Backup of the files before this pass: work/bak/ui-pre-v091/ (index.html, styles.css, renderer.js, splash.html, i18n/).

## Critique (senior product-design review of the v0.9.0 screens)
1. Home: the "update ready" bar is fixed bottom-right and covers the last rows of the "Entra al volo" list.
2. Home: news cards still sell v0.5 ("Deep Space theme", "bigger PLAY button"); nothing about v0.9.0.
3. Home hero: 232px of near-empty dark box; brand repeated three times (sidebar, hero logo, hero title); grey logo watermark reads as a smudge; no "what's new" hook.
4. Home news: four equal cards with no lead story, so nothing draws the eye; card heights uneven.
5. Launch card: idle state shows an empty progress track under "Pronto a giocare" that looks like a broken bar.
6. Play button: flat fill, no depth, no press feedback, launching state is a grey slab; does not feel like the primary action of the app.
7. Spacing rhythm: several values off the 4px grid (launch card gap 14, profile card gap 14, server/mod rows 12/14 padding, result cards 14, active pill 14).
8. Section heads: only two Home headings carry icons; all other micro-labels don't (inconsistent), and the icons add noise.
9. Sidebar brand: "Beta pubblica" badge stacked under the name makes the header tall and wobbly; logo/name baseline misaligned.
10. Titlebar: page title duplicates the big H2 on every inner page; reads as a stutter.
11. Settings: RAM value breaks into "4" / "GB" on two lines (b forced to display:block).
12. Settings: group header padding 14/10 and row min-height 60 break rhythm; rows look slightly uneven.
13. Profiles: "Attivo" pill steals 64px from the title area so "Minecraft 1.8.9 · Legacy Fabric" wraps and stats wrap to two rows; the dashed "Nuovo profilo" tile is taller than real cards.
14. Friends: avatar <img> without fallback shows the broken-image glyph when mc-heads is unreachable.
15. Empty states (screenshots, friends, mods): one grey line in a dashed box — no icon, no hierarchy.
16. Palette: page icons don't match the sidebar (Home/Screenshot/Amici use an arrow, Profili a person).
17. Bundle titles fall back to raw lowercase keys ("performance", "pvp").
18. Modal: native checkboxes in the mod list clash with the custom switches and inputs.
19. Tooltips: icon-only buttons (star, trash, open, remove) rely on slow native OS tooltips.
20. Focus: focus ring is a box-shadow only; on accent buttons it is nearly invisible.
21. Contrast: --faint #5E6371 for micro-labels/meta on #0B0C10 is ~3:1; too low for 11px uppercase text.
22. Motion: view change is a fade only on the view root; tab panes and cards pop in with no hierarchy; no hover feedback on cards beyond colour.
23. Skeleton shimmer uses a hard-coded grey that doesn't follow themes; skeleton cards are sized differently from the cards they replace.
24. Splash: harness shot caught the bar mid-transition (bar ahead of the %); no real bug, but the splash bar is 3px and visually weaker than the in-app 4px bar.

## Fixes applied (all 24 points)
- Update card moved into the sidebar above the account switch (renderer: `foot.before(bar)` instead of `document.body.append`; same element, class, button, handler). Below 900px it falls back to a floating card.
- News it+en rewritten for v0.9.0: Obsidian design / Astral Collection (animated capes, bandanas, snapbacks, backpacks, necklace) / Mini-Me pet + Stardust & Ember auras / 6 new emotes. First card is a full-width lead story; the other three sit in a 3-column row.
- Hero: "New · Astral 0.9: Obsidian design" chip (reuses news.1.title + new key news.tag), height 216, softer two-point accent glow, stars masked away from the title, watermark faded with a mask.
- Play button: 48px, top highlight + accent glow, light sweep on hover, 0.985 press, white focus ring, launching state with a moving accent sheen + spinner. "as <name>" sub-label kept.
- Status: at rest it is a green dot + "Ready to play", no empty track; the progress bar slides in only while launching (uses the existing `.status.busy` toggle).
- 4px rhythm: launch card/profile card gaps 16, row paddings 12/16, result cards 16, settings rows 12/20 with 64 min-height, group headers 16/8.
- Section heads: icons removed so every micro-label is the same; faint colour raised to #6B7080 for contrast (splash too).
- Brand: single-line logo + name + accent "Beta" badge (about.beta copy shortened to "Beta" in it/en).
- Titlebar: "Astral › Page" breadcrumb instead of a duplicate of the H2.
- Settings: RAM value on one line ("4 GB").
- Profiles: "Active" pill moved to the action row so the title/loader line no longer wraps; "New profile" tile 96px.
- Friends: unreachable heads become an initial tile (capture-phase img error listener; no handler changed). Remove buttons quiet until hover.
- Empty states: icon tile + text, 40px padding (image icon for screenshots, people icon for friends, star elsewhere; none inside popover/palette).
- Palette icons match the sidebar (home, grid, cube, server, image, users, gear; plus for New profile).
- Bundle titles: first letter capitalised; "Show mods (n)" copy instead of "Mostra le 1 mod".
- Custom checkboxes (accent fill + check), switch knob shadow + press stretch, theme swatch press, button press nudge.
- Tooltips: light 350ms tooltips for every element with `title` (and theme swatches via new `data-tip`); title moved to data-tip on first hover, aria-label added if the element has no text.
- Focus: 2px accent outline with offset on everything except text fields (which keep the accent border + ring).
- Motion: view enter 220ms + staggered children, tab panes rise, modal scale-in, blurred overlay; all off with reduced motion.
- Skeletons follow the theme surface; sizes match the cards they replace.
- Modal: left-aligned "Delete" is an outline danger button; confirmations keep solid red.
- Splash: 4px bar, logo glow, contrast of meta text.

## Checks
- node --check renderer.js, i18n.js, splash inline script: OK
- en.json / it.json valid, 364 keys each, identical key sets, no key lost (only `news.tag` added)
- idcheck.js vs bak/ui-pre-v091 and bak/ui-pre-v090: refs=81, missing=0, no id/data-view/data-i18n lost
- window.astral (A.*) calls identical to before; data-* attributes unchanged (6 data-tip added)
- main.js / preload.js / package.json / lib untouched; no build, no publish
- Harness run: 20 screens + splash, 0 page errors (only blocked-network noise from the harness)

## Harness
shots/harness/shoot.py now takes the file prefix as argv[1] (default launcher-v091), waits 400ms before the splash shot, and the launching shot uses status key `mods`. mock.js bundle categories now use the real keys (Performance, HUD, QoL, Utility).
