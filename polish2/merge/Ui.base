package com.astralclient.util;

import com.astralclient.render.ShapeRenderState;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

public final class Ui {
   public static final int BG = -435615475;
   public static final int BG_TOP = -435089130;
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
   public static final int TRACK = -14013900;
   public static float alpha = 1.0F;

   // ---- Design system v1 "Obsidian" (work/DESIGN_SYSTEM.md), in-game ARGB ----
   public static final int DS_PANEL = 0xE6121318;
   public static final int DS_SURFACE = 0xFF121318;
   public static final int DS_CARD = 0xFF181A21;
   public static final int DS_HOVER = 0xFF20232C;
   public static final int DS_TRACK = 0xFF2A2E39;
   public static final int DS_BORDER = 0x12FFFFFF;
   public static final int DS_BORDER_STRONG = 0x1FFFFFFF;
   public static final int DS_TEXT = 0xFFECEDF1;
   public static final int DS_MUTED = 0xFF9A9FAD;
   public static final int DS_FAINT = 0xFF5E6371;
   public static final int DS_ACCENT = 0xFF7C8CFF;
   public static final int DS_SUCCESS = 0xFF3DD68C;
   public static final int DS_WARNING = 0xFFF5B740;
   public static final int DS_DANGER = 0xFFF06272;
   /** radii at GUI scale: small controls / cards / panels */
   public static final float R_SMALL = 4.0F;
   public static final float R_CARD = 5.0F;
   public static final float R_PANEL = 6.0F;
   /** Anim.approach rate for hover/selection: settles in ~160 ms (design system: 120-180 ms ease-out) */
   public static final float SPEED = 18.0F;
   public static final int BTN_PRIMARY = 0;
   public static final int BTN_SECONDARY = 1;
   public static final int BTN_GHOST = 2;

   private Ui() {
   }

   public static int a(int c) {
      if (alpha >= 1.0F) {
         return c;
      } else {
         int al = Math.round((c >>> 24) * Math.max(0.0F, alpha));
         return al << 24 | c & 16777215;
      }
   }

