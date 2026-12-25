package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.render.HudRenderer;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ModeSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ArmorModule extends HudModule {
   private static final EquipmentSlot[] SLOTS = new EquipmentSlot[]{
      EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND
   };
   private final ModeSetting display = this.add(new ModeSetting("durability", 0, "value", "percent", "none"));
   private final BoolSetting showHand = this.add(new BoolSetting("showHand", true));
   private final BoolSetting colorLow = this.add(new BoolSetting("colorLow", true));
   private final ItemStack[] stacks = new ItemStack[5];
   private final String[] texts = new String[5];
   private final int[] colors = new int[5];
   private int count;
   private ItemStack[] sample;

   public ArmorModule() {
      super("armor", Category.HUD, true, 2, 2, 0, 0, false);
      this.updateInterval = 250;
   }

   @Override
   protected void refresh(Minecraft mc) {
      this.count = 0;
      int tw = 0;
      boolean editor = HudRenderer.editing;
      if (editor && this.sample == null) {
         this.sample = new ItemStack[]{
            new ItemStack(Items.DIAMOND_HELMET),
            new ItemStack(Items.DIAMOND_CHESTPLATE),
            new ItemStack(Items.DIAMOND_LEGGINGS),
            new ItemStack(Items.DIAMOND_BOOTS),
            new ItemStack(Items.DIAMOND_SWORD)
         };
      }

      for (int i = 0; i < SLOTS.length && (i != 4 || this.showHand.get()); i++) {
         ItemStack st = mc.player != null ? mc.player.getItemBySlot(SLOTS[i]) : ItemStack.EMPTY;
         if (st.isEmpty() && editor) {
            st = this.sample[i];
         }

         if (!st.isEmpty()) {
            this.stacks[this.count] = st;
            String t = "";
            int c = this.color.get();
            if (st.isDamageableItem() && !this.display.is("none")) {
               int max = st.getMaxDamage();
               int left = max - st.getDamageValue();
               float f = (float)left / max;
               t = this.display.is("percent") ? Math.round(f * 100.0F) + "%" : String.valueOf(left);
               if (this.colorLow.get()) {
                  c = f > 0.5F ? -11870592 : (f > 0.25F ? -340971 : -1096636);
               }
            } else if (st.getCount() > 1) {
               t = String.valueOf(st.getCount());
            }

            this.texts[this.count] = t;
            this.colors[this.count] = c;
            tw = Math.max(tw, mc.font.width(t));
            this.count++;
         }
      }

      this.width = 18 + (tw > 0 ? tw + 4 : 0);
      this.height = Math.max(16, this.count * 16);
   }

   @Override
   public boolean shouldRender(Minecraft mc) {
      return this.count > 0;
   }

   @Override
   public void render(GuiGraphicsExtractor ctx, Font tr, Minecraft mc) {
      for (int i = 0; i < this.count; i++) {
         int y = i * 16;
         ctx.item(this.stacks[i], 1, y);
         if (!this.texts[i].isEmpty()) {
            this.text(ctx, tr, this.texts[i], 19, y + 4, this.colors[i]);
         }
      }
   }
}
