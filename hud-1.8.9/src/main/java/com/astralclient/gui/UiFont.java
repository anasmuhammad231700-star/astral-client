package com.astralclient.gui;

import com.astralclient.module.Modules;
import com.astralclient.util.AstralFont;

/** 1.8.9 counterpart of the 1.21.11 util/UiFont API used by the shared menu code (backed by util/AstralFont). */
public final class UiFont {
   private static int px = 2;

   private UiFont() {
   }

   public static boolean enabled() {
      return Modules.CLIENT.smoothFont.get();
   }

   public static void setPixelScale(float pixelsPerUnit) {
      px = Math.max(1, Math.min(6, Math.round(pixelsPerUnit)));
      AstralFont.setPixelScale(pixelsPerUnit);
   }

   public static int pixelScale() {
      return px;
   }

   public static Component semi(String s) {
      return Component.literal(enabled() ? "\u00a7l" + s : s);
   }

   public static Component semi(Component s) {
      return semi(s.getString());
   }
}
