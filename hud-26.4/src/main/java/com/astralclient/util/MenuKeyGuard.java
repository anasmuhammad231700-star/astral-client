package com.astralclient.util;

import com.astralclient.config.ClientSettings;
import com.astralclient.screen.AstralMenuScreen;
import com.astralclient.screen.HomeScreen;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

/**
 * v1.5: Astral owns the menu key (Right Shift by default). The key is handled before any other mod sees it
 * (KeyboardHandlerMixin, HEAD) and, as a second line of defence, a third-party menu screen (OneConfig / OneClient by
 * Polyfrost, or any other mod bound to the same key) that tries to open right after the key press is replaced by ours.
 */
public final class MenuKeyGuard {
   private static long lastPress;

   private MenuKeyGuard() {
   }

   /** true when the press was handled (Astral menu opened); the key event is then consumed. */
   public static boolean onKey(Minecraft mc, boolean menuKey) {
      if (!menuKey) {
         return false;
      }
      lastPress = System.currentTimeMillis();
      if (mc.gui.screen() == null || mc.gui.screen() instanceof TitleScreen || mc.gui.screen() instanceof com.astralclient.screen.AstralTitleScreen) {
         mc.gui.setScreen(create(mc.gui.screen()));
         return true;
      }
      return false;
   }

   public static Screen create(Screen parent) {
      return ClientSettings.menuHub.get() ? new HomeScreen(parent) : new AstralMenuScreen(parent);
   }

   public static boolean isForeignMenu(Screen s) {
      if (s == null) {
         return false;
      }
      String n = s.getClass().getName().toLowerCase(Locale.ROOT);
      return n.contains("polyfrost") || n.contains("oneconfig") || n.contains("oneclient");
   }

   /** Minecraft.setScreen argument filter: a foreign menu opened by the same key press becomes the Astral menu. */
   public static Screen filter(Minecraft mc, Screen next) {
      // v1.5: the Astral main menu replaces the vanilla title screen (unless turned off / "Vanilla panorama" chosen)
      if (next instanceof TitleScreen && next.getClass() == TitleScreen.class && com.astralclient.screen.AstralTitleScreen.wanted()) {
         return new com.astralclient.screen.AstralTitleScreen();
      }
      if (isForeignMenu(next) && System.currentTimeMillis() - lastPress < 500L) {
         Screen cur = mc.gui.screen();
         if (cur instanceof HomeScreen || cur instanceof AstralMenuScreen) {
            return cur;
         }
         return create(cur instanceof TitleScreen || cur instanceof com.astralclient.screen.AstralTitleScreen ? cur : null);
      }
      return next;
   }

   /** v1.5 fallback (called every client tick): a vanilla title screen created inside setScreen(null) is replaced too. */
   public static void tickTitle(Minecraft mc) {
      Screen cur = mc.gui.screen();
      if (cur != null && cur.getClass() == TitleScreen.class && com.astralclient.screen.AstralTitleScreen.wanted()) {
         mc.gui.setScreen(new com.astralclient.screen.AstralTitleScreen());
      }
   }
}
