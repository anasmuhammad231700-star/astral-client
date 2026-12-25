package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ModeSetting;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;

public class ClockModule extends TextHudModule {
    private static final DateTimeFormatter H24 = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter H24S = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter H12 = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter H12S = DateTimeFormatter.ofPattern("h:mm:ss a", Locale.ENGLISH);
    private final ModeSetting format = this.add(new ModeSetting("timeFormat", 0, "h24", "h12"));
    private final BoolSetting seconds = this.add(new BoolSetting("seconds", false));

    public ClockModule() {
        super("clock", Category.HUD, false, 2, 0, 0, 0);
        this.updateInterval = 500;
    }

    @Override
    protected String compute(MinecraftClient mc) {
        boolean s = this.seconds.get();
        DateTimeFormatter f = this.format.is("h12") ? (s ? H12S : H12) : (s ? H24S : H24);
        return LocalTime.now().format(f);
    }
}
