package com.astralclient.modules.pvp;

import com.astralclient.module.Category;
import com.astralclient.module.Module;

/** Uses the interpolated body look vector for the local player instead of the lagging head yaw (1.8.9 MouseDelayFix). */
public class MouseDelayFixModule extends Module {
    public MouseDelayFixModule() {
        super("mousedelayfix", Category.PVP, false);
    }
}
