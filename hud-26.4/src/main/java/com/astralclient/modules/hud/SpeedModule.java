package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import com.astralclient.setting.BoolSetting;
import java.util.Locale;
import net.minecraft.client.Minecraft;

public class SpeedModule extends TextHudModule {
   private final BoolSetting vertical = this.add(new BoolSetting("vertical", false));
   private final double[] samples = new double[5];
   private int idx;

   public SpeedModule() {
      super("speed", Category.HUD, false, 0, 2, 0, 28);
      this.updateInterval = 250;
   }

   @Override
   public void onTick(Minecraft mc) {
      if (mc.player != null) {
         double dx = mc.player.getX() - mc.player.xo;
         double dz = mc.player.getZ() - mc.player.zo;
         double dy = this.vertical.get() ? mc.player.getY() - mc.player.yo : 0.0;
         this.samples[this.idx] = Math.sqrt(dx * dx + dy * dy + dz * dz) * 20.0;
         this.idx = (this.idx + 1) % this.samples.length;
      }
   }

   @Override
   protected String compute(Minecraft mc) {
      double s = 0.0;

      for (double v : this.samples) {
         s += v;
      }

      return String.format(Locale.ROOT, "%.2f b/s", s / this.samples.length);
   }
}
