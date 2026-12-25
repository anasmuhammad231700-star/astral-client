package com.astralclient.modules.pvp;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

/** Pulsing red screen-edge vignette when health drops under the threshold (in hearts). */
public class LowHealthWarningModule extends Module {
   public final NumberSetting hearts = this.add(new NumberSetting("hearts", 4.0, 1.0, 10.0, 0.5));
   public final NumberSetting opacity = this.add(new NumberSetting("opacity", 0.6, 0.1, 1.0, 0.05));
   public final ColorSetting tint = this.add(new ColorSetting("color", 0xFFE01B24));

   public LowHealthWarningModule() {
      super("lowhealth", Category.PVP, false);
   }

   public void render(GuiGraphicsExtractor g, Minecraft mc) {
      if (!this.isEnabled() || mc.player == null || mc.player.isCreative() || mc.player.isSpectator()) {
         return;
      }
      float hp = mc.player.getHealth() + mc.player.getAbsorptionAmount();
      float limit = this.hearts.getF() * 2.0F;
      if (hp > limit || mc.player.isDeadOrDying()) {
         return;
      }
      float severity = 1.0F - Math.clamp(hp / limit, 0.0F, 1.0F) * 0.6F;
      float pulse = 0.65F + 0.35F * Mth.sin((System.currentTimeMillis() % 100000L) / 1000.0F * (3.0F + severity * 4.0F));
      int a = (int)(255 * this.opacity.getF() * severity * pulse);
      int rgb = this.tint.get() & 0xFFFFFF;
      int w = g.guiWidth();
      int h = g.guiHeight();
      int band = Math.max(20, Math.min(w, h) / 6);
      int strips = 16;
      for (int i = 0; i < strips; i++) {
         float f = 1.0F - (float)i / strips;
         int col = (int)(a * f * f) << 24 | rgb;
         int x0 = band * i / strips;
         int x1 = band * (i + 1) / strips;
         g.fill(x0, x0, x1, h - x0, col);
         g.fill(w - x1, x0, w - x0, h - x0, col);
         g.fill(x1, x0, w - x1, x1, col);
         g.fill(x1, h - x1, w - x1, h - x0, col);
      }
   }
}
