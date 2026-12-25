package com.astralclient.mixin.v5;

import com.astralclient.module.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mouse Delay Fix: for the local player use the interpolated yaw/pitch (Entity behaviour), not the lagging head yaw. */
@Mixin(LivingEntity.class)
public class V5LivingEntityMixin {
    @Inject(method = "getRotationVector(F)Lnet/minecraft/util/math/Vec3d;", at = @At("HEAD"), cancellable = true, require = 0)
    private void astral$look(float tickDelta, CallbackInfoReturnable<Vec3d> cir) {
        if (!Modules.MOUSE_DELAY_FIX.isEnabled()) return;
        Entity self = (Entity) (Object) this;
        if (self != MinecraftClient.getInstance().player) return;
        float pitch = self.prevPitch + (self.pitch - self.prevPitch) * tickDelta;
        float yaw = self.prevYaw + (self.yaw - self.prevYaw) * tickDelta;
        float c = MathHelper.cos(-yaw * 0.017453292F - (float) Math.PI);
        float s = MathHelper.sin(-yaw * 0.017453292F - (float) Math.PI);
        float pc = -MathHelper.cos(-pitch * 0.017453292F);
        float ps = MathHelper.sin(-pitch * 0.017453292F);
        cir.setReturnValue(new Vec3d(s * pc, ps, c * pc));
    }
}
