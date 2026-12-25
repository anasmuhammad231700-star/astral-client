package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.NumberSetting;

public class TimeChangerModule extends Module {
    public final NumberSetting time = this.add(new NumberSetting("time", 6000.0, 0.0, 24000.0, 250.0));
    public static boolean bypass;

    public TimeChangerModule() {
        super("timechanger", Category.VISUAL, false);
    }
}
