package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Item Physics and 2D Items, on the 1.21.9+ render-state pipeline. */
@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {
   @Unique
   private static final RenderStateDataKey<int[]> ASTRAL_INFO = RenderStateDataKey.create(() -> "astralclient:item_info");
   @Shadow
   @Final
   private RandomSource random;

   @Inject(
      method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V",
      at = @At("TAIL"),
      require = 0
   )
   private void astral$extract(ItemEntity entity, ItemEntityRenderState state, float partialTick, CallbackInfo ci) {
      if (Modules.ITEM_PHYSICS.isEnabled() || Modules.ITEMS_2D.isEnabled()) {
         boolean resting = entity.onGround() || entity.isInWater();
         state.setData(ASTRAL_INFO, new int[]{resting ? 1 : 0, entity.getId()});
      } else {
         state.setData(ASTRAL_INFO, null);
      }
   }

   @Inject(
      method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
      at = @At("HEAD"),
      cancellable = true,
      require = 0
   )
   private void astral$submit(ItemEntityRenderState state, PoseStack ms, SubmitNodeCollector out, CameraRenderState cam, CallbackInfo ci) {
      boolean flat = Modules.ITEMS_2D.isEnabled();
      boolean physics = Modules.ITEM_PHYSICS.isEnabled();
      if ((flat || physics) && !state.item.isEmpty()) {
         int[] info = state.getData(ASTRAL_INFO);
         if (info == null) {
            return;
         }
         ci.cancel();
         AABB box = state.item.getModelBoundingBox();
         ms.pushPose();
         if (flat) {
            float bob = Mth.sin(state.ageInTicks / 10.0F + state.bobOffset) * 0.05F + 0.05F;
            float s = 0.9F * Modules.ITEMS_2D.size.getF();
            ms.translate(0.0F, 0.2F + bob, 0.0F);
            ms.rotate(cam.orientation);
            ms.scale(s, s, 0.02F);
            state.item.submit(ms, out, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
         } else {
            boolean resting = info[0] != 0;
            boolean depth = box.getZsize() > 0.0625;
            float base = info[1] * 47 % 360;
            if (!resting) {
               float spin = state.ageInTicks * 12.0F * Modules.ITEM_PHYSICS.spin.getF();
               ms.translate(0.0F, 0.15F, 0.0F);
               ms.rotate(Axis.YP.rotationDegrees(base));
               ms.rotate(Axis.XP.rotationDegrees(spin));
            } else if (depth) {
               ms.translate(0.0F, (float)-box.minY, 0.0F);
               ms.rotate(Axis.YP.rotationDegrees(base));
            } else {
               ms.translate(0.0F, 0.01F, 0.0F);
               ms.rotate(Axis.YP.rotationDegrees(base));
               ms.rotate(Axis.XP.rotationDegrees(-90.0F));
               ms.translate(0.0F, -0.06F, 0.0F);
            }

            ItemEntityRenderer.submitMultipleFromCount(ms, out, state.lightCoords, state, this.random, box);
         }

         ms.popPose();
      }
   }
}
