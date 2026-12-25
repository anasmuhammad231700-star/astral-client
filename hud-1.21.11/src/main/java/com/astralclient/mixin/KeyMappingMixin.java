package com.astralclient.mixin;

import com.astralclient.modules.pvp.ToggleSprintModule;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(KeyMapping.class)
public class KeyMappingMixin {
   @Inject(method = "isDown", at = @At("HEAD"), cancellable = true)
   private void astral$toggle(CallbackInfoReturnable<Boolean> cir) {
      if ((ToggleSprintModule.sprintOn || ToggleSprintModule.sneakOn) && ToggleSprintModule.forced(this)) {
         cir.setReturnValue(true);
      }
   }
}
