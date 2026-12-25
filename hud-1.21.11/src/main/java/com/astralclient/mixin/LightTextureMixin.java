package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LightTexture.class)
public class LightTextureMixin {
   @ModifyExpressionValue(
      method = "updateLightTexture",
      at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 1),
      require = 0
   )
   private float astral$gamma(float gamma) {
      return Modules.FULLBRIGHT.isEnabled() ? Modules.FULLBRIGHT.gamma.getF() : gamma;
   }
}
