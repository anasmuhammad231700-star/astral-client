package com.astralclient.mixin.v5;

import com.astralclient.module.Modules;
import com.astralclient.modules.util.BorderlessModule;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.opengl.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public abstract class V5MinecraftClientMixin {
    @Shadow private int attackCooldown;
    @Shadow public boolean focused;
    @Shadow private void onResolutionChanged(int w, int h) {}

    /** Hit Delay Fix: vanilla sets a 10 tick cooldown after a miss; clear it before each attack. */
    @Inject(method = "doAttack", at = @At("HEAD"), require = 0)
    private void astral$hitDelay(CallbackInfo ci) {
        if (Modules.HIT_DELAY_FIX.isEnabled()) this.attackCooldown = 0;
    }

    /** FPS Boost: cap the frame rate in menus / when the window is unfocused. */
    @Inject(method = "getMaxFramerate", at = @At("HEAD"), cancellable = true, require = 0)
    private void astral$menuCap(CallbackInfoReturnable<Integer> cir) {
        MinecraftClient mc = (MinecraftClient) (Object) this;
        int boost = Modules.FPS_BOOST.capFramerate(this.focused);
        if (boost > 0) {
            cir.setReturnValue(Math.min(boost, mc.options.maxFramerate));
            return;
        }
        if (Modules.PERFORMANCE.isEnabled() && Modules.PERFORMANCE.menuFpsCap.get() && (mc.world == null || mc.currentScreen != null || !this.focused || !Display.isActive())) {
            cir.setReturnValue(Modules.PERFORMANCE.menuFps.getI());
        }
    }

    /** Borderless Fullscreen: replaces the exclusive-fullscreen toggle (F11). */
    @Inject(method = "toggleFullscreen", at = @At("HEAD"), cancellable = true, require = 0)
    private void astral$borderless(CallbackInfo ci) {
        if ((Modules.BORDERLESS.isEnabled() || BorderlessModule.active) && BorderlessModule.toggle((MinecraftClient) (Object) this)) {
            this.onResolutionChanged(Math.max(1, Display.getWidth()), Math.max(1, Display.getHeight()));
            ci.cancel();
        }
    }
}
