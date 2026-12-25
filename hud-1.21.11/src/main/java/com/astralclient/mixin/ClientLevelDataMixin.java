package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.modules.visual.TimeChangerModule;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.ClientLevelData.class)
public class ClientLevelDataMixin {
   @Inject(method = "getDayTime", at = @At("HEAD"), cancellable = true, require = 0)
   private void astral$time(CallbackInfoReturnable<Long> cir) {
      if (Modules.TIME.isEnabled() && !TimeChangerModule.bypass) {
         cir.setReturnValue((long)Modules.TIME.time.getI());
      }
   }
}
