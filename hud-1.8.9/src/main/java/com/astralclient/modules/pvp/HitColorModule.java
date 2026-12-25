package com.astralclient.modules.pvp;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.NumberSetting;

public class HitColorModule extends Module {
    private final ColorSetting color = this.add(new ColorSetting("color", -7643914));
    private final NumberSetting opacity = this.add(new NumberSetting("opacity", 70.0, 10.0, 100.0, 5.0).suffix("%"));

    public HitColorModule() {
        super("hitcolor", Category.PVP, false);
    }

    public float component(int i, float vanilla) {
        if (!this.isEnabled()) {
            return vanilla;
        } else {
            int c = this.color.get();
            switch (i) {
                case 0:
                    return (c >> 16 & 0xFF) / 255.0F;
                case 1:
                    return (c >> 8 & 0xFF) / 255.0F;
                case 2:
                    return (c & 0xFF) / 255.0F;
                default:
                    return (float)(this.opacity.get() / 100.0);
            }
        }
    }
}
