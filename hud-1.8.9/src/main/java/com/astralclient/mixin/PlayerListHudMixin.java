package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.modules.util.TabEditorModule;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({PlayerListHud.class})
public class PlayerListHudMixin {
    @Inject(
        method = {"renderLatencyIcon"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void astral$ping(int width, int x, int y, PlayerListEntry entry, CallbackInfo ci) {
        TabEditorModule t = Modules.TAB_EDITOR;
        if (t.isEnabled() && t.pingNumbers.get()) {
            ci.cancel();
            MinecraftClient mc = MinecraftClient.getInstance();
            int ms = entry.getLatency();
            String s = String.valueOf(ms);
            float sc = 0.5F;
            GlStateManager.pushMatrix();
            GlStateManager.translate(x + width - 1 - mc.textRenderer.getStringWidth(s) * sc, y + 2.5F, 300.0F);
            GlStateManager.scale(sc, sc, 1.0F);
            mc.textRenderer.draw(s, 0.0F, 0.0F, TabEditorModule.pingColor(ms), true);
            GlStateManager.popMatrix();
        }
    }

    @Redirect(
        method = {"render"},
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/client/gui/hud/PlayerListHud;header:Lnet/minecraft/text/Text;"
        )
    )
    private Text astral$header(PlayerListHud self) {
        TabEditorModule t = Modules.TAB_EDITOR;
        return t.isEnabled() && t.hideHeader.get() ? null : ((PlayerListHudAccessor)self).astral$getHeader();
    }

    @Redirect(
        method = {"render"},
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/client/gui/hud/PlayerListHud;footer:Lnet/minecraft/text/Text;"
        )
    )
    private Text astral$footer(PlayerListHud self) {
        TabEditorModule t = Modules.TAB_EDITOR;
        return t.isEnabled() && t.hideFooter.get() ? null : ((PlayerListHudAccessor)self).astral$getFooter();
    }

    /** Astral rank badge: drawn in the space tabName() reserved in front of the player name. */
    @Redirect(
        method = {"render"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/font/TextRenderer;drawWithShadow(Ljava/lang/String;FFI)I"
        ),
        require = 0
    )
    private int astral$tabBadge(net.minecraft.client.font.TextRenderer tr, String s, float x, float y, int color) {
        int r = tr.drawWithShadow(s, x, y, color);
        try {
            com.astralclient.modules.visual.NametagModule.drawTabBadge(s, x, y);
        } catch (Throwable ignored) {
        }
        return r;
    }
}
