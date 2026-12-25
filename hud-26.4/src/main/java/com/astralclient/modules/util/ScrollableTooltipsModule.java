package com.astralclient.modules.util;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.NumberSetting;
import net.minecraft.world.item.ItemStack;

public class ScrollableTooltipsModule extends Module {
   public final NumberSetting speed = this.add(new NumberSetting("speed", 10.0, 2.0, 30.0, 1.0).suffix("px"));
   public final BoolSetting invert = this.add(new BoolSetting("invert", false));
   public int offsetX;
   public int offsetY;
   private ItemStack last = ItemStack.EMPTY;

   public ScrollableTooltipsModule() {
      super("scrolltooltips", Category.UTILITY, false);
   }

   public void track(ItemStack hovered) {
      if (hovered == null) {
         hovered = ItemStack.EMPTY;
      }

      if (hovered != this.last) {
         this.last = hovered;
         this.offsetX = 0;
         this.offsetY = 0;
      }
   }

   public void scroll(double amount, boolean horizontal) {
      int d = (int)Math.round(amount * this.speed.get() * (this.invert.get() ? -1 : 1));
      if (horizontal) {
         this.offsetX += d;
      } else {
         this.offsetY += d;
      }
   }
}
