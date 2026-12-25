package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.modules.visual.BlockOutlineModule;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
   @WrapOperation(
      method = "submitBlockOutline",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/LevelRenderer;submitHitOutline(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/rendertype/RenderType;Lnet/minecraft/client/renderer/state/level/BlockOutlineRenderState;IFZ)V"
      ),
      require = 0
   )
   private void astral$outline(
      LevelRenderer self, PoseStack poseStack, net.minecraft.client.renderer.SubmitNodeCollector consumer, net.minecraft.client.renderer.rendertype.RenderType type, BlockOutlineRenderState state, int color, float width, boolean flag,
      Operation<Void> original
   ) {
      BlockOutlineModule m = Modules.BLOCK_OUTLINE;
      if (m.isEnabled() && color != -16777216) {
         int a = Math.round(m.opacity.getF() * 2.55F);
         color = a << 24 | m.color.get() & 16777215;
         width = width * m.thickness.getF() / 2.5F;
      }
      original.call(self, poseStack, consumer, type, state, color, width, flag);
   }
}
