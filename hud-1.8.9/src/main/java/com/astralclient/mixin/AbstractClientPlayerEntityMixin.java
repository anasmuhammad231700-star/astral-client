package com.astralclient.mixin;

import com.astralclient.cosmetics.Cosmetics;
import com.astralclient.module.Modules;
import com.astralclient.modules.visual.FovModule;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({AbstractClientPlayerEntity.class})
public abstract class AbstractClientPlayerEntityMixin {
    @Inject(
        require = 0,
        method = {"getSkinId()Lnet/minecraft/util/Identifier;"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private void astral$cape(CallbackInfoReturnable<Identifier> cir) {
        Identifier id = Cosmetics.capeFor(((PlayerEntity)(Object)this));
        if (id != null) {
            cir.setReturnValue(id);
        }
    }

    @Inject(
        require = 0,
        method = {"canRenderCapeTexture"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private void astral$hasCape(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && Cosmetics.capeFor(((PlayerEntity)(Object)this)) != null) {
            cir.setReturnValue(true);
        }
    }

    @Inject(
        require = 0,
        method = {"getSpeed"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private void astral$dynamicFov(CallbackInfoReturnable<Float> cir) {
        FovModule f = Modules.FOV;
        if (f.isEnabled() && !f.dynamicFov.get()) {
            PlayerEntity p = ((PlayerEntity)(Object)this);
            if (!f.keepBow.get() || !p.isUsingItem() || p.getMainHandStack() == null || p.getMainHandStack().getItem() != Items.BOW) {
                cir.setReturnValue(1.0F);
            }
        }
    }
}
