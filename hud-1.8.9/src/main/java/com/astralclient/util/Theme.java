package com.astralclient.util;

import net.minecraft.client.font.TextRenderer;

/**
 * Astral Design System v1 ("Obsidian"), in-game tokens and shape helpers for the GUI screens.
 * Values follow work/DESIGN_SYSTEM.md. Every helper only emits Gfx quads (batch friendly) and allocates nothing.
 * HUD modules keep using {@link Ui}; this class is for screens only.
 */
public final class Theme {
    // surfaces
    public static final int SCRIM = 0x99050608;
    public static final int BG = 0xFF0B0C10;
    public static final int PANEL = 0xDC111218;
    public static final int PANEL_SOLID = 0xFF121318;
    public static final int SIDEBAR = 0x660B0C10;
    public static final int CARD = 0xFF181A21;
    public static final int HOVER = 0xFF20232C;
    public static final int INPUT = 0xFF0F1015;
    public static final int TRACK = 0xFF2A2D37;
    // borders (hairline 1px)
    public static final int BORDER = 0x12FFFFFF;
    public static final int BORDER_STRONG = 0x1FFFFFFF;
    public static final int DIVIDER = 0x0FFFFFFF;
    // text
    public static final int TEXT = 0xFFECEDF1;
    public static final int MUTED = 0xFF9A9FAD;
    public static final int FAINT = 0xFF5E6371;
    // accent
    // v1.1: the accent follows the "Accent color" setting; refreshAccent() derives the variants once per frame
    public static int ACCENT = 0xFF7C8CFF;
    public static int ACCENT_HOVER = 0xFF93A0FF;
    public static int ACCENT_SOFT = 0x247C8CFF;
    public static int ACCENT_LINE = 0x667C8CFF;
    public static int ACCENT_PRESS = 0xFF6B7AE6;
    /** Accent-tinted surface for "on" icon tiles. */
    public static int ACCENT_TILE = 0xFF252A44;
    private static int accentFrom = 0xFF7C8CFF;

    /** Recomputes the accent tokens when the accent (or the chroma cycle) changed. Cheap; called by AstralScreen.beginFrame. */
    public static void refreshAccent(int argb) {
        argb |= 0xFF000000;
        if (argb == accentFrom) {
            return;
        }

        accentFrom = argb;
        int rgb = argb & 0xFFFFFF;
        ACCENT = argb;
        ACCENT_HOVER = Ui.lerp(argb, 0xFFFFFFFF, 0.18F);
        ACCENT_SOFT = 0x24000000 | rgb;
        ACCENT_LINE = 0x66000000 | rgb;
        ACCENT_PRESS = Ui.lerp(argb, 0xFF000000, 0.14F);
        ACCENT_TILE = Ui.lerp(CARD, argb, 0.15F);
        int r = rgb >> 16 & 0xFF;
        int g = rgb >> 8 & 0xFF;
        int b = rgb & 0xFF;
        ON_ACCENT = r * 299 + g * 587 + b * 114 > 165000 ? 0xFF0B0C10 : 0xFFFFFFFF;
    }
    public static final int TILE = 0xFF1F2129;
    public static final int PRESSED = 0xFF1B1D24;
    /** Label colour on a solid accent: white, or ink on light accents (follows the accent setting). */
    public static int ON_ACCENT = 0xFFFFFFFF;
    // status
    public static final int SUCCESS = 0xFF3DD68C;
    public static final int WARNING = 0xFFF5B740;
    public static final int DANGER = 0xFFF06272;
    // radii (GUI px at the menu's own scale)
    public static final int R_SMALL = 5;
    public static final int R_CARD = 8;
    public static final int R_PANEL = 12;
    /** Exponential approach speed for Anim.approach: ~95% after 150 ms (design: 120-180 ms ease-out). */
    public static final float MOTION = 20.0F;
    /** Duration of open / page / tab transitions in ms. */
    public static final float ENTER_MS = 170.0F;
    public static final float EXIT_MS = 130.0F;

    /** INSET[r][i] = horizontal inset of row i (0 = outermost) of a corner with radius r. */
    private static final int[][] INSET = new int[7][];

    static {
        for (int r = 0; r < INSET.length; r++) {
            INSET[r] = new int[r];
            for (int i = 0; i < r; i++) {
                double dy = r - i - 0.5;
                INSET[r][i] = (int) Math.round(r - Math.sqrt(Math.max(0.0, r * r - dy * dy)));
            }
        }
    }

    private Theme() {
    }

    private static int clampR(int x1, int y1, int x2, int y2, int r) {
        int m = Math.min(x2 - x1, y2 - y1) / 2;
        return Math.max(0, Math.min(Math.min(r, m), INSET.length - 1));
    }

