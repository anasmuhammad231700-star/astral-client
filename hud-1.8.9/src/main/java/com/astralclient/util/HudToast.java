package com.astralclient.util;

import com.astralclient.gui.GuiGraphics;
import com.astralclient.gui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;

/**
 * Small in-game toast drawn on the HUD (top centre): icon dot, title and one line of text. Used by Hypixel safe and
 * the benchmark. Astral's own toast, so "No Toasts" never hides it. Thread-safe show(). (1.8.9: gui/ stand-ins.)
 */
public final class HudToast {
   public enum Kind { INFO, SHIELD, WARN }

   private static final long SHOW_MS = 4200L;
   private static final long FADE_MS = 220L;
   private static volatile String title = "";
   private static volatile String body = "";
   private static volatile Kind kind = Kind.INFO;
   private static volatile long shownAt;

   private HudToast() {
   }

   public static void show(Kind k, String t, String b) {
      kind = k;
      title = t == null ? "" : t;
      body = b == null ? "" : b;
      shownAt = System.currentTimeMillis();
   }

   public static boolean active() {
      long age = System.currentTimeMillis() - shownAt;
      return !title.isEmpty() && age >= 0L && age < SHOW_MS;
   }

   public static void render(MinecraftClient mc) {
      long age = System.currentTimeMillis() - shownAt;
      if (title.isEmpty() || age < 0L || age >= SHOW_MS) {
         return;
      }
      TextRenderer font = mc.textRenderer;
      GuiGraphics ctx = GuiGraphics.INSTANCE;
      String t = title;
      String b = body;
      float in = Math.min(1.0F, age / (float)FADE_MS);
      float out = Math.min(1.0F, (SHOW_MS - age) / (float)FADE_MS);
      float a = com.astralclient.gui.Anim.easeOutCubic(Math.min(in, out));
      float old = Ui.alpha;
      Ui.alpha = a;
      int w = Math.max(font.getStringWidth(t), font.getStringWidth(b)) + 40;
      int h = 32;
      int x1 = Res.width / 2 - w / 2;
      float y1 = 8.0F - (1.0F - a) * 8.0F;
      int accent = kind == Kind.WARN ? Ui.DS_WARNING : (kind == Kind.SHIELD ? Ui.DS_SUCCESS : Ui.accent());
      Ui.rrect(ctx, x1 - 1, y1 + 1.0F, x1 + w + 1, y1 + h + 3.0F, Ui.R_PANEL + 1.0F, 0x30000000);
      Ui.rrect(ctx, x1, y1, x1 + w, y1 + h, Ui.R_PANEL, 0xF2121318);
      Ui.rborder(ctx, x1, y1, x1 + w, y1 + h, Ui.R_PANEL, 1.0F, Ui.DS_BORDER_STRONG);
      Ui.rrect(ctx, x1 + 9, y1 + 9, x1 + 23, y1 + 23, 7.0F, Ui.withAlpha(accent, 0.22F));
      Ui.circle(ctx, x1 + 16, y1 + 16, 3.0F, accent);
      Gfx.text(font, t, x1 + 30, Math.round(y1) + 6, Ui.a(Ui.DS_TEXT), false);
      Gfx.text(font, b, x1 + 30, Math.round(y1) + 18, Ui.a(Ui.DS_MUTED), false);
      Ui.alpha = old;
   }
}
