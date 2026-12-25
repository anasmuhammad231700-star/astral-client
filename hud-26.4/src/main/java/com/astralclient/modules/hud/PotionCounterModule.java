package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.render.HudRenderer;
import com.astralclient.setting.BoolSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

public class PotionCounterModule extends HudModule {
   private final BoolSetting healingOnly = this.add(new BoolSetting("healingOnly", true));
   private final BoolSetting splashOnly = this.add(new BoolSetting("splashOnly", true));
   private ItemStack icon;
   private String label = "0";
   private int count;

   public PotionCounterModule() {
      super("potioncounter", Category.HUD, false, 0, 2, 0, 0, true);
      this.updateInterval = 250;
   }

   @Override
   protected void refresh(Minecraft mc) {
      if (this.icon == null) {
         this.icon = PotionContents.createItemStack(Items.SPLASH_POTION, Potions.HEALING);
      }

      int n = 0;
      if (mc.player != null) {
         Inventory inv = mc.player.getInventory();

         for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (!st.isEmpty()) {
               boolean potion = st.is(Items.SPLASH_POTION) || !this.splashOnly.get() && (st.is(Items.POTION) || st.is(Items.LINGERING_POTION));
               if (potion && (!this.healingOnly.get() || heals(st))) {
                  n += st.getCount();
               }
            }
         }
      }

      if (HudRenderer.editing && n == 0) {
         n = 12;
      }

      if (n != this.count || this.label == null) {
         this.count = n;
         this.label = String.valueOf(n);
      }

      this.width = 20 + mc.font.width(this.label) + 4;
      this.height = 16;
   }

   private static boolean heals(ItemStack st) {
      PotionContents pc = (PotionContents)st.get(DataComponents.POTION_CONTENTS);
      if (pc == null) {
         return false;
      } else {
         for (MobEffectInstance e : pc.getAllEffects()) {
            if (e.getEffect().value() == MobEffects.INSTANT_HEALTH.value()) {
               return true;
            }
         }

         return false;
      }
   }

   @Override
   public void render(GuiGraphicsExtractor ctx, Font tr, Minecraft mc) {
      ctx.item(this.icon, 2, 0);
      this.text(ctx, tr, this.label, 20, 4, this.count == 0 ? -1096636 : this.color.get());
   }
}
