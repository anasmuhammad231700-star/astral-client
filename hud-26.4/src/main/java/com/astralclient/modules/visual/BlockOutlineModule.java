package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.NumberSetting;

public class BlockOutlineModule extends Module {
   public final ColorSetting color = this.add(new ColorSetting("color", -8588289));
   public final NumberSetting opacity = this.add(new NumberSetting("opacity", 80.0, 10.0, 100.0, 5.0).suffix("%"));
   public final NumberSetting thickness = this.add(new NumberSetting("thickness", 3.0, 1.0, 10.0, 0.5).suffix("px"));

   public BlockOutlineModule() {
      super("blockoutline", Category.VISUAL, false);
   }
}
