package com.astralclient.mixin;

import com.astralclient.module.Modules;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ArmorFeatureRenderer.class})
public class ArmorFeatureRendererMixin {
    @Inject(
        method = {"combineTextures"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void astral$tint(CallbackInfoReturnable<Boolean> cir) {
        if (Modules.OLD_ANIMATIONS.isEnabled() && Modules.OLD_ANIMATIONS.armorTint.get()) {
            cir.setReturnValue(true);
        }
    }
}
