package com.astralclient.mixin;

import com.astralclient.module.Modules;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** v1.5 FPS Boost: far block entities are skipped before their render state is extracted (null = nothing to draw). */
@Mixin(BlockEntityRenderDispatcher.class)
public class BlockEntityRenderDispatcherMixin {
   @Shadow
   private Vec3 cameraPos;

   @Inject(method = "tryExtractRenderState", at = @At("HEAD"), cancellable = true, require = 0)
   private void astral$farBlockEntities(BlockEntity be, float partialTick, ModelFeatureRenderer.CrumblingOverlay crumbling, boolean extra,
      CallbackInfoReturnable<BlockEntityRenderState> cir) {
      Vec3 c = this.cameraPos;
      if (c != null && Modules.FPS_BOOST.cullBlockEntity(be, c.x, c.y, c.z)) {
         cir.setReturnValue(null);
      }
   }
}
