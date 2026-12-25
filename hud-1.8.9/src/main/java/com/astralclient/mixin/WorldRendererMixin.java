package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.modules.visual.PerformanceModule;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({WorldRenderer.class})
public class WorldRendererMixin {
    private static final String COLOR = "Lcom/mojang/blaze3d/platform/GlStateManager;color(FFFF)V";

    @ModifyArg(
        method = {"drawBlockOutline"},
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/blaze3d/platform/GlStateManager;color(FFFF)V",
            ordinal = 0
        ),
        index = 0
    )
    private float astral$r(float v) {
        return Modules.BLOCK_OUTLINE.component(0, v);
    }

    @ModifyArg(
        method = {"drawBlockOutline"},
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/blaze3d/platform/GlStateManager;color(FFFF)V",
            ordinal = 0
        ),
        index = 1
    )
    private float astral$g(float v) {
        return Modules.BLOCK_OUTLINE.component(1, v);
    }

    @ModifyArg(
        method = {"drawBlockOutline"},
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/blaze3d/platform/GlStateManager;color(FFFF)V",
            ordinal = 0
        ),
        index = 2
    )
    private float astral$b(float v) {
        return Modules.BLOCK_OUTLINE.component(2, v);
    }

    @ModifyArg(
        method = {"drawBlockOutline"},
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/blaze3d/platform/GlStateManager;color(FFFF)V",
            ordinal = 0
        ),
        index = 3
    )
    private float astral$a(float v) {
        return Modules.BLOCK_OUTLINE.component(3, v);
    }

    @ModifyVariable(
        method = {"updateChunks"},
        at = @At("HEAD"),
        argsOnly = true
    )
    private long astral$chunkBudget(long finishTimeNano) {
        PerformanceModule p = Modules.PERFORMANCE;
        return p.isEnabled() && p.chunkBudget.getI() > 0 ? Math.min(finishTimeNano, System.nanoTime() + p.chunkBudget.getI() * 1000000L) : finishTimeNano;
    }

    @ModifyArg(
        method = {"drawBlockOutline"},
        at = @At(
            value = "INVOKE",
            target = "Lorg/lwjgl/opengl/GL11;glLineWidth(F)V",
            remap = false
        )
    )
    private float astral$width(float v) {
        return Modules.BLOCK_OUTLINE.isEnabled() ? Modules.BLOCK_OUTLINE.thickness.getF() : v;
    }
}
