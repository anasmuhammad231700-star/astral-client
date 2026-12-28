package com.astralclient.modules.perf;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.NumberSetting;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Real FPS savings: skips rendering far entities and far block entities (chests, signs, banners, skulls...; beacons are
 * kept for their beam), drops particles spawned far from the camera and caps the frame rate in menus / while the window
 * is unfocused. Pure culling, never changes the user's video options.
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
      Minecraft mc = Minecraft.getInstance();
      if (e == mc.player || e == mc.getCameraEntity() || this.keepPlayers.get() && e instanceof Player || e.hasPassenger(mc.player)) {
         return false;
      }
      double d = this.entityDistance.get();
      return e.distanceToSqr(camX, camY, camZ) > d * d;
   }

   public boolean cullParticle(double x, double y, double z) {
      if (!this.isEnabled()) {
         return false;
      }
      Camera cam = Minecraft.getInstance().gameRenderer.mainCamera();
      if (cam == null) {
         return false;
      }
      Vec3 p = cam.position();
      double dx = x - p.x;
      double dy = y - p.y;
      double dz = z - p.z;
      double d = this.particleDistance.get();
      return dx * dx + dy * dy + dz * dz > d * d;
   }

   public int capFramerate(int limit) {
      if (!this.isEnabled()) {
         return limit;
      }
      Minecraft mc = Minecraft.getInstance();
      boolean menu = mc.gui.screen() != null && (mc.level == null || mc.gui.screen().isPauseScreen());
      if (menu || !mc.isWindowActive()) {
         return Math.min(limit, (int)Math.round(this.menuFps.get()));
      }
      return limit;
   }

   /** v1.5: block entities (chests, signs, banners, skulls...) beyond blockEntityDistance are not extracted/rendered. */
   public boolean cullBlockEntity(net.minecraft.world.level.block.entity.BlockEntity be, double camX, double camY, double camZ) {
      if (!this.isEnabled() || !this.cullBlockEntities.get() || be == null
         || be instanceof net.minecraft.world.level.block.entity.BeaconBlockEntity) {
         return false;
      }
      net.minecraft.core.BlockPos pos = be.getBlockPos();
      double dx = pos.getX() + 0.5 - camX;
      double dy = pos.getY() + 0.5 - camY;
      double dz = pos.getZ() + 0.5 - camZ;
      double d = this.blockEntityDistance.get();
      return dx * dx + dy * dy + dz * dz > d * d;
   }
}
