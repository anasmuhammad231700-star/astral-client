package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import net.minecraft.client.Minecraft;

public class FpsModule extends TextHudModule {
   private int last = -1;

   public FpsModule() {
      super("fps", Category.HUD, true, 0, 0, 0, 20);
      this.updateInterval = 250;
   }

   @Override
   protected String compute(Minecraft mc) {
      int f = mc.getFps();
      if (f == this.last && !this.text.isEmpty()) {
         return this.text;
      } else {
         this.last = f;
         return f + " FPS";
      }
   }
}
