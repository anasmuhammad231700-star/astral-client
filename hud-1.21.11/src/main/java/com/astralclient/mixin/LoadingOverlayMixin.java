package com.astralclient.mixin;

import com.astralclient.util.AstralSplash;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import java.util.function.IntSupplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * v1.6.4 Astral loading screen: the Mojang Studios logo and its red/black background are replaced by the Astral
 * star + wordmark on the Astral background. Fades, timing and the real reload progress stay vanilla.
 */
@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {
   @Shadow
   private float currentProgress;

   @Redirect(method = "render", at = @At(value = "INVOKE", target = "Ljava/util/function/IntSupplier;getAsInt()I"))
   private int astral$background(IntSupplier brand) {
      return AstralSplash.enabled() ? AstralSplash.BG : brand.getAsInt();
   }

   @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V", ordinal = 0))
   private void astral$logoLeft(GuiGraphics g, RenderPipeline p, Identifier id, int x, int y, float u, float v, int w, int h, int uw, int vh, int tw, int th, int color) {
      if (!AstralSplash.enabled()) {
         g.blit(p, id, x, y, u, v, w, h, uw, vh, tw, th, color);
         return;
      }
      int gw = g.guiWidth();
      int gh = g.guiHeight();
      int cell = Math.max(2, Math.min(gw, gh) / 90);
      AstralSplash.logo(g, gw / 2, (int)(gh * 0.5) - cell * 20, cell, (color >>> 24) / 255.0F);
   }

   @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V", ordinal = 1))
   private void astral$logoRight(GuiGraphics g, RenderPipeline p, Identifier id, int x, int y, float u, float v, int w, int h, int uw, int vh, int tw, int th, int color) {
      if (!AstralSplash.enabled()) {
         g.blit(p, id, x, y, u, v, w, h, uw, vh, tw, th, color);
      }
   }

   @Inject(method = "drawProgressBar", at = @At("HEAD"), cancellable = true)
   private void astral$progress(GuiGraphics g, int x1, int y1, int x2, int y2, float alpha, CallbackInfo ci) {
      if (AstralSplash.enabled()) {
         int yc = (y1 + y2) / 2;
         AstralSplash.bar(g, x1, yc - 2, x2, yc + 2, this.currentProgress, alpha);
         ci.cancel();
      }
   }
}
