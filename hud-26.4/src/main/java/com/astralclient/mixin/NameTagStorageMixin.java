package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.modules.visual.NametagModule;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.SubmitNodeCollection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SubmitNodeCollection.class)
public class NameTagStorageMixin {
   @ModifyExpressionValue(
      method = "submitNameTag",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/state/OptionsRenderState;getBackgroundOpacity(F)F"),
      require = 0
   )
   private float astral$labelBackground(float original) {
      NametagModule m = Modules.NAMETAG;
      return m.isEnabled() ? m.bgOpacity.getF() / 100.0F : original;
   }
}
