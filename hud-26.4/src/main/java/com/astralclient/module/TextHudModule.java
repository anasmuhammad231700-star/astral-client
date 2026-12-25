package com.astralclient.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public abstract class TextHudModule extends HudModule {
   protected String text = "";

   protected TextHudModule(String id, Category category, boolean def, int ax, int ay, int ox, int oy) {
      super(id, category, def, ax, ay, ox, oy, true);
   }

   protected abstract String compute(Minecraft var1);

   protected int textColor() {
      return this.color.get();
   }

   @Override
   protected void refresh(Minecraft mc) {
      String t = this.compute(mc);
      if (t == null) {
         t = "";
      }

      if (!t.equals(this.text)) {
         this.text = t;
      }

      this.width = mc.font.width(this.text) + 8;
      this.height = 12;
   }

   @Override
   public void render(GuiGraphicsExtractor ctx, Font tr, Minecraft mc) {
      this.text(ctx, tr, this.text, 4, 2, this.textColor());
   }
}
