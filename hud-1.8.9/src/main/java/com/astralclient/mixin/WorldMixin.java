package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.modules.visual.TimeChangerModule;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({World.class})
public class WorldMixin {
    @Inject(
        method = {"getTimeOfDay"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void astral$time(CallbackInfoReturnable<Long> cir) {
        if (Modules.TIME.isEnabled() && !TimeChangerModule.bypass && (Object)this instanceof ClientWorld) {
            cir.setReturnValue((long)Modules.TIME.time.get());
        }
    }

    @Inject(
        method = {"getRainGradient"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void astral$rain(float delta, CallbackInfoReturnable<Float> cir) {
        if (Modules.WEATHER.isEnabled() && (Object)this instanceof ClientWorld) {
            cir.setReturnValue(Modules.WEATHER.weather.is("clear") ? 0.0F : 1.0F);
        }
    }

    @Inject(
        method = {"getThunderGradient"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void astral$thunder(float delta, CallbackInfoReturnable<Float> cir) {
        if (Modules.WEATHER.isEnabled() && (Object)this instanceof ClientWorld) {
            cir.setReturnValue(Modules.WEATHER.weather.is("thunder") ? 1.0F : 0.0F);
        }
    }
}
