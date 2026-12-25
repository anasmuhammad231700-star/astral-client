package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import com.astralclient.modules.visual.TimeChangerModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

public class DayCounterModule extends TextHudModule {
   private long lastDay = -1L;

   public DayCounterModule() {
      super("daycounter", Category.HUD, false, 2, 0, 0, 42);
      this.updateInterval = 1000;
   }

   @Override
   protected String compute(Minecraft mc) {
      if (mc.level == null) {
         return this.text;
      } else {
         TimeChangerModule.bypass = true;
         long day = mc.level.getOverworldClockTime() / 24000L;
         TimeChangerModule.bypass = false;
         if (day == this.lastDay && !this.text.isEmpty()) {
            return this.text;
         } else {
            this.lastDay = day;
            return I18n.get("astralclient.hud.day", new Object[0]) + " " + day;
         }
      }
   }
}
