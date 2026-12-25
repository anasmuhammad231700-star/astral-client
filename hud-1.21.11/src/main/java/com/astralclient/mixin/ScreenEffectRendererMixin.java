package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
public class ScreenEffectRendererMixin {
   @Inject(method = "renderFire", at = @At("HEAD"), require = 0)
   private static void astral$fireHead(PoseStack poseStack, MultiBufferSource buffers, TextureAtlasSprite sprite, CallbackInfo ci) {
      poseStack.pushPose();
      if (Modules.LOW_FIRE.isEnabled()) {
         poseStack.translate(0.0, -Modules.LOW_FIRE.offset.get(), 0.0);
      }
   }

   @Inject(method = "renderWater", at = @At("HEAD"), cancellable = true, require = 0)
   private static void astral$water(Minecraft mc, PoseStack poseStack, MultiBufferSource buffers, CallbackInfo ci) {
      if (Modules.CLEAR_WATER.isEnabled() && Modules.CLEAR_WATER.hideOverlay.get()) {
         ci.cancel();
      }
   }

   @Inject(method = "renderFire", at = @At("RETURN"), require = 0)
   private static void astral$fireReturn(PoseStack poseStack, MultiBufferSource buffers, TextureAtlasSprite sprite, CallbackInfo ci) {
      poseStack.popPose();
   }
}
