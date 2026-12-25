package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.render.HudRenderer;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.NumberSetting;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ItemTrackerModule extends HudModule {
   private final NumberSetting duration = this.add(new NumberSetting("duration", 3.0, 1.0, 10.0, 0.5).suffix("s"));
   private final BoolSetting showRemoved = this.add(new BoolSetting("showRemoved", false));
   private final List<ItemTrackerModule.Entry> entries = new ArrayList<>();
   private Map<Item, Integer> last;
   private final Map<Item, ItemStack> samples = new HashMap<>();
   private Player lastPlayer;

   public ItemTrackerModule() {
      super("itemtracker", Category.HUD, false, 1, 1, 0, -50, false);
      this.updateInterval = 50;
   }

   @Override
   public void onTick(Minecraft mc) {
      if (mc.player == null) {
         this.last = null;
         this.lastPlayer = null;
      } else {
         Map<Item, Integer> now = new HashMap<>();
         Inventory inv = mc.player.getInventory();

         for (int i = 0; i < inv.getContainerSize(); i++) {
            this.add(now, inv.getItem(i));
         }

         if (mc.player.containerMenu != null) {
            this.add(now, mc.player.containerMenu.getCarried());
         }

         if (this.last != null && this.lastPlayer == mc.player) {
            long t = System.currentTimeMillis();

            for (Map.Entry<Item, Integer> e : now.entrySet()) {
               this.diff(e.getKey(), e.getValue() - this.last.getOrDefault(e.getKey(), 0), t);
            }

            for (Map.Entry<Item, Integer> e : this.last.entrySet()) {
               if (!now.containsKey(e.getKey())) {
                  this.diff(e.getKey(), -e.getValue(), t);
               }
            }
         }

         this.last = now;
         this.lastPlayer = mc.player;
      }
   }

   private void add(Map<Item, Integer> m, ItemStack st) {
      if (st != null && !st.isEmpty()) {
         m.merge(st.getItem(), st.getCount(), Integer::sum);
         this.samples.put(st.getItem(), st);
      }
   }

   private void diff(Item item, int d, long t) {
      if (d != 0 && (d >= 0 || this.showRemoved.get())) {
         for (ItemTrackerModule.Entry e : this.entries) {
            if (e.item == item && Integer.signum(e.delta) == Integer.signum(d)) {
               e.delta += d;
               e.time = t;
               e.label = null;
               return;
            }
         }

         this.entries.add(0, new ItemTrackerModule.Entry(item, this.samples.get(item), d, t));

         while (this.entries.size() > 8) {
            this.entries.remove(this.entries.size() - 1);
         }
      }
   }

   @Override
   protected void refresh(Minecraft mc) {
      long now = System.currentTimeMillis();
      long life = (long)(this.duration.get() * 1000.0);
      this.entries.removeIf(ex -> now - ex.time > life);
      if (this.entries.isEmpty() && HudRenderer.editing) {
         this.entries.add(new ItemTrackerModule.Entry(Items.COBBLESTONE, null, 12, now));
         this.entries.add(new ItemTrackerModule.Entry(Items.DIAMOND, null, 1, now));
      }

      int w = 60;

      for (ItemTrackerModule.Entry e : this.entries) {
         if (e.label == null) {
            e.label = (e.delta > 0 ? "+" : "") + e.delta + " " + e.icon.getHoverName().getString();
         }

         w = Math.max(w, 20 + mc.font.width(e.label) + 4);
      }

      this.width = w;
      this.height = Math.max(16, this.entries.size() * 17);
   }

   @Override
   public boolean shouldRender(Minecraft mc) {
      return !this.entries.isEmpty();
   }

   @Override
   public void render(GuiGraphicsExtractor ctx, Font tr, Minecraft mc) {
      long now = System.currentTimeMillis();
      long life = (long)(this.duration.get() * 1000.0);

      for (int i = 0; i < this.entries.size(); i++) {
         ItemTrackerModule.Entry e = this.entries.get(i);
         if (e.label != null) {
            float left = HudRenderer.editing ? 1.0F : Math.min(1.0F, (float)(life - (now - e.time)) / 400.0F);
            if (!(left <= 0.05F)) {
               int y = i * 17;
               if (left > 0.35F) {
                  ctx.item(e.icon, 0, y);
               }

               int base = e.delta > 0 ? 4906624 : 15680580;
               this.text(ctx, tr, e.label, 20, y + 4, (int)(255.0F * left) << 24 | base);
            }
         }
      }
   }

   private static final class Entry {
      final Item item;
      final ItemStack icon;
      int delta;
      long time;
      String label;

      Entry(Item item, ItemStack sample, int delta, long time) {
         this.item = item;
         this.icon = sample == null ? new ItemStack(item) : sample.copyWithCount(1);
         this.delta = delta;
         this.time = time;
      }
   }
}
