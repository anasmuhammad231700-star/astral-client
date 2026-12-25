package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.modules.visual.OldAnimationsModule;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FirstPersonHandsAndItems.class)
public class FirstPersonHandsAndItemsMixin {
   @ModifyExpressionValue(
      method = "tick",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getItemSwapScale(F)F"),
      require = 0
   )
   private float astral$noEquipDip(float original) {
      OldAnimationsModule m = Modules.OLD_ANIMATIONS;
      return m.isEnabled() && m.noEquipDip.get() ? 1.0F : original;
   }
}