    /** Filled rounded rectangle (v1.1: float-precision corners via Vec, same geometry as 1.21.11/26.4). */
    public static void rect(int x1, int y1, int x2, int y2, int r, int c) {
        if (x2 <= x1 || y2 <= y1 || c >>> 24 == 0) {
            return;
        }
        if (r <= 0) {
            Gfx.fill(x1, y1, x2, y2, c);
            return;
        }
        Vec.rrect(x1, y1, x2, y2, r, c);
    }

    /** Hairline (1px) rounded border (v1.1: float-precision corners via Vec). */
    public static void stroke(int x1, int y1, int x2, int y2, int r, int c) {
        if (x2 - x1 < 2 || y2 - y1 < 2 || c >>> 24 == 0) {
            return;
        }
        Vec.rborder(x1, y1, x2, y2, Math.max(1, r), 1.0F, c);
    }

    /** Filled rounded rect + hairline border. */
    public static void box(int x1, int y1, int x2, int y2, int r, int fill, int border) {
        rect(x1, y1, x2, y2, r, fill);
        stroke(x1, y1, x2, y2, r, border);
    }

    /** One soft shadow for floating panels (v1.1: wider, softer). */
    public static void shadow(int x1, int y1, int x2, int y2, int r) {
        Vec.softShadow(x1, y1, x2, y2, r, r >= R_PANEL ? 18.0F : 6.0F, r >= R_PANEL ? 6.0F : 2.0F, r >= R_PANEL ? 0x80000000 : 0x40000000);
    }

    /** Toggle pill, 22x12, accent when on. t = animated on-state (0..1), hover 0..1. */
    public static final int TOGGLE_W = 22;
    public static final int TOGGLE_H = 12;

    public static void toggle(int x, int y, float t, float hover) {
        float e = Anim.easeOut(t);
        int off = Ui.lerp(TRACK, 0xFF33363F, hover);
        int on = Ui.lerp(ACCENT, ACCENT_HOVER, hover);
        rect(x, y, x + TOGGLE_W, y + TOGGLE_H, 6, Ui.lerp(off, on, e));
        int kx = x + 2 + Math.round(e * (TOGGLE_W - 12));
        rect(kx, y + 2, kx + 8, y + 10, 4, Ui.lerp(0xFFB4B8C4, 0xFFFFFFFF, e));
    }

    /** Small check / status dot (4x4 rounded). */
    public static void dot(int x, int y, int c) {
        Gfx.fill(x + 1, y, x + 3, y + 4, c);
        Gfx.fill(x, y + 1, x + 1, y + 3, c);
        Gfx.fill(x + 3, y + 1, x + 4, y + 3, c);
    }

    /** Line magnifier icon (7x7). */
    public static void searchIcon(int x, int y, int c) {
        Gfx.fill(x + 1, y, x + 4, y + 1, c);
        Gfx.fill(x + 1, y + 4, x + 4, y + 5, c);
        Gfx.fill(x, y + 1, x + 1, y + 4, c);
        Gfx.fill(x + 4, y + 1, x + 5, y + 4, c);
        Gfx.fill(x + 4, y + 5, x + 5, y + 6, c);
        Gfx.fill(x + 5, y + 6, x + 6, y + 7, c);
    }

    /** Diagonal cross (n x n). */
    public static void cross(int x, int y, int n, int c) {
        for (int i = 0; i < n; i++) {
            Gfx.fill(x + i, y + i, x + i + 1, y + i + 1, c);
            if (n - 1 - i != i) {
                Gfx.fill(x + n - 1 - i, y + i, x + n - i, y + i + 1, c);
            }
        }
    }

    /** Chevron pointing left (4x7). */
    public static void chevronLeft(int x, int y, int c) {
        for (int i = 0; i < 4; i++) {
            Gfx.fill(x + 3 - i, y + i, x + 4 - i, y + i + 1, c);
            if (i < 3) {
                Gfx.fill(x + 3 - i, y + 6 - i, x + 4 - i, y + 7 - i, c);
            }
        }
    }

    /** Check mark (7x5). */
    public static void check(int x, int y, int c) {
        Gfx.fill(x, y + 2, x + 1, y + 3, c);
        Gfx.fill(x + 1, y + 3, x + 2, y + 4, c);
        Gfx.fill(x + 2, y + 4, x + 3, y + 5, c);
        Gfx.fill(x + 3, y + 3, x + 4, y + 4, c);
        Gfx.fill(x + 4, y + 2, x + 5, y + 3, c);
        Gfx.fill(x + 5, y + 1, x + 6, y + 2, c);
        Gfx.fill(x + 6, y, x + 7, y + 1, c);
    }

    /**
     * Button: primary = solid accent + white text; secondary = surface-2 + hairline; hv = animated hover (0..1).
     * Text is drawn too (flushes the batch), so call it in a text pass when batching matters.
     */
    public static void button(TextRenderer tr, int x, int y, int w, int h, String label, boolean primary, float hv) {
        button(tr, x, y, w, h, label, primary, hv, false);
    }

