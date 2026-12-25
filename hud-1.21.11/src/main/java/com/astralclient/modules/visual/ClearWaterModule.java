package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.NumberSetting;

public class ClearWaterModule extends Module {
   public final NumberSetting clarity = this.add(new NumberSetting("clarity", 1.0, 0.1, 1.0, 0.05));
   public final BoolSetting hideOverlay = this.add(new BoolSetting("hideOverlay", true));

   public ClearWaterModule() {
      super("clearwater", Category.VISUAL, false);
   }
}
