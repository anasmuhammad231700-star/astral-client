package com.astralclient.modules.hud;

import com.astralclient.AstralClient;
import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.setting.BoolSetting;
import com.astralclient.util.Ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class WatermarkModule extends HudModule {
   private final BoolSetting gradient = this.add(new BoolSetting("gradient", true));
   private final BoolSetting showVersion = this.add(new BoolSetting("showVersion", false));
   private static final String NAME = "Astral Client";
   private Ui.Gradient gradientName;
   private String versionText;

   public WatermarkModule() {
      super("watermark", Category.HUD, true, 0, 0, 0, 0, false);
      this.updateInterval = 1000;
   }

   @Override
   protected void refresh(Minecraft mc) {
      if (this.gradientName == null) {
         this.gradientName = new Ui.Gradient(mc.font, "Astral Client");
         this.versionText = " " + AstralClient.VERSION;
      }

      this.width = 20 + mc.font.width("Astral Client") + 4;
      if (this.showVersion.get()) {
         this.width = this.width + mc.font.width(this.versionText);
      }

      this.height = 18;
   }

   @Override
   public void render(GuiGraphicsExtractor ctx, Font tr, Minecraft mc) {
      ctx.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, AstralClient.LOGO, 1, 1, 0.0F, 0.0F, 16, 16, 16, 16);
      int tx = 20;
      if (this.gradientName != null) {
         if (this.gradient.get()) {
            this.gradientName.draw(ctx, tr, tx, 5, this.shadowOn());
         } else {
            this.text(ctx, tr, "Astral Client", tx, 5, this.color.get());
         }

         tx += this.gradientName.width;
         if (this.showVersion.get()) {
            this.text(ctx, tr, this.versionText, tx, 5, -7501648);
         }
      }
   }
}
