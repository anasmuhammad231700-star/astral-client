package com.astralclient.cosmetics;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.model.ModelPart;
import net.minecraft.util.Identifier;

/**
 * Mini-Me pet (COSMETICS_SPEC.md section 5): the owner's own skin on a second player model, seated on the left shoulder.
 * Two private model instances (wide / slim) are created once; setAngles is never called on them, the pose is set here.
 */
public final class MiniMe {
    private static final float PX = 0.0625F;
    private static PlayerEntityModel wide;
    private static PlayerEntityModel slim;

    private MiniMe() {
    }

    private static PlayerEntityModel model(boolean thin) {
        if (thin) {
            if (slim == null) {
                slim = new PlayerEntityModel(0.0F, true);
            }
            return slim;
        }
        if (wide == null) {
            wide = new PlayerEntityModel(0.0F, false);
        }
        return wide;
    }

    /**
     * Body space. translate(+6.0, -0.2 - bob, 0) px -> scale(0.35) -> translate(0, -12, 0) px -> render.
     * owner = the wearer's model (for the head turn relative to the body).
     */
    public static void render(AbstractClientPlayerEntity p, PlayerEntityModel owner, float age, boolean sneaking, PlayerEntityRenderer renderer) {
        Identifier skin = p.getCapeId(); // yarn 1.8.9 build 604: getCapeId() is the SKIN getter (see PlayerEntityRenderer.getTexture)
        if (skin == null) {
            return;
        }
        boolean thin = "slim".equals(p.getModel());
        float headX = owner != null ? owner.head.posX : 0.0F;
        float headY = owner != null ? owner.head.posY : 0.0F;
        renderer.bindTexture(skin);
        draw(model(thin), age, sneaking, headX, headY);
    }

    /**
     * Menu card preview: the seated mini at full model scale, hips at the origin (caller scales / places it), same pose and bob.
     */
    public static void renderPreview(Identifier skin, boolean thin, float age) {
        if (skin == null) {
            return;
        }
        MinecraftClient.getInstance().getTextureManager().bindTexture(skin);
        PlayerEntityModel m = model(thin);
        float bob = 0.6F * Math.abs((float) Math.sin(age * 0.10F));
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0F, (-bob / 0.35F - 12.0F) * PX, 0.0F);
        pose(m, age, 0.0F, (float) Math.sin(age * 0.03F) * 0.4F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        m.head.render(PX);
        m.body.render(PX);
        m.rightArm.render(PX);
        m.leftArm.render(PX);
        m.rightLeg.render(PX);
        m.leftLeg.render(PX);
        m.hat.render(PX);
        m.jacket.render(PX);
        m.leftSleeve.render(PX);
        m.rightSleeve.render(PX);
        m.leftPants.render(PX);
        m.rightPants.render(PX);
        GlStateManager.popMatrix();
    }

    private static void draw(PlayerEntityModel m, float age, boolean sneaking, float headX, float headY) {
        float bob = sneaking ? 0.0F : 0.6F * Math.abs((float) Math.sin(age * 0.10F));
        GlStateManager.pushMatrix();
        GlStateManager.translate(6.0F * PX, (-0.2F - bob) * PX, 0.0F);
        GlStateManager.scale(0.35F, 0.35F, 0.35F);
        GlStateManager.translate(0.0F, -12.0F * PX, 0.0F);
        pose(m, age, headX, headY);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        m.head.render(PX);
        m.body.render(PX);
        m.rightArm.render(PX);
        m.leftArm.render(PX);
        m.rightLeg.render(PX);
        m.leftLeg.render(PX);
        m.hat.render(PX);
        m.jacket.render(PX);
        m.leftSleeve.render(PX);
        m.rightSleeve.render(PX);
        m.leftPants.render(PX);
        m.rightPants.render(PX);
        GlStateManager.popMatrix();
    }

    private static void rot(ModelPart part, float x, float y, float z) {
        part.posX = x;
        part.posY = y;
        part.posZ = z;
    }

    private static void pose(PlayerEntityModel m, float age, float headX, float headY) {
        m.child = false;
        m.riding = false;
        m.sneaking = false;
        m.handSwingProgress = 0.0F;
        rot(m.head, headX * 0.6F, headY * 0.6F, 0.0F);
        rot(m.body, 0.0F, 0.0F, 0.0F);
        float arm = -0.30F + 0.05F * (float) Math.sin(age * 0.067F);
        rot(m.rightArm, arm, 0.0F, 0.0F);
        rot(m.leftArm, arm, 0.0F, 0.0F);
        rot(m.rightLeg, -1.40F, 0.10F, 0.0F);
        rot(m.leftLeg, -1.40F, -0.10F, 0.0F);
        // vanilla pivots (a fresh model never had setAngles run, but keep them exact in case)
        m.head.setPivot(0.0F, 0.0F, 0.0F);
        m.body.setPivot(0.0F, 0.0F, 0.0F);
        m.rightLeg.setPivot(-1.9F, 12.0F, 0.0F);
        m.leftLeg.setPivot(1.9F, 12.0F, 0.0F);
        EntityModel.copyModelPart(m.head, m.hat);
        EntityModel.copyModelPart(m.body, m.jacket);
        EntityModel.copyModelPart(m.rightArm, m.rightSleeve);
        EntityModel.copyModelPart(m.leftArm, m.leftSleeve);
        EntityModel.copyModelPart(m.rightLeg, m.rightPants);
        EntityModel.copyModelPart(m.leftLeg, m.leftPants);
    }
}
