package com.astralclient;

import com.astralclient.screen.AstralMenuScreen;
import com.astralclient.screen.HomeScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

/** Development-only: with -Dastral.smoke=true -Dastral.homeshots=true, screenshots the v1.1 home screen and menu tabs from the title screen, then quits. */
final class HomeShots {
   static final boolean ENABLED = Boolean.getBoolean("astral.homeshots");
   private static int t;
   private static boolean started;

   private HomeShots() {
   }

   private static void shot(Minecraft mc, String name) {
      Screenshot.grab(mc.gameDirectory, "astral_v11h_" + name + ".png", mc.getMainRenderTarget(), 1, c -> {});
      AstralClient.LOGGER.info("[HOMESHOTS] {}", name);
   }

   /** dev only: put the (virtual) cursor somewhere for a hover shot; field names are the dev-time Mojang names */
   private static void setMouse(Minecraft mc, double x, double y) {
      try {
         java.lang.reflect.Field fx = net.minecraft.client.MouseHandler.class.getDeclaredField("xpos");
         java.lang.reflect.Field fy = net.minecraft.client.MouseHandler.class.getDeclaredField("ypos");
         fx.setAccessible(true);
         fy.setAccessible(true);
         fx.setDouble(mc.mouseHandler, x);
         fy.setDouble(mc.mouseHandler, y);
      } catch (ReflectiveOperationException e) {
         AstralClient.LOGGER.warn("[HOMESHOTS] cannot move the cursor: {}", e.toString());
      }
   }

   static void tick(Minecraft mc) {
      if (!started) {
         if (mc.getOverlay() == null && mc.screen != null) {
            started = true;
         }

         return;
      }

      t++;
      double gx = mc.getWindow().getGuiScaledWidth() / 2.0 + 40.0;
      double gy = mc.getWindow().getGuiScaledHeight() / 2.0;
      switch (t) {
         case 10 -> {
            // v1.5: the Astral main menu (first launch shows the accessibility onboarding screen first)
            com.astralclient.config.ClientSettings.menuBackground.setIndex(0);
            mc.setScreen(new com.astralclient.screen.AstralTitleScreen());
         }
         case 30 -> shot(mc, "title");
         case 40 -> mc.setScreen(new HomeScreen(null));
         case 90 -> shot(mc, "home");
         case 92 -> {
            if (mc.screen instanceof HomeScreen hs) {
               double[] c = hs.tileCenterGui(1);
               double k = mc.getWindow().getGuiScale();
               setMouse(mc, c[0] * k, c[1] * k);
            }
         }
         case 140 -> shot(mc, "home_hover");
         case 150 -> {
            setMouse(mc, 0.0, 0.0);
            mc.setScreen(new AstralMenuScreen(null, AstralMenuScreen.Tab.MODS));
         }
         case 200 -> shot(mc, "mods");
         case 202 -> setMouse(mc, mc.getWindow().getWidth() * 0.43, mc.getWindow().getHeight() * 0.27);
         case 250 -> shot(mc, "mods_hover");
         case 260 -> {
            setMouse(mc, 0.0, 0.0);
            mc.setScreen(new AstralMenuScreen(null, AstralMenuScreen.Tab.SETTINGS));
         }
         case 310 -> shot(mc, "settings");
         case 315 -> mc.screen.mouseScrolled(gx, gy, 0.0, -8.0);
         case 350 -> shot(mc, "settings_scrolled");
         case 360 -> mc.setScreen(new AstralMenuScreen(null, AstralMenuScreen.Tab.COSMETICS));
         case 410 -> shot(mc, "cosmetics");
         case 420 -> mc.setScreen(new AstralMenuScreen(null, com.astralclient.module.Modules.MEMORY));
         case 470 -> shot(mc, "memory_module");
         case 480 -> {
            com.astralclient.config.ClientSettings.menuScale.setIndex(2);
            mc.setScreen(new HomeScreen(null));
         }
         case 530 -> shot(mc, "home_large");
         case 540 -> {
            com.astralclient.config.ClientSettings.menuScale.setIndex(0);
            mc.setScreen(new com.astralclient.screen.AstralModListScreen(null));
         }
         case 590 -> shot(mc, "modlist");
         case 600 -> {
            com.astralclient.config.ClientSettings.menuBackground.setIndex(1);
            mc.setScreen(new com.astralclient.screen.AstralTitleScreen());
         }
         case 650 -> shot(mc, "title_night");
         case 660 -> com.astralclient.config.ClientSettings.menuBackground.setIndex(2);
         case 700 -> shot(mc, "title_obsidian");
         case 710 -> com.astralclient.config.ClientSettings.menuBackground.setIndex(3);
         case 750 -> shot(mc, "title_gradient");
         case 760 -> {
            com.astralclient.config.ClientSettings.menuBackground.setIndex(0);
            if (mc.screen instanceof com.astralclient.screen.AstralTitleScreen ts) {
               ts.openPickerForShot();
            }
         }
         case 800 -> shot(mc, "title_picker");
         case 810 -> {
            AstralClient.LOGGER.info("[HOMESHOTS] done");
            mc.stop();
         }
         default -> {
         }
      }
   }
}
