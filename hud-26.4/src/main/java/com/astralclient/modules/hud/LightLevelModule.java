package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import com.astralclient.setting.BoolSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;

/** Block light at your feet (red at 0 = hostile mobs can spawn), optionally sky light too. */
public class LightLevelModule extends TextHudModule {
   public final BoolSetting showSky = this.add(new BoolSetting("showSky", false));
   private int level = 15;

   public LightLevelModule() {
      super("lightlevel", Category.HUD, false, 0, 0, 2, 190);
      this.updateInterval = 250;
   }

   @Override
   protected String compute(Minecraft mc) {
      if (mc.player == null || mc.level == null) {
         return "";
      }
      BlockPos p = mc.player.blockPosition();
      this.level = mc.level.getBrightness(LightLayer.BLOCK, p);
      String s = I18n.get("astralclient.hud.light") + ": " + this.level;
      if (this.showSky.get()) {
         s = s + " (" + I18n.get("astralclient.hud.sky") + " " + mc.level.getBrightness(LightLayer.SKY, p) + ")";
      }
      return s;
   }

   @Override
   protected int textColor() {
      return this.level == 0 ? 0xFFFF5555 : this.level < 8 ? 0xFFFFDD55 : super.textColor();
   }
}
