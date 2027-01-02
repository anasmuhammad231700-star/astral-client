package com.astralclient.mixin;

import com.astralclient.util.AstralSkin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** v1.6.4: vanilla buttons on the Options screens get the Astral button body; label, click and narration stay vanilla. */
@Mixin(AbstractButton.class)
public abstract class AbstractButtonSkinMixin {
   @Inject(method = "extractDefaultSprite", at = @At("HEAD"), cancellable = true)
   private void astral$buttonBody(GuiGraphicsExtractor g, CallbackInfo ci) {
      if (AstralSkin.active()) {
         AbstractWidget self = (AbstractWidget)(Object)this;
         AstralSkin.button(g, self.getX(), self.getY(), self.getWidth(), self.getHeight(), (self.isHovered() || self.isFocused()), self.active);
         ci.cancel();
      }
   }
}
