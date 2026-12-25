package com.astralclient.modules.pvp;

import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public class ComboCounterModule extends TextHudModule {
   private static int combo;
   private static long lastHit;
   private int lastShown = -1;

   public ComboCounterModule() {
      super("combo", Category.PVP, false, 2, 0, 0, 98);
      this.updateInterval = 100;
   }

   public static void onAttack(Entity target) {
      if (!(target instanceof LivingEntity le && le.hurtTime > 0)) {
         long now = System.currentTimeMillis();
         if (now - lastHit > 2500L) {
            combo = 0;
         }

         combo++;
         lastHit = now;
      }
   }

   @Override
   public void onTick(Minecraft mc) {
      if (mc.player != null) {
         if (mc.player.hurtTime == mc.player.hurtDuration && mc.player.hurtTime > 0) {
            combo = 0;
         }

         if (System.currentTimeMillis() - lastHit > 2500L) {
            combo = 0;
         }
      }
   }

   @Override
   protected String compute(Minecraft mc) {
      if (combo == this.lastShown && !this.text.isEmpty()) {
         return this.text;
      } else {
         this.lastShown = combo;
         return combo == 0 ? I18n.get("astralclient.hud.noCombo", new Object[0]) : I18n.get("astralclient.hud.combo", new Object[0]) + ": " + combo;
      }
   }
}
