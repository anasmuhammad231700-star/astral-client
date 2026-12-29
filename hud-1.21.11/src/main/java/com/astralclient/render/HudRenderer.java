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
import net.minecraft.client.gui.GuiGraphics;

public final class HudRenderer {
   public static boolean editing;

   private HudRenderer() {
   }

   public static void register() {
      HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("astralclient", "hud"), HudRenderer::onHudRender);
      registerVanillaHud();
      HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (g, t) -> {
         if (!Modules.CROSSHAIR.isEnabled()) {
            original.render(g, t);
         }
      });
      HudElementRegistry.replaceElement(VanillaHudElements.STATUS_EFFECTS, original -> (g, t) -> {
         if (!Modules.POTIONS.isEnabled() || !Modules.POTIONS.hideVanilla.get()) {
            original.render(g, t);
         }
      });
      HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, original -> (g, t) -> {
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
            original.render(g, t);
            ps.popMatrix();
         } else {
            original.render(g, t);
         }
      });
      HudElementRegistry.replaceElement(VanillaHudElements.TITLE_AND_SUBTITLE, original -> (g, t) -> {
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
            original.render(g, t);
            ps.popMatrix();
         } else {
            original.render(g, t);
         }
      });
      HudElementRegistry.replaceElement(VanillaHudElements.BOSS_BAR, original -> (g, t) -> {
         BossBarModule m = Modules.BOSS_BAR;
         if (!m.isEnabled()) {
            original.render(g, t);
         } else if (!m.hide.get()) {
            int sw = g.guiWidth();
            int sh = g.guiHeight();
            float s = m.getScale();
            Matrix3x2fStack ps = g.pose();
            ps.pushMatrix();
            ps.translate(m.screenX(sw), m.screenY(sh));
            ps.scale(s, s);
            ps.translate(-(sw / 2 - 91), -3.0F);
            original.render(g, t);
            ps.popMatrix();
         }
      });
   }

   private static void vanilla(net.minecraft.resources.Identifier id, java.util.function.BooleanSupplier hide, boolean scaled) {
      HudElementRegistry.replaceElement(id, original -> (g, t) -> {
         com.astralclient.modules.hud.VanillaHudModule m = Modules.VANILLA_HUD;
         if (!m.isEnabled()) {
            original.render(g, t);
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
            original.render(g, t);
            ps.popMatrix();
         } else {
            original.render(g, t);
         }
      });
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

   public static void onHudRender(GuiGraphics ctx, DeltaTracker tick) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && !mc.options.hideGui) {
         Modules.LOW_HEALTH.render(ctx, mc);
         if (Modules.CROSSHAIR.isEnabled()) {
            Modules.CROSSHAIR.render(ctx, mc);
         }

         if (!mc.getDebugOverlay().showDebugScreen() && !(mc.screen instanceof HudEditorScreen)) {
            renderAll(ctx, mc, false);
         }

         com.astralclient.bench.BenchmarkHud.render(ctx, mc);
         com.astralclient.util.HudToast.render(ctx, mc);
      }
   }

   public static void renderAll(GuiGraphics ctx, Minecraft mc, boolean editor) {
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

   public static void renderModule(GuiGraphics ctx, Minecraft mc, HudModule m, int sw, int sh) {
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
