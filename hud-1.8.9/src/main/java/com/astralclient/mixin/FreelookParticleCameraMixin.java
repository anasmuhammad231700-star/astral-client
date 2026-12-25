package com.astralclient.mixin;

import com.astralclient.module.Modules;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Free Look: particelle orientate verso la telecamera libera. */
@Mixin(Camera.class)
public class FreelookParticleCameraMixin {
    @Redirect(method = "update", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/player/PlayerEntity;yaw:F"), require = 0)
    private static float astral$yaw(PlayerEntity p) {
        return Modules.FREELOOK.isActive() ? Modules.FREELOOK.yaw : p.yaw;
    }

    @Redirect(method = "update", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/player/PlayerEntity;pitch:F"), require = 0)
    private static float astral$pitch(PlayerEntity p) {
        return Modules.FREELOOK.isActive() ? Modules.FREELOOK.pitch : p.pitch;
    }
}
