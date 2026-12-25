package com.astralclient.mixin;

import com.astralclient.module.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AvatarRenderer.class)
public class AvatarRendererMixin {
   @Inject(
      method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
      at = @At("TAIL"),
      require = 0
   )
   private void astral$wavyCape(Avatar avatar, AvatarRenderState state, float partial, CallbackInfo ci) {
      Modules.WAVY_CAPES.apply(state, avatar.getId());
   }

   @Inject(
      method = "getArmPose(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/client/model/HumanoidModel$ArmPose;",
      at = @At("RETURN"),
      cancellable = true,
      require = 0
   )
   private static void astral$swordBlock(Avatar avatar, ItemStack stack, InteractionHand hand, CallbackInfoReturnable<HumanoidModel.ArmPose> cir) {
      Minecraft mc = Minecraft.getInstance();
      if (hand == InteractionHand.MAIN_HAND
         && avatar == mc.player
         && Modules.OLD_ANIMATIONS.thirdPersonBlock.get()
         && Modules.OLD_ANIMATIONS.isSwordBlocking(mc)) {
         cir.setReturnValue(HumanoidModel.ArmPose.BLOCK);
      }
   }
}
