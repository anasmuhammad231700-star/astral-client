package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.modules.visual.OldAnimationsModule;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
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

@Mixin(ItemInHandRenderer.class)
public class ItemInHandRendererMixin {
   @Inject(method = "renderArmWithItem", at = @At("HEAD"), require = 0)
   private void astral$shieldHead(
      AbstractClientPlayer player, float tickDelta, float pitch, InteractionHand hand, float swing, ItemStack item, float equip,
      PoseStack matrices, SubmitNodeCollector collector, int light, CallbackInfo ci
   ) {
      matrices.pushPose();
      if (Modules.LOW_SHIELD.isEnabled() && item.is(Items.SHIELD)) {
         matrices.translate(0.0, -Modules.LOW_SHIELD.offset.get(), 0.0);
      }
   }

   @Inject(method = "renderArmWithItem", at = @At("RETURN"), require = 0)
   private void astral$shieldReturn(
      AbstractClientPlayer player, float tickDelta, float pitch, InteractionHand hand, float swing, ItemStack item, float equip,
      PoseStack matrices, SubmitNodeCollector collector, int light, CallbackInfo ci
   ) {
      matrices.popPose();
   }

   @Inject(
      method = "renderArmWithItem",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"
      ),
      require = 0
   )
   private void astral$oldAnimations(
      AbstractClientPlayer player, float tickDelta, float pitch, InteractionHand hand, float swing, ItemStack item, float equip,
      PoseStack matrices, SubmitNodeCollector collector, int light, CallbackInfo ci
   ) {
      OldAnimationsModule m = Modules.OLD_ANIMATIONS;
      if (m.isEnabled() && !player.isUsingItem()) {
         boolean main = hand == InteractionHand.MAIN_HAND;
         HumanoidArm arm = main ? player.getMainArm() : player.getMainArm().getOpposite();
         int k = arm == HumanoidArm.RIGHT ? 1 : -1;
         if (main && item.is(ItemTags.SWORDS) && m.isSwordBlocking(Minecraft.getInstance())) {
            matrices.translate(k * -0.14142136F, 0.08F, 0.14142136F);
            matrices.mulPose(Axis.XP.rotationDegrees(-102.25F));
            matrices.mulPose(Axis.YP.rotationDegrees(k * 13.365F));
            matrices.mulPose(Axis.ZP.rotationDegrees(k * 78.05F));
         } else if (m.oldPositions.get() && !(item.getItem() instanceof BlockItem)) {
            matrices.translate(k * -0.02F, 0.05F, -0.04F);
            matrices.mulPose(Axis.YP.rotationDegrees(k * 4.0F));
         }

         float s = m.itemScale.getF();
         if (s != 1.0F) {
            matrices.scale(s, s, s);
         }
      }
   }

   @ModifyExpressionValue(
      method = "tick",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getItemSwapScale(F)F"),
      require = 0
   )
   private float astral$noEquipDip(float original) {
      OldAnimationsModule m = Modules.OLD_ANIMATIONS;
      return m.isEnabled() && m.noEquipDip.get() ? 1.0F : original;
   }
}
