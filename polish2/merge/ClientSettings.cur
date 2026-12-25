package com.astralclient.config;

import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.StringSetting;
import com.astralclient.setting.KeySetting;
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
   public static final BoolSetting titleBranding = new BoolSetting("titleBranding", true);
   public static final BoolSetting cardDescriptions = new BoolSetting("cardDescriptions", true);
   public static final ColorSetting accent = new ColorSetting("accentColor", -10558721);
   public static final StringSetting favorites = (StringSetting)new StringSetting("favorites", "", 4096).hide();
   public static final List<Setting> SETTINGS = List.of(menuKey, menuHub, blur, animations, titleBranding, cardDescriptions, accent, favorites);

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
