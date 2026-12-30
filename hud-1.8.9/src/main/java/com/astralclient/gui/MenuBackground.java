package com.astralclient.gui;

// Shared source (v1.5): ported from 1.21.11 onto the 1.8.9 gui/ stand-ins; layout, motion and behaviour identical.
import com.astralclient.gui.Anim;
import com.astralclient.gui.Component;
import com.astralclient.gui.GuiGraphics;
import com.astralclient.gui.I18n;
import com.astralclient.gui.Matrix3x2fStack;
import com.astralclient.gui.RenderPipelines;
import com.astralclient.gui.Ui;
import com.astralclient.gui.UiFont;
import com.astralclient.gui.MenuScale;
import com.astralclient.gui.MenuBackground;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.Identifier;

import com.astralclient.config.ClientSettings;

/**
 * v1.5 main-menu backgrounds (same on 1.8.9 / 1.21.11 / 26.4): three hand-picked images (Astral Nebula, Voxel Night,
 * Obsidian; 1376x768, 256-colour PNG) drawn "cover" with a very slow drift and an optional mouse parallax, and a
 * procedural Midnight Gradient. The choice is the client setting menuBackground (v1.6.2: "bgVanilla" = the vanilla panorama behind the Astral menu).
 */
public final class MenuBackground {
   public static final String[] IDS = {"bgNebula", "bgNight", "bgObsidian", "bgGradient", "bgVanilla"};
   /** index of "bgVanilla" (v1.6.2: drawn inside the Astral menu, see panorama()) */
   public static final int VANILLA = 4;
   private static final Identifier[] TEX = {
      new Identifier("astralclient", "textures/gui/bg/nebula.png"),
      new Identifier("astralclient", "textures/gui/bg/night.png"),
      new Identifier("astralclient", "textures/gui/bg/obsidian.png")
   };
   private static final int TW = 1376;
   private static final int TH = 768;
   private static final long T0 = System.nanoTime();
   private static float px;
   private static float py;

   private MenuBackground() {
   }

   public static int current() {
      return Math.max(0, Math.min(IDS.length - 1, ClientSettings.menuBackground.index()));
   }

   /** Full-screen background for index idx; mx/my (GUI units, -1 = none) drive the parallax. */
   public static void render(GuiGraphics ctx, int w, int h, int idx, int mx, int my, float dt) {
      boolean motion = ClientSettings.menuParallax.get() && ClientSettings.animations.get();
      float tx = 0.0F;
      float ty = 0.0F;
      if (motion && mx >= 0) {
         tx = (mx - w / 2.0F) / Math.max(1, w) * -14.0F;
         ty = (my - h / 2.0F) / Math.max(1, h) * -8.0F;
      }
      // eased parallax (~300 ms), never a jump
      float k = Math.min(1.0F, dt * 6.0F);
      px += (tx - px) * k;
      py += (ty - py) * k;
      double t = (System.nanoTime() - T0) / 1.0E9;
      float drift = motion ? (float)Math.sin(t / 24.0) * 6.0F : 0.0F;
      if (idx >= 0 && idx < TEX.length) {
         // "cover": fill the screen keeping the aspect ratio, 6 % larger so drift/parallax never shows an edge
         float s = Math.max((float)w / TW, (float)h / TH) * 1.06F;
         float dw = TW * s;
         float dh = TH * s;
         Matrix3x2fStack pose = ctx.pose();
         pose.pushMatrix();
         pose.translate((w - dw) / 2.0F + px + drift, (h - dh) / 2.0F + py);
         pose.scale(s, s);
         ctx.blit(RenderPipelines.GUI_TEXTURED, TEX[idx], 0, 0, 0.0F, 0.0F, TW, TH, TW, TH, TW, TH, Ui.withAlpha(0xFFFFFFFF, Ui.alpha));
         pose.popMatrix();
      } else if (idx != VANILLA || !panorama(w, h)) {
         gradient(ctx, w, h, (float)t, motion);
      }
   }

