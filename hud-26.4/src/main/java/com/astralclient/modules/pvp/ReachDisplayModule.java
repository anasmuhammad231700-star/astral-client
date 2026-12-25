package com.astralclient.modules.pvp;

import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import com.astralclient.setting.NumberSetting;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class ReachDisplayModule extends TextHudModule {
   private final NumberSetting resetAfter = this.add(new NumberSetting("resetAfter", 3.0, 1.0, 10.0, 1.0).suffix("s"));
   private static double lastReach = -1.0;
   private static long lastHit;

   public ReachDisplayModule() {
      super("reach", Category.PVP, false, 2, 0, 0, 84);
      this.updateInterval = 100;
   }

   public static void onAttack(Minecraft mc, Entity target) {
      if (mc.player != null) {
         Vec3 eye = mc.player.getEyePosition();
         AABB b = target.getBoundingBox();
         double x = Math.clamp(eye.x, b.minX, b.maxX);
         double y = Math.clamp(eye.y, b.minY, b.maxY);
         double z = Math.clamp(eye.z, b.minZ, b.maxZ);
         lastReach = eye.distanceTo(new Vec3(x, y, z));
         lastHit = System.currentTimeMillis();
      }
   }

   @Override
   protected String compute(Minecraft mc) {
      return !(lastReach < 0.0) && !(System.currentTimeMillis() - lastHit > this.resetAfter.get() * 1000.0)
         ? I18n.get("astralclient.hud.reach", new Object[0]) + ": " + String.format(Locale.ROOT, "%.2f", lastReach)
         : I18n.get("astralclient.hud.reach", new Object[0]) + ": -";
   }
}
