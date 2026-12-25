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
   @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true, require = 0)
   private void astral$noHurtCam(net.minecraft.client.renderer.state.level.CameraRenderState cam, PoseStack matrices, CallbackInfo ci) {
      if (Modules.NO_HURT_CAM.isEnabled()) {
         ci.cancel();
      }
   }
}
