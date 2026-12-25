package com.astralclient.mixin;

import com.astralclient.module.Modules;
import net.minecraft.client.font.TextRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({TextRenderer.class})
public class TextRendererMixin {
    @ModifyVariable(
        method = {"draw(Ljava/lang/String;FFIZ)I"},
        at = @At("HEAD"),
        argsOnly = true
    )
    private String astral$nickDraw(String text) {
        return Modules.NICK.apply(text);
    }

    @ModifyVariable(
        method = {"getStringWidth"},
        at = @At("HEAD"),
        argsOnly = true
    )
    private String astral$nickWidth(String text) {
        return Modules.NICK.apply(text);
    }
}
