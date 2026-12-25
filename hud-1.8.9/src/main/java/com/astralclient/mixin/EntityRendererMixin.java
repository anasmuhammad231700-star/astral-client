package com.astralclient.mixin;

import com.astralclient.cosmetics.Cosmetics;
import com.astralclient.module.Modules;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({EntityRenderer.class})
public abstract class EntityRendererMixin {
    @Shadow
    @Final
    protected EntityRenderDispatcher dispatcher;

    @Shadow
    public abstract TextRenderer getFontRenderer();

    @Inject(
        method = {"renderLabelIfPresent"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void astral$nametag(Entity entity, String text, double x, double y, double z, int maxDistance, CallbackInfo ci) {
        if (entity instanceof PlayerEntity) {
            if (Cosmetics.previewRendering) {
                ci.cancel();
            } else if (Modules.NAMETAG.isEnabled()) {
                ci.cancel();
                Modules.NAMETAG.render(entity, text, x, y, z, maxDistance, this.dispatcher, this.getFontRenderer());
            }
        }
    }
}
