package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.screen.AstralScreen;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
   @Shadow
   @Final
   private CrossFrameResourcePool resourcePool;

   @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/fog/FogRenderer;endFrame()V"), require = 0)
   private void astral$motionBlur(DeltaTracker tracker, boolean renderLevel, CallbackInfo ci) {
      if (Modules.MOTION_BLUR.isEnabled()) {
         Modules.MOTION_BLUR.apply(Minecraft.getInstance(), this.resourcePool);
      }
   }

   @Inject(method = "getFov", at = @At("RETURN"), cancellable = true, require = 0)
   private void astral$zoom(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Float> cir) {
      float orig = cir.getReturnValueF();
      double v = orig;
      if (changingFov && Modules.FOV.isEnabled() && Modules.FOV.customFov.get()) {
         int base = Minecraft.getInstance().options.fov().get();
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

   @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true, require = 0)
   private void astral$noHurtCam(PoseStack matrices, float tickDelta, CallbackInfo ci) {
      if (Modules.NO_HURT_CAM.isEnabled()) {
         ci.cancel();
      }
   }

   @ModifyExpressionValue(
      method = "render",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;getMenuBackgroundBlurriness()I"),
      require = 0
   )
   private int astral$blurRadius(int original) {
      return Math.round(original * AstralScreen.blurFactor);
   }
}
