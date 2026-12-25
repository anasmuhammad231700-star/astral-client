package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.render.HudRenderer;
import com.astralclient.setting.BoolSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ItemCounterModule extends HudModule {
   private final BoolSetting arrows = this.add(new BoolSetting("arrows", true));
   private final BoolSetting pearls = this.add(new BoolSetting("pearls", true));
   private final BoolSetting gapples = this.add(new BoolSetting("gapples", true));
   private final BoolSetting hideZero = this.add(new BoolSetting("hideZero", true));
   private ItemStack[] icons;
   private final int[] counts = new int[3];
   private final String[] labels = new String[3];
   private final int[] visible = new int[3];
   private int shown;

   public ItemCounterModule() {
      super("itemcounter", Category.HUD, false, 2, 2, 0, 84, true);
      this.updateInterval = 250;
   }

   @Override
   protected void refresh(Minecraft mc) {
      if (this.icons == null) {
         this.icons = new ItemStack[]{new ItemStack(Items.ARROW), new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.GOLDEN_APPLE)};
      }

      int a = 0;
      int p = 0;
      int g = 0;
      if (mc.player != null) {
         Inventory inv = mc.player.getInventory();

         for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (!st.isEmpty()) {
               Item it = st.getItem();
               if (it == Items.ARROW || it == Items.SPECTRAL_ARROW || it == Items.TIPPED_ARROW) {
                  a += st.getCount();
               } else if (it == Items.ENDER_PEARL) {
                  p += st.getCount();
               } else if (it == Items.GOLDEN_APPLE || it == Items.ENCHANTED_GOLDEN_APPLE) {
                  g += st.getCount();
               }
            }
         }
      }

      if (HudRenderer.editing && a + p + g == 0) {
         a = 64;
         p = 16;
         g = 8;
      }

      this.set(0, a);
      this.set(1, p);
      this.set(2, g);
      this.shown = 0;
      boolean[] on = new boolean[]{this.arrows.get(), this.pearls.get(), this.gapples.get()};
      int w = 0;

      for (int ix = 0; ix < 3; ix++) {
         if (on[ix] && (!this.hideZero.get() || this.counts[ix] != 0)) {
            this.visible[this.shown++] = ix;
            w = Math.max(w, mc.font.width(this.labels[ix]));
         }
      }

      this.width = 20 + w + 4;
      this.height = Math.max(16, this.shown * 16);
   }

   private void set(int i, int v) {
      if (this.counts[i] != v || this.labels[i] == null) {
         this.counts[i] = v;
         this.labels[i] = String.valueOf(v);
      }
   }

   @Override
   public boolean shouldRender(Minecraft mc) {
      return this.shown > 0;
   }

   @Override
   public void render(GuiGraphicsExtractor ctx, Font tr, Minecraft mc) {
      for (int k = 0; k < this.shown; k++) {
         int i = this.visible[k];
         ctx.item(this.icons[i], 2, k * 16);
         this.text(ctx, tr, this.labels[i], 20, k * 16 + 4, this.color.get());
      }
   }
}
