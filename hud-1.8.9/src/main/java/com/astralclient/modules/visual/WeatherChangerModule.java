package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.ModeSetting;

public class WeatherChangerModule extends Module {
    public final ModeSetting weather = this.add(new ModeSetting("weather", 0, "clear", "rain", "thunder"));

    public WeatherChangerModule() {
        super("weatherchanger", Category.VISUAL, false);
    }
}
