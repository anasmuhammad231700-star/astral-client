package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.NumberSetting;

public class ItemPhysicsModule extends Module {
    public final NumberSetting spin = this.add(new NumberSetting("spin", 1.0, 0.0, 3.0, 0.25).suffix("x"));

    public ItemPhysicsModule() {
        super("itemphysics", Category.VISUAL, false);
    }
}
