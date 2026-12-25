package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import com.astralclient.setting.BoolSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Arrows in inventory; by default only while holding a bow or crossbow. */
public class ArrowCounterModule extends TextHudModule {
   public final BoolSetting onlyWithBow = this.add(new BoolSetting("onlyWithBow", true));

   public ArrowCounterModule() {
      super("arrowcounter", Category.HUD, false, 0, 0, 2, 148);
      this.updateInterval = 250;
   }

   private static boolean bow(ItemStack s) {
      return s.is(Items.BOW) || s.is(Items.CROSSBOW);
   }

   @Override
   protected String compute(Minecraft mc) {
      if (mc.player == null) {
         return "";
      }
      if (this.onlyWithBow.get() && !bow(mc.player.getMainHandItem()) && !bow(mc.player.getOffhandItem())) {
         return "";
      }
      Inventory inv = mc.player.getInventory();
      int n = TotemCounterModule.count(inv, Items.ARROW) + TotemCounterModule.count(inv, Items.SPECTRAL_ARROW) + TotemCounterModule.count(inv, Items.TIPPED_ARROW);
      return I18n.get("astralclient.hud.arrows") + ": " + n;
   }
}
