package com.astralclient.config;

import com.astralclient.AstralClient;
import com.astralclient.module.Modules;
import com.astralclient.modules.util.ClientSettingsModule;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.KeySetting;
import com.astralclient.setting.ModeSetting;
import com.astralclient.setting.NumberSetting;
import com.astralclient.setting.Setting;
import com.astralclient.setting.StringSetting;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.option.KeyBinding;

/**
 * 1.8.9 view of the client settings with the 1.21.11 / 26.4 {@code config.ClientSettings} API, so the shared menu code
 * reads the same names on every version. The settings themselves stay in {@link ClientSettingsModule} (saved under
 * "client" in astral-client.json as before); Menu blur lives in the Menu Blur module on 1.8.9.
 */
public final class ClientSettings {
   private static final ClientSettingsModule C = Modules.CLIENT;
   public static final KeyBinding MENU_KEY = AstralClient.MENU_KEY;
   public static final KeySetting menuKey = C.menuKey;
   public static final BoolSetting blur = Modules.MENU_BLUR.blur;
   public static final BoolSetting menuHub = C.menuHub;
   public static final BoolSetting animations = C.animations;
   public static final BoolSetting smoothFont = C.smoothFont;
   public static final BoolSetting titleBranding = C.titleBranding;
   public static final BoolSetting cardDescriptions = C.cardDescriptions;
   public static final ColorSetting accent = C.accent;
   public static final StringSetting favorites = C.favorites;
   public static final ModeSetting menuScale = C.menuScale;
   public static final BoolSetting chromaAccent = C.chromaAccent;
   public static final NumberSetting chromaSpeed = C.chromaSpeed;
   public static final BoolSetting hudShadow = C.hudShadow;
   public static final BoolSetting customMainMenu = C.customMainMenu;
   public static final ModeSetting menuBackground = C.menuBackground;
   public static final BoolSetting menuParallax = C.menuParallax;
   public static final BoolSetting showServerStatus = C.showServerStatus;
   public static final BoolSetting hypixelSafe = C.hypixelSafe;
   public static final BoolSetting astralOptionsScreen = C.astralOptionsScreen;
   public static final BoolSetting astralLoadingScreen = C.astralLoadingScreen;
   /** every client setting in its module order (the menu skips hidden ones) */
   public static final List<Setting> SETTINGS;

   static {
      // same order as 1.21.11 / 26.4, then the 1.8.9-only options
      List<Setting> l = new ArrayList<Setting>();
      Collections.addAll(l, menuKey, menuHub, menuScale, blur, animations, smoothFont, titleBranding, cardDescriptions, accent, chromaAccent, chromaSpeed, hudShadow, customMainMenu, menuBackground, menuParallax, astralOptionsScreen, astralLoadingScreen, showServerStatus, hypixelSafe);
      for (Setting s : C.settings) {
         if (s != C.enabled && !l.contains(s)) {
            l.add(s);
         }
      }
      SETTINGS = Collections.unmodifiableList(l);
   }

   private ClientSettings() {
   }

   public static float menuScaleFactor() {
      return C.menuScaleFactor();
   }

   public static int accentArgb() {
      return C.accentArgb();
   }

   public static void resetToDefaults() {
      C.resetToDefaults();
   }

   public static boolean isFavorite(String id) {
      return ("," + favorites.get() + ",").contains("," + id + ",");
   }

   public static void toggleFavorite(String id) {
      java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<String>();
      for (String x : favorites.get().split(",")) {
         if (!x.trim().isEmpty()) {
            set.add(x.trim());
         }
      }
      if (!set.remove(id)) {
         set.add(id);
      }
      StringBuilder b = new StringBuilder();
      for (String x : set) {
         if (b.length() > 0) {
            b.append(',');
         }
         b.append(x);
      }
      favorites.set(b.toString());
   }
}
