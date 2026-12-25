package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LightmapRenderStateExtractor.class)
public class LightTextureMixin {
   @ModifyExpressionValue(
      method = "extract",
      at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 0),
      require = 0
   )
   private float astral$gamma(float gamma) {
      return Modules.FULLBRIGHT.isEnabled() ? Modules.FULLBRIGHT.gamma.getF() : gamma;
   }
}
