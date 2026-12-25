package com.astralclient.modules.util;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ModeSetting;

public class ChatTweaksModule extends Module {
    public final BoolSetting timestamps = this.add(new BoolSetting("timestamps", true));
    public final ModeSetting timeFormat = this.add(new ModeSetting("timeFormat", 0, "h24", "h12"));
    public final BoolSetting seconds = this.add(new BoolSetting("seconds", false));
    public final BoolSetting compact = this.add(new BoolSetting("compact", true));
    public final BoolSetting noBackground = this.add(new BoolSetting("noBackground", false));

    public ChatTweaksModule() {
        super("chat", Category.UTILITY, false);
    }
}
