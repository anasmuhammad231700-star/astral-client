package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.NumberSetting;

public class FovModule extends Module {
   public final NumberSetting effects = this.add(new NumberSetting("effects", 100.0, 0.0, 150.0, 5.0).suffix("%"));
   public final BoolSetting customFov = this.add(new BoolSetting("customFov", false));
   public final NumberSetting fov = this.add(new NumberSetting("fov", 90.0, 30.0, 120.0, 1.0).suffix("°"));

   public FovModule() {
      super("fov", Category.VISUAL, false);
   }

   public float applyMultiplier(float m) {
      return !this.isEnabled() ? m : 1.0F + (m - 1.0F) * this.effects.getF() / 100.0F;
   }
}
