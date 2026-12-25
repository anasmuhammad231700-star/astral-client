package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.NumberSetting;

public class ChunkBordersModule extends Module {
   public final ColorSetting color = this.add(new ColorSetting("color", -8588289));
   public final BoolSetting grid = this.add(new BoolSetting("grid", true));
   public final BoolSetting neighbours = this.add(new BoolSetting("neighbours", true));
   public final NumberSetting height = this.add(new NumberSetting("height", 24.0, 8.0, 64.0, 4.0).suffix("px"));

   public ChunkBordersModule() {
      super("chunkborders", Category.VISUAL, false);
   }
}
