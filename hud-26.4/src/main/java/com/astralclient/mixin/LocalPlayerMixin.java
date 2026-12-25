package com.astralclient.mixin;

import com.astralclient.module.Modules;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public class LocalPlayerMixin {
   @Inject(method = "crit", at = @At("TAIL"), require = 0)
   private void astral$crit(Entity target, CallbackInfo ci) {
      if (Modules.PARTICLES.isEnabled()) {
         Modules.PARTICLES.extra(target, true);
      }
   }

   @Inject(method = "magicCrit", at = @At("TAIL"), require = 0)
   private void astral$sharp(Entity target, CallbackInfo ci) {
      if (Modules.PARTICLES.isEnabled()) {
         Modules.PARTICLES.extra(target, false);
      }
   }
}
