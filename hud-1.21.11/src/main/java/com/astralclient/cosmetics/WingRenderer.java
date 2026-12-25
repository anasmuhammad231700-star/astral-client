package com.astralclient.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/**
 * v1.1 wings and halo (COSMETICS_SPEC.md section 9). Numbers come from cosmetics/src/wings.py, which also paints
 * wings.png / halo.png and renders the previews with the same transform chain.
 *
 * Wing = two hinged double-sided quads per side (inner arm panel + outer hand panel). The flap is driven by a
 * per-player smoothed state (phase, intensity, sneak) so speed changes never jump.
 */
public final class WingRenderer {
   private static final float PX = 1.0F / 16.0F;
   // geometry (model px -> blocks)
   private static final float ROOT_X = 0.5F * PX, ROOT_Y = 4.5F * PX, ROOT_Z = 2.3F * PX;
   private static final float BACKPACK_Z = 3.5F * PX, CAPE_Z = 1.2F * PX;
   private static final float LEN = 9.0F * PX, HINGE = 4.0F * PX, TOP = -5.0F * PX, BOTTOM = 6.0F * PX;
   private static final float U_HINGE = 16.0F / 64.0F, U_END = 36.0F / 64.0F, V_END = 44.0F / 64.0F;
   // animation (degrees / ticks)
   private static final float REST_YAW = 20.0F, MIN_YAW = 6.0F, SNEAK_YAW = 20.0F;
   private static final float REST_FOLD = 8.0F, SNEAK_FOLD = 14.0F, ROLL = 12.0F;
   private static final float SPEED_IDLE = 0.055F, SPEED_ADD = 0.22F, AMP_IDLE = 4.0F, AMP_ADD = 13.0F;
   private static final float LAG = 0.9F, EASE = 0.08F;
   // halo
   private static final float HALO_R = 0.28F, HALO_Y = -0.68F;

   /** per entity id: lastAge, phase, intensity, sneak */
   private static final Map<Integer, float[]> ANIM = new HashMap<>();

   private WingRenderer() {
   }

   /** Target flap intensity: idle 0, walking 0.3, sprinting 0.55, airborne 0.75, creative flight 1. */
   public static float intensity(Player p, float walkSpeed) {
      try {
         if (p.getAbilities().flying) {
            return 1.0F;
         }
         if (!p.onGround() && !p.isPassenger() && !p.isInWater()) {
            return 0.75F;
         }
         if (p.isSprinting()) {
            return 0.55F;
         }
      } catch (Throwable ignored) {
      }
      return walkSpeed > 0.08F ? 0.3F : 0.0F;
   }

   /** @return {yaw, fold, roll} in degrees */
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
      float k = 1.0F - (float)Math.exp(-dt * EASE);
      s[2] += (target - s[2]) * k;
      s[3] += ((sneaking ? 1.0F : 0.0F) - s[3]) * Math.min(1.0F, k * 2.0F);
      float in = s[2], sn = s[3];
      s[1] = (s[1] + dt * (SPEED_IDLE + SPEED_ADD * in)) % 6.2832F;
      float amp = (AMP_IDLE + AMP_ADD * in) * (1.0F - 0.6F * sn);
      float sin = Mth.sin(s[1]);
      float yaw = Math.max(MIN_YAW, REST_YAW + SNEAK_YAW * sn + amp * sin);
      float fold = Math.max(0.0F, REST_FOLD + SNEAK_FOLD * sn + amp * 0.6F * Mth.sin(s[1] - LAG));
      float roll = ROLL * (1.0F - 0.5F * sn) + amp * 0.5F * sin;
      return new float[]{yaw, fold, roll};
   }

   /** Call after body.translateAndRotate(ms). */
   public static void renderWings(PoseStack ms, SubmitNodeCollector out, int light, int entityId, float age, int color,
                                  boolean sneaking, float intensity, boolean backpack, boolean cape) {
      float[] p = pose(entityId, age, intensity, sneaking);
      int argb = color | 0xFF000000;
      for (int side = -1; side <= 1; side += 2) {
         ms.pushPose();
         ms.translate(side * ROOT_X, ROOT_Y, ROOT_Z + (backpack ? BACKPACK_Z : cape ? CAPE_Z : 0.0F));
         ms.mulPose(Axis.YP.rotationDegrees(side * -p[0]));
         ms.mulPose(Axis.ZP.rotationDegrees(side * -p[2]));
         if (side < 0) {
            ms.scale(-1.0F, 1.0F, 1.0F);
         }
         out.submitCustomGeometry(ms, RenderTypes.entityTranslucent(Cosmetics.WINGS_TEXTURE), (e, vc) ->
            quad(vc, e, 0.0F, HINGE, TOP, BOTTOM, 0.0F, U_HINGE, 0.0F, V_END, argb, light));
         ms.translate(HINGE, 0.0F, 0.0F);
         ms.mulPose(Axis.YP.rotationDegrees(-p[1]));
         out.submitCustomGeometry(ms, RenderTypes.entityTranslucent(Cosmetics.WINGS_TEXTURE), (e, vc) ->
            quad(vc, e, 0.0F, LEN - HINGE, TOP, BOTTOM, U_HINGE, U_END, 0.0F, V_END, argb, light));
         ms.popPose();
      }
   }

   /** Call after head.translateAndRotate(ms). Slow spin, gentle bob and a slight wobble; full-bright. */
   public static void renderHalo(PoseStack ms, SubmitNodeCollector out, float age, int color) {
      ms.pushPose();
      ms.translate(0.0F, HALO_Y + Mth.sin(age * 0.06F) * 0.02F, 0.0F);
      ms.mulPose(Axis.XP.rotationDegrees(4.0F * Mth.sin(age * 0.045F)));
      ms.mulPose(Axis.ZP.rotationDegrees(4.0F * Mth.cos(age * 0.045F)));
      ms.mulPose(Axis.YP.rotationDegrees(age * 1.2F));
      int argb = color | 0xFF000000;
      int full = 15728880;
      out.submitCustomGeometry(ms, RenderTypes.entityTranslucent(Cosmetics.HALO_TEXTURE), (e, vc) -> {
         vertex(vc, e, -HALO_R, 0.0F, -HALO_R, 0.0F, 0.0F, argb, full);
         vertex(vc, e, -HALO_R, 0.0F, HALO_R, 0.0F, 1.0F, argb, full);
         vertex(vc, e, HALO_R, 0.0F, HALO_R, 1.0F, 1.0F, argb, full);
         vertex(vc, e, HALO_R, 0.0F, -HALO_R, 1.0F, 0.0F, argb, full);
      });
      ms.popPose();
   }

   private static void quad(VertexConsumer vc, Pose e, float x0, float x1, float y0, float y1, float u0, float u1, float v0, float v1,
                            int argb, int light) {
      vertex(vc, e, x0, y0, 0.0F, u0, v0, argb, light);
      vertex(vc, e, x0, y1, 0.0F, u0, v1, argb, light);
      vertex(vc, e, x1, y1, 0.0F, u1, v1, argb, light);
      vertex(vc, e, x1, y0, 0.0F, u1, v0, argb, light);
   }

   private static void vertex(VertexConsumer vc, Pose e, float x, float y, float z, float u, float v, int argb, int light) {
      vc.addVertex(e, x, y, z).setColor(argb).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(e, 0.0F, -1.0F, 0.0F);
   }
}
