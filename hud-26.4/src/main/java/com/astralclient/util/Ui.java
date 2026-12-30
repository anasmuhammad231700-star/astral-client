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
   public static final int DS_PANEL = 0xDC111218;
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
   public static final float R_SMALL = 5.0F;
   public static final float R_CARD = 8.0F;
   public static final float R_PANEL = 12.0F;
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

   private static final String[] CHARS = new String[128];

   /** v1.6.2: single-character Strings for ASCII are built once (gradientText draws char by char every frame). */
   private static String charString(char c) {
      if (c < 128) {
         String s = CHARS[c];
         if (s == null) {
            s = String.valueOf(c);
            CHARS[c] = s;
         }
         return s;
      }
      return String.valueOf(c);
   }

   public static int gradientText(GuiGraphicsExtractor ctx, Font tr, String s, int x, int y, boolean shadow) {
      int n = s.length();
      int cx = x;

      for (int i = 0; i < n; i++) {
         String ch = charString(s.charAt(i));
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
      return com.astralclient.config.ClientSettings.accentArgb();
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
      softShadow(ctx, x1, y1, x2, y2, r, 18.0F, 6.0F, 0x80000000);
      rrect(ctx, x1, y1, x2, y2, r, DS_PANEL);
      rrect(ctx, x1, y1, x2, y1 + 60.0F, r, 0x0AFFFFFF, 0x00FFFFFF);
      rborder(ctx, x1, y1, x2, y2, r, 1.0F, GLASS_EDGE);
   }

   // ---- v1.1 glass surfaces (home screen + menu) ----
   public static final int GLASS = 0x99151720;
   public static final int GLASS_HOVER = 0xB31C1F29;
   public static final int GLASS_EDGE = 0x1CFFFFFF;
   public static final float R_GLASS = 10.0F;

   /** Soft drop shadow: stacked translucent rounded rects growing outwards (color carries the strongest alpha). */
   public static void softShadow(GuiGraphicsExtractor ctx, float x1, float y1, float x2, float y2, float r, float spread, float dy, int color) {
      int layers = 6;
      for (int i = layers; i >= 1; i--) {
         float g = spread * i / layers;
         rrect(ctx, x1 - g, y1 - g + dy, x2 + g, y2 + g + dy, r + g, withAlpha(color, 1.0F / (layers + 1)));
      }
   }

   /** Glass panel: translucent dark fill, a faint top sheen, a 1px light hairline. hover 0..1 eases fill and edge. */
   public static void glass(GuiGraphicsExtractor ctx, float x1, float y1, float x2, float y2, float r, float hover, int edgeHover) {
      rrect(ctx, x1, y1, x2, y2, r, lerp(GLASS, GLASS_HOVER, hover));
      rrect(ctx, x1, y1, x2, y1 + Math.min(40.0F, (y2 - y1) * 0.5F), r, 0x0CFFFFFF, 0x00FFFFFF);
      rborder(ctx, x1, y1, x2, y2, r, 1.0F, lerp(GLASS_EDGE, edgeHover, hover));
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

   /** Text input body (search, fields): surface-2, hairline; focus eases the border to the accent plus a soft outer focus ring. */
   public static void field(GuiGraphicsExtractor ctx, int x, int y, int w, int h, float hover, float focus) {
      if (focus > 0.01F) {
         rborder(ctx, x - 2, y - 2, x + w + 2, y + h + 2, R_SMALL + 2.0F, 1.0F, withAlpha(accent(), 0.22F * focus));
      }

      rrect(ctx, x, y, x + w, y + h, R_SMALL, lerp(DS_CARD, DS_HOVER, Math.max(hover * 0.6F, focus * 0.4F)));
      rborder(ctx, x, y, x + w, y + h, R_SMALL, 1.0F, lerp(lerp(DS_BORDER, DS_BORDER_STRONG, hover), withAlpha(accent(), 0.85F), focus));
   }

   /** Button with a pressed state (press = 1 while the mouse is held on it: a touch darker, no movement). */
   public static void button(GuiGraphicsExtractor ctx, Font font, int x, int y, int w, int h, Component label, int kind, float hover, float press) {
      if (press <= 0.0F) {
         button(ctx, font, x, y, w, h, label, kind, hover);
         return;
      }

      int tc;
      if (kind == BTN_PRIMARY) {
         int acc = accent();
         rrect(ctx, x, y, x + w, y + h, R_SMALL, lerp(lerp(acc, lerp(acc, 0xFFFFFFFF, 0.18F), hover), lerp(acc, 0xFF000000, 0.14F), press));
         tc = onColor(acc);
      } else if (kind == BTN_SECONDARY) {
         rrect(ctx, x, y, x + w, y + h, R_SMALL, lerp(lerp(DS_CARD, DS_HOVER, hover), DS_PRESS, press));
         rborder(ctx, x, y, x + w, y + h, R_SMALL, 1.0F, 0x2EFFFFFF);
         tc = DS_TEXT;
      } else {
         rrect(ctx, x, y, x + w, y + h, R_SMALL, lerp(withAlpha(DS_HOVER, hover), DS_PRESS, press));
         tc = DS_TEXT;
      }

      int tw = font.width(label);
      text(ctx, font, label, x + (w - tw) / 2, y + (h - 8) / 2 + 1, tc, false);
   }

   /** Square ghost button holding a line icon: hover surface-3 + hairline, press a touch darker. */
   public static void iconButton(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int icon, float size, float hover, float press) {
      if (hover > 0.01F || press > 0.0F) {
         rrect(ctx, x, y, x + w, y + h, R_SMALL, lerp(withAlpha(DS_HOVER, hover), DS_PRESS, press));
         rborder(ctx, x, y, x + w, y + h, R_SMALL, 1.0F, withAlpha(DS_BORDER_STRONG, hover));
      }

      icon(ctx, icon, x + (w - size) / 2.0F, y + (h - size) / 2.0F, size, lerp(DS_MUTED, DS_TEXT, Math.max(hover, press)));
   }

   /** Keyboard hint chip ("Ctrl F"): hairline box, faint label. Returns its width. */
   public static int kbd(GuiGraphicsExtractor ctx, Font font, String s, int x, int y) {
      int w = font.width(s) + 8;
      rrect(ctx, x, y, x + w, y + 11, 3.0F, 0x0AFFFFFF);
      rborder(ctx, x, y, x + w, y + 11, 3.0F, 1.0F, DS_BORDER_STRONG);
      text(ctx, font, s, x + 4, y + 2, DS_FAINT, false);
      return w;
   }

   // ------------------------------------------------------------------ v1.1 wordmark
   /** Wordmark textures pre-scaled to 12 units tall at 1..6 screen pixels per unit (drawn 1:1, no resampling). */
   private static final net.minecraft.resources.Identifier[] WORDMARK = new net.minecraft.resources.Identifier[7];
   private static final int[] WORDMARK_W = {0, 98, 196, 295, 393, 491, 589};
   public static final float WORDMARK_H = 12.0F;

   static {
      for (int i = 1; i <= 6; i++) {
         WORDMARK[i] = net.minecraft.resources.Identifier.fromNamespaceAndPath("astralclient", "textures/gui/home/wordmark_" + i + ".png");
      }
   }

   /** Width in units of the wordmark drawn h units tall. */
   public static float wordmarkWidth(float h) {
      return h * 589.0F / 72.0F;
   }

   /** The white ASTRAL CLIENT wordmark, h units tall (12 is pixel exact), top-left at (x, y). */
   public static void wordmark(GuiGraphicsExtractor ctx, float x, float y, float h, int color) {
      int c = a(color);
      if (c >>> 24 < 4) {
         return;
      }

      int k = Math.max(1, Math.min(6, Math.round(UiFont.pixelScale() * h / WORDMARK_H)));
      int tw = WORDMARK_W[k];
      int th = 12 * k;
      var pose = ctx.pose();
      pose.pushMatrix();
      pose.translate(x, y);
      pose.scale(h / th, h / th);
      ctx.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, WORDMARK[k], 0, 0, 0.0F, 0.0F, tw, th, tw, th, tw, th, c);
      pose.popMatrix();
   }

   // ------------------------------------------------------------------ line icons
   // One consistent set: 16-unit grid, ~1.5 unit stroke, round joins. Drawn as geometry (crisp at any GUI / menu scale).
   public static final int I_SEARCH = 0;
   public static final int I_CLOSE = 1;
   public static final int I_BACK = 2;
   public static final int I_GEAR = 3;
   public static final int I_PLUS = 4;
   public static final int I_EDIT = 5;
   public static final int I_GRID = 6;
   public static final int I_STAR = 7;
   public static final int I_SPARK = 8;
   public static final int I_HUD = 9;
   public static final int I_SWORD = 10;
   public static final int I_EYE = 11;
   public static final int I_SLIDERS = 12;
   public static final int I_BOLT = 13;
   public static final int I_SERVER = 14;
   public static final int I_SHIRT = 15;
   public static final int I_CHECK = 16;
   public static final int I_STAR_FILL = 17;
   public static final int I_NEXT = 18;
   public static final int I_USER = 19;
   public static final int I_CHIP = 20;
   public static final int I_BUG = 21;
   public static final int DS_PRESS = 0xFF15171D;

   private static final float[] P_BACK = {10.0F, 3.5F, 5.5F, 8.0F, 10.0F, 12.5F};
   private static final float[] P_NEXT = {6.0F, 3.5F, 10.5F, 8.0F, 6.0F, 12.5F};
   private static final float[] P_CHECK = {3.5F, 8.5F, 6.5F, 11.5F, 12.5F, 4.5F};
   private static final float[] P_EDIT = {3.5F, 12.5F, 4.0F, 10.0F, 10.5F, 3.5F, 12.5F, 5.5F, 6.0F, 12.0F};
   private static final float[] P_BOLT = {9.5F, 2.5F, 4.0F, 9.0F, 8.0F, 9.0F, 6.5F, 13.5F, 12.0F, 7.0F, 8.0F, 7.0F};
   private static final float[] P_SHIRT = {
      5.5F, 3.0F, 3.0F, 4.5F, 1.8F, 7.6F, 4.5F, 8.4F, 4.5F, 13.0F, 11.5F, 13.0F, 11.5F, 8.4F, 14.2F, 7.6F, 13.0F, 4.5F, 10.5F, 3.0F, 9.4F, 4.3F, 8.0F, 4.8F, 6.6F, 4.3F
   };
   private static final float[] P_CHIP = {3.6F, 3.6F, 12.4F, 3.6F, 12.4F, 12.4F, 3.6F, 12.4F};
   private static final float[] P_HUD = {2.5F, 3.5F, 13.5F, 3.5F, 13.5F, 12.5F, 2.5F, 12.5F};
   private static final float[] P_SRV1 = {3.0F, 3.0F, 13.0F, 3.0F, 13.0F, 7.3F, 3.0F, 7.3F};
   private static final float[] P_SRV2 = {3.0F, 8.7F, 13.0F, 8.7F, 13.0F, 13.0F, 3.0F, 13.0F};
   private static final float[][] P_GRID = {
      {2.8F, 2.8F, 7.0F, 2.8F, 7.0F, 7.0F, 2.8F, 7.0F},
      {9.0F, 2.8F, 13.2F, 2.8F, 13.2F, 7.0F, 9.0F, 7.0F},
      {2.8F, 9.0F, 7.0F, 9.0F, 7.0F, 13.2F, 2.8F, 13.2F},
      {9.0F, 9.0F, 13.2F, 9.0F, 13.2F, 13.2F, 9.0F, 13.2F}
   };
   private static final float[] P_STAR = starPoints(5, 8.0F, 8.6F, 6.2F, 2.7F);
   private static final float[] P_SPARK = starPoints(4, 8.0F, 8.0F, 6.3F, 1.7F);
   private static ShapeRenderState iv;
   private static float ix;
   private static float iy;
   private static float ik;

   private static float[] starPoints(int n, float cx, float cy, float ro, float ri) {
      float[] p = new float[n * 4];
      for (int i = 0; i < n * 2; i++) {
         double a = Math.toRadians(-90.0 + 180.0 / n * i);
         float r = i % 2 == 0 ? ro : ri;
         p[i * 2] = cx + (float)Math.cos(a) * r;
         p[i * 2 + 1] = cy + (float)Math.sin(a) * r;
      }

      return p;
   }

   /** Draws line icon id with its top-left at (x, y), size x size GUI units. */
   public static void icon(GuiGraphicsExtractor ctx, int id, float x, float y, float size, int color) {
      int c = a(color);
      if (c >>> 24 == 0) {
         return;
      }

      ShapeRenderState v = new ShapeRenderState(ctx);
      iv = v;
      ix = x;
      iy = y;
      ik = size / 16.0F;
      float t = 1.5F;
      switch (id) {
         case I_SEARCH:
            arc(7.0F, 7.0F, 4.4F, 0.0F, 360.0F, t, c);
            seg(10.3F, 10.3F, 13.4F, 13.4F, t, c);
            break;
         case I_CLOSE:
            seg(4.2F, 4.2F, 11.8F, 11.8F, t, c);
            seg(11.8F, 4.2F, 4.2F, 11.8F, t, c);
            break;
         case I_BACK:
            poly(P_BACK, false, t, c);
            break;
         case I_NEXT:
            poly(P_NEXT, false, t, c);
            break;
         case I_GEAR:
            arc(8.0F, 8.0F, 4.1F, 0.0F, 360.0F, t, c);
            arc(8.0F, 8.0F, 1.6F, 0.0F, 360.0F, 1.3F, c);
            for (int i = 0; i < 8; i++) {
               // square-ended teeth fused to the ring
               double a = Math.toRadians(i * 45.0);
               float ca = (float)Math.cos(a);
               float sa = (float)Math.sin(a);
               segRaw(mx(8.0F + ca * 4.3F), my(8.0F + sa * 4.3F), mx(8.0F + ca * 6.5F), my(8.0F + sa * 6.5F), Math.max(0.85F, 2.3F * ik), c);
            }
            break;
         case I_PLUS:
            seg(8.0F, 3.5F, 8.0F, 12.5F, t, c);
            seg(3.5F, 8.0F, 12.5F, 8.0F, t, c);
            break;
         case I_EDIT:
            poly(P_EDIT, true, 1.3F, c);
            break;
         case I_GRID:
            for (float[] q : P_GRID) {
               poly(q, true, 1.3F, c);
            }
            break;
         case I_STAR:
            poly(P_STAR, true, 1.3F, c);
            break;
         case I_STAR_FILL:
            fan(8.0F, 8.6F, P_STAR, c);
            poly(P_STAR, true, 1.0F, c);
            break;
         case I_SPARK:
            poly(P_SPARK, true, 1.3F, c);
            break;
         case I_HUD:
            poly(P_HUD, true, t, c);
            seg(5.2F, 6.6F, 8.6F, 6.6F, t, c);
            seg(5.2F, 9.4F, 10.8F, 9.4F, t, c);
            break;
         case I_SWORD:
            // one sword: blade, cross-guard, grip
            seg(13.0F, 3.0F, 5.5F, 10.5F, t, c);
            seg(3.6F, 8.6F, 7.4F, 12.4F, t, c);
            seg(5.5F, 10.5F, 3.0F, 13.0F, t, c);
            break;
         case I_EYE:
            arc(8.0F, 12.0F, 7.0F, -145.0F, -35.0F, t, c);
            arc(8.0F, 4.0F, 7.0F, 35.0F, 145.0F, t, c);
            disc(8.0F, 8.0F, 1.9F, c);
            break;
         case I_SLIDERS:
            seg(2.8F, 4.5F, 13.2F, 4.5F, 1.3F, c);
            seg(2.8F, 8.0F, 13.2F, 8.0F, 1.3F, c);
            seg(2.8F, 11.5F, 13.2F, 11.5F, 1.3F, c);
            disc(10.2F, 4.5F, 1.9F, c);
            disc(5.6F, 8.0F, 1.9F, c);
            disc(9.0F, 11.5F, 1.9F, c);
            break;
         case I_BOLT:
            poly(P_BOLT, true, 1.3F, c);
            break;
         case I_SERVER:
            poly(P_SRV1, true, 1.3F, c);
            poly(P_SRV2, true, 1.3F, c);
            disc(5.4F, 5.15F, 0.9F, c);
            disc(5.4F, 10.85F, 0.9F, c);
            break;
         case I_SHIRT:
            poly(P_SHIRT, true, 1.3F, c);
            break;
         case I_CHECK:
            poly(P_CHECK, false, 1.8F, c);
            break;
         case I_USER:
            arc(8.0F, 5.6F, 2.9F, 0.0F, 360.0F, t, c);
            arc(8.0F, 15.2F, 5.6F, -160.0F, -20.0F, t, c);
            break;
         case I_CHIP:
            poly(P_CHIP, true, 1.3F, c);
            for (int i = 0; i < 3; i++) {
               float p = 5.5F + i * 2.5F;
               seg(p, 1.8F, p, 3.6F, 1.1F, c);
               seg(p, 12.4F, p, 14.2F, 1.1F, c);
               seg(1.8F, p, 3.6F, p, 1.1F, c);
               seg(12.4F, p, 14.2F, p, 1.1F, c);
            }
            disc(8.0F, 8.0F, 1.6F, c);
            break;
         case I_BUG:
            arc(8.0F, 9.6F, 3.5F, 0.0F, 360.0F, 1.3F, c);
            arc(8.0F, 5.6F, 2.0F, 180.0F, 360.0F, 1.3F, c);
            seg(8.0F, 6.6F, 8.0F, 13.0F, 1.1F, c);
            seg(4.6F, 8.2F, 2.6F, 7.0F, 1.2F, c);
            seg(11.4F, 8.2F, 13.4F, 7.0F, 1.2F, c);
            seg(4.5F, 10.4F, 2.3F, 10.4F, 1.2F, c);
            seg(11.5F, 10.4F, 13.7F, 10.4F, 1.2F, c);
            seg(4.9F, 12.4F, 3.0F, 13.8F, 1.2F, c);
            seg(11.1F, 12.4F, 13.0F, 13.8F, 1.2F, c);
            break;
         default:
            break;
      }

      iv = null;
      v.submit(ctx);
   }

   private static float mx(float x) {
      return ix + x * ik;
   }

   private static float my(float y) {
      return iy + y * ik;
   }

   /** Segment of stroke t (icon units) with round caps. */
   private static void seg(float x1, float y1, float x2, float y2, float t, int c) {
      segRaw(mx(x1), my(y1), mx(x2), my(y2), Math.max(0.85F, t * ik), c);
      joint(x1, y1, t, c);
      joint(x2, y2, t, c);
   }

   private static void segRaw(float x1, float y1, float x2, float y2, float t, int c) {
      float dx = x2 - x1;
      float dy = y2 - y1;
      float len = (float)Math.sqrt(dx * dx + dy * dy);
      if (len < 1.0E-4F) {
         return;
      }

      float h = t / 2.0F;
      float nx = -dy / len * h;
      float ny = dx / len * h;
      quad4(iv, x1 + nx, y1 + ny, x2 + nx, y2 + ny, x2 - nx, y2 - ny, x1 - nx, y1 - ny, c);
   }

   private static void joint(float x, float y, float t, int c) {
      float r = Math.max(0.85F, t * ik) / 2.0F;
      discRaw(mx(x), my(y), r, 6, c);
   }

   private static void poly(float[] p, boolean closed, float t, int c) {
      int n = p.length / 2;
      float tt = Math.max(0.85F, t * ik);
      for (int i = 0; i < n - 1; i++) {
         segRaw(mx(p[i * 2]), my(p[i * 2 + 1]), mx(p[i * 2 + 2]), my(p[i * 2 + 3]), tt, c);
      }

      if (closed && n > 2) {
         segRaw(mx(p[n * 2 - 2]), my(p[n * 2 - 1]), mx(p[0]), my(p[1]), tt, c);
      }

      for (int i = 0; i < n; i++) {
         discRaw(mx(p[i * 2]), my(p[i * 2 + 1]), tt / 2.0F, 6, c);
      }
   }

   private static void arc(float cx, float cy, float r, float a0, float a1, float t, int c) {
      float tt = Math.max(0.85F, t * ik);
      float R = r * ik;
      float X = mx(cx);
      float Y = my(cy);
      int seg = Math.max(8, (int)(Math.abs(a1 - a0) / 360.0F * Math.max(16.0F, R * 4.0F)));
      float r1 = R - tt / 2.0F;
      float r2 = R + tt / 2.0F;
      for (int i = 0; i < seg; i++) {
         double t0 = Math.toRadians(a0 + (a1 - a0) * i / seg);
         double t1 = Math.toRadians(a0 + (a1 - a0) * (i + 1) / seg);
         float c0 = (float)Math.cos(t0);
         float s0 = (float)Math.sin(t0);
         float c1 = (float)Math.cos(t1);
         float s1 = (float)Math.sin(t1);
         quad4(iv, X + c0 * r1, Y + s0 * r1, X + c0 * r2, Y + s0 * r2, X + c1 * r2, Y + s1 * r2, X + c1 * r1, Y + s1 * r1, c);
      }

      if (Math.abs(a1 - a0) < 359.0F) {
         double e0 = Math.toRadians(a0);
         double e1 = Math.toRadians(a1);
         discRaw(X + (float)Math.cos(e0) * R, Y + (float)Math.sin(e0) * R, tt / 2.0F, 6, c);
         discRaw(X + (float)Math.cos(e1) * R, Y + (float)Math.sin(e1) * R, tt / 2.0F, 6, c);
      }
   }

   private static void disc(float cx, float cy, float r, int c) {
      discRaw(mx(cx), my(cy), Math.max(0.6F, r * ik), 10, c);
   }

   private static void discRaw(float cx, float cy, float r, int seg, int c) {
      for (int i = 0; i < seg; i++) {
         double t0 = Math.PI * 2.0 * i / seg;
         double t1 = Math.PI * 2.0 * (i + 1) / seg;
         tri(iv, null, cx, cy, c, cx + (float)Math.cos(t0) * r, cy + (float)Math.sin(t0) * r, c, cx + (float)Math.cos(t1) * r, cy + (float)Math.sin(t1) * r, c);
      }
   }

   /** Filled star-shaped polygon, fanned from (cx, cy). */
   private static void fan(float cx, float cy, float[] p, int c) {
      int n = p.length / 2;
      float X = mx(cx);
      float Y = my(cy);
      for (int i = 0; i < n; i++) {
         int j = (i + 1) % n;
         tri(iv, null, X, Y, c, mx(p[i * 2]), my(p[i * 2 + 1]), c, mx(p[j * 2]), my(p[j * 2 + 1]), c);
      }
   }

   /** Quad a-b-c-d in either winding (the GUI pipeline culls one of them). */
   private static void quad4(ShapeRenderState v, float ax, float ay, float bx, float by, float cx, float cy, float dx, float dy, int c) {
      float cross = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax);
      if (cross > 0.0F) {
         v.vertex(ax, ay, c);
         v.vertex(dx, dy, c);
         v.vertex(cx, cy, c);
         v.vertex(bx, by, c);
      } else {
         v.vertex(ax, ay, c);
         v.vertex(bx, by, c);
         v.vertex(cx, cy, c);
         v.vertex(dx, dy, c);
      }
   }

   /** Letter-spaced label (uppercase micro-labels, wordmark), split into glyphs once instead of every frame. */
   public static final class Spaced {
      private final String[] chars;
      private final int[] offsets;
      public final String source;
      public final int width;

      public Spaced(Font tr, String s, int spacing) {
         this.source = s == null ? "" : s;
         int n = this.source.length();
         this.chars = new String[n];
         this.offsets = new int[n];
         int x = 0;
         for (int i = 0; i < n; i++) {
            this.chars[i] = String.valueOf(this.source.charAt(i));
            this.offsets[i] = x;
            x += tr.width(this.chars[i]) + spacing;
         }

         this.width = Math.max(0, x - spacing);
      }

      public int draw(GuiGraphicsExtractor ctx, Font tr, int x, int y, int color) {
         int c = a(color);
         if (c >>> 24 >= 6) {
            for (int i = 0; i < this.chars.length; i++) {
               ctx.text(tr, this.chars[i], x + this.offsets[i], y, c, false);
            }
         }

         return x + this.width;
      }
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
