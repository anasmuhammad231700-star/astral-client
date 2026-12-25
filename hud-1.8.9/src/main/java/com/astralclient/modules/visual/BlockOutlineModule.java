package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.NumberSetting;

public class BlockOutlineModule extends Module {
    public final ColorSetting color = this.add(new ColorSetting("color", -14494738));
    public final NumberSetting opacity = this.add(new NumberSetting("opacity", 80.0, 10.0, 100.0, 5.0).suffix("%"));
    public final NumberSetting thickness = this.add(new NumberSetting("thickness", 3.0, 1.0, 10.0, 0.5).suffix("px"));

    public BlockOutlineModule() {
        super("blockoutline", Category.VISUAL, false);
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