    /** Button with a pressed state (mouse held on it): one step darker, no movement. */
    public static void button(TextRenderer tr, int x, int y, int w, int h, String label, boolean primary, float hv, boolean pressed) {
        if (primary) {
            rect(x, y, x + w, y + h, R_SMALL, pressed ? ACCENT_PRESS : Ui.lerp(ACCENT, ACCENT_HOVER, hv));
            // 1px top light: reads as a solid, slightly raised control without a gradient
            if (!pressed && w > 2 * R_SMALL) {
                Gfx.fill(x + R_SMALL, y, x + w - R_SMALL, y + 1, 0x24FFFFFF);
            }
        } else {
            box(x, y, x + w, y + h, R_SMALL, pressed ? PRESSED : Ui.lerp(CARD, HOVER, hv), Ui.lerp(BORDER, BORDER_STRONG, hv));
        }
        int tw = tr.getStringWidth(label);
        Gfx.text(tr, label, x + (w - tw) / 2, y + (h - 8) / 2 + 1, primary ? ON_ACCENT : Ui.lerp(0xFFD4D6DD, TEXT, hv), false);
    }

    /** Uppercase micro-label (section header) with 1px letter spacing; s must already be upper case. */
    public static int microLabel(TextRenderer tr, String s, int x, int y, int c) {
        for (int i = 0; i < s.length(); i++) {
            String ch = Gfx.ch(s.charAt(i));
            Gfx.text(tr, ch, x, y, c, false);
            x += tr.getStringWidth(ch) + 1;
        }
        return x;
    }

    /** Width of a micro-label drawn by {@link #microLabel}. */
    public static int microLabelW(TextRenderer tr, String s) {
        int w = 0;
        for (int i = 0; i < s.length(); i++) {
            w += tr.getStringWidth(Gfx.ch(s.charAt(i))) + 1;
        }
        return Math.max(0, w - 1);
    }

    // ---------------------------------------------------------------- 8x8 line glyphs (one consistent 1px stroke set)
    // each int is a row, bit x = pixel x (LSB = left)
    private static final int[] GEAR = rows("...##...", ".######.", ".##..##.", "###..###", "###..###", ".##..##.", ".######.", "...##...");
    private static final int[] STAR = rows("...#....", "...#....", "..###...", "#######.", ".#####..", "..###...", ".##.##..", ".#...#..");
    private static final int[] PLUS = rows("..#.....", "..#.....", "#####...", "..#.....", "..#.....", "........", "........", "........");
    private static final int[] CHEVRON_R = rows("#.......", ".#......", "..#.....", "...#....", "..#.....", ".#......", "#.......", "........");
    private static final int[] CHEVRON_D = rows("#.....#.", ".#...#..", "..#.#...", "...#....", "........", "........", "........", "........");

    private static int[] rows(String... r) {
        int[] out = new int[r.length];
        for (int y = 0; y < r.length; y++) {
            int m = 0;
            for (int x = 0; x < r[y].length(); x++) {
                if (r[y].charAt(x) == '#') {
                    m |= 1 << x;
                }
            }
            out[y] = m;
        }
        return out;
    }

    /** Draws a glyph with horizontal runs (few quads, batch friendly). */
    private static void glyph(int[] g, int x, int y, int c) {
        for (int yy = 0; yy < g.length; yy++) {
            int m = g[yy];
            int xx = 0;
            while (m >>> xx != 0) {
                if ((m >>> xx & 1) == 0) {
                    xx++;
                } else {
                    int s = xx;
                    while ((m >>> xx & 1) != 0) {
                        xx++;
                    }
                    Gfx.fill(x + s, y + yy, x + xx, y + yy + 1, c);
                }
            }
        }
    }

    /** Hollow gear (8x8), same stroke weight as the other glyphs. */
    public static void gear(int x, int y, int c) {
        glyph(GEAR, x, y, c);
    }

    /** Five-point star (7x8). */
    public static void star(int x, int y, int c) {
        glyph(STAR, x, y, c);
    }

    /** Plus (5x5). */
    public static void plus(int x, int y, int c) {
        glyph(PLUS, x, y, c);
    }

    /** Chevron pointing right (4x7). */
    public static void chevronRight(int x, int y, int c) {
        glyph(CHEVRON_R, x, y, c);
    }

    /** Chevron pointing down (7x4). */
    public static void chevronDown(int x, int y, int c) {
        glyph(CHEVRON_D, x, y, c);
    }

    /** Grouped-settings container: surface-2 card with hairline border. */
    public static void group(int x1, int y1, int x2, int y2) {
        box(x1, y1, x2, y2, R_CARD, CARD, BORDER);
    }
}
