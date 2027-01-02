package com.astralclient.mixin;

import com.astralclient.gui.AstralSkin;
import net.minecraft.client.gui.widget.ListWidget;
import net.minecraft.client.render.Tessellator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** v1.6.4: on the styled Options screens the option lists (Video, Controls, Language) drop the dirt texture. */
@Mixin(ListWidget.class)
public abstract class ListWidgetSkinMixin {
   @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Tessellator;draw()V", ordinal = 0))
   private void astral$listBackground(Tessellator t) {
      if (AstralSkin.active()) {
         t.getBuffer().end();
         t.getBuffer().reset();
         return;
      }
      t.draw();
   }

   @Inject(method = "renderHoleBackground", at = @At("HEAD"), cancellable = true)
   private void astral$hole(int top, int bottom, int topAlpha, int bottomAlpha, CallbackInfo ci) {
      if (AstralSkin.active()) {
         ci.cancel();
      }
   }
}
