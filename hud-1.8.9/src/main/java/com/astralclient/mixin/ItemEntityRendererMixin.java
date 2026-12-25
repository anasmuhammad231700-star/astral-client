package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ItemEntityRenderer.class})
public class ItemEntityRendererMixin {
    @Inject(
        method = {"method_10221"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void astral$transform(ItemEntity item, double x, double y, double z, float tickDelta, BakedModel model, CallbackInfoReturnable<Integer> cir) {
        boolean physics = Modules.ITEM_PHYSICS.isEnabled();
        boolean flat = Modules.ITEMS_2D.isEnabled();
        if (physics || flat) {
            ItemStack st = item.getItemStack();
            if (st != null && st.getItem() != null) {
                int count = st.count > 48 ? 5 : (st.count > 32 ? 4 : (st.count > 16 ? 3 : (st.count > 1 ? 2 : 1)));
                boolean depth = model.hasDepth();
                if (physics) {
                    float spin = Modules.ITEM_PHYSICS.spin.getF();
                    float rot = item.getEntityId() * 47 % 360;
                    if (!item.onGround && spin > 0.0F) {
                        rot += (item.getAge() + tickDelta) * 12.0F * spin;
                    }

                    if (depth) {
                        GlStateManager.translate((float)x, (float)y + 0.125F, (float)z);
                        GlStateManager.rotate(rot, 0.0F, 1.0F, 0.0F);
                    } else {
                        GlStateManager.translate((float)x, (float)y + 0.02F, (float)z);
                        GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
                        GlStateManager.rotate(rot, 0.0F, 0.0F, 1.0F);
                        GlStateManager.translate(0.0F, -0.12F, 0.0F);
                    }
                } else {
                    float bob = (float)Math.sin((item.getAge() + tickDelta) / 10.0F + item.hoverHeight) * 0.1F + 0.1F;
                    GlStateManager.translate((float)x, (float)y + bob + 0.15F, (float)z);
                    GlStateManager.rotate(180.0F - MinecraftClient.getInstance().getEntityRenderManager().yaw, 0.0F, 1.0F, 0.0F);
                    if (depth) {
                        GlStateManager.scale(1.0F, 1.0F, 0.08F);
                    }
                }

                GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                cir.setReturnValue(count);
            }
        }
    }
}
