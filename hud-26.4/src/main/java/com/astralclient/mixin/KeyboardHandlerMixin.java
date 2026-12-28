package com.astralclient.mixin;

import com.astralclient.config.ClientSettings;
import com.astralclient.util.MenuKeyGuard;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** v1.5: the menu key opens the Astral GUI before other mods (OneConfig etc.) can react to it; the event is consumed. */
@Mixin(value = KeyboardHandler.class, priority = 100)
public class KeyboardHandlerMixin {
   @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true, require = 0)
   private void astral$menuKey(long window, int action, KeyEvent event, CallbackInfo ci) {
      Minecraft mc = Minecraft.getInstance();
      if (action == 1 && mc.getWindow() != null && window == mc.getWindow().handle()
         && MenuKeyGuard.onKey(mc, ClientSettings.MENU_KEY.matches(event))) {
         ci.cancel();
      }
   }
}
