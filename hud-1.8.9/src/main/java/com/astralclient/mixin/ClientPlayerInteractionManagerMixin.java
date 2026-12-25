package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.modules.pvp.ComboCounterModule;
import com.astralclient.modules.pvp.ReachDisplayModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ClientPlayerInteractionManager.class})
public class ClientPlayerInteractionManagerMixin {
    @Inject(
        method = {"attackEntity"},
        at = {@At("HEAD")}
    )
    private void astral$attack(PlayerEntity player, Entity target, CallbackInfo ci) {
        if (target != null) {
            if (Modules.COMBO.isEnabled()) {
                ComboCounterModule.onAttack(target);
            }

            if (Modules.REACH.isEnabled()) {
                ReachDisplayModule.onAttack(MinecraftClient.getInstance(), target);
            }

            if (Modules.PARTICLES.isEnabled()) {
                Modules.PARTICLES.onAttack(target);
            }
        }
    }
}
