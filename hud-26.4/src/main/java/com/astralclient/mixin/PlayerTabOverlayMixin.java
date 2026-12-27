package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.modules.util.TabEditorModule;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerTabOverlay.class)
public class PlayerTabOverlayMixin {
   @Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true, require = 0)
   private void astral$nick(PlayerInfo entry, CallbackInfoReturnable<Component> cir) {
      if (Modules.NICK.isEnabled()) {
         cir.setReturnValue(Modules.NICK.apply(cir.getReturnValue()));
      }

      try {
         Component b = cir.getReturnValue();
         Component d = Modules.NAMETAG.decorateTab(entry.getProfile().id(), b);
         if (d != b) {
            cir.setReturnValue(d);
         }
      } catch (Throwable ignored) {
      }

      if (Modules.BW_STATS.isEnabled()) {
         Component c = cir.getReturnValue();
         Component d = Modules.BW_STATS.decorate(entry, c);
         if (d != c) {
            cir.setReturnValue(d);
         }
      }
   }

   @Inject(method = "extractPingIcon", at = @At("HEAD"), cancellable = true, require = 0)
   private void astral$ping(GuiGraphicsExtractor ctx, int width, int x, int y, PlayerInfo entry, CallbackInfo ci) {
      TabEditorModule m = Modules.TAB_EDITOR;
      if (m.isEnabled() && m.pingNumbers.get()) {
         ci.cancel();
         int ms = entry.getLatency();
         String s = String.valueOf(ms);
         Minecraft mc = Minecraft.getInstance();
         float k = 0.75F;
         ctx.pose().pushMatrix();
         ctx.pose().translate(x + width - 1 - mc.font.width(s) * k, y + 2);
         ctx.pose().scale(k, k);
         ctx.text(mc.font, s, 0, 0, TabEditorModule.pingColor(ms) | 0xFF000000, true);
         ctx.pose().popMatrix();
      }
   }

   @ModifyExpressionValue(
      method = "extractContents",
      at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/components/PlayerTabOverlay;header:Lnet/minecraft/network/chat/Component;"),
      require = 0
   )
   private Component astral$header(Component original) {
      TabEditorModule m = Modules.TAB_EDITOR;
      return m.isEnabled() && m.hideHeader.get() ? null : original;
   }

   @ModifyExpressionValue(
      method = "extractContents",
      at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/components/PlayerTabOverlay;footer:Lnet/minecraft/network/chat/Component;"),
      require = 0
   )
   private Component astral$footer(Component original) {
      TabEditorModule m = Modules.TAB_EDITOR;
      return m.isEnabled() && m.hideFooter.get() ? null : original;
   }
}
