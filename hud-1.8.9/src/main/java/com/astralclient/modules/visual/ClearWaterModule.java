package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.NumberSetting;

/** Removes the thick underwater fog. */
public class ClearWaterModule extends Module {
    public final NumberSetting distance = this.add(new NumberSetting("waterDistance", 64.0, 8.0, 256.0, 8.0));

    public ClearWaterModule() {
        super("clearwater", Category.VISUAL, false);
    }
}
