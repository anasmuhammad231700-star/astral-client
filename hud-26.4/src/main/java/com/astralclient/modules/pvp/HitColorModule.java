package com.astralclient.modules.pvp;


import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.NumberSetting;

import net.minecraft.client.Minecraft;

public class HitColorModule extends Module {
   private static final int VANILLA_ABGR = -1308622593;
   private final ColorSetting color = this.add(new ColorSetting("color", -7639809));
   private final NumberSetting opacity = this.add(new NumberSetting("opacity", 70.0, 10.0, 100.0, 5.0).suffix("%"));
   private boolean dirty = true;
   private boolean applied;

   public HitColorModule() {
      super("hitcolor", Category.PVP, false);
      this.color.onChange = () -> this.dirty = true;
      this.opacity.onChange = () -> this.dirty = true;
   }

   @Override
   public void onEnable() {
      this.dirty = true;
   }

   @Override
   public void onDisable() {
      this.dirty = true;
   }

   @Override
   public boolean tickAlways() {
      return true;
   }

   @Override
   public void onTick(Minecraft mc) {
      // 26.4: the overlay texture is a static GPU texture, recolouring is not supported.
   }
}
