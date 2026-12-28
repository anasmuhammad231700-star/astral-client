package com.astralclient.modules.perf;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.NumberSetting;
import net.minecraft.block.entity.BeaconBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.opengl.Display;

/**
 * v1.5: the 1.21.11 / 26.4 FPS Boost module on 1.8.9, same settings and rules: skips rendering far entities and far
 * block entities (beacons kept for their beam), drops particles spawned far from the camera and caps the frame rate in
 * menus / while the window is unfocused. Pure culling, never changes the user's video options. (The older 1.8.9
 * Performance module stays for its extra options: particle cap, no fog, chunk budget.)
 */
public class FpsBoostModule extends Module {
   public final NumberSetting entityDistance = this.add(new NumberSetting("entityDistance", 48.0, 16.0, 128.0, 4.0));
   public final BoolSetting keepPlayers = this.add(new BoolSetting("keepPlayers", true));
   public final NumberSetting particleDistance = this.add(new NumberSetting("particleDistance", 24.0, 8.0, 64.0, 2.0));
   public final BoolSetting cullBlockEntities = this.add(new BoolSetting("cullBlockEntities", true));
   public final NumberSetting blockEntityDistance = this.add(new NumberSetting("blockEntityDistance", 40.0, 16.0, 96.0, 4.0));
   public final NumberSetting menuFps = this.add(new NumberSetting("menuFps", 60.0, 15.0, 120.0, 5.0));

   public FpsBoostModule() {
      super("fpsboost", Category.PERFORMANCE, false);
   }

   public boolean cullEntity(Entity e, double camX, double camY, double camZ) {
      if (!this.isEnabled() || e == null) {
         return false;
      }
      MinecraftClient mc = MinecraftClient.getInstance();
      Entity cam = mc.getCameraEntity();
      if (e == mc.player || e == cam || this.keepPlayers.get() && e instanceof PlayerEntity || mc.player != null && e.rider == mc.player) {
         return false;
      }
      double d = this.entityDistance.get();
      double dx = e.x - camX;
      double dy = e.y - camY;
      double dz = e.z - camZ;
      return dx * dx + dy * dy + dz * dz > d * d;
   }

   public boolean cullParticle(double x, double y, double z) {
      if (!this.isEnabled()) {
         return false;
      }
      Entity cam = MinecraftClient.getInstance().getCameraEntity();
      if (cam == null) {
         return false;
      }
      double dx = x - cam.x;
      double dy = y - cam.y;
      double dz = z - cam.z;
      double d = this.particleDistance.get();
      return dx * dx + dy * dy + dz * dz > d * d;
   }

   public boolean cullBlockEntity(BlockEntity be) {
      if (!this.isEnabled() || !this.cullBlockEntities.get() || be == null || be instanceof BeaconBlockEntity) {
         return false;
      }
      Entity cam = MinecraftClient.getInstance().getCameraEntity();
      if (cam == null) {
         return false;
      }
      BlockPos pos = be.getPos();
      double dx = pos.getX() + 0.5 - cam.x;
      double dy = pos.getY() + 0.5 - cam.y;
      double dz = pos.getZ() + 0.5 - cam.z;
      double d = this.blockEntityDistance.get();
      return dx * dx + dy * dy + dz * dz > d * d;
   }

   /** returns the capped limit, or -1 for "no cap" */
   public int capFramerate(boolean windowFocused) {
      if (!this.isEnabled()) {
         return -1;
      }
      MinecraftClient mc = MinecraftClient.getInstance();
      boolean menu = mc.currentScreen != null && (mc.world == null || mc.currentScreen.shouldPauseGame());
      if (menu || !windowFocused || !Display.isActive()) {
         return (int)Math.round(this.menuFps.get());
      }
      return -1;
   }
}
