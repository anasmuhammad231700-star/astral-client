package com.astralclient.modules.pvp;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;

public class ParticlesModule extends Module {
   public final NumberSetting multiplier = this.add(new NumberSetting("multiplier", 2.0, 1.0, 10.0, 1.0).suffix("x"));
   public final BoolSetting alwaysSharpness = this.add(new BoolSetting("alwaysSharpness", false));
   public final BoolSetting alwaysCrit = this.add(new BoolSetting("alwaysCrit", false));
   public static boolean spawning;

   public ParticlesModule() {
      super("particles", Category.PVP, false);
   }

   public void extra(Entity target, boolean crit) {
      Minecraft mc = Minecraft.getInstance();
      int n = this.multiplier.getI() - 1;

      for (int i = 0; i < n; i++) {
         mc.particleEngine.createTrackingEmitter(target, crit ? ParticleTypes.CRIT : ParticleTypes.ENCHANTED_HIT);
      }
   }

   public void onAttack(Entity target) {
      Minecraft mc = Minecraft.getInstance();
      if (this.alwaysSharpness.get()) {
         for (int i = 0; i < this.multiplier.getI(); i++) {
            mc.particleEngine.createTrackingEmitter(target, ParticleTypes.ENCHANTED_HIT);
         }
      }

      if (this.alwaysCrit.get()) {
         for (int i = 0; i < this.multiplier.getI(); i++) {
            mc.particleEngine.createTrackingEmitter(target, ParticleTypes.CRIT);
         }
      }
   }
}
