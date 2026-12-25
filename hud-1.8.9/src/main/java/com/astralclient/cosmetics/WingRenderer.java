package com.astralclient.cosmetics;

import com.mojang.blaze3d.platform.GlStateManager;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

/**
 * v1.1 wings and halo for 1.8.9 (COSMETICS_SPEC.md section 9), same numbers as the 1.21.11 / 26.4 WingRenderer and
 * cosmetics/src/wings.py. Wing = two hinged double-sided textured quads per side; the flap is driven by a per-player
 * smoothed state (phase, intensity, sneak). The caller binds nothing: each method binds its own texture.
 */
public final class WingRenderer {
    public static final Identifier WINGS_TEXTURE = new Identifier("astralclient", "textures/cosmetic/wings.png");
    public static final Identifier HALO_TEXTURE = new Identifier("astralclient", "textures/cosmetic/halo.png");
    private static final float PX = 1.0F / 16.0F;
    private static final float ROOT_X = 0.5F * PX, ROOT_Y = 4.5F * PX, ROOT_Z = 2.3F * PX;
    private static final float BACKPACK_Z = 3.5F * PX, CAPE_Z = 1.2F * PX;
    private static final float LEN = 9.0F * PX, HINGE = 4.0F * PX, TOP = -5.0F * PX, BOTTOM = 6.0F * PX;
    private static final float U_HINGE = 16.0F / 64.0F, U_END = 36.0F / 64.0F, V_END = 44.0F / 64.0F;
    private static final float REST_YAW = 20.0F, MIN_YAW = 6.0F, SNEAK_YAW = 20.0F;
    private static final float REST_FOLD = 8.0F, SNEAK_FOLD = 14.0F, ROLL = 12.0F;
    private static final float SPEED_IDLE = 0.055F, SPEED_ADD = 0.22F, AMP_IDLE = 4.0F, AMP_ADD = 13.0F;
    private static final float LAG = 0.9F, EASE = 0.08F;
    private static final float HALO_R = 0.28F, HALO_Y = -0.68F;

    /** per entity id: lastAge, phase, intensity, sneak */
    private static final Map<Integer, float[]> ANIM = new HashMap<Integer, float[]>();

    private WingRenderer() {
    }

    /** Target flap intensity: idle 0, walking 0.3, sprinting 0.55, airborne 0.75, creative flight 1. */
    public static float intensity(PlayerEntity p, float limbDistance) {
        try {
            if (p.abilities != null && p.abilities.flying) {
                return 1.0F;
            }
            if (!p.onGround && p.vehicle == null && !p.isTouchingWater()) {
                return 0.75F;
            }
            if (p.isSprinting()) {
                return 0.55F;
            }
        } catch (Throwable ignored) {
        }
        return limbDistance > 0.08F ? 0.3F : 0.0F;
    }

    private static float[] pose(int id, float age, float target, boolean sneaking) {
        if (ANIM.size() > 256) {
            ANIM.clear();
        }
        float[] s = ANIM.get(id);
        if (s == null) {
            s = new float[]{age, (id * 0.618F) % 6.2832F, target, sneaking ? 1.0F : 0.0F};
            ANIM.put(id, s);
        }
        float dt = age - s[0];
        if (dt < 0.0F || dt > 20.0F) {
            dt = 0.0F;
        }
        s[0] = age;
        float k = 1.0F - (float) Math.exp(-dt * EASE);
        s[2] += (target - s[2]) * k;
        s[3] += ((sneaking ? 1.0F : 0.0F) - s[3]) * Math.min(1.0F, k * 2.0F);
        float in = s[2], sn = s[3];
        s[1] = (s[1] + dt * (SPEED_IDLE + SPEED_ADD * in)) % 6.2832F;
        float amp = (AMP_IDLE + AMP_ADD * in) * (1.0F - 0.6F * sn);
        float sin = (float) Math.sin(s[1]);
        float yaw = Math.max(MIN_YAW, REST_YAW + SNEAK_YAW * sn + amp * sin);
        float fold = Math.max(0.0F, REST_FOLD + SNEAK_FOLD * sn + amp * 0.6F * (float) Math.sin(s[1] - LAG));
        float roll = ROLL * (1.0F - 0.5F * sn) + amp * 0.5F * sin;
        return new float[]{yaw, fold, roll};
    }

