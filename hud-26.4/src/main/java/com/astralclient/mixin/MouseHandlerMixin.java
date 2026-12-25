package com.astralclient.mixin;

import com.astralclient.hud.CpsCounter;
import com.astralclient.module.Modules;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
   @Shadow
   @Final
   private Minecraft minecraft;

   @Inject(method = "onButton", at = @At("HEAD"), require = 0)
   private void astral$onClick(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
      if (action == 1 && this.minecraft.gui.screen() == null) {
         int legacy = com.astralclient.util.Keys.mouseToLegacy(info.button());
         CpsCounter.click(legacy);
         if (legacy == 0 && this.minecraft.player != null) {
            com.astralclient.modules.hud.MatchStatsModule.onSwing();
         }
      }
   }

   @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true, require = 0)
   private void astral$scroll(long window, double horizontal, double vertical, CallbackInfo ci) {
      if (window == this.minecraft.getWindow().handle() && this.minecraft.gui.screen() == null && Modules.ZOOM.onScroll(vertical)) {
         ci.cancel();
      }
   }

   @WrapOperation(
      method = "turnPlayer",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"),
      require = 0
   )
   private void astral$look(LocalPlayer player, double dx, double dy, Operation<Void> original) {
      if (Modules.FREELOOK.isActive()) {
         Modules.FREELOOK.look(dx, dy);
      } else {
         double k = Modules.ZOOM.sensitivityMultiplier();
         original.call(player, dx * k, dy * k);
      }
   }
}
