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
    public static final int PANEL = 0xE6121318;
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
    public static final int ACCENT = 0xFF7C8CFF;
    public static final int ACCENT_HOVER = 0xFF93A0FF;
    public static final int ACCENT_SOFT = 0x247C8CFF;
    public static final int ACCENT_LINE = 0x667C8CFF;
    public static final int ON_ACCENT = 0xFFFFFFFF;
    // status
    public static final int SUCCESS = 0xFF3DD68C;
    public static final int WARNING = 0xFFF5B740;
    public static final int DANGER = 0xFFF06272;
    // radii (GUI px at the menu's own scale)
    public static final int R_SMALL = 4;
    public static final int R_CARD = 5;
    public static final int R_PANEL = 6;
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

    /** Filled rounded rectangle; corners follow a circle of radius r. */
    public static void rect(int x1, int y1, int x2, int y2, int r, int c) {
        if (x2 <= x1 || y2 <= y1 || c >>> 24 == 0) {
            return;
        }
        r = clampR(x1, y1, x2, y2, r);
        int[] in = INSET[r];
        for (int i = 0; i < r; i++) {
            int a = in[i];
            Gfx.fill(x1 + a, y1 + i, x2 - a, y1 + i + 1, c);
            Gfx.fill(x1 + a, y2 - i - 1, x2 - a, y2 - i, c);
        }
        Gfx.fill(x1, y1 + r, x2, y2 - r, c);
    }

    /** Hairline (1px) rounded border without overlapping pixels (safe with translucent colors). */
    public static void stroke(int x1, int y1, int x2, int y2, int r, int c) {
        if (x2 - x1 < 2 || y2 - y1 < 2 || c >>> 24 == 0) {
            return;
        }
        r = clampR(x1, y1, x2, y2, r);
        int[] in = INSET[r];
        int a0 = r > 0 ? in[0] : 0;
        Gfx.fill(x1 + a0, y1, x2 - a0, y1 + 1, c);
        Gfx.fill(x1 + a0, y2 - 1, x2 - a0, y2, c);
        for (int i = 1; i < r; i++) {
            int a = in[i];
            int b = Math.max(in[i - 1], a + 1);
            Gfx.fill(x1 + a, y1 + i, x1 + b, y1 + i + 1, c);
            Gfx.fill(x2 - b, y1 + i, x2 - a, y1 + i + 1, c);
            Gfx.fill(x1 + a, y2 - i - 1, x1 + b, y2 - i, c);
            Gfx.fill(x2 - b, y2 - i - 1, x2 - a, y2 - i, c);
        }
        int top = Math.max(1, r);
        Gfx.fill(x1, y1 + top, x1 + 1, y2 - top, c);
        Gfx.fill(x2 - 1, y1 + top, x2, y2 - top, c);
    }

    /** Filled rounded rect + hairline border. */
    public static void box(int x1, int y1, int x2, int y2, int r, int fill, int border) {
        rect(x1, y1, x2, y2, r, fill);
        stroke(x1, y1, x2, y2, r, border);
    }

    /** One soft shadow for floating panels: a few widening translucent layers. */
    public static void shadow(int x1, int y1, int x2, int y2, int r) {
        for (int i = 5; i >= 1; i--) {
            rect(x1 - i, y1 - i + 3, x2 + i, y2 + i + 4, r + i, Ui.alpha(0, 0.035F + 0.022F * (5 - i)));
        }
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
        if (primary) {
            rect(x, y, x + w, y + h, R_SMALL, Ui.lerp(ACCENT, ACCENT_HOVER, hv));
        } else {
            box(x, y, x + w, y + h, R_SMALL, Ui.lerp(CARD, HOVER, hv), Ui.lerp(BORDER, BORDER_STRONG, hv));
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
}
