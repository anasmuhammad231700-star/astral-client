package com.astralclient.module;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public final class ModuleTags {
    private static final Set<String> NEW = set(
        "stats", "lightlevel", "vanillahud", "lowhealth", "hitdelayfix", "mousedelayfix",
        "motionblur", "clearwater", "novignette", "nopumpkin", "borderless", "wavycapes",
        "matchstats", "hypixelstats"
    );
    private static final Set<String> SERVER = set(
        "ping", "server", "scoreboard", "bossbar", "titles", "tabeditor", "autogg", "autotext", "autotip", "nickhider", "chat", "hypixelstats"
    );
    private static final Set<String> FPS = set(
        "fps", "memory", "fullbright", "particles", "lowfire", "items2d", "shinypots", "timechanger", "weatherchanger", "performance", "menublur"
    );
    private static final Set<String> MECHANIC = set(
        "togglesprint",
        "zoom",
        "freelook",
        "snaplook",
        "crosshair",
        "hitcolor",
        "nohurtcam",
        "reach",
        "combo",
        "cooldowns",
        "oldanimations",
        "hitbox",
        "chunkborders",
        "waypoints",
        "screenshot",
        "scrolltooltips",
        "itemphysics",
        "nametag",
        "tnttimer",
        "lowshield",
        "fov",
        "blockoutline",
        "keystrokes",
        "cps"
    );

    private ModuleTags() {
    }

    private static Set<String> set(String... s) {
        return new HashSet<>(Arrays.asList(s));
    }

    public static boolean isNew(Module m) {
        return NEW.contains(m.id);
    }

    private static String favSrc;
    private static final Set<String> FAV = new HashSet<>();

    /** Parsed once per change of the favorites string (the menu asks for every card every frame). */
    public static boolean isFavorite(Module m) {
        String f = Modules.CLIENT.favorites.get();
        if (f != favSrc) {
            favSrc = f;
            FAV.clear();
            if (f != null) {
                for (String s : f.split(",")) {
                    if (!s.trim().isEmpty()) {
                        FAV.add(s.trim());
                    }
                }
            }
        }
        return FAV.contains(m.id);
    }

    public static void toggleFavorite(Module m) {
        java.util.LinkedHashSet<String> ids = new java.util.LinkedHashSet<>();
        for (String s : Modules.CLIENT.favorites.get().split(",")) if (!s.trim().isEmpty()) ids.add(s.trim());
        if (!ids.remove(m.id)) ids.add(m.id);
        Modules.CLIENT.favorites.set(String.join(",", ids));
        com.astralclient.config.AstralConfig.save();
    }

    public static boolean matches(Module m, ModuleTags.Filter f) {
        switch (f) {
            case ALL:
                return true;
            case FAVORITES:
                return isFavorite(m);
            case NEW:
                return NEW.contains(m.id);
            case HUD:
                return m instanceof HudModule || m.category == Category.HUD;
            case PVP:
                return m.category == Category.PVP || MECHANIC.contains(m.id) && !(m instanceof HudModule) && m.category != Category.VISUAL && m.category != Category.UTILITY;
            case VISUAL:
                return m.category == Category.VISUAL;
            case UTILITY:
                return m.category == Category.UTILITY || m.category == Category.HYPIXEL;
            case PERFORMANCE:
                return m.category == Category.PERFORMANCE || FPS.contains(m.id) && !(m instanceof HudModule);
            default:
                return true;
        }
    }

    public static enum Filter {
        ALL("all"),
        FAVORITES("favorites"),
        NEW("new"),
        HUD("hud"),
        PVP("pvp"),
        VISUAL("visual"),
        UTILITY("utility"),
        PERFORMANCE("performance");

        public final String id;

        private Filter(String id) {
            this.id = id;
        }

        public String nameKey() {
            return "astralclient.filter." + this.id;
        }
    }
}
