package com.astralclient.util;

import com.astralclient.config.ClientSettings;
import com.astralclient.render.ShapeRenderState;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * v1.6.4 Astral loading screen (replaces the red/white Mojang Studios logo while resources load).
 * Drawn only with plain coloured geometry: no texture and no font, because both may still be loading when it shows.
 * The progress bar is the game's own reload progress (what vanilla shows), never a fake timer.
 */
public final class AstralSplash {
   public static final int BG = 0xFF0B0C11;
   /** set by AstralConfig.load(); before that the saved file is read directly (the first splash comes before our init) */
   public static volatile boolean configLoaded;
   private static Boolean fileSaysOn;

   private static final String[] A = {"01110", "10001", "10001", "11111", "10001", "10001", "10001"};
   private static final String[] S = {"01111", "10000", "10000", "01110", "00001", "00001", "11110"};
   private static final String[] T = {"11111", "00100", "00100", "00100", "00100", "00100", "00100"};
   private static final String[] R = {"11110", "10001", "10001", "11110", "10100", "10010", "10001"};
   private static final String[] L = {"10000", "10000", "10000", "10000", "10000", "10000", "11111"};
   private static final String[] C = {"01110", "10001", "10000", "10000", "10000", "10001", "01110"};
   private static final String[] I = {"111", "010", "010", "010", "010", "010", "111"};
   private static final String[] E = {"11111", "10000", "10000", "11110", "10000", "10000", "11111"};
   private static final String[] N = {"10001", "11001", "10101", "10011", "10001", "10001", "10001"};

   private AstralSplash() {
   }

   public static boolean enabled() {
      if (configLoaded) {
         return ClientSettings.astralLoadingScreen.get();
      }
      if (fileSaysOn == null) {
         boolean on = true;
         try {
            java.nio.file.Path f = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("astral-client.json");
            if (java.nio.file.Files.exists(f)) {
               String s = new String(java.nio.file.Files.readAllBytes(f), java.nio.charset.StandardCharsets.UTF_8);
               on = !java.util.regex.Pattern.compile("\"astralLoadingScreen\"\\s*:\\s*false").matcher(s).find();
            }
         } catch (Throwable ignored) {
         }
         fileSaysOn = on;
      }
      return fileSaysOn;
   }

   private static String[] glyph(char ch) {
      switch (ch) {
         case 'A': return A;
         case 'S': return S;
         case 'T': return T;
         case 'R': return R;
         case 'L': return L;
         case 'C': return C;
         case 'I': return I;
         case 'E': return E;
         case 'N': return N;
         default: return null;
      }
   }

   /** Width of word in pixel-font cells (1 cell gap between letters, 3 for a space). */
   public static int wordCells(String word) {
      int w = 0;
      for (int i = 0; i < word.length(); i++) {
         String[] g = glyph(word.charAt(i));
         w += g == null ? 3 : g[0].length();
         if (i < word.length() - 1) {
            w += 1;
         }
      }
      return w;
   }

   public static void word(GuiGraphicsExtractor g, String word, int x, int y, int cell, int color) {
      int cx = x;
      for (int i = 0; i < word.length(); i++) {
         String[] gl = glyph(word.charAt(i));
         if (gl == null) {
            cx += 4 * cell;
            continue;
         }
         for (int r = 0; r < gl.length; r++) {
            for (int c = 0; c < gl[r].length(); c++) {
               if (gl[r].charAt(c) == '1') {
                  g.fill(cx + c * cell, y + r * cell, cx + (c + 1) * cell, y + (r + 1) * cell, color);
               }
            }
         }
         cx += (gl[0].length() + 1) * cell;
      }
   }

   /** Four-point Astral star centred on (cx, cy), outer radius r. */
   public static void star(GuiGraphicsExtractor g, float cx, float cy, float r, int color) {
      float in = r * 0.28F;
      ShapeRenderState v = new ShapeRenderState(g);
      // each point is a convex kite: centre, inner corner, tip, inner corner
      float[][] k = {
         {cx - in, cy - in, cx, cy - r, cx + in, cy - in},
         {cx + in, cy - in, cx + r, cy, cx + in, cy + in},
         {cx + in, cy + in, cx, cy + r, cx - in, cy + in},
         {cx - in, cy + in, cx - r, cy, cx - in, cy - in}};
      for (float[] q : k) {
         v.vertex(cx, cy, color);
         // same winding as GuiGraphics.fill (counter-clockwise on screen), otherwise the quads are culled
         v.vertex(q[4], q[5], color);
         v.vertex(q[2], q[3], color);
         v.vertex(q[0], q[1], color);
      }
      v.submit(g);
   }

   /** Logo block (star + ASTRAL + CLIENT) centred on cx, top at y; alpha 0..1. Returns the bottom y. */
   public static int logo(GuiGraphicsExtractor g, int cx, int y, int cell, float alpha) {
      int white = Ui.withAlpha(0xFFECEDF1, alpha);
      int accent = Ui.withAlpha(0xFF7C8CFF, alpha);
      float r = cell * 6.0F;
      star(g, cx, y + r, r, accent);
      int ty = (int)(y + r * 2 + cell * 4);
      int w = wordCells("ASTRAL") * cell;
      word(g, "ASTRAL", cx - w / 2, ty, cell, white);
      int small = Math.max(1, cell / 2);
      int ty2 = ty + 7 * cell + cell * 2;
      int w2 = wordCells("CLIENT") * small + 5 * small * 2;
      // letter-spaced CLIENT under ASTRAL, muted accent
      int x2 = cx - w2 / 2;
      String cl = "CLIENT";
      for (int i = 0; i < cl.length(); i++) {
         String s = String.valueOf(cl.charAt(i));
         word(g, s, x2, ty2, small, Ui.withAlpha(0xFF9A9FAD, alpha));
         x2 += (wordCells(s) + 3) * small;
      }
      return ty2 + 7 * small;
   }

   /** Rounded progress bar: track + accent fill (progress 0..1). */
   public static void bar(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, float progress, float alpha) {
      float p = Math.max(0.0F, Math.min(1.0F, progress));
      float r = (y2 - y1) / 2.0F;
      Ui.rrect(g, x1, y1, x2, y2, r, Ui.withAlpha(0xFF2A2E39, alpha));
      float fx = x1 + (x2 - x1) * p;
      if (fx - x1 >= 2.0F) {
         Ui.rrect(g, x1, y1, fx, y2, r, Ui.withAlpha(0xFF7C8CFF, alpha));
      }
   }

   /** Whole splash layout for a w x h GUI: logo centred a little above the middle, bar under it. */
   public static void drawCentered(GuiGraphicsExtractor g, int w, int h, float progress, float alpha) {
      int cell = Math.max(2, Math.min(w, h) / 90);
      int logoH = (int)(cell * 12 + cell * 4 + 7 * cell + cell * 2 + 7 * Math.max(1, cell / 2));
      int top = h / 2 - logoH / 2 - cell * 4;
      int bottom = logo(g, w / 2, top, cell, alpha);
      int bw = Math.min(w * 2 / 5, cell * 70);
      int by = bottom + cell * 6;
      bar(g, w / 2 - bw / 2, by, w / 2 + bw / 2, by + Math.max(3, cell), progress, alpha);
   }
}
