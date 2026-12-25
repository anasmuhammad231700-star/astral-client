package com.astralclient.modules.pvp;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.NumberSetting;

public class LowFireModule extends Module {
    public final NumberSetting offset = this.add(new NumberSetting("offset", 0.3, 0.0, 0.6, 0.05));

    public LowFireModule() {
        super("lowfire", Category.PVP, false);
    }
}
