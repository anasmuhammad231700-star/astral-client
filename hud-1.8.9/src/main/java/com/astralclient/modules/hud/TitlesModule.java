package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.NumberSetting;

public class TitlesModule extends Module {
    public final NumberSetting scale = this.add(new NumberSetting("scale", 0.75, 0.25, 2.0, 0.05).suffix("x"));
    public final BoolSetting hide = this.add(new BoolSetting("hide", false));

    public TitlesModule() {
        super("titles", Category.HUD, false);
    }

    public float factor() {
        return !this.isEnabled() ? 1.0F : (this.hide.get() ? 0.0F : this.scale.getF());
    }
}
