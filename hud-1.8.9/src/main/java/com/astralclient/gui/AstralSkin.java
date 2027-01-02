package com.astralclient.gui;

import com.astralclient.config.ClientSettings;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;

/**
 * v1.6.4 Astral look for the vanilla Options screens on 1.8.9 (Options, Video, Controls, Music & Sounds, Language, Chat,
 * Skin Customization, Snooper). The screens stay the vanilla ones, so every option works as in vanilla: only the
 * background, the buttons and the sliders are drawn with the Astral design system. Client setting
 * "astralOptionsScreen" (default on) turns it off.
 */
public final class AstralSkin {
   private AstralSkin() {
   }

   public static boolean styled(Screen s) {
      return s != null && ClientSettings.astralOptionsScreen.get()
         && (s instanceof net.minecraft.client.gui.screen.SettingsScreen
            || s instanceof net.minecraft.client.gui.screen.VideoOptionsScreen
            || s instanceof net.minecraft.client.gui.screen.options.ControlsOptionsScreen
            || s instanceof net.minecraft.client.gui.screen.SoundsScreen
            || s instanceof net.minecraft.client.gui.screen.options.LanguageOptionsScreen
            || s instanceof net.minecraft.client.gui.screen.options.ChatOptionsScreen
            || s instanceof net.minecraft.client.gui.screen.options.SkinOptionsScreen
            || s instanceof net.minecraft.client.gui.screen.SnooperScreen);
   }

   public static boolean active() {
      return styled(MinecraftClient.getInstance().currentScreen);
   }

   public static void background(int w, int h) {
      GuiGraphics g = GuiGraphics.INSTANCE;
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.world == null) {
         MenuBackground.render(g, w, h, MenuBackground.current(), -1, -1, 0.05F);
         g.fillGradient(0, 0, w, h, 0x66000000, 0xA0000000);
      } else {
         g.fillGradient(0, 0, w, h, 0xC00B0C11, 0xE00B0C11);
      }
      g.fillGradient(0, 0, w, 34, 0x400B0C11, 0x000B0C11);
      Ui.wordmark(g, 8.0F, 7.0F, 7.0F, 0xCCECEDF1);
      Ui.hGradient2(g, 8.0F, 17.0F, 8.0F + Ui.wordmarkWidth(7.0F), 18.0F, Ui.accent(), Ui.withAlpha(Ui.accent(), 0.0F));
   }

   public static void button(int x, int y, int w, int h, boolean hover, boolean active) {
      GuiGraphics g = GuiGraphics.INSTANCE;
      if (!active) {
         Ui.rrect(g, x, y, x + w, y + h, Ui.R_SMALL, 0xFF121318);
         Ui.rborder(g, x, y, x + w, y + h, Ui.R_SMALL, 1.0F, Ui.DS_BORDER);
         return;
      }
      Ui.rrect(g, x, y, x + w, y + h, Ui.R_SMALL, hover ? Ui.DS_HOVER : Ui.DS_CARD);
      Ui.rborder(g, x, y, x + w, y + h, Ui.R_SMALL, 1.0F, hover ? Ui.withAlpha(Ui.accent(), 0.85F) : Ui.DS_BORDER_STRONG);
   }

   public static void sliderFill(int x, int y, int w, int h, float value, boolean hover) {
      int fx = x + 2 + Math.round((w - 4) * Math.max(0.0F, Math.min(1.0F, value)));
      if (fx > x + 3) {
         Ui.rrect(GuiGraphics.INSTANCE, x + 2, y + 2, fx, y + h - 2, Ui.R_SMALL - 1.5F, Ui.withAlpha(Ui.accent(), hover ? 0.38F : 0.26F));
      }
   }

   public static void sliderKnob(int x, int y, int w, int h, boolean hover) {
      int c = hover ? Ui.lerp(Ui.accent(), 0xFFFFFFFF, 0.18F) : Ui.accent();
      Ui.rrect(GuiGraphics.INSTANCE, x + 1, y + 1, x + w - 1, y + h - 1, 3.0F, c);
   }

   /** v1.6.4 1.8.9 startup splash frame (replaces the one-frame Mojang logo); progress = real startup stage reached. */
   public static void splashFrame(MinecraftClient mc, float progress) {
      net.minecraft.client.util.Window sr = new net.minecraft.client.util.Window(mc);
      int w = sr.getWidth();
      int h = sr.getHeight();
      com.mojang.blaze3d.platform.GlStateManager.viewport(0, 0, mc.width, mc.height);
      com.mojang.blaze3d.platform.GlStateManager.matrixMode(5889);
      com.mojang.blaze3d.platform.GlStateManager.loadIdentity();
      com.mojang.blaze3d.platform.GlStateManager.ortho(0.0, w, h, 0.0, 1000.0, 3000.0);
      com.mojang.blaze3d.platform.GlStateManager.matrixMode(5888);
      com.mojang.blaze3d.platform.GlStateManager.loadIdentity();
      com.mojang.blaze3d.platform.GlStateManager.translate(0.0F, 0.0F, -2000.0F);
      com.mojang.blaze3d.platform.GlStateManager.disableLighting();
      com.mojang.blaze3d.platform.GlStateManager.disableFog();
      com.mojang.blaze3d.platform.GlStateManager.disableDepthTest();
      com.mojang.blaze3d.platform.GlStateManager.clearColor(0x0B / 255.0F, 0x0C / 255.0F, 0x11 / 255.0F, 1.0F);
      com.mojang.blaze3d.platform.GlStateManager.clear(16640);
      AstralSplash.drawCentered(GuiGraphics.INSTANCE, w, h, progress, 1.0F);
      com.mojang.blaze3d.platform.GlStateManager.enableTexture();
      com.mojang.blaze3d.platform.GlStateManager.enableAlphaTest();
      com.mojang.blaze3d.platform.GlStateManager.alphaFunc(516, 0.1F);
      com.mojang.blaze3d.platform.GlStateManager.enableDepthTest();
      mc.updateDisplay();
   }
}
