package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.NumberSetting;

public class FullbrightModule extends Module {
    public final NumberSetting gamma = this.add(new NumberSetting("gamma", 15.0, 1.0, 15.0, 1.0));

    public FullbrightModule() {
        super("fullbright", Category.VISUAL, false);
    }
}
