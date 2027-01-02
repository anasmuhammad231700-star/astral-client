package com.astralclient.util;

import com.astralclient.config.ClientSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/**
 * v1.6.4 Astral look for the vanilla Options screens (Options, Video, Controls, Audio, Language, Chat, Skin,
 * Accessibility, Online, Resource packs...). The screens stay the vanilla ones, so every option keeps working exactly as
 * in vanilla: only the background, the buttons and the sliders are drawn with the Astral design system.
 * Client setting "astralOptionsScreen" (default on) turns it off.
 */
public final class AstralSkin {
   private AstralSkin() {
   }

   public static boolean styled(Screen s) {
      return s != null && ClientSettings.astralOptionsScreen.get()
         && (s instanceof net.minecraft.client.gui.screens.options.OptionsScreen
            || s instanceof net.minecraft.client.gui.screens.options.OptionsSubScreen
            || s instanceof net.minecraft.client.gui.screens.packs.PackSelectionScreen);
   }

   /** true while the screen being drawn is a styled options screen */
   public static boolean active() {
      return styled(Minecraft.getInstance().gui.screen());
   }

   /** Full-screen background: the Astral menu background (or a dark veil over the world) + wordmark. */
   public static void background(GuiGraphicsExtractor g, int w, int h, int mx, int my, float dt) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         MenuBackground.render(g, w, h, MenuBackground.current(), mx, my, dt);
         g.fillGradient(0, 0, w, h, 0x66000000, 0xA0000000);
      } else {
         g.fillGradient(0, 0, w, h, 0xC00B0C11, 0xE00B0C11);
      }
      g.fillGradient(0, 0, w, 34, 0x400B0C11, 0x000B0C11);
      Ui.wordmark(g, 8.0F, 7.0F, 7.0F, 0xCCECEDF1);
      Ui.hGradient2(g, 8.0F, 17.0F, 8.0F + Ui.wordmarkWidth(7.0F), 18.0F, Ui.accent(), Ui.withAlpha(Ui.accent(), 0.0F));
   }

   /** Astral button body (the vanilla label is drawn on top by the game). */
   public static void button(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean hover, boolean active) {
      if (!active) {
         Ui.rrect(g, x, y, x + w, y + h, Ui.R_SMALL, 0xCC121318);
         Ui.rborder(g, x, y, x + w, y + h, Ui.R_SMALL, 1.0F, Ui.DS_BORDER);
         return;
      }
      Ui.rrect(g, x, y, x + w, y + h, Ui.R_SMALL, hover ? Ui.DS_HOVER : Ui.DS_CARD);
      Ui.rborder(g, x, y, x + w, y + h, Ui.R_SMALL, 1.0F, hover ? Ui.withAlpha(Ui.accent(), 0.85F) : Ui.DS_BORDER_STRONG);
   }

   /** Slider track with the filled part up to the value (0..1). */
   public static void sliderTrack(GuiGraphicsExtractor g, int x, int y, int w, int h, double value, boolean hover, boolean active) {
      button(g, x, y, w, h, hover, active);
      int fx = x + 2 + (int)Math.round((w - 4) * Math.max(0.0, Math.min(1.0, value)));
      if (active && fx > x + 3) {
         Ui.rrect(g, x + 2, y + 2, fx, y + h - 2, Ui.R_SMALL - 1.5F, Ui.withAlpha(Ui.accent(), hover ? 0.38F : 0.26F));
      }
   }

   public static void sliderKnob(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean hover, boolean active) {
      int c = active ? (hover ? Ui.lerp(Ui.accent(), 0xFFFFFFFF, 0.18F) : Ui.accent()) : Ui.DS_FAINT;
      Ui.rrect(g, x + 1, y + 1, x + w - 1, y + h - 1, 3.0F, c);
   }
}
