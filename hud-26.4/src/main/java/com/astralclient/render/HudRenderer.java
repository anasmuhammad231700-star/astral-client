package com.astralclient.render;

import org.joml.Matrix3x2fStack;
import com.astralclient.module.HudModule;
import com.astralclient.module.Modules;
import com.astralclient.screen.HudEditorScreen;
import com.astralclient.modules.hud.BossBarModule;
import com.astralclient.modules.hud.ScoreboardModule;
import com.astralclient.modules.hud.TitlesModule;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class HudRenderer {
   public static boolean editing;

   private HudRenderer() {
   }

   private static net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement wrap(net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement original, java.util.function.Consumer<GuiGraphicsExtractor> body) {
      return new net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement() {
         @Override public void update(DeltaTracker t) { original.update(t); }
         @Override public void extractRenderState(GuiGraphicsExtractor g) { body.accept(g); }
      };
   }

   public static void register() {
      HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("astralclient", "hud"), HudRenderer::onHudRender);
      registerVanillaHud();
      HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> wrap(original, g -> {
         if (!Modules.CROSSHAIR.isEnabled()) {
            original.extractRenderState(g);
         }
      }));
      HudElementRegistry.replaceElement(VanillaHudElements.MOB_EFFECTS, original -> wrap(original, g -> {
         if (!Modules.POTIONS.isEnabled() || !Modules.POTIONS.hideVanilla.get()) {
            original.extractRenderState(g);
         }
      }));
      HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, original -> wrap(original, g -> {
         ScoreboardModule m = Modules.SCOREBOARD;
         if (m.isEnabled() && m.scale.get() != 1.0) {
            float s = m.scale.getF();
            float px = g.guiWidth();
            float py = g.guiHeight() / 2.0F;
            Matrix3x2fStack ps = g.pose();
            ps.pushMatrix();
            ps.translate(px, py);
            ps.scale(s, s);
            ps.translate(-px, -py);
            original.extractRenderState(g);
            ps.popMatrix();
         } else {
            original.extractRenderState(g);
         }
      }));
      HudElementRegistry.replaceElement(VanillaHudElements.TITLE_AND_SUBTITLE, original -> wrap(original, g -> {
         TitlesModule m = Modules.TITLES;
         if (m.isEnabled() && m.hide.get()) {
            return;
         }
         if (m.isEnabled() && m.scale.get() != 1.0) {
            float s = m.scale.getF();
            float cx = g.guiWidth() / 2.0F;
            float cy = g.guiHeight() / 2.0F;
            Matrix3x2fStack ps = g.pose();
            ps.pushMatrix();
            ps.translate(cx, cy);
            ps.scale(s, s);
            ps.translate(-cx, -cy);
            original.extractRenderState(g);
            ps.popMatrix();
         } else {
            original.extractRenderState(g);
         }
      }));
      HudElementRegistry.replaceElement(VanillaHudElements.BOSS_BAR, original -> wrap(original, g -> {
         BossBarModule m = Modules.BOSS_BAR;
         if (!m.isEnabled()) {
            original.extractRenderState(g);
         } else if (!m.hide.get()) {
            int sw = g.guiWidth();
            int sh = g.guiHeight();
            float s = m.getScale();
            Matrix3x2fStack ps = g.pose();
            ps.pushMatrix();
            ps.translate(m.screenX(sw), m.screenY(sh));
            ps.scale(s, s);
            ps.translate(-(sw / 2 - 91), -3.0F);
            original.extractRenderState(g);
            ps.popMatrix();
         }
      }));
   }

   private static void vanilla(net.minecraft.resources.Identifier id, java.util.function.BooleanSupplier hide, boolean scaled) {
      HudElementRegistry.replaceElement(id, original -> wrap(original, g -> {
         com.astralclient.modules.hud.VanillaHudModule m = Modules.VANILLA_HUD;
         if (!m.isEnabled()) {
            original.extractRenderState(g);
            return;
         }
         if (hide.getAsBoolean()) {
            return;
         }
         float s = m.hotbarScale.getF();
         if (scaled && s != 1.0F) {
            float cx = g.guiWidth() / 2.0F;
            float cy = g.guiHeight();
            Matrix3x2fStack ps = g.pose();
            ps.pushMatrix();
            ps.translate(cx, cy);
            ps.scale(s, s);
            ps.translate(-cx, -cy);
            original.extractRenderState(g);
            ps.popMatrix();
         } else {
            original.extractRenderState(g);
         }
      }));
   }

   private static void registerVanillaHud() {
      var m = Modules.VANILLA_HUD;
      vanilla(VanillaHudElements.HOTBAR, m.hideHotbar::get, true);
      vanilla(VanillaHudElements.EXPERIENCE_LEVEL, m.hideXpLevel::get, true);
      vanilla(VanillaHudElements.INFO_BAR, m.hideXpBar::get, true);
      vanilla(VanillaHudElements.HEALTH_BAR, m.hideHealth::get, true);
      vanilla(VanillaHudElements.FOOD_BAR, m.hideFood::get, true);
      vanilla(VanillaHudElements.ARMOR_BAR, m.hideArmor::get, true);
      vanilla(VanillaHudElements.AIR_BAR, m.hideAir::get, true);
      vanilla(VanillaHudElements.MOUNT_HEALTH, () -> false, true);
      vanilla(VanillaHudElements.HELD_ITEM_TOOLTIP, m.hideItemName::get, true);
   }

   public static void onHudRender(GuiGraphicsExtractor ctx) {
      DeltaTracker tick = ctx.deltaTracker();
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && !mc.gui.hud.isHidden()) {
         Modules.LOW_HEALTH.render(ctx, mc);
         if (Modules.CROSSHAIR.isEnabled()) {
            Modules.CROSSHAIR.render(ctx, mc);
         }

         if (!mc.getDebugOverlay().showDebugScreen() && !(mc.gui.screen() instanceof HudEditorScreen)) {
            renderAll(ctx, mc, false);
         }

         com.astralclient.bench.BenchmarkHud.render(ctx, mc);
         com.astralclient.util.HudToast.render(ctx, mc);
      }
   }

   public static void renderAll(GuiGraphicsExtractor ctx, Minecraft mc, boolean editor) {
      long now = System.currentTimeMillis();
      int sw = ctx.guiWidth();
      int sh = ctx.guiHeight();

      for (HudModule m : Modules.HUD) {
         if (m.isEnabled()) {
            m.update(now, mc);
            if (editor || m.shouldRender(mc)) {
               renderModule(ctx, mc, m, sw, sh);
            }
         }
      }
   }

   public static void renderModule(GuiGraphicsExtractor ctx, Minecraft mc, HudModule m, int sw, int sh) {
      float s = m.getScale();
      int x = m.screenX(sw);
      int y = m.screenY(sh);
      Matrix3x2fStack ms = ctx.pose();
      ms.pushMatrix();
      ms.translate(x, y);
      if (s != 1.0F) {
         ms.scale(s, s);
      }

      if (m.background.get() && !m.drawsOwnBackground()) {
         ctx.fill(0, 0, m.getWidth(), m.getHeight(), m.bgColor());
      }

      m.render(ctx, mc.font, mc);
      ms.popMatrix();
   }
}
