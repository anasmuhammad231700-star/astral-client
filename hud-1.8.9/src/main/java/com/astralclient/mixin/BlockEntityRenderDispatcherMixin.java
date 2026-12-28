package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.modules.visual.PerformanceModule;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({BlockEntityRenderDispatcher.class})
public class BlockEntityRenderDispatcherMixin {
    @Inject(
        method = {"renderEntity(Lnet/minecraft/block/entity/BlockEntity;FI)V"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void astral$cullTile(BlockEntity be, float tickDelta, int destroyProgress, CallbackInfo ci) {
        if (Modules.FPS_BOOST.cullBlockEntity(be)) {
            ci.cancel();
            return;
        }
        PerformanceModule p = Modules.PERFORMANCE;
        if (p.isEnabled() && p.cullTiles.get()) {
            Entity cam = MinecraftClient.getInstance().getCameraEntity();
            if (cam != null) {
                BlockPos pos = be.getPos();
                double dx = pos.getX() + 0.5 - cam.x;
                double dy = pos.getY() + 0.5 - cam.y;
                double dz = pos.getZ() + 0.5 - cam.z;
                double d = p.tileDistance.get();
                if (dx * dx + dy * dy + dz * dz > d * d) {
                    ci.cancel();
                }
            }
        }
    }
}
