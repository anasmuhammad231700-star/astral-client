package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Camera.class)
public class CameraMixin {
   @WrapOperation(
      method = "setup",
      at = {
         @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V", ordinal = 0),
         @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V", ordinal = 1)
      },
      require = 0
   )
   private void astral$freelook(Camera camera, float yaw, float pitch, Operation<Void> original) {
      if (Modules.FREELOOK.isActive()) {
         original.call(camera, Modules.FREELOOK.yaw, Modules.FREELOOK.pitch);
      } else {
         original.call(camera, yaw, pitch);
      }
   }
}
