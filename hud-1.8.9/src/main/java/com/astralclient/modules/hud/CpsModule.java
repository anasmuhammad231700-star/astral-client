package com.astralclient.modules.hud;

import com.astralclient.hud.CpsCounter;
import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ModeSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.resource.language.I18n;

/** CPS counter: left / right clicks in the last second from per-click timestamps (CpsCounter), refreshed every 50 ms. */
public class CpsModule extends TextHudModule {
   private final BoolSetting showRight = this.add(new BoolSetting("showRight", true));
   private final ModeSetting cpsFormat = this.add(new ModeSetting("cpsFormat", 0, "cpsCombined", "cpsLabeled"));
   private final BoolSetting showPeak = this.add(new BoolSetting("showPeak", false));
   private int lastL = -1;
   private int lastR = -1;
   private int lastKey = -1;

   public CpsModule() {
      super("cps", Category.HUD, true, 0, 0, 0, 34);
      this.updateInterval = 50;
   }

   @Override
   protected String compute(MinecraftClient mc) {
      int l = CpsCounter.left();
      int r = CpsCounter.right();
      int key = (this.showRight.get() ? 1 : 0) | this.cpsFormat.index() << 1 | (this.showPeak.get() ? 4 : 0);
      if (l == this.lastL && r == this.lastR && key == this.lastKey && !this.text.isEmpty() && !this.showPeak.get()) {
         return this.text;
      }

      this.lastL = l;
      this.lastR = r;
      this.lastKey = key;
      StringBuilder b = new StringBuilder(24);
      if (this.cpsFormat.is("cpsLabeled")) {
         b.append(I18n.translate("astralclient.cps.left", new Object[0])).append(' ').append(l);
         if (this.showRight.get()) {
            b.append("  ").append(I18n.translate("astralclient.cps.right", new Object[0])).append(' ').append(r);
         }
      } else {
         b.append(l);
         if (this.showRight.get()) {
            b.append(" | ").append(r);
         }
         b.append(" CPS");
      }

      if (this.showPeak.get()) {
         b.append("  \u2191").append(CpsCounter.peakLeft());
      }

      return b.toString();
   }
}
