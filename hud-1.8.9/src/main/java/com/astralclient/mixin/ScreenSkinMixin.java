package com.astralclient.mixin;

import com.astralclient.gui.AstralSkin;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** v1.6.4: Astral background behind the vanilla Options screens (the screens themselves stay vanilla). */
@Mixin(Screen.class)
public abstract class ScreenSkinMixin {
   @Inject(method = "renderBackground(I)V", at = @At("HEAD"), cancellable = true)
   private void astral$optionsBackground(int alpha, CallbackInfo ci) {
      Screen self = (Screen)(Object)this;
      if (AstralSkin.styled(self)) {
         AstralSkin.background(self.width, self.height);
         ci.cancel();
      }
   }
}
