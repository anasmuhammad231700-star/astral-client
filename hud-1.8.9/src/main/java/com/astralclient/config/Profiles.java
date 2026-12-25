package com.astralclient.config;

import com.astralclient.module.Module;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map.Entry;

public final class Profiles {
    public static final List<Profiles.Profile> LIST = new ArrayList<>();
    private static int active;

    private Profiles() {
    }

    public static int active() {
        return Math.max(0, Math.min(active, LIST.size() - 1));
    }

    private static JsonObject copy(JsonObject o) {
        return new JsonParser().parse(o.toString()).getAsJsonObject();
    }

    static void load(JsonObject root, JsonObject current) {
        LIST.clear();
        active = 0;
        if (root != null && root.has("profiles") && root.get("profiles").isJsonObject()) {
            JsonObject p = root.getAsJsonObject("profiles");
            if (p.has("list")) {
                for (JsonElement e : p.getAsJsonArray("list")) {
                    if (e.isJsonObject()) {
                        JsonObject o = e.getAsJsonObject();
                        String name = o.has("name") ? o.get("name").getAsString() : "Profile";
                        JsonObject mods = o.has("modules") && o.get("modules").isJsonObject() ? o.getAsJsonObject("modules") : copy(current);
                        LIST.add(new Profiles.Profile(name, mods));
                    }
                }
            }

            if (p.has("active")) {
                active = p.get("active").getAsInt();
            }
        }

        if (LIST.isEmpty()) {
            LIST.add(new Profiles.Profile("Default", copy(current)));
            LIST.add(
                new Profiles.Profile(
                    "PvP",
                    preset(
                        current,
                        true,
                        "fps",
                        "cps",
                        "keystrokes",
                        "armor",
                        "potions",
                        "togglesprint",
                        "reach",
                        "combo",
                        "crosshair",
                        "hitcolor",
                        "nohurtcam",
                        "lowfire",
                        "oldanimations",
                        "cooldowns"
                    )
                )
            );
            LIST.add(new Profiles.Profile("FPS", preset(current, false, "fps", "memory", "fullbright", "lowfire", "particles", "items2d", "performance")));
        }

        active = active();
    }

    private static JsonObject preset(JsonObject current, boolean keepOthers, String... on) {
        JsonObject c = copy(current);
        Set<String> ids = new HashSet<>(Arrays.asList(on));

        for (Entry<String, JsonElement> e : c.entrySet()) {
            if (e.getValue().isJsonObject()) {
                JsonObject o = e.getValue().getAsJsonObject();
                if (ids.contains(e.getKey())) {
                    o.addProperty("enabled", true);
                } else if (!keepOthers && !"watermark".equals(e.getKey())) {
                    o.addProperty("enabled", false);
                }
            }
        }

        return c;
    }

    static JsonObject save(JsonObject current) {
        if (!LIST.isEmpty()) {
            LIST.get(active()).modules = copy(current);
        }

        JsonObject p = new JsonObject();
        p.addProperty("active", active());
        JsonArray arr = new JsonArray();

        for (Profiles.Profile pr : LIST) {
            JsonObject o = new JsonObject();
            o.addProperty("name", pr.name);
            o.add("modules", pr.modules);
            arr.add(o);
        }

        p.add("list", arr);
        return p;
    }

    public static void switchTo(int i) {
        if (i >= 0 && i < LIST.size() && i != active()) {
            LIST.get(active()).modules = AstralConfig.modulesJson();
            active = i;
            AstralConfig.applyModules(LIST.get(i).modules);
            AstralConfig.save();
        }
    }

    public static int saveAsNew(String base) {
        LIST.get(active()).modules = AstralConfig.modulesJson();
        String name = base;

        for (int n = 2; exists(name); n++) {
            name = base + " " + n;
        }

        LIST.add(new Profiles.Profile(name, AstralConfig.modulesJson()));
        active = LIST.size() - 1;
        AstralConfig.save();
        return active;
    }

    private static boolean exists(String name) {
        for (Profiles.Profile p : LIST) {
            if (p.name.equalsIgnoreCase(name)) {
                return true;
            }
        }

        return false;
    }

    public static void rename(int i, String name) {
        name = name == null ? "" : name.trim();
        if (i >= 0 && i < LIST.size() && !name.isEmpty()) {
            LIST.get(i).name = name.length() > 20 ? name.substring(0, 20) : name;
            AstralConfig.save();
        }
    }

    public static void delete(int i) {
        if (LIST.size() > 1 && i >= 0 && i < LIST.size()) {
            boolean wasActive = i == active();
            if (!wasActive) {
                LIST.get(active()).modules = AstralConfig.modulesJson();
            }

            LIST.remove(i);
            if (i < active || active >= LIST.size()) {
                active = Math.max(0, active - 1);
            }

            if (wasActive) {
                AstralConfig.applyModules(LIST.get(active()).modules);
            }

            AstralConfig.save();
        }
    }

    static boolean included(Module m) {
        return m.listed();
    }

    public static final class Profile {
        public String name;
        public JsonObject modules;

        Profile(String name, JsonObject modules) {
            this.name = name;
            this.modules = modules;
        }
    }
}
