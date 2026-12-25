package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Shield state: blocking / ready / disabled with remaining cooldown. Hidden without a shield in hand. */
public class ShieldStatusModule extends TextHudModule {
   private int color = 0xFFFFFFFF;

   public ShieldStatusModule() {
      super("shieldstatus", Category.HUD, false, 0, 0, 2, 162);
      this.updateInterval = 50;
   }

   @Override
   protected String compute(Minecraft mc) {
      if (mc.player == null) {
         return "";
      }
      ItemStack s = mc.player.getOffhandItem().is(Items.SHIELD) ? mc.player.getOffhandItem() : mc.player.getMainHandItem();
      if (!s.is(Items.SHIELD)) {
         return "";
      }
      String label = I18n.get("astralclient.hud.shield") + ": ";
      if (mc.player.getCooldowns().isOnCooldown(s)) {
         float p = mc.player.getCooldowns().getCooldownPercent(s, 0.0F);
         this.color = 0xFFFF5555;
         return label + I18n.get("astralclient.hud.shield.disabled") + String.format(" %.1fs", p * 5.0F);
      }
      if (mc.player.isBlocking()) {
         this.color = 0xFF55AAFF;
         return label + I18n.get("astralclient.hud.shield.blocking");
      }
      this.color = 0xFF55FF55;
      return label + I18n.get("astralclient.hud.shield.ready");
   }

   @Override
   protected int textColor() {
      return this.color;
   }
}
