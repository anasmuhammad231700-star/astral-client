package com.astralclient.modules.pvp;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.NumberSetting;

public class LowShieldModule extends Module {
   public final NumberSetting offset = this.add(new NumberSetting("offset", 0.2, 0.0, 0.5, 0.05));

   public LowShieldModule() {
      super("lowshield", Category.PVP, false);
   }
}
