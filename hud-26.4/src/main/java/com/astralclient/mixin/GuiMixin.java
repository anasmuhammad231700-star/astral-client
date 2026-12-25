package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.modules.hud.ScoreboardModule;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.numbers.BlankFormat;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.At;

/** Crosshair, effects, titles, boss bar and scoreboard scale go through Fabric's HudElementRegistry (see HudRenderer). */
@Mixin(Hud.class)
public class GuiMixin {
   @Inject(method = "extractVignette", at = @At("HEAD"), cancellable = true, require = 0)
   private void astral$noVignette(GuiGraphicsExtractor g, Entity entity, CallbackInfo ci) {
      if (Modules.NO_VIGNETTE.isEnabled()) {
         ci.cancel();
      }
   }

   @Inject(method = "extractTextureOverlay", at = @At("HEAD"), cancellable = true, require = 0)
   private void astral$noPumpkin(GuiGraphicsExtractor g, Identifier texture, float alpha, CallbackInfo ci) {
      if (Modules.NO_PUMPKIN.isEnabled() && texture != null && texture.getPath().contains("pumpkinblur")) {
         ci.cancel();
      }
   }

   @ModifyExpressionValue(
      method = "displayScoreboardSidebar",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/scores/Objective;numberFormatOrDefault(Lnet/minecraft/network/chat/numbers/NumberFormat;)Lnet/minecraft/network/chat/numbers/NumberFormat;"
      ),
      require = 0
   )
   private NumberFormat astral$hideNumbers(NumberFormat original) {
      ScoreboardModule m = Modules.SCOREBOARD;
      return (NumberFormat)(m.isEnabled() && m.hideNumbers.get() ? BlankFormat.INSTANCE : original);
   }

   @ModifyExpressionValue(
      method = "displayScoreboardSidebar",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;getBackgroundColor(F)I"),
      require = 0
   )
   private int astral$sbBackground(int original) {
      ScoreboardModule m = Modules.SCOREBOARD;
      if (!m.isEnabled()) {
         return original;
      }
      return !m.background.get() ? 0 : (int)(m.bgOpacity.get() * 2.55) << 24;
   }
}
