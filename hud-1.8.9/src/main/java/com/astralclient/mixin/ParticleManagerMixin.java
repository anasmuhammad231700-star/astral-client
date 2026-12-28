package com.astralclient.mixin;

import com.astralclient.module.Modules;
import net.minecraft.client.particle.ParticleManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin({ParticleManager.class})
public class ParticleManagerMixin {
    @ModifyConstant(
        method = {"addParticle(Lnet/minecraft/client/particle/Particle;)V"},
        constant = {@Constant(
            intValue = 4000
        )}
    )
    private int astral$cap(int vanilla) {
        return Modules.PERFORMANCE.isEnabled() ? Modules.PERFORMANCE.particleCap.getI() : vanilla;
    }

    /** v1.5 FPS Boost: particles added far from the camera are dropped (1.8.9 particles are entities: x/y/z). */
    @org.spongepowered.asm.mixin.injection.Inject(
        method = {"addParticle(Lnet/minecraft/client/particle/Particle;)V"},
        at = {@org.spongepowered.asm.mixin.injection.At("HEAD")},
        cancellable = true,
        require = 0
    )
    private void astral$farParticle(net.minecraft.client.particle.Particle particle, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (particle != null && Modules.FPS_BOOST.cullParticle(particle.x, particle.y, particle.z)) {
            ci.cancel();
        }
    }
}
