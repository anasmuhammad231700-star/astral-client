package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.NumberSetting;

public class FovModule extends Module {
    public final BoolSetting customFov = this.add(new BoolSetting("customFov", false));
    public final NumberSetting fov = this.add(new NumberSetting("fov", 90.0, 30.0, 120.0, 1.0).suffix("°"));
    public final BoolSetting dynamicFov = this.add(new BoolSetting("dynamicFov", false));
    public final BoolSetting keepBow = this.add(new BoolSetting("keepBow", true));

    public FovModule() {
        super("fov", Category.VISUAL, false);
    }
}
