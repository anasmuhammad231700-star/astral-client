package com.astralclient.mixin;

import com.astralclient.module.Modules;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleEngine.class)
public class ParticleEngineMixin {
   @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true, require = 0)
   private void astral$farParticles(ParticleOptions o, double x, double y, double z, double dx, double dy, double dz, CallbackInfoReturnable<Particle> cir) {
      if (Modules.FPS_BOOST.cullParticle(x, y, z)) {
         cir.setReturnValue(null);
      }
   }
}
