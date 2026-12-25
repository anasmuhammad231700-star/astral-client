package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.NumberSetting;

public class ScoreboardModule extends Module {
    public final BoolSetting hideNumbers = this.add(new BoolSetting("hideNumbers", true));
    public final NumberSetting scale = this.add(new NumberSetting("scale", 1.0, 0.5, 1.5, 0.05).suffix("x"));
    public final BoolSetting background = this.add(new BoolSetting("background", true));
    public final NumberSetting bgOpacity = this.add(new NumberSetting("bgOpacity", 30.0, 0.0, 100.0, 5.0).suffix("%"));

    public ScoreboardModule() {
        super("scoreboard", Category.HUD, false);
    }

    public int bg(int vanilla) {
        if (!this.isEnabled()) {
            return vanilla;
        } else {
            return !this.background.get() ? 0 : (int)(this.bgOpacity.get() * 2.55) << 24;
        }
    }
}
