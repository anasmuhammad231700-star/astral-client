package com.astralclient.modules.util;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.KeySetting;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public class SnaplookModule extends Module {
   public static final KeyMapping KEY = new KeyMapping("key.astralclient.snaplook", Type.KEYBOARD, com.mojang.blaze3d.platform.InputConstants.KEY_V, com.astralclient.util.Keys.CATEGORY);
   public final KeySetting key = this.add(new KeySetting("key", KEY));
   private CameraType previous;

   public SnaplookModule() {
      super("snaplook", Category.UTILITY, false);
   }

   @Override
   public void onTick(Minecraft mc) {
      boolean down = this.key.isDown() && mc.gui.screen() == null && mc.player != null;
      if (down && this.previous == null) {
         this.previous = mc.options.getCameraType();
         mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
      } else if (!down && this.previous != null) {
         this.restore(mc);
      }
   }

   private void restore(Minecraft mc) {
      if (mc.options != null && mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT) {
         mc.options.setCameraType(this.previous);
      }

      this.previous = null;
   }

   @Override
   public void onDisable() {
      if (this.previous != null) {
         this.restore(Minecraft.getInstance());
      }
   }
}
