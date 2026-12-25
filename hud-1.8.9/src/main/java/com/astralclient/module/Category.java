package com.astralclient.module;

public enum Category {
    HUD("hud", "layers"),
    PVP("pvp", "sword"),
    VISUAL("visual", "eye"),
    UTILITY("utility", "gear"),
    PERFORMANCE("performance", "bolt"),
    HYPIXEL("hypixel", "crown");

    public final String id;
    public final String icon;

    private Category(String id, String icon) {
        this.id = id;
        this.icon = icon;
    }

    public String nameKey() {
        return "astralclient.category." + this.id;
    }
}
