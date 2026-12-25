package com.astralclient.mixin;

import com.astralclient.AstralClient;
import com.astralclient.module.Modules;
import com.astralclient.modules.util.FreelookModule;
import com.astralclient.render.WorldOverlay;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.player.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({GameRenderer.class})
public class GameRendererMixin {
    @Inject(
        method = {"getFov"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private void astral$zoom(float tickDelta, boolean changingFov, CallbackInfoReturnable<Float> cir) {
        if (changingFov) {
            double f = Modules.ZOOM.currentFactor();
            if (f != 1.0) {
                cir.setReturnValue((float)(cir.getReturnValueF() / f));
            }
        }
    }

    @Redirect(
        method = {"getFov"},
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/client/option/GameOptions;fov:F"
        )
    )
    private float astral$customFov(GameOptions options) {
        return Modules.FOV.isEnabled() && Modules.FOV.customFov.get() ? Modules.FOV.fov.getF() : options.fov;
    }

    @Inject(
        method = {"renderFog"},
        at = {@At("TAIL")}
    )
    private void astral$noFog(int mode, float tickDelta, CallbackInfo ci) {
        if (Modules.PERFORMANCE.isEnabled() && Modules.PERFORMANCE.noFog.get()) {
            MinecraftClient mc = MinecraftClient.getInstance();
            Entity cam = mc.getCameraEntity();
            if (cam != null && mc.world != null) {
                if (!(cam instanceof LivingEntity) || !((LivingEntity)cam).hasStatusEffect(StatusEffect.BLINDNESS)) {
                    if (!Camera.getSubmergedBlock(mc.world, cam, tickDelta).getMaterial().isFluid()) {
                        GlStateManager.fogStart(100000.0F);
                        GlStateManager.fogEnd(100001.0F);
                    }
                }
            }
        }
    }

    @Inject(
        method = {"bobViewWhenHurt"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void astral$noHurtCam(float tickDelta, CallbackInfo ci) {
        if (Modules.NO_HURT_CAM.isEnabled()) {
            ci.cancel();
        }
    }

    @Redirect(
        method = {"updateLightmap"},
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/client/option/GameOptions;gamma:F"
        )
    )
    private float astral$gamma(GameOptions options) {
        return Modules.FULLBRIGHT.isEnabled() ? Modules.FULLBRIGHT.gamma.getF() : options.gamma;
    }

    @Redirect(
        method = {"render"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/player/ClientPlayerEntity;increaseTransforms(FF)V"
        )
    )
    private void astral$look(ClientPlayerEntity player, float dx, float dy) {
        FreelookModule fl = Modules.FREELOOK;
        if (fl.isActive()) {
            fl.look(dx, dy);
        } else {
            double m = Modules.ZOOM.sensitivityMultiplier();
            if (m != 1.0) {
                dx = (float)(dx * m);
                dy = (float)(dy * m);
            }

            player.increaseTransforms(dx, dy);
        }
    }

    @Inject(
        method = {"render"},
        at = {@At("HEAD")}
    )
    private void astral$tickDelta(float tickDelta, long nanoTime, CallbackInfo ci) {
        AstralClient.setTickDelta(tickDelta);
    }

    @Redirect(
        method = {"transformCamera"},
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/entity/Entity;yaw:F"
        )
    )
    private float astral$yaw(Entity e) {
        return Modules.FREELOOK.isActive() ? Modules.FREELOOK.yaw : e.yaw;
    }

    @Redirect(
        method = {"transformCamera"},
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/entity/Entity;prevYaw:F"
        )
    )
    private float astral$prevYaw(Entity e) {
        return Modules.FREELOOK.isActive() ? Modules.FREELOOK.yaw : e.prevYaw;
    }

    @Redirect(
        method = {"transformCamera"},
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/entity/Entity;pitch:F"
        )
    )
    private float astral$pitch(Entity e) {
        return Modules.FREELOOK.isActive() ? Modules.FREELOOK.pitch : e.pitch;
    }

    @Redirect(
        method = {"transformCamera"},
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/entity/Entity;prevPitch:F"
        )
    )
    private float astral$prevPitch(Entity e) {
        return Modules.FREELOOK.isActive() ? Modules.FREELOOK.pitch : e.prevPitch;
    }

    @Inject(
        method = {"renderWorld(IFJ)V"},
        at = {@At(
            value = "INVOKE_STRING",
            target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V",
            args = {"ldc=hand"}
        )}
    )
    private void astral$worldOverlay(int anaglyphFilter, float tickDelta, long limitTime, CallbackInfo ci) {
        WorldOverlay.render(tickDelta);
    }
}
