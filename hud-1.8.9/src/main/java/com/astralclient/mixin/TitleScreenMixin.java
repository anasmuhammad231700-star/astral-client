package com.astralclient.mixin;

import com.astralclient.AstralClient;
import com.astralclient.screen.AstralMenuScreen;
import com.astralclient.util.Res;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({TitleScreen.class})
public class TitleScreenMixin {
    @Inject(
        method = {"render"},
        at = {@At("RETURN")}
    )
    private void astral$branding(int mouseX, int mouseY, float delta, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Res.update(mc);
        AstralClient.renderTitleBranding(mc);
    }

    @ModifyArg(
        method = {"render"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screen/TitleScreen;drawWithShadow(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;III)V",
            ordinal = 0
        ),
        index = 1
    )
    private String astral$version(String s) {
        return "Minecraft 1.8.9 - Astral Client 1.8.9";
    }

    @Inject(
        method = {"keyPressed"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void astral$menuKey(char chr, int code, CallbackInfo ci) {
        if (code != 0 && code == AstralClient.MENU_KEY.getCode()) {
            MinecraftClient.getInstance().setScreen(new AstralMenuScreen(((Screen)(Object)this)));
            ci.cancel();
        }
    }
}
