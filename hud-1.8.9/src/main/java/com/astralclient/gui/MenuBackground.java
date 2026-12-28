package com.astralclient.gui;

/** Placeholder; replaced by the v1.5 title-screen background renderer. */
public final class MenuBackground {
   private MenuBackground() {
   }

   public static void render(GuiGraphics ctx, int w, int h, float delta, int mx, int my) {
      ctx.fillGradient(0, 0, w, h, 0xFF0D0E13, 0xFF08090C);
   }
}
