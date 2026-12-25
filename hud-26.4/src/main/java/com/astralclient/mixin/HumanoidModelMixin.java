package com.astralclient.mixin;

import com.astralclient.cosmetics.EmoteManager;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public class HumanoidModelMixin {
   @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"), require = 0)
   private void astral$emote(HumanoidRenderState state, CallbackInfo ci) {
      if (EmoteManager.isPlaying() && state instanceof AvatarRenderState a) {
         EmoteManager.applyPose((HumanoidModel<?>)(Object)this, a.id);
      }
   }
}
