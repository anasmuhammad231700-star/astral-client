package com.astralclient.modules.util;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.KeySetting;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

public class FreelookModule extends Module {
   public static final KeyMapping KEY = new KeyMapping("key.astralclient.freelook", Type.KEYBOARD, com.mojang.blaze3d.platform.InputConstants.KEY_LALT, com.astralclient.util.Keys.CATEGORY);
   public final KeySetting key = this.add(new KeySetting("key", KEY));
   public final BoolSetting toggleMode = this.add(new BoolSetting("toggleMode", false));
   public final BoolSetting invertPitch = this.add(new BoolSetting("invertPitch", false));
   private boolean active;
   private boolean toggled;
   private boolean wasDown;
   private CameraType saved;
   public float yaw;
   public float pitch;

   public FreelookModule() {
      super("freelook", Category.UTILITY, false);
   }

   @Override
   public void onTick(Minecraft mc) {
      boolean down = this.key.isDown();
      if (this.toggleMode.get()) {
         if (down && !this.wasDown && mc.gui.screen() == null) {
            this.toggled = !this.toggled;
         }
      } else {
         this.toggled = down;
      }

      this.wasDown = down;
      boolean want = this.toggled && mc.player != null && mc.gui.screen() == null;
      if (want && !this.active) {
         this.start(mc);
      } else if (!want && this.active && mc.gui.screen() == null) {
         this.stop(mc);
      }
   }

   private void start(Minecraft mc) {
      this.active = true;
      this.yaw = mc.player.getYRot();
      this.pitch = mc.player.getXRot();
      this.saved = mc.options.getCameraType();
      if (this.saved.isFirstPerson()) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      }
   }

   private void stop(Minecraft mc) {
      this.active = false;
      this.toggled = false;
      if (this.saved != null) {
         mc.options.setCameraType(this.saved);
      }

      this.saved = null;
   }

   @Override
   public void onDisable() {
      if (this.active) {
         this.stop(Minecraft.getInstance());
      }
   }

   public boolean isActive() {
      return this.isEnabled() && this.active;
   }

   public void look(double dx, double dy) {
      this.yaw += (float)dx * 0.15F;
      this.pitch = Math.clamp(this.pitch + (float)(this.invertPitch.get() ? -dy : dy) * 0.15F, -90.0F, 90.0F);
   }
}
