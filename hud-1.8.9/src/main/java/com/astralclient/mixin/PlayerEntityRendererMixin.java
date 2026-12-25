package com.astralclient.mixin;

import com.astralclient.cosmetics.CosmeticFeatureRenderer;
import com.astralclient.cosmetics.Emotes;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({PlayerEntityRenderer.class})
public abstract class PlayerEntityRendererMixin extends LivingEntityRenderer<AbstractClientPlayerEntity> {
    protected PlayerEntityRendererMixin(EntityRenderDispatcher d, EntityModel m, float s) {
        super(d, m, s);
    }

    @Inject(
        require = 0,
        method = {"<init>(Lnet/minecraft/client/render/entity/EntityRenderDispatcher;Z)V"},
        at = {@At("RETURN")}
    )
    private void astral$features(EntityRenderDispatcher dispatcher, boolean slim, CallbackInfo ci) {
        this.addFeature(new CosmeticFeatureRenderer(((PlayerEntityRenderer)(Object)this)));
    }

    @Inject(
        require = 0,
        method = {"renderRightArm"},
        at = {@At("HEAD")}
    )
    private void astral$armStartR(AbstractClientPlayerEntity p, CallbackInfo ci) {
        Emotes.firstPersonArm = true;
    }

    @Inject(
        require = 0,
        method = {"renderRightArm"},
        at = {@At("RETURN")}
    )
    private void astral$armEndR(AbstractClientPlayerEntity p, CallbackInfo ci) {
        Emotes.firstPersonArm = false;
    }

    @Inject(
        require = 0,
        method = {"renderLeftArm"},
        at = {@At("HEAD")}
    )
    private void astral$armStartL(AbstractClientPlayerEntity p, CallbackInfo ci) {
        Emotes.firstPersonArm = true;
    }

    @Inject(
        require = 0,
        method = {"renderLeftArm"},
        at = {@At("RETURN")}
    )
    private void astral$armEndL(AbstractClientPlayerEntity p, CallbackInfo ci) {
        Emotes.firstPersonArm = false;
    }
}
