package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.modules.visual.OldAnimationsModule;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({HeldItemRenderer.class})
public class HeldItemRendererMixin {
    @Shadow
    private ItemStack mainHand;
    @Unique
    private float astral$tickDelta;

    @Inject(
        method = {"renderFireOverlay"},
        at = {@At("HEAD")}
    )
    private void astral$fireDown(float tickDelta, CallbackInfo ci) {
        GlStateManager.pushMatrix();
        if (Modules.LOW_FIRE.isEnabled()) {
            GlStateManager.translate(0.0F, (float)(-Modules.LOW_FIRE.offset.get()), 0.0F);
        }
    }

    @Inject(
        method = {"renderFireOverlay"},
        at = {@At("RETURN")}
    )
    private void astral$fireRestore(float tickDelta, CallbackInfo ci) {
        GlStateManager.popMatrix();
    }

    @Inject(
        method = {"renderArmHoldingItem"},
        at = {@At("HEAD")}
    )
    private void astral$delta(float tickDelta, CallbackInfo ci) {
        this.astral$tickDelta = tickDelta;
    }

    @Unique
    private float astral$swing(float vanilla, boolean enabled) {
        OldAnimationsModule m = Modules.OLD_ANIMATIONS;
        if (m.isEnabled() && enabled) {
            MinecraftClient mc = MinecraftClient.getInstance();
            return mc.player == null ? vanilla : mc.player.getHandSwingProgress(this.astral$tickDelta);
        } else {
            return vanilla;
        }
    }

    @ModifyArg(
        method = {"renderArmHoldingItem"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/render/item/HeldItemRenderer;applyEquipAndSwingOffset(FF)V",
            ordinal = 1
        ),
        index = 1
    )
    private float astral$eatSwing(float v) {
        return this.astral$swing(v, Modules.OLD_ANIMATIONS.useSwing.get());
    }

    @ModifyArg(
        method = {"renderArmHoldingItem"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/render/item/HeldItemRenderer;applyEquipAndSwingOffset(FF)V",
            ordinal = 2
        ),
        index = 1
    )
    private float astral$blockSwing(float v) {
        return this.astral$swing(v, Modules.OLD_ANIMATIONS.blockHit.get());
    }

    @ModifyArg(
        method = {"renderArmHoldingItem"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/render/item/HeldItemRenderer;applyEquipAndSwingOffset(FF)V",
            ordinal = 3
        ),
        index = 1
    )
    private float astral$bowSwing(float v) {
        return this.astral$swing(v, Modules.OLD_ANIMATIONS.useSwing.get());
    }

    @Inject(
        method = {"renderArmHoldingItem"},
        at = {@At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformation$Mode;)V"
        )}
    )
    private void astral$rod(float tickDelta, CallbackInfo ci) {
        OldAnimationsModule m = Modules.OLD_ANIMATIONS;
        if (m.isEnabled() && m.rod.get() && m.isRod(this.mainHand)) {
            GlStateManager.translate(0.08F, -0.027F, -0.33F);
            GlStateManager.scale(0.93F, 1.0F, 1.0F);
        }
    }
}
