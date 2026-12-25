package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;

/** Removes atmospheric (and optionally render-distance) fog. Blindness/Darkness are never touched. */
public class NoFogModule extends Module {
   public final BoolSetting distanceFog = this.add(new BoolSetting("removeDistanceFog", false));

   public NoFogModule() {
      super("nofog", Category.VISUAL, false);
   }
}
