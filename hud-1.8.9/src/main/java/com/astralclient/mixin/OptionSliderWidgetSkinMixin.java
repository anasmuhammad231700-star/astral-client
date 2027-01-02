package com.astralclient.mixin;

import com.astralclient.gui.AstralSkin;
import net.minecraft.client.gui.widget.OptionSliderWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** v1.6.4: slider knob on the Options screens drawn as the Astral accent knob (value logic untouched). */
@Mixin(OptionSliderWidget.class)
public abstract class OptionSliderWidgetSkinMixin {
   @Redirect(method = "mouseDragged", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/widget/OptionSliderWidget;drawTexture(IIIIII)V", ordinal = 0))
   private void astral$knobLeft(OptionSliderWidget self, int x, int y, int u, int v, int w, int h) {
      if (!AstralSkin.active()) {
         self.drawTexture(x, y, u, v, w, h);
         return;
      }
      AstralSkin.sliderKnob(x, y, 8, h, self.isHovered());
   }

   @Redirect(method = "mouseDragged", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/widget/OptionSliderWidget;drawTexture(IIIIII)V", ordinal = 1))
   private void astral$knobRight(OptionSliderWidget self, int x, int y, int u, int v, int w, int h) {
      if (!AstralSkin.active()) {
         self.drawTexture(x, y, u, v, w, h);
      }
   }
}
