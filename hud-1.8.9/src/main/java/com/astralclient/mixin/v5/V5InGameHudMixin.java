package com.astralclient.mixin.v5;

import com.astralclient.module.Modules;
import com.astralclient.util.Res;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.util.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 0.5.0 HUD hooks. Every injector is require = 0: a missing target only disables that feature. */
@Mixin(InGameHud.class)
public class V5InGameHudMixin {
    // Dopo setupHudMatrixMode: prima la proiezione è ancora quella 3D del mondo e i quad 2D
    // (Low Health Warning, Motion Blur) finivano fuori schermo, quindi non si vedevano.
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/GameRenderer;setupHudMatrixMode()V", shift = At.Shift.AFTER), require = 0)
    private void astral$preHud(float tickDelta, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Window w = new Window(mc);
        Modules.MOTION_BLUR.apply(mc, w.getWidth(), w.getHeight());
        Modules.LOW_HEALTH.render(mc, w.getWidth(), w.getHeight());
    }

    @Inject(method = "renderVignetteOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void astral$vignette(float f, Window window, CallbackInfo ci) {
        if (Modules.NO_VIGNETTE.isEnabled()) ci.cancel();
    }

    @Inject(method = "renderPumpkinBlur", at = @At("HEAD"), cancellable = true, require = 0)
    private void astral$pumpkin(Window window, CallbackInfo ci) {
        if (Modules.NO_PUMPKIN.isEnabled()) ci.cancel();
    }

    @Inject(method = "renderHotbar", at = @At("HEAD"), cancellable = true, require = 0)
    private void astral$hotbar(Window window, float tickDelta, CallbackInfo ci) {
        if (Modules.VANILLA_HUD.on(Modules.VANILLA_HUD.hideHotbar)) ci.cancel();
    }

    @Inject(method = "renderHeldItemName", at = @At("HEAD"), cancellable = true, require = 0)
    private void astral$itemName(Window window, CallbackInfo ci) {
        if (Modules.VANILLA_HUD.on(Modules.VANILLA_HUD.hideItemName)) ci.cancel();
    }

    @Inject(method = "renderStatusBars", at = @At("HEAD"), cancellable = true, require = 0)
    private void astral$statusBars(Window window, CallbackInfo ci) {
        if (Modules.VANILLA_HUD.on(Modules.VANILLA_HUD.hideStatusBars)) ci.cancel();
    }

    @Redirect(method = "renderExperienceBar", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/font/TextRenderer;draw(Ljava/lang/String;III)I"), require = 0)
    private int astral$xpNumber(TextRenderer tr, String s, int x, int y, int color) {
        return Modules.VANILLA_HUD.on(Modules.VANILLA_HUD.hideXpNumber) ? 0 : tr.draw(s, x, y, color);
    }
}
