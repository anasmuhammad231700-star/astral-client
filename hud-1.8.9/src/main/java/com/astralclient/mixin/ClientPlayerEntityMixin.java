package com.astralclient.mixin;

import com.astralclient.module.Modules;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ClientPlayerEntity.class})
public class ClientPlayerEntityMixin {
    @Inject(
        method = {"addCritParticles"},
        at = {@At("TAIL")}
    )
    private void astral$crit(Entity target, CallbackInfo ci) {
        if (Modules.PARTICLES.isEnabled()) {
            Modules.PARTICLES.extra(target, true);
        }
    }

    @Inject(
        method = {"addEnchantedHitParticles"},
        at = {@At("TAIL")}
    )
    private void astral$sharp(Entity target, CallbackInfo ci) {
        if (Modules.PARTICLES.isEnabled()) {
            Modules.PARTICLES.extra(target, false);
        }
    }
}
