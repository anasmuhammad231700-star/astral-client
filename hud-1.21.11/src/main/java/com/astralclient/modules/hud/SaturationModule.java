package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.food.FoodData;

public class SaturationModule extends TextHudModule {
   public SaturationModule() {
      super("saturation", Category.HUD, false, 2, 0, 0, 56);
      this.updateInterval = 250;
   }

   @Override
   protected String compute(Minecraft mc) {
      if (mc.player == null) {
         return this.text;
      } else {
         FoodData h = mc.player.getFoodData();
         return I18n.get("astralclient.hud.food", new Object[0])
            + ": "
            + h.getFoodLevel()
            + "  "
            + I18n.get("astralclient.hud.saturation", new Object[0])
            + ": "
            + String.format(Locale.ROOT, "%.1f", h.getSaturationLevel());
      }
   }
}
