package com.astralclient.util;

import com.astralclient.AstralClient;
import com.astralclient.module.Modules;
import com.astralclient.screen.AstralMenuScreen;
import com.astralclient.screen.HomeScreen;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;

/**
 * v1.5: Astral owns the menu key (Right Shift by default), same rules as 1.21.11 / 26.4: the key opens the Astral
 * menu before any other key binding sees it (KeyBindingMixin, HEAD, the press is consumed), and a third-party menu
 * (OneConfig / OneClient by Polyfrost or any other mod) opened by the same press is replaced by ours.
 */
public final class MenuKeyGuard {
   private static long lastPress;
   private static boolean pendingOpen;

   private MenuKeyGuard() {
   }

   public static boolean onKey(int code) {
      if (code == 0 || code != AstralClient.MENU_KEY.getCode()) {
         return false;
      }
      lastPress = System.currentTimeMillis();
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.currentScreen == null) {
         // 1.8.9: MinecraftClient.tick hands this same key event to currentScreen.handleKeyboard() right after
         // KeyBinding.onKeyPressed, so a menu opened here would see the menu key and close itself in the same tick.
         // Open it at the end of the client tick instead (tickOpen), once the event has been fully processed.
         pendingOpen = true;
         return true;
      }
      return false;
   }

   /** v1.5 (called from the END_CLIENT_TICK handler): opens the menu requested by the menu key press this tick. */
   public static void tickOpen(MinecraftClient mc) {
      if (pendingOpen) {
         pendingOpen = false;
         if (mc.currentScreen == null) {
            mc.setScreen(create(null));
         }
      }
   }

   public static Screen create(Screen parent) {
      return Modules.CLIENT.menuHub.get() ? new HomeScreen(parent) : new AstralMenuScreen(parent);
   }

   public static boolean isForeignMenu(Screen s) {
      if (s == null) {
         return false;
      }
      String n = s.getClass().getName().toLowerCase(Locale.ROOT);
      return n.contains("polyfrost") || n.contains("oneconfig") || n.contains("oneclient");
   }

   public static Screen filter(MinecraftClient mc, Screen next) {
      // v1.5: the Astral main menu replaces the vanilla title screen (unless turned off / "Vanilla panorama" chosen)
      if (next != null && next.getClass() == TitleScreen.class && com.astralclient.screen.AstralTitleScreen.wanted()) {
         return new com.astralclient.screen.AstralTitleScreen();
      }
      if (isForeignMenu(next) && System.currentTimeMillis() - lastPress < 500L) {
         Screen cur = mc.currentScreen;
         if (cur instanceof HomeScreen || cur instanceof AstralMenuScreen) {
            return cur;
         }
         return create(cur instanceof TitleScreen || cur instanceof com.astralclient.screen.AstralTitleScreen ? cur : null);
      }
      return next;
   }

   /** v1.5 fallback (called every client tick): a vanilla title screen created inside setScreen(null) is replaced too. */
   public static void tickTitle(MinecraftClient mc) {
      Screen cur = mc.currentScreen;
      if (cur != null && cur.getClass() == TitleScreen.class && com.astralclient.screen.AstralTitleScreen.wanted()) {
         mc.setScreen(new com.astralclient.screen.AstralTitleScreen());
      }
   }
}
