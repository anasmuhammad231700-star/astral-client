package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.modules.hud.ScoreboardModule;
import com.astralclient.render.HudRenderer;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.util.Window;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.scoreboard.ScoreboardObjective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({InGameHud.class})
public class InGameHudMixin {
    @Inject(
        method = {"render"},
        at = {@At("RETURN")}
    )
    private void astral$hud(float tickDelta, CallbackInfo ci) {
        HudRenderer.onHudRender(tickDelta);
    }

    @Inject(
        method = {"renderBossBar"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void astral$bossBar(CallbackInfo ci) {
        if (Modules.BOSS_BAR.isEnabled()) {
            if (BossBar.name != null && BossBar.framesToLive > 0) {
                BossBar.framesToLive--;
            }

            ci.cancel();
        }
    }

    @Redirect(
        method = {"render"},
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/blaze3d/platform/GlStateManager;scale(FFF)V",
            ordinal = 0
        )
    )
    private void astral$titleScale(float x, float y, float z) {
        float f = Modules.TITLES.factor();
        GlStateManager.scale(x * f, y * f, z * f);
    }

    @Redirect(
        method = {"render"},
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/blaze3d/platform/GlStateManager;scale(FFF)V",
            ordinal = 1
        )
    )
    private void astral$subtitleScale(float x, float y, float z) {
        float f = Modules.TITLES.factor();
        GlStateManager.scale(x * f, y * f, z * f);
    }

    @Inject(
        method = {"showCrosshair"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void astral$crosshair(CallbackInfoReturnable<Boolean> cir) {
        if (Modules.CROSSHAIR.isEnabled()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(
        method = {"renderScoreboardObjective"},
        at = {@At("HEAD")}
    )
    private void astral$sbPush(ScoreboardObjective objective, Window window, CallbackInfo ci) {
        ScoreboardModule m = Modules.SCOREBOARD;
        GlStateManager.pushMatrix();
        if (m.isEnabled() && m.scale.get() != 1.0) {
            float s = m.scale.getF();
            float px = window.getWidth();
            float py = window.getHeight() / 2.0F;
            GlStateManager.translate(px, py, 0.0F);
            GlStateManager.scale(s, s, 1.0F);
            GlStateManager.translate(-px, -py, 0.0F);
        }
    }

    @Inject(
        method = {"renderScoreboardObjective"},
        at = {@At("RETURN")}
    )
    private void astral$sbPop(ScoreboardObjective objective, Window window, CallbackInfo ci) {
        GlStateManager.popMatrix();
    }

    @Redirect(
        method = {"renderScoreboardObjective"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/font/TextRenderer;draw(Ljava/lang/String;III)I",
            ordinal = 1
        )
    )
    private int astral$hideNumbers(TextRenderer tr, String s, int x, int y, int color) {
        ScoreboardModule m = Modules.SCOREBOARD;
        return m.isEnabled() && m.hideNumbers.get() ? 0 : tr.draw(s, x, y, color);
    }

    @ModifyArg(
        method = {"renderScoreboardObjective"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/hud/InGameHud;fill(IIIII)V"
        ),
        index = 4
    )
    private int astral$sbBackground(int color) {
        return Modules.SCOREBOARD.bg(color);
    }
}
