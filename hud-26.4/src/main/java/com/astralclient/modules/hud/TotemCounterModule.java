package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import com.astralclient.setting.BoolSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;

public class TotemCounterModule extends TextHudModule {
   public final BoolSetting hideWhenZero = this.add(new BoolSetting("hideWhenZero", false));

   public TotemCounterModule() {
      super("totemcounter", Category.HUD, false, 0, 0, 2, 134);
      this.updateInterval = 250;
   }

   static int count(Inventory inv, net.minecraft.world.item.Item item) {
      int n = 0;
      for (int i = 0; i < inv.getContainerSize(); i++) {
         if (inv.getItem(i).is(item)) {
            n += inv.getItem(i).getCount();
         }
      }
      return n;
   }

   @Override
   protected String compute(Minecraft mc) {
      if (mc.player == null) {
         return "";
      }
      int n = count(mc.player.getInventory(), Items.TOTEM_OF_UNDYING);
      return n == 0 && this.hideWhenZero.get() ? "" : I18n.get("astralclient.hud.totems") + ": " + n;
   }

   @Override
   protected int textColor() {
      return this.text.endsWith(": 0") ? 0xFFFF5555 : super.textColor();
   }
}
