package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.NumberSetting;

public class Items2DModule extends Module {
   public final NumberSetting size = this.add(new NumberSetting("size", 1.0, 0.5, 2.0, 0.05).suffix("x"));

   public Items2DModule() {
      super("items2d", Category.VISUAL, false);
   }
}
