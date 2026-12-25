package com.astralclient.util;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Small feedback toast drawn by Astral screens (menu, HUD editor, bug report).
 * Not a vanilla toast, so "No Toasts" never swallows it. Thread-safe: background
 * tasks (bug report, share codes) may post from any thread.
 */
public final class Notice {
   private static final long SHOW_MS = 2600L;
   private static final long FADE_MS = 180L;
   private static volatile String text = "";
   private static volatile boolean ok = true;
   private static volatile long shownAt;

   private Notice() {
   }

   public static void show(String message, boolean success) {
      text = message == null ? "" : message;
      ok = success;
      shownAt = System.currentTimeMillis();
   }

   public static boolean active() {
      return !text.isEmpty() && System.currentTimeMillis() - shownAt < SHOW_MS;
   }

   /** Draws the toast centred on cx with its top at y. No allocations. */
   public static void render(GuiGraphicsExtractor ctx, Font font, int cx, int y) {
      String t = text;
      if (t.isEmpty()) {
         return;
      }

      long age = System.currentTimeMillis() - shownAt;
      if (age >= SHOW_MS || age < 0L) {
         return;
      }

      float in = Math.min(1.0F, age / (float)FADE_MS);
      float out = Math.min(1.0F, (SHOW_MS - age) / (float)FADE_MS);
      float a = Anim.easeOutCubic(Math.min(in, out));
      float oldAlpha = Ui.alpha;
      Ui.alpha = oldAlpha * a;
      int tw = font.width(t);
      int w = tw + 26;
      int h = 18;
      float yy = y - (1.0F - a) * 6.0F;
      int x1 = cx - w / 2;
      int accent = ok ? Ui.DS_SUCCESS : Ui.DS_DANGER;
      Ui.rrect(ctx, x1 - 1, yy + 1.0F, x1 + w + 1, yy + h + 3.0F, Ui.R_PANEL + 1.0F, 0x30000000);
      Ui.rrect(ctx, x1, yy, x1 + w, yy + h, Ui.R_PANEL, 0xF5181A21);
      Ui.rborder(ctx, x1, yy, x1 + w, yy + h, Ui.R_PANEL, 1.0F, Ui.DS_BORDER_STRONG);
      Ui.circle(ctx, x1 + 10, yy + h / 2.0F, 2.5F, accent);
      Ui.text(ctx, font, t, x1 + 17, Math.round(yy) + 6, Ui.DS_TEXT, false);
      Ui.alpha = oldAlpha;
   }
}