   // ---- v1.6.2: "Vanilla panorama" drawn behind the Astral menu by a hidden vanilla title screen (same cube map, blur
   // and rotation as vanilla); it used to open the vanilla title screen, which has no background picker.
   private static net.minecraft.client.gui.screen.TitleScreen pano;
   private static int panoW = -1;
   private static int panoH = -1;
   private static boolean panoBroken;
   /** partial tick of the frame being drawn (set by the main menu before render) */
   public static float partialTick;

   private static boolean panorama(int w, int h) {
      if (panoBroken) {
         return false;
      }
      try {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (pano == null || w != panoW || h != panoH) {
            if (pano == null) {
               pano = new net.minecraft.client.gui.screen.TitleScreen();
            }
            pano.init(mc, w, h);
            panoW = w;
            panoH = h;
         }
         com.mojang.blaze3d.platform.GlStateManager.disableAlphaTest();
         ((com.astralclient.mixin.TitleScreenAccessor)pano).astral$renderPanorama(-1, -1, ClientSettings.animations.get() ? partialTick : 0.0F);
         com.mojang.blaze3d.platform.GlStateManager.enableAlphaTest();
         com.mojang.blaze3d.platform.GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
         return true;
      } catch (Throwable t) {
         panoBroken = true;
         com.astralclient.AstralClient.LOGGER.warn("Astral: vanilla panorama unavailable, using the gradient: {}", t.toString());
         return false;
      }
   }

   /** Called every client tick while the main menu is open: the panorama turns like on the vanilla title screen. */
   public static void tickPanorama() {
      if (pano != null && current() == VANILLA && ClientSettings.animations.get()) {
         try {
            pano.tick();
         } catch (Throwable ignored) {
         }
      }
   }

   /** Thumbnail of background idx in a box (picker). */
   public static void thumb(GuiGraphics ctx, int idx, int x, int y, int w, int h) {
      if (idx >= 0 && idx < TEX.length) {
         float s = Math.max((float)w / TW, (float)h / TH);
         int rw = Math.round(w / s);
         int rh = Math.round(h / s);
         ctx.blit(RenderPipelines.GUI_TEXTURED, TEX[idx], x, y, (TW - rw) / 2.0F, (TH - rh) / 2.0F, w, h, rw, rh, TW, TH, Ui.withAlpha(0xFFFFFFFF, Ui.alpha));
      } else if (idx == 3) {
         Matrix3x2fStack pose = ctx.pose();
         ctx.enableScissor(x, y, x + w, y + h);
         pose.pushMatrix();
         pose.translate(x, y);
         gradient(ctx, w, h, 0.0F, false);
         pose.popMatrix();
         ctx.disableScissor();
      } else {
         // vanilla panorama: a stylised sky-over-terrain swatch
         Ui.rrect(ctx, x, y, x + w, y + h, 0.0F, 0xFF6FA6E8, 0xFFB9D6F2);
         ctx.fill(x, y + h * 2 / 3, x + w, y + h, Ui.a(0xFF5B8C3A));
         ctx.fill(x, y + h * 2 / 3 + 3, x + w, y + h, Ui.a(0xFF7A5634));
      }
   }

   private static void gradient(GuiGraphics ctx, int w, int h, float t, boolean motion) {
      Ui.rrect(ctx, 0, 0, w, h, 0.0F, 0xFF0E1017, 0xFF06070A);
      int acc = Ui.accent();
      float diag = (float)Math.sqrt(w * w + h * h);
      float ox = motion ? (float)Math.sin(t / 17.0) * w * 0.03F : 0.0F;
      float oy = motion ? (float)Math.cos(t / 21.0) * h * 0.03F : 0.0F;
      Ui.ring(ctx, w * 0.82F + ox, h * 0.08F + oy, 0.0F, diag * 0.55F, 0.0F, 360.0F, Ui.withAlpha(acc, 0.22F), acc & 0xFFFFFF);
      Ui.ring(ctx, w * 0.10F - ox, h * 1.02F - oy, 0.0F, diag * 0.40F, 0.0F, 360.0F, Ui.withAlpha(0xFF4A3AA8, 0.16F), 0x004A3AA8);
   }
}
