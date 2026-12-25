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
      method = "alignWithEntity",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V"),
      require = 0
   )
   private void astral$freelook(Camera camera, float yaw, float pitch, Operation<Void> original) {
      if (Modules.FREELOOK.isActive()) {
         original.call(camera, Modules.FREELOOK.yaw, Modules.FREELOOK.pitch);
      } else {
         original.call(camera, yaw, pitch);
      }
   }

   @org.spongepowered.asm.mixin.injection.Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true, require = 0)
   private void astral$zoom(float tickDelta, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Float> cir) {
      float orig = cir.getReturnValueF();
      double v = orig;
      if (Modules.FOV.isEnabled() && Modules.FOV.customFov.get()) {
         int base = net.minecraft.client.Minecraft.getInstance().options.fov().get();
         if (base > 0) {
            v = v * Modules.FOV.fov.get() / base;
         }
      }
      double f = Modules.ZOOM.currentFactor();
      if (f != 1.0) {
         v /= f;
      }
      if ((float)v != orig) {
         cir.setReturnValue((float)v);
      }
   }
}
