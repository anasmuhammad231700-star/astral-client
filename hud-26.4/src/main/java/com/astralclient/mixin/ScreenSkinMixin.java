package com.astralclient.mixin;

import com.astralclient.util.AstralSkin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** v1.6.4: Astral background behind the vanilla Options screens (the screens themselves stay vanilla). */
@Mixin(Screen.class)
public abstract class ScreenSkinMixin {
   @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
   private void astral$optionsBackground(GuiGraphicsExtractor g, CallbackInfo ci) {
      Screen self = (Screen)(Object)this;
      if (AstralSkin.styled(self)) {
         AstralSkin.background(g, self.width, self.height, -1, -1, 0.05F);
         ci.cancel();
      }
   }
}
