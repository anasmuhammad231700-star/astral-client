package com.astralclient.mixin;

import com.astralclient.cosmetics.CosmeticIds;
import com.astralclient.cosmetics.Cosmetics;
import com.astralclient.module.Modules;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.feature.CapeFeatureRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CapeFeatureRenderer.class)
public class WavyCapeMixin {
    @Shadow
    @Final
    private PlayerEntityRenderer playerRenderer;

    /** Player whose cape is being drawn (render thread only); used by the backpack offset below. */
    @Unique
    private static AbstractClientPlayerEntity astral$capePlayer;

    @Redirect(method = "render(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFFFFFF)V",
              at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/entity/model/PlayerEntityModel;renderCape(F)V"), require = 0)
    private void astral$wavyCape(PlayerEntityModel model, float scale, AbstractClientPlayerEntity player, float a, float b, float c, float d, float e, float f, float g) {
        if (Modules.WAVY_CAPES.isEnabled()) Modules.WAVY_CAPES.render(player, scale);
        else model.renderCape(scale);
    }

    @Inject(method = "render(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFFFFFF)V", at = @At("HEAD"), require = 0)
    private void astral$capeStart(AbstractClientPlayerEntity player, float a, float b, float c, float d, float e, float f, float g, CallbackInfo ci) {
        astral$capePlayer = player;
    }

    /**
     * Astral Collection (spec 2.2): with a backpack the cape (rigid or wavy) moves +3.5 px along body +z, behind the pack
     * (+1 px more with a chestplate, matching the backpack's own chestplate offset). Applied to the vanilla
     * translate(0, 0, 0.125) that precedes the cape swing, rotated by the body's pitch so it follows sneaking.
     */
    @ModifyArg(method = "render(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFFFFFF)V",
               at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/GlStateManager;translate(FFF)V", ordinal = 0), index = 1, require = 0)
    private float astral$capeY(float y) {
        float off = this.astral$packOffset();
        return off == 0.0F ? y : y - (float) Math.sin(this.astral$bodyPitch()) * off;
    }

    @ModifyArg(method = "render(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFFFFFF)V",
               at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/GlStateManager;translate(FFF)V", ordinal = 0), index = 2, require = 0)
    private float astral$capeZ(float z) {
        float off = this.astral$packOffset();
        return off == 0.0F ? z : z + (float) Math.cos(this.astral$bodyPitch()) * off;
    }

    @Unique
    private float astral$packOffset() {
        AbstractClientPlayerEntity p = astral$capePlayer;
        if (p == null) {
            return 0.0F;
        }
        try {
            if (!CosmeticIds.isBackpack(Cosmetics.bodyFor(p))) {
                return 0.0F;
            }
            return (p.getArmorSlot(2) != null ? 4.5F : 3.5F) * 0.0625F;
        } catch (Throwable t) {
            return 0.0F;
        }
    }

    @Unique
    private float astral$bodyPitch() {
        try {
            return this.playerRenderer != null && this.playerRenderer.getModel() != null ? this.playerRenderer.getModel().body.posX : 0.0F;
        } catch (Throwable t) {
            return 0.0F;
        }
    }
}
