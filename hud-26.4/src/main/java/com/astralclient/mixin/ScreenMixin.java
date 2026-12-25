package com.astralclient.mixin;

import com.astralclient.screen.AstralScreen;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 26.x: the menu blur radius is read in Screen#extractBlurredBackground. */
@Mixin(Screen.class)
public class ScreenMixin {
   @ModifyExpressionValue(
      method = "extractBlurredBackground",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;getMenuBackgroundBlurriness()I"),
      require = 0
   )
   private int astral$blurRadius(int original) {
      return Math.round(original * AstralScreen.blurFactor);
   }
}
