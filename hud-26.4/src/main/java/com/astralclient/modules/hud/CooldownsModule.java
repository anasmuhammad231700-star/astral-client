package com.astralclient.modules.hud;

import com.astralclient.mixin.CooldownInstanceAccessor;
import com.astralclient.mixin.ItemCooldownsAccessor;
import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.render.HudRenderer;
import com.astralclient.setting.BoolSetting;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class CooldownsModule extends HudModule {
   private final BoolSetting showBar = this.add(new BoolSetting("showBar", true));
   private final BoolSetting horizontal = this.add(new BoolSetting("horizontal", true));
   private final List<CooldownsModule.Row> rows = new ArrayList<>();
   private final Map<Item, ItemStack> icons = new HashMap<>();

   public CooldownsModule() {
      super("cooldowns", Category.HUD, false, 1, 2, 0, 58, true);
      this.updateInterval = 50;
   }

   @Override
   protected void refresh(Minecraft mc) {
      this.rows.clear();
      if (mc.player != null) {
         ItemCooldownsAccessor acc = (ItemCooldownsAccessor)mc.player.getCooldowns();
         int tick = acc.astral$tick();
         float delta = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);

         for (Entry<net.minecraft.resources.Identifier, Object> e : acc.astral$entries().entrySet()) {
            CooldownInstanceAccessor en = (CooldownInstanceAccessor)e.getValue();
            float left = (en.astral$endTick() - (tick + delta)) / 20.0F;
            int total = Math.max(1, en.astral$endTick() - en.astral$startTick());
            if (!(left <= 0.0F)) {
               ItemStack icon = this.icons.computeIfAbsent(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(e.getKey()), ItemStack::new);
               this.rows.add(new CooldownsModule.Row(icon, String.format(Locale.ROOT, "%.1fs", left), left * 20.0F / total));
            }
         }
      }

      if (this.rows.isEmpty() && HudRenderer.editing) {
         this.rows.add(new CooldownsModule.Row(this.icons.computeIfAbsent(Items.ENDER_PEARL, ItemStack::new), "0.8s", 0.8F));
         this.rows.add(new CooldownsModule.Row(this.icons.computeIfAbsent(Items.SHIELD, ItemStack::new), "4.2s", 0.84F));
      }

      int cell = 18 + mc.font.width("00.0s") + 4;
      if (this.horizontal.get()) {
         this.width = Math.max(cell, this.rows.size() * cell);
         this.height = 20;
      } else {
         this.width = cell;
         this.height = Math.max(18, this.rows.size() * 19);
      }
   }

   @Override
   public boolean shouldRender(Minecraft mc) {
      return !this.rows.isEmpty();
   }

   @Override
   public void render(GuiGraphicsExtractor ctx, Font tr, Minecraft mc) {
      int cell = 18 + tr.width("00.0s") + 4;

      for (int i = 0; i < this.rows.size(); i++) {
         CooldownsModule.Row r = this.rows.get(i);
         int x = this.horizontal.get() ? i * cell : 0;
         int y = this.horizontal.get() ? 0 : i * 19;
         ctx.item(r.icon, x + 1, y + 1);
         this.text(ctx, tr, r.text, x + 19, y + 5, this.color.get());
         if (this.showBar.get()) {
            int bw = cell - 20;
            ctx.fill(x + 19, y + 15, x + 19 + bw, y + 17, Integer.MIN_VALUE);
            ctx.fill(x + 19, y + 15, x + 19 + Math.round(bw * Math.min(1.0F, r.progress)), y + 17, -7639809);
         }
      }
   }

   private record Row(ItemStack icon, String text, float progress) {
   }
}
