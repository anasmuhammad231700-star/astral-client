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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public final class AstralConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    public static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("astral-client.json");

    private AstralConfig() {
    }

    public static void load() {
        loadInner();
        com.astralclient.gui.AstralSplash.configLoaded = true;
        if (Profiles.LIST.isEmpty()) {
            Profiles.load(null, modulesJson());
        }
    }

    private static void loadInner() {
        try {
            if (!Files.exists(FILE)) {
                return;
            }

            String raw = new String(Files.readAllBytes(FILE), StandardCharsets.UTF_8);
            JsonObject root = new JsonParser().parse(raw).getAsJsonObject();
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
            // v1.6.2: configs saved before mod 0.7.1 get the Astral main menu back once (see MenuMigration)
            String savedVersion = root.has("version") && root.get("version").isJsonPrimitive() ? root.get("version").getAsString() : null;
            boolean menuOn = MenuMigration.mainMenuAfterLoad(savedVersion, ClientSettings.customMainMenu.get());
            if (menuOn != ClientSettings.customMainMenu.get()) {
                ClientSettings.customMainMenu.set(menuOn);
                AstralClient.LOGGER.info("Astral: main menu switched back on (config saved by " + savedVersion + ")");
            }
            if (root.has("cosmetics")) {
                JsonObject c = root.getAsJsonObject("cosmetics");

                for (Setting stx : Cosmetics.SETTINGS) {
                    if (c.has(stx.id)) {
                        stx.load(c.get(stx.id));
                    }
                }
            }

            WaypointsModule.WAYPOINTS.clear();
            if (root.has("waypoints")) {
                for (JsonElement e : root.getAsJsonArray("waypoints")) {
                    Waypoint w = GSON.fromJson(e, Waypoint.class);
                    if (w != null) {
                        WaypointsModule.WAYPOINTS.add(w);
                    }
                }
            }
        } catch (Exception var9) {
            AstralClient.LOGGER.warn("Config Astral non leggibile, uso i valori predefiniti", var9);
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
                if (s instanceof KeySetting) {
                    ((KeySetting)s).applyPending();
                }
            }
        }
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
            JsonObject cos = new JsonObject();

            for (Setting st : Cosmetics.SETTINGS) {
                cos.add(st.id, st.save());
            }

            root.add("cosmetics", cos);
            JsonArray wps = new JsonArray();

            for (Waypoint w : WaypointsModule.WAYPOINTS) {
                wps.add(GSON.toJsonTree(w));
            }

            root.add("waypoints", wps);
            Files.createDirectories(FILE.getParent());
            Files.write(FILE, GSON.toJson((JsonElement)root).getBytes(StandardCharsets.UTF_8));
        } catch (Exception var8) {
            AstralClient.LOGGER.warn("Impossibile salvare la config Astral", var8);
        }
    }
}
