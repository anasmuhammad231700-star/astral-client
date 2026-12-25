package com.astralclient.mixin;

import com.astralclient.cosmetics.Emotes;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({PlayerEntityModel.class})
public class PlayerEntityModelMixin {
    @Inject(
        require = 0,
        method = {"setAngles"},
        at = {@At("TAIL")}
    )
    private void astral$emote(float a, float b, float c, float d, float e, float f, Entity entity, CallbackInfo ci) {
        Emotes.apply(((PlayerEntityModel)(Object)this), entity);
    }
}
