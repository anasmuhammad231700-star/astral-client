# Astral Design System v1 ("Obsidian") — shared by launcher and in-game menus

Goal: clean, modern, elegant, premium. Simple but not bare. No gaudy gradients, no neon glow spam, no emoji, no "AI-generated" look. Think Linear / Arc / Raycast quality.

## Colors (dark default theme; other themes only swap accent + surfaces)
- bg            #0B0C10
- surface-1     #121318   (panels)
- surface-2     #181A21   (cards, inputs)
- surface-3     #20232C   (hover)
- border        #FFFFFF at 7% alpha  (hairline 1px)
- border-strong #FFFFFF at 12% alpha
- text          #ECEDF1
- text-muted    #9A9FAD
- text-faint    #5E6371
- accent        #7C8CFF  (Astral indigo) ; accent-hover #93A0FF ; accent-soft = accent at 14% alpha
- success #3DD68C  warning #F5B740  danger #F06272
In-game ARGB: bg panel 0xE6121318 (90% opaque), card 0xFF181A21, hover 0xFF20232C, border 0x12FFFFFF, accent 0xFF7C8CFF.

## Shape & spacing
- 4px grid. Spacing scale 4/8/12/16/24/32.
- Radius: 6 (small controls), 10 (cards), 14 (panels/windows). In-game: rounded rects radius 4–6 at GUI scale.
- Hairline borders instead of heavy shadows; one soft shadow for floating panels only.

## Type
- Launcher: Inter (or bundled font in assets/fonts) 13px body, 12px meta, 15px section title, 22px page title, weight 600 for titles, letter-spacing -0.01em on titles.
- Uppercase micro-labels 11px, letter-spacing 0.06em, text-faint, for section headers.
- In-game: vanilla font, titles white, body text-muted color, never text shadow-heavy.

## Components
- Primary button: solid accent, white text, radius 6, height 32 (big Play button height 44, full width of its column).
- Secondary: surface-2 + hairline border. Ghost: transparent, text-muted -> text on hover.
- Toggle: 28x16 pill, accent when on, 120ms ease.
- Cards: surface-2, hairline border, radius 10, hover surface-3 + border-strong, no scale bounce.
- Sidebar nav: icon + label, active item = accent-soft bg + accent 2px left bar.
- Motion: 120–180ms ease-out; no long or bouncy animations. Respect reduced motion.
- Icons: single consistent line icon set (1.5px stroke), never mixed styles.

## Rules
- Keep every existing feature, setting key, id, IPC channel and config field. Visual/layout refactor only; no behaviour regressions.
- Italian and English strings must both fit.
