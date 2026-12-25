package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.modules.visual.WeatherChangerModule;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public class LevelMixin {
   @Inject(method = "getRainLevel", at = @At("HEAD"), cancellable = true, require = 0)
   private void astral$rain(float delta, CallbackInfoReturnable<Float> cir) {
      WeatherChangerModule m = Modules.WEATHER;
      if (m.isEnabled() && (Object)this instanceof ClientLevel) {
         cir.setReturnValue(m.weather.is("clear") ? 0.0F : 1.0F);
      }
   }

   @Inject(method = "getThunderLevel", at = @At("HEAD"), cancellable = true, require = 0)
   private void astral$thunder(float delta, CallbackInfoReturnable<Float> cir) {
      WeatherChangerModule m = Modules.WEATHER;
      if (m.isEnabled() && (Object)this instanceof ClientLevel) {
         cir.setReturnValue(m.weather.is("thunder") ? 1.0F : 0.0F);
      }
   }
}
