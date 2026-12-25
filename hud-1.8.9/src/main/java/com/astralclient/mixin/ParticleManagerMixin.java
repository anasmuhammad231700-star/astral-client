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
}
