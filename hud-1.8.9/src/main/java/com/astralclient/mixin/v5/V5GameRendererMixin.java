package com.astralclient.mixin.v5;

import com.astralclient.module.Modules;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.block.material.Material;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Clear Water: after vanilla sets up fog, replace the dense underwater fog with a far linear fog. */
@Mixin(GameRenderer.class)
public class V5GameRendererMixin {
    @Inject(method = "renderFog", at = @At("TAIL"), require = 0)
    private void astral$clearWater(int mode, float tickDelta, CallbackInfo ci) {
        if (!Modules.CLEAR_WATER.isEnabled()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.getCameraEntity() != null && mc.getCameraEntity().isSubmergedIn(Material.WATER)) {
            float d = Modules.CLEAR_WATER.distance.getF();
            GlStateManager.fogMode(9729);
            GlStateManager.fogStart(mode == -1 ? 0.0F : d * 0.25F);
            GlStateManager.fogEnd(d);
        }
    }
}
