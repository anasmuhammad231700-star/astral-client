package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

public class PlaytimeModule extends TextHudModule {
   public static long sessionStart = System.currentTimeMillis();

   public PlaytimeModule() {
      super("playtime", Category.HUD, false, 2, 0, 0, 28);
      this.updateInterval = 1000;
   }

   @Override
   protected String compute(Minecraft mc) {
      long s = (System.currentTimeMillis() - sessionStart) / 1000L;
      long h = s / 3600L;
      long m = s / 60L % 60L;
      long sec = s % 60L;
      String t = h > 0L ? h + "h " + pad(m) + "m " + pad(sec) + "s" : m + "m " + pad(sec) + "s";
      return I18n.get("astralclient.hud.playtime", new Object[0]) + ": " + t;
   }

   private static String pad(long v) {
      return v < 10L ? "0" + v : String.valueOf(v);
   }
}
