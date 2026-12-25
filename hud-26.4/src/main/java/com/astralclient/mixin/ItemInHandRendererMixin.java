package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.modules.visual.OldAnimationsModule;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class ItemInHandRendererMixin {
   @Inject(method = "submitArmWithItem", at = @At("HEAD"), require = 0)
   private void astral$shieldHead(
      PlayerRenderState prs, FirstPersonHandsAndItemsRenderState hrs, float tickDelta, float pitch, InteractionHand hand, float swing, ItemStack item, float equip,
      PoseStack matrices, SubmitNodeCollector collector, int light, CallbackInfo ci
   ) {
      AbstractClientPlayer player = Minecraft.getInstance().player;
      if (player == null) { matrices.pushPose(); return; }
      matrices.pushPose();
      if (Modules.LOW_SHIELD.isEnabled() && item.is(Items.SHIELD)) {
         matrices.translate(0.0, -Modules.LOW_SHIELD.offset.get(), 0.0);
      }
   }

   @Inject(method = "submitArmWithItem", at = @At("RETURN"), require = 0)
   private void astral$shieldReturn(
      PlayerRenderState prs, FirstPersonHandsAndItemsRenderState hrs, float tickDelta, float pitch, InteractionHand hand, float swing, ItemStack item, float equip,
      PoseStack matrices, SubmitNodeCollector collector, int light, CallbackInfo ci
   ) {
      AbstractClientPlayer player = Minecraft.getInstance().player;
      matrices.popPose();
   }

   @Inject(
      method = "submitArmWithItem",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"
      ),
      require = 0
   )
   private void astral$oldAnimations(
      PlayerRenderState prs, FirstPersonHandsAndItemsRenderState hrs, float tickDelta, float pitch, InteractionHand hand, float swing, ItemStack item, float equip,
      PoseStack matrices, SubmitNodeCollector collector, int light, CallbackInfo ci
   ) {
      AbstractClientPlayer player = Minecraft.getInstance().player;
      OldAnimationsModule m = Modules.OLD_ANIMATIONS;
      if (player != null && m.isEnabled() && !player.isUsingItem()) {
         boolean main = hand == InteractionHand.MAIN_HAND;
         HumanoidArm arm = main ? player.getMainArm() : player.getMainArm().getOpposite();
         int k = arm == HumanoidArm.RIGHT ? 1 : -1;
         if (main && item.is(ItemTags.SWORDS) && m.isSwordBlocking(Minecraft.getInstance())) {
            matrices.translate(k * -0.14142136F, 0.08F, 0.14142136F);
            matrices.rotate(Axis.XP.rotationDegrees(-102.25F));
            matrices.rotate(Axis.YP.rotationDegrees(k * 13.365F));
            matrices.rotate(Axis.ZP.rotationDegrees(k * 78.05F));
         } else if (m.oldPositions.get() && !(item.getItem() instanceof BlockItem)) {
            matrices.translate(k * -0.02F, 0.05F, -0.04F);
            matrices.rotate(Axis.YP.rotationDegrees(k * 4.0F));
         }

         float s = m.itemScale.getF();
         if (s != 1.0F) {
            matrices.scale(s, s, s);
         }
      }
   }
}
