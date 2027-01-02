package com.astralclient.mixin;

import com.astralclient.gui.AstralSkin;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.OptionSliderWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** v1.6.4: vanilla buttons on the Options screens get the Astral body (drawn over the vanilla texture, before the label). */
@Mixin(ButtonWidget.class)
public abstract class ButtonSkinMixin {
   @Shadow protected int width;
   @Shadow protected int height;
   @Shadow public int x;
   @Shadow public int y;
   @Shadow public boolean active;
   @Shadow protected boolean hovered;

   @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/widget/ButtonWidget;mouseDragged(Lnet/minecraft/client/MinecraftClient;II)V"))
   private void astral$body(MinecraftClient mc, int mx, int my, CallbackInfo ci) {
      if (!AstralSkin.active()) {
         return;
      }
      Object self = this;
      boolean slider = self instanceof OptionSliderWidget || self instanceof SliderWidget;
      AstralSkin.button(this.x, this.y, this.width, this.height, this.hovered && (this.active || slider), this.active || slider);
      if (self instanceof OptionSliderWidget) {
         AstralSkin.sliderFill(this.x, this.y, this.width, this.height, ((OptionSliderAccessor)self).astral$value(), this.hovered);
      } else if (self instanceof SliderWidget) {
         AstralSkin.sliderFill(this.x, this.y, this.width, this.height, ((SliderWidget)self).getProgress(), this.hovered);
      }
   }
}
