package com.astralclient.modules.hud;

import com.astralclient.AstralClient;
import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import net.minecraft.client.MinecraftClient;

public class PlaytimeModule extends TextHudModule {
    public static long sessionStart = System.currentTimeMillis();
    private boolean inWorld;

    public PlaytimeModule() {
        super("playtime", Category.HUD, false, 2, 0, 0, 28);
        this.updateInterval = 1000;
    }

    @Override
    public boolean tickAlways() {
        return true;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        boolean now = mc.world != null;
        if (now && !this.inWorld) {
            sessionStart = System.currentTimeMillis();
        }

        this.inWorld = now;
    }

    @Override
    protected String compute(MinecraftClient mc) {
        long s = (System.currentTimeMillis() - sessionStart) / 1000L;
        long h = s / 3600L;
        long m = s / 60L % 60L;
        long sec = s % 60L;
        String t = h > 0L ? h + "h " + pad(m) + "m " + pad(sec) + "s" : m + "m " + pad(sec) + "s";
        return AstralClient.tr("astralclient.hud.playtime") + ": " + t;
    }

    private static String pad(long v) {
        return v < 10L ? "0" + v : String.valueOf(v);
    }
}
