package com.astralclient.modules.hud;

import com.astralclient.hud.CpsCounter;
import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import com.astralclient.setting.BoolSetting;
import net.minecraft.client.Minecraft;

public class CpsModule extends TextHudModule {
   private final BoolSetting showRight = this.add(new BoolSetting("showRight", true));
   private int lastL = -1;
   private int lastR = -1;

   public CpsModule() {
      super("cps", Category.HUD, true, 0, 0, 0, 34);
      this.updateInterval = 100;
   }

   @Override
   protected String compute(Minecraft mc) {
      int l = CpsCounter.left();
      int r = CpsCounter.right();
      if (l == this.lastL && r == this.lastR && !this.text.isEmpty()) {
         return this.text;
      } else {
         this.lastL = l;
         this.lastR = r;
         return this.showRight.get() ? l + " | " + r + " CPS" : l + " CPS";
      }
   }
}
