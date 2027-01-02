package com.astralclient.config;

import com.astralclient.AstralClient;
import com.astralclient.cosmetics.Cosmetics;
import com.astralclient.module.HudModule;
import com.astralclient.module.Module;
import com.astralclient.module.Modules;
import com.astralclient.modules.util.WaypointsModule;
import com.astralclient.setting.KeySetting;
import com.astralclient.setting.Setting;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

public final class AstralConfig {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   public static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("astral-client.json");
   private static final Path LEGACY = FabricLoader.getInstance().getConfigDir().resolve("astralclient.json");

   private AstralConfig() {
   }

   public static void load() {
      loadInner();
      com.astralclient.util.AstralSplash.configLoaded = true;
      if (Profiles.LIST.isEmpty()) {
         Profiles.load(null, modulesJson());
      }
   }

   private static void loadInner() {
      try {
         if (Files.exists(FILE)) {
            JsonObject root = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            JsonObject mods = root.has("modules") ? root.getAsJsonObject("modules") : new JsonObject();

            for (Module m : Modules.ALL) {
               if (mods.has(m.id)) {
                  JsonObject o = mods.getAsJsonObject(m.id);
                  if (o.has("enabled")) {
                     m.enabled.load(o.get("enabled"));
                  }

                  JsonObject s = o.has("settings") ? o.getAsJsonObject("settings") : new JsonObject();

                  for (Setting st : m.settings) {
                     if (s.has(st.id)) {
                        st.load(s.get(st.id));
                     }
                  }
               }
            }

            Profiles.load(root, modulesJson());
            loadGroup(root, "cosmetics", Cosmetics.SETTINGS);
            loadGroup(root, "client", ClientSettings.SETTINGS);
            migrateMainMenu(root);
            if (!root.has("client") || !root.get("client").isJsonObject() || !root.getAsJsonObject("client").has(ClientSettings.accent.id)) {
               // existing config written before accentColor was saved: keep the accent it always had (indigo is for new configs only)
               ClientSettings.accent.set(ClientSettings.LEGACY_ACCENT);
            }
            WaypointsModule.WAYPOINTS.clear();
            if (root.has("waypoints")) {
               for (JsonElement e : root.getAsJsonArray("waypoints")) {
                  Waypoint w = (Waypoint)GSON.fromJson(e, Waypoint.class);
                  if (w != null) {
                     WaypointsModule.WAYPOINTS.add(w);
                  }
               }
            }
         } else if (Files.exists(LEGACY)) {
            JsonObject o = JsonParser.parseString(Files.readString(LEGACY)).getAsJsonObject();
            legacy(o, "watermark", Modules.WATERMARK);
            legacy(o, "fps", Modules.FPS);
            legacy(o, "cps", Modules.CPS);
            legacy(o, "keystrokes", Modules.KEYSTROKES);
            legacy(o, "coords", Modules.COORDS);
            legacy(o, "armor", Modules.ARMOR);
            ClientSettings.accent.set(ClientSettings.LEGACY_ACCENT);
            save();
         }
      } catch (Exception var8) {
         Profiles.LIST.clear();
         AstralClient.LOGGER.warn("Config Astral non leggibile, uso i valori predefiniti", var8);
      }
   }

   /** v1.6.2: configs saved before mod 0.7.1 get the Astral main menu back once (see MenuMigration). */
   private static void migrateMainMenu(JsonObject root) {
      String saved = root.has("version") && root.get("version").isJsonPrimitive() ? root.get("version").getAsString() : null;
      boolean on = MenuMigration.mainMenuAfterLoad(saved, ClientSettings.customMainMenu.get());
      if (on != ClientSettings.customMainMenu.get()) {
         ClientSettings.customMainMenu.set(on);
         AstralClient.LOGGER.info("Astral: main menu switched back on (config saved by {})", saved);
      }
   }

   private static void loadGroup(JsonObject root, String key, List<Setting> settings) {
      if (root.has(key) && root.get(key).isJsonObject()) {
         JsonObject o = root.getAsJsonObject(key);

         for (Setting st : settings) {
            if (o.has(st.id)) {
               st.load(o.get(st.id));
            }
         }
      }
   }

   private static JsonObject saveGroup(List<Setting> settings) {
      JsonObject o = new JsonObject();

      for (Setting st : settings) {
         o.add(st.id, st.save());
      }

      return o;
   }

   private static void legacy(JsonObject o, String key, Module m) {
      if (o.has(key)) {
         m.enabled.load(o.get(key));
      }
   }

   public static JsonObject modulesJson() {
      JsonObject mods = new JsonObject();

      for (Module m : Modules.ALL) {
         if (Profiles.included(m)) {
            JsonObject o = new JsonObject();
            o.add("enabled", m.enabled.save());
            JsonObject s = new JsonObject();

            for (Setting st : m.settings) {
               s.add(st.id, st.save());
            }

            o.add("settings", s);
            mods.add(m.id, o);
         }
      }

      return mods;
   }

   public static void applyModules(JsonObject mods) {
      for (Module m : Modules.ALL) {
         if (Profiles.included(m)) {
            JsonObject o = mods != null && mods.has(m.id) && mods.get(m.id).isJsonObject() ? mods.getAsJsonObject(m.id) : null;
            if (o == null) {
               m.resetSettings();
               m.enabled.reset();
            } else {
               JsonObject s = o.has("settings") && o.get("settings").isJsonObject() ? o.getAsJsonObject("settings") : new JsonObject();

               for (Setting st : m.settings) {
                  if (s.has(st.id)) {
                     st.load(s.get(st.id));
                  } else {
                     st.reset();
                  }
               }

               m.enabled.set(o.has("enabled") ? o.get("enabled").getAsBoolean() : m.enabled.def);
            }
         }
      }

      applyKeys();

      for (HudModule h : Modules.HUD) {
         h.forceRefresh();
      }
   }

   public static void applyKeys() {
      for (Module m : Modules.ALL) {
         for (Setting s : m.settings) {
            if (s instanceof KeySetting k) {
               k.applyPending();
            }
         }
      }

      for (Setting sx : Cosmetics.SETTINGS) {
         if (sx instanceof KeySetting k) {
            k.applyPending();
         }
      }

      for (Setting sxx : ClientSettings.SETTINGS) {
         if (sxx instanceof KeySetting k) {
            k.applyPending();
         }
      }
      com.astralclient.util.Keys.sanitizeUnbound(net.minecraft.client.Minecraft.getInstance().options);
   }

   public static void save() {
      try {
         JsonObject root = new JsonObject();
         root.addProperty("version", AstralClient.VERSION);
         JsonObject mods = new JsonObject();

         for (Module m : Modules.ALL) {
            JsonObject o = new JsonObject();
            o.add("enabled", m.enabled.save());
            JsonObject s = new JsonObject();

            for (Setting st : m.settings) {
               s.add(st.id, st.save());
            }

            o.add("settings", s);
            mods.add(m.id, o);
         }

         root.add("modules", mods);
         root.add("profiles", Profiles.save(modulesJson()));
         root.add("cosmetics", saveGroup(Cosmetics.SETTINGS));
         root.add("client", saveGroup(ClientSettings.SETTINGS));
         JsonArray wps = new JsonArray();

         for (Waypoint w : WaypointsModule.WAYPOINTS) {
            wps.add(GSON.toJsonTree(w));
         }

         root.add("waypoints", wps);
         Files.createDirectories(FILE.getParent());
         Files.writeString(FILE, GSON.toJson(root));
      } catch (Exception var8) {
         AstralClient.LOGGER.warn("Impossibile salvare la config Astral", var8);
      }
   }
}
