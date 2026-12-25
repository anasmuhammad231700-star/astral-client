package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import com.astralclient.setting.KeySetting;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;

public class StopwatchModule extends TextHudModule {
    public static final KeyBinding KEY = new KeyBinding("key.astralclient.stopwatch", 0, "key.categories.astralclient");
    public static final KeyBinding RESET = new KeyBinding("key.astralclient.stopwatchReset", 0, "key.categories.astralclient");
    public final KeySetting key = this.add(new KeySetting("key", KEY));
    public final KeySetting resetKey = this.add(new KeySetting("resetKey", RESET));
    private long start;
    private long accumulated;
    private boolean running;

    public StopwatchModule() {
        super("stopwatch", Category.HUD, false, 1, 0, 0, 40);
        this.updateInterval = 50;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        while (KEY.wasPressed()) {
            this.toggleRun();
        }

        while (RESET.wasPressed()) {
            this.running = false;
            this.accumulated = 0L;
        }
    }

    public void toggleRun() {
        long now = System.currentTimeMillis();
        if (this.running) {
            this.accumulated = this.accumulated + (now - this.start);
            this.running = false;
        } else {
            this.start = now;
            this.running = true;
        }
    }

    @Override
    protected String compute(MinecraftClient mc) {
        long ms = this.accumulated + (this.running ? System.currentTimeMillis() - this.start : 0L);
        long m = ms / 60000L;
        long s = ms / 1000L % 60L;
        long cs = ms / 10L % 100L;
        return String.format(Locale.ROOT, "%s %02d:%02d.%02d", this.running ? "»" : "■", m, s, cs);
    }
}
