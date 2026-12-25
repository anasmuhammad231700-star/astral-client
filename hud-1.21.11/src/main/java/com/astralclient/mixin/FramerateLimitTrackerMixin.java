package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.mojang.blaze3d.platform.FramerateLimitTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FramerateLimitTracker.class)
public class FramerateLimitTrackerMixin {
   @Inject(method = "getFramerateLimit", at = @At("RETURN"), cancellable = true, require = 0)
   private void astral$menuCap(CallbackInfoReturnable<Integer> cir) {
      int v = Modules.FPS_BOOST.capFramerate(cir.getReturnValueI());
      if (v != cir.getReturnValueI()) {
         cir.setReturnValue(v);
      }
   }
}
