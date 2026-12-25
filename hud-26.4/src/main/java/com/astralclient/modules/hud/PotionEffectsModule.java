package com.astralclient.modules.hud;

import net.minecraft.resources.Identifier;
import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.render.HudRenderer;
import com.astralclient.setting.BoolSetting;
import java.util.Collection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.effect.MobEffects;

public class PotionEffectsModule extends HudModule {
   private static final int MAX = 16;
   public final BoolSetting hideVanilla = this.add(new BoolSetting("hideVanilla", false));
   private final BoolSetting showIcons = this.add(new BoolSetting("showIcons", true));
   private final BoolSetting effectColor = this.add(new BoolSetting("effectColor", false));
   private final BoolSetting blink = this.add(new BoolSetting("blink", true));
   private final Identifier[] sprites = new Identifier[16];
   private final String[] names = new String[16];
   private final String[] times = new String[16];
   private final int[] colors = new int[16];
   private final boolean[] ending = new boolean[16];
   private int count;

   public PotionEffectsModule() {
      super("potions", Category.HUD, true, 2, 1, 0, 0, true);
      this.updateInterval = 250;
   }

   @Override
   protected void refresh(Minecraft mc) {
      this.count = 0;
      int w = 0;
      if (mc.player != null) {
         Collection<MobEffectInstance> effects = mc.player.getActiveEffects();
         float tickRate = mc.level != null ? mc.level.tickRateManager().tickrate() : 20.0F;

         for (MobEffectInstance e : effects) {
            if (this.count >= 16) {
               break;
            }

            w = Math.max(
               w,
               this.add(
                  mc,
                  e.getEffect(),
                  e.getAmplifier(),
                  MobEffectUtil.formatDuration(e, 1.0F, tickRate).getString(),
                  !e.isInfiniteDuration() && e.getDuration() < 200
               )
            );
         }
      }

      if (this.count == 0 && HudRenderer.editing) {
         w = Math.max(w, this.add(mc, MobEffects.SPEED, 1, "1:30", false));
         w = Math.max(w, this.add(mc, MobEffects.STRENGTH, 0, "0:08", true));
      }

      int iconW = this.showIcons.get() ? 20 : 0;
      this.width = iconW + w + 8;
      this.height = Math.max(12, this.count * 20);
   }

   private int add(Minecraft mc, Holder<MobEffect> type, int amp, String time, boolean end) {
      String n = I18n.get(((MobEffect)type.value()).getDescriptionId(), new Object[0]);
      if (amp > 0) {
         n = n + " " + I18n.get("enchantment.level." + (amp + 1), new Object[0]);
      }

      this.sprites[this.count] = net.minecraft.client.gui.Hud.getMobEffectSprite(type);
      this.names[this.count] = n;
      this.times[this.count] = time;
      this.colors[this.count] = this.effectColor.get() ? 0xFF000000 | ((MobEffect)type.value()).getColor() : this.color.get();
      this.ending[this.count] = end;
      this.count++;
      return Math.max(mc.font.width(n), mc.font.width(time));
   }

   @Override
   public boolean shouldRender(Minecraft mc) {
      return this.count > 0;
   }

   @Override
   public void render(GuiGraphicsExtractor ctx, Font tr, Minecraft mc) {
      boolean blinkOff = this.blink.get() && System.currentTimeMillis() / 300L % 2L == 0L;
      int tx = this.showIcons.get() ? 22 : 4;

      for (int i = 0; i < this.count; i++) {
         int y = i * 20;
         if (this.showIcons.get()) {
            ctx.blitSprite(net.minecraft.client.gui.GuiPipeline.TEXTURED, this.sprites[i], 3, y + 1, 18, 18);
         }

         this.text(ctx, tr, this.names[i], tx, y + 1, this.colors[i]);
         int tc = this.ending[i] ? (blinkOff ? 16777215 : -1096636) : -4606762;
         if (tc >>> 24 != 0) {
            this.text(ctx, tr, this.times[i], tx, y + 11, tc);
         }
      }
   }
}
