package com.astralclient.mixin;

import com.astralclient.util.AstralSkin;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** v1.6.4: vanilla sliders on the Options screens drawn as an Astral track + accent knob (value logic untouched). */
@Mixin(AbstractSliderButton.class)
public abstract class SliderSkinMixin {
   @Shadow
   protected double value;

   @Redirect(method = "extractWidgetRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIIII)V", ordinal = 0))
   private void astral$track(GuiGraphicsExtractor g, GuiPipeline p, Identifier id, int x, int y, int w, int h, int color) {
      if (!AstralSkin.active()) {
         g.blitSprite(p, id, x, y, w, h, color);
         return;
      }
      AbstractWidget self = (AbstractWidget)(Object)this;
      AstralSkin.sliderTrack(g, x, y, w, h, this.value, (self.isHovered() || self.isFocused()), self.active);
   }

   @Redirect(method = "extractWidgetRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIIII)V", ordinal = 1))
   private void astral$knob(GuiGraphicsExtractor g, GuiPipeline p, Identifier id, int x, int y, int w, int h, int color) {
      if (!AstralSkin.active()) {
         g.blitSprite(p, id, x, y, w, h, color);
         return;
      }
      AbstractWidget self = (AbstractWidget)(Object)this;
      AstralSkin.sliderKnob(g, x, y, w, h, (self.isHovered() || self.isFocused()), self.active);
   }
}
