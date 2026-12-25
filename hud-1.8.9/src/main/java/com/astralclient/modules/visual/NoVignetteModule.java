package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;

/** Disables the dark vanilla screen-edge vignette. */
public class NoVignetteModule extends Module {
    public NoVignetteModule() {
        super("novignette", Category.VISUAL, false);
    }
}
