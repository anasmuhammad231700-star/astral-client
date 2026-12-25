package com.astralclient.modules.util;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.NumberSetting;

public class ScrollTooltipsModule extends Module {
    public final NumberSetting speed = this.add(new NumberSetting("speed", 12.0, 4.0, 40.0, 2.0).suffix("px"));
    public int offset;
    public boolean shownLastFrame;
    public Object lastStack;

    public ScrollTooltipsModule() {
        super("scrolltooltips", Category.UTILITY, false);
    }
}
