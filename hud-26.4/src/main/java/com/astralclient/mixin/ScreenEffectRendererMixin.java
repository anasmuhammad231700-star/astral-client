package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
public class ScreenEffectRendererMixin {
   @Inject(method = "submitFire", at = @At("HEAD"), require = 0)
   private static void astral$fireHead(PoseStack poseStack, SubmitNodeCollector buffers, TextureAtlasSprite sprite, CallbackInfo ci) {
      poseStack.pushPose();
      if (Modules.LOW_FIRE.isEnabled()) {
         poseStack.translate(0.0, -Modules.LOW_FIRE.offset.get(), 0.0);
      }
   }

   @Inject(method = "submitWater", at = @At("HEAD"), cancellable = true, require = 0)
   private static void astral$water(PlayerRenderState.WaterOverlay overlay, PoseStack poseStack, SubmitNodeCollector buffers, CallbackInfo ci) {
      if (Modules.CLEAR_WATER.isEnabled() && Modules.CLEAR_WATER.hideOverlay.get()) {
         ci.cancel();
      }
   }

   @Inject(method = "submitFire", at = @At("RETURN"), require = 0)
   private static void astral$fireReturn(PoseStack poseStack, SubmitNodeCollector buffers, TextureAtlasSprite sprite, CallbackInfo ci) {
      poseStack.popPose();
   }
}
