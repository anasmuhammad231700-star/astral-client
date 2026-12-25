package com.astralclient.mixin;

import com.astralclient.modules.hud.MatchStatsModule;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
   /** Client side damage event (hurt animation): Match Stats confirms hits landed / taken from it. */
   @Inject(method = "handleDamageEvent", at = @At("TAIL"), require = 0)
   private void astral$damageEvent(DamageSource source, CallbackInfo ci) {
      LivingEntity self = (LivingEntity)(Object)this;
      if (self.level().isClientSide()) {
         try {
            MatchStatsModule.onDamage(self, source);
         } catch (Throwable ignored) {
         }
      }
   }
}
