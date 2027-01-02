package com.astralclient.config;

import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.StringSetting;
import com.astralclient.setting.KeySetting;
import com.astralclient.setting.ModeSetting;
import com.astralclient.setting.NumberSetting;
import com.astralclient.setting.Setting;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.util.List;
import net.minecraft.client.KeyMapping;

public final class ClientSettings {
   public static final KeyMapping MENU_KEY = new KeyMapping("key.astralclient.menu", Type.KEYBOARD, com.mojang.blaze3d.platform.InputConstants.KEY_RSHIFT, com.astralclient.util.Keys.CATEGORY);
   public static final KeySetting menuKey = new KeySetting("menuKey", MENU_KEY);
   public static final BoolSetting blur = new BoolSetting("menuBlur", true);
   public static final BoolSetting menuHub = new BoolSetting("menuHub", true);
   public static final BoolSetting animations = new BoolSetting("animations", true);
   /** v1.1 home: smooth Inter font in the Astral menus (off = vanilla pixel font) */
   public static final BoolSetting smoothFont = new BoolSetting("smoothFont", true);
   public static final BoolSetting titleBranding = new BoolSetting("titleBranding", true);
   public static final BoolSetting cardDescriptions = new BoolSetting("cardDescriptions", true);
   /** accent before Dec 2026 (cyan); configs saved before then keep it, new configs start on Astral indigo */
   public static final int LEGACY_ACCENT = -10558721;
   public static final ColorSetting accent = new ColorSetting("accentColor", com.astralclient.setting.ColorSetting.INDIGO);
   public static final StringSetting favorites = (StringSetting)new StringSetting("favorites", "", 4096).hide();
   /** v1.1: size of the Astral menus relative to the automatic scale */
   public static final ModeSetting menuScale = new ModeSetting("menuScale", 0, "scaleNormal", "scaleSmall", "scaleLarge");
   /** v1.1: cycle the accent through the hue wheel (menus + accent-coloured HUD parts) */
   public static final BoolSetting chromaAccent = new BoolSetting("chromaAccent", false);
   public static final NumberSetting chromaSpeed = new NumberSetting("chromaSpeed", 1.0, 0.2, 5.0, 0.1).suffix("x");
   /** v1.1: master switch for HUD text shadows (each module keeps its own shadow option too) */
   public static final BoolSetting hudShadow = new BoolSetting("hudTextShadow", true);
   /** v1.5: Astral main menu (title screen) and its background; "bgVanilla" keeps the vanilla title screen */
   public static final BoolSetting customMainMenu = new BoolSetting("customMainMenu", true);
   public static final ModeSetting menuBackground = new ModeSetting("menuBackground", 0, "bgNebula", "bgNight", "bgObsidian", "bgGradient", "bgVanilla");
   public static final BoolSetting menuParallax = new BoolSetting("menuParallax", true);
   /** v1.6: write the multiplayer server host into astral/status.json (Discord Rich Presence / friends) */
   public static final BoolSetting showServerStatus = new BoolSetting("showServerStatus", true);
   /** v1.6: pause modules that Hypixel's Allowed Modifications policy does not allow while connected to Hypixel */
   public static final BoolSetting hypixelSafe = new BoolSetting("hypixelSafe", true);
   /** v1.6.4: vanilla Options screens drawn with the Astral design system (all vanilla options kept) */
   public static final BoolSetting astralOptionsScreen = new BoolSetting("astralOptionsScreen", true);
   /** v1.6.4: Astral loading screen instead of the Mojang Studios logo while resources load */
   public static final BoolSetting astralLoadingScreen = new BoolSetting("astralLoadingScreen", true);
   public static final List<Setting> SETTINGS = List.of(
      menuKey, menuHub, menuScale, blur, animations, smoothFont, titleBranding, cardDescriptions, accent, chromaAccent, chromaSpeed, hudShadow,
      customMainMenu, menuBackground, menuParallax, astralOptionsScreen, astralLoadingScreen, showServerStatus, hypixelSafe, favorites
   );

   public static float menuScaleFactor() {
      return switch (menuScale.index()) {
         case 1 -> 0.85F;
         case 2 -> 1.2F;
         default -> 1.0F;
      };
   }

   /** The accent as opaque ARGB: the saved colour, or a slow hue cycle when Chroma accent is on. */
   public static int accentArgb() {
      if (!chromaAccent.get()) {
         return accent.get() | 0xFF000000;
      }

      double t = System.nanoTime() / 1.0E9 * 0.08 * chromaSpeed.get();
      return hsv((float)(t - Math.floor(t)), 0.55F, 1.0F);
   }

   private static int hsv(float h, float s, float v) {
      float r = Math.abs(h * 6.0F - 3.0F) - 1.0F;
      float g = 2.0F - Math.abs(h * 6.0F - 2.0F);
      float b = 2.0F - Math.abs(h * 6.0F - 4.0F);
      r = v * (1.0F - s + s * Math.max(0.0F, Math.min(1.0F, r)));
      g = v * (1.0F - s + s * Math.max(0.0F, Math.min(1.0F, g)));
      b = v * (1.0F - s + s * Math.max(0.0F, Math.min(1.0F, b)));
      return 0xFF000000 | Math.round(r * 255.0F) << 16 | Math.round(g * 255.0F) << 8 | Math.round(b * 255.0F);
   }

   /** Puts every client setting except the menu key and favourites back to its default. */
   public static void resetToDefaults() {
      for (Setting s : SETTINGS) {
         if (s != menuKey && s != favorites) {
            s.reset();
         }
      }
   }


   public static boolean isFavorite(String id) {
      return ("," + favorites.get() + ",").contains("," + id + ",");
   }

   public static void toggleFavorite(String id) {
      java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
      for (String x : favorites.get().split(",")) {
         if (!x.isBlank()) {
            set.add(x.trim());
         }
      }
      if (!set.remove(id)) {
         set.add(id);
      }
      favorites.set(String.join(",", set));
   }

   private ClientSettings() {
   }
}
