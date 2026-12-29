package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import com.astralclient.setting.KeySetting;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public class StopwatchModule extends TextHudModule {
   public static final KeyMapping TOGGLE = new KeyMapping("key.astralclient.stopwatch", Type.KEYBOARD, com.astralclient.util.Keys.UNBOUND, com.astralclient.util.Keys.CATEGORY);
   public static final KeyMapping RESET = new KeyMapping("key.astralclient.stopwatchReset", Type.KEYBOARD, com.astralclient.util.Keys.UNBOUND, com.astralclient.util.Keys.CATEGORY);
   private final KeySetting toggleKey = this.add(new KeySetting("toggleKey", TOGGLE));
   private final KeySetting resetKey = this.add(new KeySetting("resetKey", RESET));
   private long startNanos;
   private long accumulated;
   private boolean running;

   public StopwatchModule() {
      super("stopwatch", Category.HUD, false, 2, 0, 0, 40);
      this.updateInterval = 40;
   }

   @Override
   public void onTick(Minecraft mc) {
      boolean t = this.toggleKey.consumePress();
      boolean r = this.resetKey.consumePress();
      if (mc.gui.screen() == null) {
         if (t) {
            if (this.running) {
               this.accumulated = this.accumulated + (System.nanoTime() - this.startNanos);
               this.running = false;
            } else {
               this.startNanos = System.nanoTime();
               this.running = true;
            }
         }

         if (r) {
            this.running = false;
            this.accumulated = 0L;
         }
      }
   }

   @Override
   protected String compute(Minecraft mc) {
      long n = this.accumulated + (this.running ? System.nanoTime() - this.startNanos : 0L);
      long cs = n / 10000000L;
      return String.format(Locale.ROOT, "⏱ %02d:%02d.%02d", cs / 6000L, cs / 100L % 60L, cs % 100L);
   }

   @Override
   protected int textColor() {
      return this.running ? this.color.get() : -4606762;
   }
}
