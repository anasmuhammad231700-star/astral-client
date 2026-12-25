package com.astralclient.modules.util;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.KeySetting;
import com.astralclient.setting.NumberSetting;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public class ZoomModule extends Module {
   public static final KeyMapping KEY = new KeyMapping("key.astralclient.zoom", Type.KEYBOARD, com.mojang.blaze3d.platform.InputConstants.KEY_C, com.astralclient.util.Keys.CATEGORY);
   public final KeySetting key = this.add(new KeySetting("key", KEY));
   public final NumberSetting factor = this.add(new NumberSetting("factor", 4.0, 1.5, 15.0, 0.5).suffix("x"));
   public final BoolSetting smooth = this.add(new BoolSetting("smooth", true));
   public final BoolSetting scroll = this.add(new BoolSetting("scroll", true));
   public final BoolSetting reduceSensitivity = this.add(new BoolSetting("reduceSensitivity", true));
   private boolean zooming;
   private double target = 1.0;
   private double current = 1.0;
   private double scrollFactor;
   private long lastNanos;

   public ZoomModule() {
      super("zoom", Category.UTILITY, true);
   }

   @Override
   public void onTick(Minecraft mc) {
      boolean now = this.key.isDown() && mc.gui.screen() == null && mc.player != null;
      if (now && !this.zooming) {
         this.scrollFactor = this.factor.get();
      }

      this.zooming = now;
      this.target = this.zooming ? this.scrollFactor : 1.0;
   }

   @Override
   public void onDisable() {
      this.zooming = false;
      this.target = 1.0;
      this.current = 1.0;
   }

   public boolean isZooming() {
      return this.isEnabled() && this.zooming;
   }

   public boolean onScroll(double amount) {
      if (this.isZooming() && this.scroll.get() && amount != 0.0) {
         this.scrollFactor = Math.max(1.5, Math.min(50.0, this.scrollFactor * (amount > 0.0 ? 1.25 : 0.8)));
         this.target = this.scrollFactor;
         return true;
      } else {
         return false;
      }
   }

   public double currentFactor() {
      if (!this.isEnabled()) {
         return 1.0;
      } else {
         long t = System.nanoTime();
         double dt = this.lastNanos == 0L ? 0.0 : Math.min(0.1, (t - this.lastNanos) / 1.0E9);
         this.lastNanos = t;
         if (!this.smooth.get()) {
            this.current = this.target;
         } else {
            this.current = this.current + (this.target - this.current) * (1.0 - Math.exp(-dt * 14.0));
         }

         if (Math.abs(this.current - this.target) < 0.001) {
            this.current = this.target;
         }

         return this.current;
      }
   }

   public double sensitivityMultiplier() {
      return this.isZooming() && this.reduceSensitivity.get() ? 1.0 / Math.max(1.0, this.current) : 1.0;
   }
}
