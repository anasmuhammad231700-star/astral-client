package com.astralclient.cosmetics;

/**
 * Astral Collection ids (plain Java, no Minecraft classes, safe from the sync thread).
 * Must match the worker whitelists (COSMETICS_SPEC.md section 1). Index 0 is always "none".
 */
public final class CosmeticIds {
    public static final String[] HATS = new String[]{
        "none", "bandana_paisley", "bandana_onyx", "bandana_bluecamo", "bandana_tricolore", "snapback_nightfall", "snapback_sandstone"
    };
    public static final String[] BODIES = new String[]{"none", "backpack_trailblazer", "backpack_nebula", "necklace_star"};
    public static final String[] AURAS = new String[]{"none", "aura_stardust", "aura_ember"};

    public static final int AURA_STARDUST = 1;
    public static final int AURA_EMBER = 2;
    public static final int BODY_NECKLACE = 3;

    private CosmeticIds() {
    }

    /** Index of id in ids, 0 ("none") for null / unknown ids. */
    public static int index(String[] ids, String id) {
        if (id == null) {
            return 0;
        }
        for (int i = 1; i < ids.length; i++) {
            if (ids[i].equals(id)) {
                return i;
            }
        }
        return 0;
    }

    public static boolean isBandana(int hat) {
        return hat >= 1 && hat <= 4;
    }

    public static boolean isSnapback(int hat) {
        return hat == 5 || hat == 6;
    }

    public static boolean isBackpack(int body) {
        return body == 1 || body == 2;
    }
}
