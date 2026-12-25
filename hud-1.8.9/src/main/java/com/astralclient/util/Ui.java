package com.astralclient.util;

import net.minecraft.client.font.TextRenderer;

public final class Ui {
    public static final int BG = -435615475;
    public static final int PANEL = -15856109;
    public static final int PANEL2 = -15461350;
    public static final int CARD = -15263970;
    public static final int CARD_HOVER = -14671831;
    public static final int BORDER = -14013899;
    public static final int CYAN = -10558721;
    public static final int VIOLET = -7639809;
    public static final int PINK = -10570497;
    public static final int TEXT = -855305;
    public static final int MUTED = -7500644;

    private Ui() {
    }

    public static int lerp(int a, int b, float t) {
        t = Math.max(0.0F, Math.min(1.0F, t));
        int aa = a >>> 24;
        int ar = a >> 16 & 0xFF;
        int ag = a >> 8 & 0xFF;
        int ab = a & 0xFF;
        int ba = b >>> 24;
        int br = b >> 16 & 0xFF;
        int bg = b >> 8 & 0xFF;
        int bb = b & 0xFF;
        return (int)(aa + (ba - aa) * t) << 24 | (int)(ar + (br - ar) * t) << 16 | (int)(ag + (bg - ag) * t) << 8 | (int)(ab + (bb - ab) * t);
    }

    public static int gradient(float t) {
        return t < 0.5F ? lerp(-10558721, -7639809, t * 2.0F) : lerp(-7639809, -10570497, (t - 0.5F) * 2.0F);
    }

    public static int gradientText(TextRenderer tr, String s, int x, int y, boolean shadow) {
        int n = s.length();
        int cx = x;

        for (int i = 0; i < n; i++) {
            String ch = Gfx.ch(s.charAt(i));
            Gfx.text(tr, ch, cx, y, gradient(n <= 1 ? 0.0F : (float)i / (n - 1)), shadow);
            cx += tr.getStringWidth(ch);
        }

        return cx;
    }

    public static void gradientBar(int x1, int y1, int x2, int y2) {
        int w = x2 - x1;
        if (w > 0) {
            int mid = x1 + w / 2;
            Gfx.hGradient(x1, y1, mid, y2, -10558721, -7639809);
            Gfx.hGradient(mid, y1, x2, y2, -7639809, -10570497);
        }
    }

    public static void round(int x1, int y1, int x2, int y2, int c) {
        Gfx.fill(x1 + 1, y1, x2 - 1, y2, c);
        Gfx.fill(x1, y1 + 1, x1 + 1, y2 - 1, c);
        Gfx.fill(x2 - 1, y1 + 1, x2, y2 - 1, c);
    }

    public static void roundGradient(int x1, int y1, int x2, int y2, int left, int right) {
        Gfx.hGradient(x1 + 1, y1, x2 - 1, y2, left, right);
        Gfx.fill(x1, y1 + 1, x1 + 1, y2 - 1, left);
        Gfx.fill(x2 - 1, y1 + 1, x2, y2 - 1, right);
    }

    public static void outline(int x1, int y1, int x2, int y2, int c) {
        Gfx.fill(x1, y1, x2, y1 + 1, c);
        Gfx.fill(x1, y2 - 1, x2, y2, c);
        Gfx.fill(x1, y1, x1 + 1, y2, c);
        Gfx.fill(x2 - 1, y1, x2, y2, c);
    }

    public static void toggle(int x, int y, boolean on) {
        toggle(x, y, on ? 1.0F : 0.0F);
    }

    public static void toggle(int x, int y, float t) {
        int w = 22;
        int h = 11;
        float e = Anim.easeInOut(t);
        int off = -14013900;
        round(x, y, x + w, y + h, off);
        if (e > 0.01F) {
            int a = (int)(e * 255.0F) << 24;
            roundGradient(x, y, x + w, y + h, 6218495 | a, 9137407 | a);
        }

        int kx = x + 1 + Math.round(e * (w - 11));
        round(kx, y + 1, kx + 9, y + h - 1, lerp(-6645082, -1, e));
    }

    public static void round2(int x1, int y1, int x2, int y2, int c) {
        Gfx.fill(x1 + 2, y1, x2 - 2, y2, c);
        Gfx.fill(x1 + 1, y1 + 1, x1 + 2, y2 - 1, c);
        Gfx.fill(x2 - 2, y1 + 1, x2 - 1, y2 - 1, c);
        Gfx.fill(x1, y1 + 2, x1 + 1, y2 - 2, c);
        Gfx.fill(x2 - 1, y1 + 2, x2, y2 - 2, c);
    }

    public static void outline2(int x1, int y1, int x2, int y2, int c) {
        Gfx.fill(x1 + 2, y1, x2 - 2, y1 + 1, c);
        Gfx.fill(x1 + 2, y2 - 1, x2 - 2, y2, c);
        Gfx.fill(x1, y1 + 2, x1 + 1, y2 - 2, c);
        Gfx.fill(x2 - 1, y1 + 2, x2, y2 - 2, c);
        Gfx.fill(x1 + 1, y1 + 1, x1 + 2, y1 + 2, c);
        Gfx.fill(x2 - 2, y1 + 1, x2 - 1, y1 + 2, c);
        Gfx.fill(x1 + 1, y2 - 2, x1 + 2, y2 - 1, c);
        Gfx.fill(x2 - 2, y2 - 2, x2 - 1, y2 - 1, c);
    }

    public static int alpha(int c, float a) {
        return (int)(Math.max(0.0F, Math.min(1.0F, a)) * 255.0F) << 24 | c & 16777215;
    }

    public static void gear(int x, int y, int c) {
        Gfx.fill(x + 2, y + 1, x + 5, y + 6, c);
        Gfx.fill(x + 1, y + 2, x + 6, y + 5, c);
        Gfx.fill(x + 3, y, x + 4, y + 7, c);
        Gfx.fill(x, y + 3, x + 7, y + 4, c);
        Gfx.fill(x + 3, y + 3, x + 4, y + 4, -16053488);
    }

    public static void star(int x, int y, int c) {
        Gfx.fill(x + 3, y, x + 4, y + 7, c);
        Gfx.fill(x, y + 3, x + 7, y + 4, c);
        Gfx.fill(x + 2, y + 2, x + 5, y + 5, c);
    }

    public static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public static final class Gradient {
        private final String[] chars;
        private final int[] offsets;
        private final int[] colors;
        public final int width;

        public Gradient(TextRenderer tr, String s) {
            int n = s.length();
            this.chars = new String[n];
            this.offsets = new int[n];
            this.colors = new int[n];
            int x = 0;

            for (int i = 0; i < n; i++) {
                this.chars[i] = Gfx.ch(s.charAt(i));
                this.offsets[i] = x;
                this.colors[i] = Ui.gradient(n <= 1 ? 0.0F : (float)i / (n - 1));
                x += tr.getStringWidth(this.chars[i]);
            }

            this.width = x;
        }

        public void draw(TextRenderer tr, int x, int y, boolean shadow) {
            for (int i = 0; i < this.chars.length; i++) {
                Gfx.text(tr, this.chars[i], x + this.offsets[i], y, this.colors[i], shadow);
            }
        }
    }
}
