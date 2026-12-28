package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.modules.visual.HitboxModule;
import com.astralclient.modules.visual.PerformanceModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.CameraView;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({EntityRenderDispatcher.class})
public class EntityRenderDispatcherMixin {
    @Inject(
        method = {"shouldRender"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void astral$cull(Entity entity, CameraView view, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (Modules.FPS_BOOST.cullEntity(entity, x, y, z)) {
            cir.setReturnValue(false);
            return;
        }
        PerformanceModule p = Modules.PERFORMANCE;
        if (p.isEnabled() && p.cullEntities.get()) {
            if (!(entity instanceof PlayerEntity) || p.cullPlayers.get()) {
                Entity cam = MinecraftClient.getInstance().getCameraEntity();
                if (cam != null && entity != cam && entity.rider != cam && cam.vehicle != entity) {
                    double d = p.entityDistance.get();
                    double dx = entity.x - x;
                    double dy = entity.y - y;
                    double dz = entity.z - z;
                    if (dx * dx + dy * dy + dz * dz > d * d) {
                        cir.setReturnValue(false);
                    }
                }
            }
        }
    }

    @Redirect(
        method = {"method_6913"},
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/client/render/entity/EntityRenderDispatcher;renderHitboxes:Z"
        )
    )
    private boolean astral$showHitboxes(EntityRenderDispatcher self) {
        HitboxModule h = Modules.HITBOX;
        return self.getRenderHitboxes() || h.isEnabled() && h.alwaysShow.get();
    }

    @Inject(
        method = {"renderHitbox"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void astral$hitbox(Entity entity, double x, double y, double z, float yaw, float tickDelta, CallbackInfo ci) {
        HitboxModule h = Modules.HITBOX;
        if (h.isEnabled()) {
            ci.cancel();
            if (!h.skip(entity)) {
                h.draw(entity, x, y, z, tickDelta);
            }
        }
    }
}
