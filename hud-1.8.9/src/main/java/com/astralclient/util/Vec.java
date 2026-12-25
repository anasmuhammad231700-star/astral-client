package com.astralclient.util;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;

/**
 * v1.1 home redesign: float-precision vector shapes for 1.8.9 (rounded rects, rings, soft shadows, glass panels and
 * the line-icon set), ported from the 1.21.11 Ui geometry so the three versions draw the same shapes.
 * Every call flushes the Gfx quad batch first, so draw order is kept. Alpha follows Gfx.alpha.
 */
public final class Vec {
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

   private Vec() {
   }

   /** Applies the global fade (Gfx.alpha) to a colour. */
   public static int a(int c) {
      float al = Gfx.alpha;
      if (al >= 0.999F) {
         return c;
      }
      int x = Math.round((c >>> 24) * Math.max(0.0F, al));
      return x << 24 | c & 0xFFFFFF;
   }

   public static final int GLASS = 0x99151720;
   public static final int GLASS_HOVER = 0xB31C1F29;
   public static final int GLASS_EDGE = 0x1CFFFFFF;
   public static final float R_GLASS = 10.0F;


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

   public static void rrect(float x1, float y1, float x2, float y2, float r, int color) {
      rrect(x1, y1, x2, y2, r, color, color);
   }

   public static void rrect(float x1, float y1, float x2, float y2, float r, int top, int bottom) {
      if (!(x2 <= x1) && !(y2 <= y1)) {
         top = a(top);
         bottom = a(bottom);
         if (top >>> 24 != 0 || bottom >>> 24 != 0) {
            r = Math.max(0.0F, Math.min(r, Math.min((x2 - x1) / 2.0F, (y2 - y1) / 2.0F)));
            ShapeRenderState v = new ShapeRenderState();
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

            v.submit();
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

   public static void rborder(float x1, float y1, float x2, float y2, float r, float t, int color) {
      color = a(color);
      if (color >>> 24 != 0 && !(x2 - x1 < 2.0F * t) && !(y2 - y1 < 2.0F * t)) {
         ShapeRenderState v = new ShapeRenderState();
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
         v.submit();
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

   public static void circle(float cx, float cy, float r, int color) {
      ring(cx, cy, 0.0F, r, 0.0F, 360.0F, color);
   }

   public static void ring(float cx, float cy, float r1, float r2, float a0, float a1, int color) {
      ring(cx, cy, r1, r2, a0, a1, color, color);
   }

   public static void ring(float cx, float cy, float r1, float r2, float a0, float a1, int inner, int outer) {
      inner = a(inner);
      outer = a(outer);
      if (inner >>> 24 != 0 || outer >>> 24 != 0) {
         ShapeRenderState v = new ShapeRenderState();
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

         v.submit();
      }
   }

   public static void softShadow(float x1, float y1, float x2, float y2, float r, float spread, float dy, int color) {
      int layers = 6;
      for (int i = layers; i >= 1; i--) {
         float g = spread * i / layers;
         rrect(x1 - g, y1 - g + dy, x2 + g, y2 + g + dy, r + g, withAlpha(color, 1.0F / (layers + 1)));
      }
   }

   public static void glass(float x1, float y1, float x2, float y2, float r, float hover, int edgeHover) {
      rrect(x1, y1, x2, y2, r, lerp(GLASS, GLASS_HOVER, hover));
      rrect(x1, y1, x2, y1 + Math.min(40.0F, (y2 - y1) * 0.5F), r, 0x0CFFFFFF, 0x00FFFFFF);
      rborder(x1, y1, x2, y2, r, 1.0F, lerp(GLASS_EDGE, edgeHover, hover));
   }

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

   public static void icon(int id, float x, float y, float size, int color) {
      int c = a(color);
      if (c >>> 24 == 0) {
         return;
      }

      ShapeRenderState v = new ShapeRenderState();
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
      v.submit();
   }

   private static float mx(float x) {
      return ix + x * ik;
   }

   private static float my(float y) {
      return iy + y * ik;
   }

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

   private static void fan(float cx, float cy, float[] p, int c) {
      int n = p.length / 2;
      float X = mx(cx);
      float Y = my(cy);
      for (int i = 0; i < n; i++) {
         int j = (i + 1) % n;
         tri(iv, null, X, Y, c, mx(p[i * 2]), my(p[i * 2 + 1]), c, mx(p[j * 2]), my(p[j * 2 + 1]), c);
      }
   }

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

   /** Collects coloured quads (triangles as degenerate quads) and draws them in one immediate-mode call. */
   private static final class ShapeRenderState {
      private float[] xy = new float[64];
      private int[] col = new int[32];
      private int n;

      void vertex(float x, float y, int color) {
         if (this.n == this.col.length) {
            this.col = java.util.Arrays.copyOf(this.col, this.n * 2);
            this.xy = java.util.Arrays.copyOf(this.xy, this.n * 4);
         }
         this.xy[this.n * 2] = x;
         this.xy[this.n * 2 + 1] = y;
         this.col[this.n] = color;
         this.n++;
      }

      void submit() {
         int quads = this.n / 4 * 4;
         if (quads < 4) {
            return;
         }
         Gfx.flush();
         Tessellator t = Tessellator.getInstance();
         BufferBuilder b = t.getBuffer();
         GlStateManager.disableTexture();
         GlStateManager.enableBlend();
         GlStateManager.disableAlphaTest();
         GlStateManager.disableCull();
         GlStateManager.blendFuncSeparate(770, 771, 1, 0);
         GlStateManager.shadeModel(7425);
         b.begin(7, VertexFormats.POSITION_COLOR);
         for (int i = 0; i < quads; i++) {
            int c = this.col[i];
            b.vertex(this.xy[i * 2], this.xy[i * 2 + 1], 0.0).color(c >> 16 & 0xFF, c >> 8 & 0xFF, c & 0xFF, c >>> 24).next();
         }
         t.draw();
         GlStateManager.shadeModel(7424);
         GlStateManager.enableCull();
         GlStateManager.enableAlphaTest();
         GlStateManager.enableTexture();
         GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
      }
   }
}
