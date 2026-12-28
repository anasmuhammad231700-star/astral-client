package com.astralclient.mixin;

import com.astralclient.hud.CpsCounter;
import com.astralclient.modules.pvp.ToggleSprintModule;
import net.minecraft.client.option.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = {KeyBinding.class}, priority = 100)
public class KeyBindingMixin {
    @Inject(
        method = {"isPressed"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private void astral$forced(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && ToggleSprintModule.forced(this)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(
        method = {"onKeyPressed"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private static void astral$click(int keyCode, CallbackInfo ci) {
        // v1.5: the Astral menu key is handled first and consumed (no other binding on the same key reacts to it)
        if (com.astralclient.util.MenuKeyGuard.onKey(keyCode)) {
            ci.cancel();
            return;
        }
        if (keyCode == -100) {
            CpsCounter.click(0);
            com.astralclient.modules.pvp.MatchStatsModule.onSwing();
        } else if (keyCode == -99) {
            CpsCounter.click(1);
        }
    }
}
