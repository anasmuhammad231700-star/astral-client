package com.astralclient.mixin;

import com.astralclient.cosmetics.Cosmetics;
import com.astralclient.module.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({LivingEntityRenderer.class})
public class LivingEntityRendererMixin {
    @ModifyArg(
        method = {"method_10252"},
        at = @At(
            value = "INVOKE",
            target = "Ljava/nio/FloatBuffer;put(F)Ljava/nio/FloatBuffer;",
            ordinal = 0,
            remap = false
        )
    )
    private float astral$hitR(float v) {
        return Modules.HIT_COLOR.component(0, v);
    }

    @ModifyArg(
        method = {"method_10252"},
        at = @At(
            value = "INVOKE",
            target = "Ljava/nio/FloatBuffer;put(F)Ljava/nio/FloatBuffer;",
            ordinal = 1,
            remap = false
        )
    )
    private float astral$hitG(float v) {
        return Modules.HIT_COLOR.component(1, v);
    }

    @ModifyArg(
        method = {"method_10252"},
        at = @At(
            value = "INVOKE",
            target = "Ljava/nio/FloatBuffer;put(F)Ljava/nio/FloatBuffer;",
            ordinal = 2,
            remap = false
        )
    )
    private float astral$hitB(float v) {
        return Modules.HIT_COLOR.component(2, v);
    }

    @ModifyArg(
        method = {"method_10252"},
        at = @At(
            value = "INVOKE",
            target = "Ljava/nio/FloatBuffer;put(F)Ljava/nio/FloatBuffer;",
            ordinal = 3,
            remap = false
        )
    )
    private float astral$hitA(float v) {
        return Modules.HIT_COLOR.component(3, v);
    }

    @Inject(
        method = {"hasLabel(Lnet/minecraft/entity/LivingEntity;)Z"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void astral$ownNametag(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (Cosmetics.previewRendering) {
            cir.setReturnValue(false);
        } else if (Modules.NAMETAG.isEnabled()) {
            if (Modules.NAMETAG.hidden) {
                cir.setReturnValue(false);
            } else {
                MinecraftClient mc = MinecraftClient.getInstance();
                if (Modules.NAMETAG.showOwn.get() && entity == mc.player && mc.options.perspective > 0 && !entity.isInvisible()) {
                    cir.setReturnValue(MinecraftClient.isHudEnabled());
                }
            }
        }
    }
}
