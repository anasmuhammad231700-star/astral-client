package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.setting.BoolSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.language.I18n;

public class BossBarModule extends HudModule {
   public static final int VANILLA_TOP = 3;
   public final BoolSetting hide = this.add(new BoolSetting("hide", false));

   public BossBarModule() {
      super("bossbar", Category.HUD, false, 1, 0, 0, 1, false);
      this.color.hide();
      this.background.hide();
      this.bgOpacity.hide();
      this.shadow.hide();
      this.width = 182;
      this.height = 19;
      this.updateInterval = 1000;
   }

   @Override
   protected void refresh(Minecraft mc) {
      this.width = 182;
      this.height = 19;
   }

   @Override
   public boolean shouldRender(Minecraft mc) {
      return false;
   }

   @Override
   public void render(GuiGraphicsExtractor ctx, Font tr, Minecraft mc) {
      String name = I18n.get("astralclient.hud.bossbar", new Object[0]);
      ctx.text(tr, name, (this.width - tr.width(name)) / 2, 0, -1);
      ctx.fill(0, 9, this.width, 14, -12902818);
      ctx.fill(0, 9, this.width * 2 / 3, 14, -4174849);
   }
}