    /** Call after model.body.preRender(scale), with blend + alpha test on and cull off. */
    public static void renderWings(int entityId, float age, int color, boolean sneaking, float intensity, boolean backpack, boolean cape) {
        float[] p = pose(entityId, age, intensity, sneaking);
        MinecraftClient.getInstance().getTextureManager().bindTexture(WINGS_TEXTURE);
        float r = (color >> 16 & 0xFF) / 255.0F, g = (color >> 8 & 0xFF) / 255.0F, b = (color & 0xFF) / 255.0F;
        for (int side = -1; side <= 1; side += 2) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(side * ROOT_X, ROOT_Y, ROOT_Z + (backpack ? BACKPACK_Z : cape ? CAPE_Z : 0.0F));
            GlStateManager.rotate(side * -p[0], 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(side * -p[2], 0.0F, 0.0F, 1.0F);
            if (side < 0) {
                GlStateManager.scale(-1.0F, 1.0F, 1.0F);
            }
            quad(0.0F, HINGE, TOP, BOTTOM, 0.0F, U_HINGE, 0.0F, V_END, r, g, b);
            GlStateManager.translate(HINGE, 0.0F, 0.0F);
            GlStateManager.rotate(-p[1], 0.0F, 1.0F, 0.0F);
            quad(0.0F, LEN - HINGE, TOP, BOTTOM, U_HINGE, U_END, 0.0F, V_END, r, g, b);
            GlStateManager.popMatrix();
        }
    }

    /** Call after model.head.preRender(scale). Slow spin, gentle bob and a slight wobble. */
    public static void renderHalo(float age, int color) {
        MinecraftClient.getInstance().getTextureManager().bindTexture(HALO_TEXTURE);
        float r = (color >> 16 & 0xFF) / 255.0F, g = (color >> 8 & 0xFF) / 255.0F, b = (color & 0xFF) / 255.0F;
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0F, HALO_Y + (float) Math.sin(age * 0.06F) * 0.02F, 0.0F);
        GlStateManager.rotate(4.0F * (float) Math.sin(age * 0.045F), 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(4.0F * (float) Math.cos(age * 0.045F), 0.0F, 0.0F, 1.0F);
        GlStateManager.rotate(age * 1.2F, 0.0F, 1.0F, 0.0F);
        Tessellator t = Tessellator.getInstance();
        BufferBuilder buf = t.getBuffer();
        buf.begin(7, VertexFormats.POSITION_TEXTURE_COLOR);
        buf.vertex(-HALO_R, 0.0, -HALO_R).texture(0.0, 0.0).color(r, g, b, 1.0F).next();
        buf.vertex(-HALO_R, 0.0, HALO_R).texture(0.0, 1.0).color(r, g, b, 1.0F).next();
        buf.vertex(HALO_R, 0.0, HALO_R).texture(1.0, 1.0).color(r, g, b, 1.0F).next();
        buf.vertex(HALO_R, 0.0, -HALO_R).texture(1.0, 0.0).color(r, g, b, 1.0F).next();
        t.draw();
        GlStateManager.popMatrix();
    }

    private static void quad(float x0, float x1, float y0, float y1, float u0, float u1, float v0, float v1, float r, float g, float b) {
        Tessellator t = Tessellator.getInstance();
        BufferBuilder buf = t.getBuffer();
        buf.begin(7, VertexFormats.POSITION_TEXTURE_COLOR);
        buf.vertex(x0, y0, 0.0).texture(u0, v0).color(r, g, b, 1.0F).next();
        buf.vertex(x0, y1, 0.0).texture(u0, v1).color(r, g, b, 1.0F).next();
        buf.vertex(x1, y1, 0.0).texture(u1, v1).color(r, g, b, 1.0F).next();
        buf.vertex(x1, y0, 0.0).texture(u1, v0).color(r, g, b, 1.0F).next();
        t.draw();
    }
}