   public static int withAlpha(int c, float f) {
      int al = Math.round((c >>> 24) * Math.max(0.0F, Math.min(1.0F, f)));
      return al << 24 | c & 16777215;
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

   public static int text(GuiGraphicsExtractor ctx, Font tr, String s, int x, int y, int color, boolean shadow) {
      int c = a(color);
      if (c >>> 24 >= 6) {
         ctx.text(tr, s, x, y, c, shadow);
      }

      return x + tr.width(s) + (shadow ? 1 : 0);
   }

   public static int text(GuiGraphicsExtractor ctx, Font tr, Component s, int x, int y, int color, boolean shadow) {
      int c = a(color);
      if (c >>> 24 >= 6) {
         ctx.text(tr, s, x, y, c, shadow);
      }

      return x + tr.width(s) + (shadow ? 1 : 0);
   }

   public static int draw(GuiGraphicsExtractor ctx, Font tr, String s, int x, int y, int color, boolean shadow) {
      ctx.text(tr, s, x, y, color, shadow);
      return x + tr.width(s) + (shadow ? 1 : 0);
   }

   public static int draw(GuiGraphicsExtractor ctx, Font tr, Component s, int x, int y, int color, boolean shadow) {
      ctx.text(tr, s, x, y, color, shadow);
      return x + tr.width(s) + (shadow ? 1 : 0);
   }

   public static int draw(GuiGraphicsExtractor ctx, Font tr, net.minecraft.util.FormattedCharSequence s, int x, int y, int color, boolean shadow) {
      ctx.text(tr, s, x, y, color, shadow);
      return x + tr.width(s) + (shadow ? 1 : 0);
   }

   public static void centered(GuiGraphicsExtractor ctx, Font tr, String s, int cx, int y, int color, boolean shadow) {
      text(ctx, tr, s, cx - tr.width(s) / 2, y, color, shadow);
   }

   public static void centered(GuiGraphicsExtractor ctx, Font tr, Component s, int cx, int y, int color, boolean shadow) {
      text(ctx, tr, s, cx - tr.width(s) / 2, y, color, shadow);
   }

   public static int gradientText(GuiGraphicsExtractor ctx, Font tr, String s, int x, int y, boolean shadow) {
      int n = s.length();
      int cx = x;

      for (int i = 0; i < n; i++) {
         String ch = String.valueOf(s.charAt(i));
         text(ctx, tr, ch, cx, y, gradient(n <= 1 ? 0.0F : (float)i / (n - 1)), shadow);
         cx += tr.width(ch);
      }

      return cx;
   }

   public static void gradientBar(GuiGraphicsExtractor ctx, int x1, int y1, int x2, int y2) {
      hGradient(ctx, x1, y1, x2, y2, -10558721, -7639809, -10570497);
   }

   public static void round(GuiGraphicsExtractor ctx, int x1, int y1, int x2, int y2, int c) {
      c = a(c);
      ctx.fill(x1 + 1, y1, x2 - 1, y2, c);
      ctx.fill(x1, y1 + 1, x1 + 1, y2 - 1, c);
      ctx.fill(x2 - 1, y1 + 1, x2, y2 - 1, c);
   }

   public static void outline(GuiGraphicsExtractor ctx, int x1, int y1, int x2, int y2, int c) {
      c = a(c);
      ctx.fill(x1, y1, x2, y1 + 1, c);
      ctx.fill(x1, y2 - 1, x2, y2, c);
      ctx.fill(x1, y1, x1 + 1, y2, c);
      ctx.fill(x2 - 1, y1, x2, y2, c);
   }

   public static boolean inside(double mx, double my, int x, int y, int w, int h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   private static void tri(ShapeRenderState v, Object m, float ax, float ay, int ca, float bx, float by, int cb, float cx, float cy, int cc) {
      float cross = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax);
      if (cross > 0.0F) {
         float tx = bx;
         float ty = by;
         int tc = cb;
         bx = cx;
         by = cy;
         cb = cc;
         cx = tx;
         cy = ty;
         cc = tc;
      }

      v.vertex(ax, ay, ca);
      v.vertex(bx, by, cb);
      v.vertex(cx, cy, cc);
      v.vertex(cx, cy, cc);
   }

   private static void quad(ShapeRenderState v, Object m, float x1, float y1, float x2, float y2, int top, int bottom) {
      v.vertex(x2, y2, bottom);
      v.vertex(x2, y1, top);
      v.vertex(x1, y1, top);
      v.vertex(x1, y2, bottom);
   }

   public static void rrect(GuiGraphicsExtractor ctx, float x1, float y1, float x2, float y2, float r, int color) {
      rrect(ctx, x1, y1, x2, y2, r, color, color);
   }

   public static void rrect(GuiGraphicsExtractor ctx, float x1, float y1, float x2, float y2, float r, int top, int bottom) {
      if (!(x2 <= x1) && !(y2 <= y1)) {
         top = a(top);
         bottom = a(bottom);
         if (top >>> 24 != 0 || bottom >>> 24 != 0) {
            r = Math.max(0.0F, Math.min(r, Math.min((x2 - x1) / 2.0F, (y2 - y1) / 2.0F)));
            ShapeRenderState v = new ShapeRenderState(ctx);
         Object m = null;
            float h = y2 - y1;
            int cTop = lerp(top, bottom, r / h);
            int cBot = lerp(top, bottom, (h - r) / h);
            quad(v, m, x1, y1 + r, x2, y2 - r, cTop, cBot);
            if (r > 0.0F) {
               quad(v, m, x1 + r, y1, x2 - r, y1 + r, top, cTop);
               quad(v, m, x1 + r, y2 - r, x2 - r, y2, cBot, bottom);
               int seg = Math.max(3, (int)(r * 1.5F));
               corner(v, m, x1 + r, y1 + r, r, 180.0F, 270.0F, seg, y1, h, top, bottom);
               corner(v, m, x2 - r, y1 + r, r, 270.0F, 360.0F, seg, y1, h, top, bottom);
               corner(v, m, x2 - r, y2 - r, r, 0.0F, 90.0F, seg, y1, h, top, bottom);
               corner(v, m, x1 + r, y2 - r, r, 90.0F, 180.0F, seg, y1, h, top, bottom);
            }

            v.submit(ctx);
         }
      }
   }

   private static void corner(ShapeRenderState v, Object m, float cx, float cy, float r, float a0, float a1, int seg, float y0, float h, int top, int bottom) {
      int cc = lerp(top, bottom, (cy - y0) / h);

      for (int i = 0; i < seg; i++) {
         double t0 = Math.toRadians(a0 + (a1 - a0) * i / seg);
         double t1 = Math.toRadians(a0 + (a1 - a0) * (i + 1) / seg);
         float px0 = cx + (float)Math.cos(t0) * r;
         float py0 = cy + (float)Math.sin(t0) * r;
         float px1 = cx + (float)Math.cos(t1) * r;
         float py1 = cy + (float)Math.sin(t1) * r;
         tri(v, m, cx, cy, cc, px0, py0, lerp(top, bottom, (py0 - y0) / h), px1, py1, lerp(top, bottom, (py1 - y0) / h));
      }
   }

   public static void rborder(GuiGraphicsExtractor ctx, float x1, float y1, float x2, float y2, float r, float t, int color) {
      color = a(color);
      if (color >>> 24 != 0 && !(x2 - x1 < 2.0F * t) && !(y2 - y1 < 2.0F * t)) {
         ShapeRenderState v = new ShapeRenderState(ctx);
         Object m = null;
         r = Math.max(t, Math.min(r, Math.min((x2 - x1) / 2.0F, (y2 - y1) / 2.0F)));
         float ri = r - t;
         quad(v, m, x1 + r, y1, x2 - r, y1 + t, color, color);
         quad(v, m, x1 + r, y2 - t, x2 - r, y2, color, color);
         quad(v, m, x1, y1 + r, x1 + t, y2 - r, color, color);
         quad(v, m, x2 - t, y1 + r, x2, y2 - r, color, color);
         int seg = Math.max(3, (int)(r * 1.5F));
         borderCorner(v, x1 + r, y1 + r, 180.0F, r, ri, seg, color);
         borderCorner(v, x2 - r, y1 + r, 270.0F, r, ri, seg, color);
         borderCorner(v, x2 - r, y2 - r, 0.0F, r, ri, seg, color);
         borderCorner(v, x1 + r, y2 - r, 90.0F, r, ri, seg, color);
         v.submit(ctx);
      }
   }

   private static void borderCorner(ShapeRenderState v, float cx, float cy, float a0, float r, float ri, int seg, int color) {
      for (int i = 0; i < seg; i++) {
         double t0 = Math.toRadians(a0 + 90.0 * i / seg);
         double t1 = Math.toRadians(a0 + 90.0 * (i + 1) / seg);
         float c0 = (float)Math.cos(t0);
         float s0 = (float)Math.sin(t0);
         float c1 = (float)Math.cos(t1);
         float s1 = (float)Math.sin(t1);
         tri(v, null, cx + c0 * ri, cy + s0 * ri, color, cx + c0 * r, cy + s0 * r, color, cx + c1 * r, cy + s1 * r, color);
         tri(v, null, cx + c0 * ri, cy + s0 * ri, color, cx + c1 * r, cy + s1 * r, color, cx + c1 * ri, cy + s1 * ri, color);
      }
   }

   public static void circle(GuiGraphicsExtractor ctx, float cx, float cy, float r, int color) {
      ring(ctx, cx, cy, 0.0F, r, 0.0F, 360.0F, color);
   }

   public static void ring(GuiGraphicsExtractor ctx, float cx, float cy, float r1, float r2, float a0, float a1, int color) {
      ring(ctx, cx, cy, r1, r2, a0, a1, color, color);
   }

   public static void ring(GuiGraphicsExtractor ctx, float cx, float cy, float r1, float r2, float a0, float a1, int inner, int outer) {
      inner = a(inner);
      outer = a(outer);
      if (inner >>> 24 != 0 || outer >>> 24 != 0) {
         ShapeRenderState v = new ShapeRenderState(ctx);
         Object m = null;
         int seg = Math.max(6, (int)(Math.abs(a1 - a0) / 360.0F * Math.max(16.0F, r2 * 2.2F)));

         for (int i = 0; i < seg; i++) {
            double t0 = Math.toRadians(a0 + (a1 - a0) * i / seg);
            double t1 = Math.toRadians(a0 + (a1 - a0) * (i + 1) / seg);
            float c0 = (float)Math.cos(t0);
            float s0 = (float)Math.sin(t0);
            float c1 = (float)Math.cos(t1);
            float s1 = (float)Math.sin(t1);
            float ox0 = cx + c0 * r2;
            float oy0 = cy + s0 * r2;
            float ox1 = cx + c1 * r2;
            float oy1 = cy + s1 * r2;
            if (r1 <= 0.0F) {
               tri(v, m, cx, cy, inner, ox0, oy0, outer, ox1, oy1, outer);
            } else {
               float ix0 = cx + c0 * r1;
               float iy0 = cy + s0 * r1;
               float ix1 = cx + c1 * r1;
               float iy1 = cy + s1 * r1;
               tri(v, m, ix0, iy0, inner, ox0, oy0, outer, ox1, oy1, outer);
               tri(v, m, ix0, iy0, inner, ox1, oy1, outer, ix1, iy1, inner);
            }
         }

         v.submit(ctx);
      }
   }

   public static void hGradient(GuiGraphicsExtractor ctx, float x1, float y1, float x2, float y2, int c1, int c2, int c3) {
      if (!(x2 <= x1)) {
         ShapeRenderState v = new ShapeRenderState(ctx);
         Object m = null;
         float xm = (x1 + x2) / 2.0F;
         int a1 = a(c1);
         int a2 = a(c2);
         int a3 = a(c3);
         hquad(v, m, x1, y1, xm, y2, a1, a2);
         hquad(v, m, xm, y1, x2, y2, a2, a3);
         v.submit(ctx);
      }
   }

   public static void hGradient2(GuiGraphicsExtractor ctx, float x1, float y1, float x2, float y2, int left, int right) {
      if (!(x2 <= x1)) {
         ShapeRenderState v = new ShapeRenderState(ctx);
         hquad(v, null, x1, y1, x2, y2, a(left), a(right));
         v.submit(ctx);
      }
   }

   private static void hquad(ShapeRenderState v, Object m, float x1, float y1, float x2, float y2, int left, int right) {
      v.vertex(x2, y2, right);
      v.vertex(x2, y1, right);
      v.vertex(x1, y1, left);
      v.vertex(x1, y2, left);
   }

   public static void shadow(GuiGraphicsExtractor ctx, float x1, float y1, float x2, float y2, float r, int layers) {
      for (int i = layers; i >= 1; i--) {
         float g = i * 1.6F;
         rrect(ctx, x1 - g, y1 - g + 2.0F, x2 + g, y2 + g + 3.0F, r + g, withAlpha(-16777216, 0.07F));
      }
   }

   /** Pill switch 22x12 (design system toggle at GUI scale): accent track when on, white knob, eased by t. */
   public static void toggle(GuiGraphicsExtractor ctx, float x, float y, float t, float hover) {
      float w = 22.0F;
      float h = 12.0F;
      float r = h / 2.0F;
      int off = lerp(DS_TRACK, 0xFF343946, hover);
      rrect(ctx, x, y, x + w, y + h, r, lerp(off, accent(), t));
      if (t < 0.99F) {
         rborder(ctx, x, y, x + w, y + h, r, 1.0F, withAlpha(DS_BORDER_STRONG, 1.0F - t));
      }

      float kx = x + r + (w - h) * t;
      circle(ctx, kx, y + r, r - 2.0F, lerp(0xFFB9BDC8, 0xFFFFFFFF, Math.max(t, hover * 0.5F)));
   }

   public static void toggle(GuiGraphicsExtractor ctx, int x, int y, boolean on) {
      toggle(ctx, x, y, on ? 1.0F : 0.0F, 0.0F);
   }

   // ------------------------------------------------------------------ design-system components

   /** The user's accent (theme colour), opaque. */
   public static int accent() {
      return com.astralclient.config.ClientSettings.accent.get() | 0xFF000000;
   }

   /** accent-soft: accent at 14 % alpha */
   public static int accentSoft() {
      return withAlpha(accent(), 0.14F);
   }

   /** Readable label colour on top of a solid colour (white on dark accents, ink on light ones). */
   public static int onColor(int c) {
      int r = c >> 16 & 0xFF;
      int g = c >> 8 & 0xFF;
      int b = c & 0xFF;
      return r * 299 + g * 587 + b * 114 > 165000 ? 0xFF0B0C10 : 0xFFFFFFFF;
   }

   /** Hairline 1px horizontal divider. */
   public static void divider(GuiGraphicsExtractor ctx, int x1, int x2, int y) {
      ctx.fill(x1, y, x2, y + 1, a(DS_BORDER));
   }

   /** Floating window: one soft shadow, 90 % surface, hairline border. */
   public static void panel(GuiGraphicsExtractor ctx, float x1, float y1, float x2, float y2, float r) {
      for (int i = 3; i >= 1; i--) {
         float g = i * 2.5F;
         rrect(ctx, x1 - g, y1 - g + 3.0F, x2 + g, y2 + g + 4.0F, r + g, 0x0D000000);
      }

      rrect(ctx, x1, y1, x2, y2, r, DS_PANEL);
      rborder(ctx, x1, y1, x2, y2, r, 1.0F, DS_BORDER_STRONG);
   }

   /** Card: surface-2, hairline border; hover eases to surface-3 + border-strong. No lift, no bounce. */
   public static void card(GuiGraphicsExtractor ctx, float x1, float y1, float x2, float y2, float r, float hover) {
      rrect(ctx, x1, y1, x2, y2, r, lerp(DS_CARD, DS_HOVER, hover));
      rborder(ctx, x1, y1, x2, y2, r, 1.0F, lerp(DS_BORDER, DS_BORDER_STRONG, hover));
   }

   /** Primary / secondary / ghost button body + centred label. hover is the eased 0..1 hover value. */
   public static void button(GuiGraphicsExtractor ctx, Font font, int x, int y, int w, int h, Component label, int kind, float hover) {
      int tc;
      if (kind == BTN_PRIMARY) {
         int acc = accent();
         int fill = lerp(acc, lerp(acc, 0xFFFFFFFF, 0.18F), hover);
         rrect(ctx, x, y, x + w, y + h, R_SMALL, fill);
         tc = onColor(acc);
      } else if (kind == BTN_SECONDARY) {
         rrect(ctx, x, y, x + w, y + h, R_SMALL, lerp(DS_CARD, DS_HOVER, hover));
         rborder(ctx, x, y, x + w, y + h, R_SMALL, 1.0F, lerp(DS_BORDER_STRONG, 0x2EFFFFFF, hover));
         tc = DS_TEXT;
      } else {
         if (hover > 0.01F) {
            rrect(ctx, x, y, x + w, y + h, R_SMALL, withAlpha(DS_HOVER, hover));
         }

         tc = lerp(DS_MUTED, DS_TEXT, hover);
      }

      int tw = font.width(label);
      text(ctx, font, label, x + (w - tw) / 2, y + (h - 8) / 2 + 1, tc, false);
   }

   /** Text input body (search, fields): surface-2, hairline; focus eases the border to the accent. */
   public static void field(GuiGraphicsExtractor ctx, int x, int y, int w, int h, float hover, float focus) {
      rrect(ctx, x, y, x + w, y + h, R_SMALL, lerp(DS_CARD, DS_HOVER, Math.max(hover * 0.6F, focus * 0.4F)));
      rborder(ctx, x, y, x + w, y + h, R_SMALL, 1.0F, lerp(lerp(DS_BORDER, DS_BORDER_STRONG, hover), withAlpha(accent(), 0.85F), focus));
   }

   public static final class Gradient {
      private final String[] chars;
      private final int[] offsets;
      private final int[] colors;
      public final int width;

      public Gradient(Font tr, String s) {
         int n = s.length();
         this.chars = new String[n];
         this.offsets = new int[n];
         this.colors = new int[n];
         int x = 0;

         for (int i = 0; i < n; i++) {
            this.chars[i] = String.valueOf(s.charAt(i));
            this.offsets[i] = x;
            this.colors[i] = Ui.gradient(n <= 1 ? 0.0F : (float)i / (n - 1));
            x += tr.width(this.chars[i]);
         }

         this.width = x;
      }

      public void draw(GuiGraphicsExtractor ctx, Font tr, int x, int y, boolean shadow) {
         for (int i = 0; i < this.chars.length; i++) {
            ctx.text(tr, this.chars[i], x + this.offsets[i], y, this.colors[i], shadow);
         }
      }
   }
}
