package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;

/** Hide parts of the vanilla HUD (hotbar, XP level number, held item name, hearts/hunger). */
public class VanillaHudModule extends Module {
    public final BoolSetting hideHotbar = this.add(new BoolSetting("hideHotbar", false));
    public final BoolSetting hideXpNumber = this.add(new BoolSetting("hideXpNumber", true));
    public final BoolSetting hideItemName = this.add(new BoolSetting("hideItemName", false));
    public final BoolSetting hideStatusBars = this.add(new BoolSetting("hideStatusBars", false));

    public VanillaHudModule() {
        super("vanillahud", Category.HUD, false);
    }

    public boolean on(BoolSetting s) {
        return this.isEnabled() && s.get();
    }
}
