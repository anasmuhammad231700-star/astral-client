package com.astralclient.cosmetics;

import com.mojang.blaze3d.platform.GLX;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.util.Identifier;

public class CosmeticFeatureRenderer implements FeatureRenderer<AbstractClientPlayerEntity> {
    private final PlayerEntityRenderer renderer;

    public CosmeticFeatureRenderer(PlayerEntityRenderer renderer) {
        this.renderer = renderer;
    }

    public void render(
        AbstractClientPlayerEntity p, float limbAngle, float limbDistance, float tickDelta, float age, float headYaw, float headPitch, float scale
    ) {
        if (p == null || p.isInvisible()) {
            return;
        }
        try {
            this.renderCollection(p, limbDistance, tickDelta, age, scale);
        } catch (Throwable ignored) {
        }
        boolean w = Cosmetics.wingsFor(p);
        boolean h = Cosmetics.haloFor(p);
        if (w || h) {
            // v1.1 textured wings + halo (WingRenderer, COSMETICS_SPEC.md 9). Wings take the player's light, halo is full-bright.
            int light = p.getLightmapCoordinates(tickDelta);
            GlStateManager.pushMatrix();
            GlStateManager.enableTexture();
            GlStateManager.disableLighting();
            GlStateManager.disableCull();
            GlStateManager.enableBlend();
            GlStateManager.blendFuncSeparate(770, 771, 1, 0);
            GlStateManager.enableAlphaTest();
            GlStateManager.alphaFunc(516, 0.05F);
            if (p.isSneaking()) {
                GlStateManager.translate(0.0F, 0.2F, 0.0F);
            }

            if (w) {
                GlStateManager.pushMatrix();
                this.renderer.getModel().body.preRender(scale);
                WingRenderer.renderWings(p.getEntityId(), age, Cosmetics.wingsColorFor(p), p.isSneaking(),
                    WingRenderer.intensity(p, limbDistance), CosmeticIds.isBackpack(Cosmetics.bodyFor(p)), Cosmetics.capeFor(p) != null);
                GlStateManager.popMatrix();
            }

            if (h) {
                GLX.gl13MultiTexCoord2f(GLX.lightmapTextureUnit, 240.0F, 240.0F);
                GlStateManager.pushMatrix();
                this.renderer.getModel().head.preRender(scale);
                WingRenderer.renderHalo(age, Cosmetics.haloColorFor(p));
                GlStateManager.popMatrix();
                GLX.gl13MultiTexCoord2f(GLX.lightmapTextureUnit, light % 65536, light / 65536);
            }

            GlStateManager.alphaFunc(516, 0.1F);
            GlStateManager.enableCull();
            GlStateManager.enableLighting();
            GlStateManager.disableBlend();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.popMatrix();
        }
    }

    /**
     * Astral Collection: headwear (follows head), bodywear (follows body) and the Mini-Me pet (COSMETICS_SPEC.md 3, 4, 5).
     * Players without Astral resolve to index 0 / false everywhere, so nothing is drawn for them.
     */
    private void renderCollection(AbstractClientPlayerEntity p, float limb, float tickDelta, float age, float scale) {
        int hat = Cosmetics.hatFor(p);
        int body = Cosmetics.bodyFor(p);
        boolean pet = Cosmetics.petFor(p);
        if (hat == 0 && body == 0 && !pet) {
            return;
        }
        // hidden when the head slot holds anything (helmet, skull, pumpkin)
        if (hat != 0 && p.getArmorSlot(3) != null) {
            hat = 0;
        }
        boolean chestplate = p.getArmorSlot(2) != null;
        if (body == CosmeticIds.BODY_NECKLACE && chestplate) {
            body = 0;
        }
        if (pet && Cosmetics.isLocal(p) && !Cosmetics.previewRendering) {
            MinecraftClient mc = mc();
            // first person for the local player: only screen previews (inventory) may show it
            if (mc.options.perspective == 0 && mc.currentScreen == null) {
                pet = false;
            }
        }
        if (hat == 0 && body == 0 && !pet) {
            return;
        }
        PlayerEntityModel model = this.renderer.getModel();
        boolean sneaking = p.isSneaking();
        GlStateManager.pushMatrix();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableTexture();
        GlStateManager.enableAlphaTest();
        GlStateManager.alphaFunc(516, 0.1F);
        GlStateManager.disableCull();
        GlStateManager.enableRescaleNormal();
        if (sneaking) {
            GlStateManager.translate(0.0F, 0.2F, 0.0F);
        }
        if (hat != 0) {
            Identifier tex = Cosmetics.HAT_TEX[hat];
            if (tex != null) {
                this.renderer.bindTexture(tex);
                GlStateManager.pushMatrix();
                model.head.preRender(scale);
                if (CosmeticIds.isBandana(hat)) {
                    CosmeticModels.renderBandana(age, limb, sneaking);
                } else {
                    CosmeticModels.renderSnapback();
                }
                GlStateManager.popMatrix();
            }
        }
        if (body != 0) {
            Identifier tex = Cosmetics.BODY_TEX[body];
            if (tex != null) {
                this.renderer.bindTexture(tex);
                GlStateManager.pushMatrix();
                model.body.preRender(scale);
                if (CosmeticIds.isBackpack(body)) {
                    CosmeticModels.renderBackpack(chestplate);
                } else {
                    CosmeticModels.renderNecklace(limb);
                }
                GlStateManager.popMatrix();
            }
        }
        if (pet) {
            GlStateManager.pushMatrix();
            model.body.preRender(scale);
            MiniMe.render(p, model, age, sneaking, this.renderer);
            GlStateManager.popMatrix();
        }
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
    }

    @Override
    public boolean combineTextures() {
        return false;
    }

    static MinecraftClient mc() {
        return MinecraftClient.getInstance();
    }
}
