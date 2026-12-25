package com.astralclient.modules.pvp;

import com.astralclient.module.Category;
import com.astralclient.module.Module;

/** Removes the 10-tick attack cooldown vanilla 1.8.9 adds after a missed click. */
public class HitDelayFixModule extends Module {
    public HitDelayFixModule() {
        super("hitdelayfix", Category.PVP, false);
    }
}
