package com.astralclient.cosmetics;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

public final class EmoteManager {
   private static Emote current;
   private static long startNanos;
   private static CameraType previousPerspective;
   private static final float BLEND = 0.22F;

   // ---- Astral Collection keyframe tables (generated, COSMETICS_SPEC.md 7) ----
   private static final float[][] KF_FACEPALM_HEAD = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.35F, 24.0F, 0.0F, 0.0F}, {0.7F, 26.0F, -9.0F, 0.0F}, {1.05F, 26.0F, 9.0F, 0.0F}, {1.4F, 26.0F, -9.0F, 0.0F}, {1.75F, 26.0F, 7.0F, 0.0F}, {2.1F, 24.0F, 0.0F, 0.0F}};
   private static final float[][] KF_FACEPALM_BODY = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.4F, 8.0F, 0.0F, 0.0F}, {2.6F, 8.0F, 0.0F, 0.0F}};
   private static final float[][] KF_FACEPALM_RIGHT_ARM = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.35F, -128.0F, -38.0F, 0.0F}, {2.2F, -128.0F, -38.0F, 0.0F}, {2.6F, 0.0F, 0.0F, 0.0F}};
   private static final float[][] KF_FACEPALM_LEFT_ARM = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.4F, -8.0F, 0.0F, -6.0F}, {2.6F, -8.0F, 0.0F, -6.0F}};
   private static final float[][] KF_VICTORY_HEAD = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.3F, -22.0F, 0.0F, 0.0F}, {2.8F, -22.0F, 0.0F, 0.0F}};
   private static final float[][] KF_VICTORY_RIGHT_ARM = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.3F, -10.0F, 0.0F, 152.0F}, {0.6F, -10.0F, 0.0F, 128.0F}, {0.9F, -10.0F, 0.0F, 152.0F}, {1.2F, -10.0F, 0.0F, 128.0F}, {1.5F, -10.0F, 0.0F, 152.0F}, {2.8F, -10.0F, 0.0F, 152.0F}};
   private static final float[][] KF_VICTORY_LEFT_ARM = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.3F, -10.0F, 0.0F, -152.0F}, {0.6F, -10.0F, 0.0F, -128.0F}, {0.9F, -10.0F, 0.0F, -152.0F}, {1.2F, -10.0F, 0.0F, -128.0F}, {1.5F, -10.0F, 0.0F, -152.0F}, {2.8F, -10.0F, 0.0F, -152.0F}};
   private static final float[][] KF_VICTORY_RIGHT_LEG = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.3F, 0.0F, 0.0F, 8.0F}, {2.8F, 0.0F, 0.0F, 8.0F}};
   private static final float[][] KF_VICTORY_LEFT_LEG = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.3F, 0.0F, 0.0F, -8.0F}, {2.8F, 0.0F, 0.0F, -8.0F}};
   private static final float[][] KF_SALUTE_HEAD = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.25F, -4.0F, 0.0F, 0.0F}, {2.5F, -4.0F, 0.0F, 0.0F}};
   private static final float[][] KF_SALUTE_RIGHT_ARM = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.25F, -146.0F, -12.0F, 22.0F}, {2.1F, -146.0F, -12.0F, 22.0F}, {2.5F, 0.0F, 0.0F, 0.0F}};
   private static final float[][] KF_SALUTE_LEFT_ARM = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.25F, 0.0F, 0.0F, -2.0F}, {2.5F, 0.0F, 0.0F, -2.0F}};
   private static final float[][] KF_SALUTE_RIGHT_LEG = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.25F, 0.0F, 0.0F, 0.0F}};
   private static final float[][] KF_SALUTE_LEFT_LEG = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.25F, 0.0F, 0.0F, 0.0F}};
   private static final float[][] KF_SHRUG_HEAD = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.3F, -6.0F, 0.0F, 13.0F}, {0.8F, -6.0F, 0.0F, -13.0F}, {1.3F, -6.0F, 0.0F, 13.0F}, {1.8F, -6.0F, 0.0F, 0.0F}};
   private static final float[][] KF_SHRUG_RIGHT_ARM = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.3F, -28.0F, 18.0F, 34.0F}, {1.8F, -28.0F, 18.0F, 34.0F}, {2.2F, 0.0F, 0.0F, 0.0F}};
   private static final float[][] KF_SHRUG_LEFT_ARM = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.3F, -28.0F, -18.0F, -34.0F}, {1.8F, -28.0F, -18.0F, -34.0F}, {2.2F, 0.0F, 0.0F, 0.0F}};
   private static final float[][] KF_THINK_HEAD = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.4F, 6.0F, -14.0F, 8.0F}, {1.2F, 10.0F, -14.0F, 8.0F}, {1.8F, 4.0F, -14.0F, 8.0F}, {2.4F, 10.0F, -14.0F, 8.0F}, {2.8F, 6.0F, -14.0F, 8.0F}};
   private static final float[][] KF_THINK_RIGHT_ARM = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.4F, -104.0F, -42.0F, 0.0F}, {2.8F, -104.0F, -42.0F, 0.0F}, {3.2F, 0.0F, 0.0F, 0.0F}};
   private static final float[][] KF_THINK_LEFT_ARM = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.4F, -42.0F, 34.0F, 0.0F}, {2.8F, -42.0F, 34.0F, 0.0F}, {3.2F, 0.0F, 0.0F, 0.0F}};
   private static final float[][] KF_CHEER_HEAD = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.3F, -14.0F, 0.0F, 8.0F}, {0.6F, -14.0F, 0.0F, -8.0F}, {0.9F, -14.0F, 0.0F, 8.0F}, {1.2F, -14.0F, 0.0F, -8.0F}, {1.5F, -14.0F, 0.0F, 8.0F}, {1.8F, -14.0F, 0.0F, -8.0F}, {2.1F, -14.0F, 0.0F, 8.0F}, {2.4F, -14.0F, 0.0F, 0.0F}};
   private static final float[][] KF_CHEER_BODY = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.3F, 0.0F, 6.0F, 0.0F}, {0.6F, 0.0F, -6.0F, 0.0F}, {0.9F, 0.0F, 6.0F, 0.0F}, {1.2F, 0.0F, -6.0F, 0.0F}, {1.5F, 0.0F, 6.0F, 0.0F}, {1.8F, 0.0F, -6.0F, 0.0F}, {2.1F, 0.0F, 6.0F, 0.0F}, {2.4F, 0.0F, 0.0F, 0.0F}};
   private static final float[][] KF_CHEER_RIGHT_ARM = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.3F, -8.0F, 0.0F, 172.0F}, {0.6F, -8.0F, 0.0F, 140.0F}, {0.9F, -8.0F, 0.0F, 172.0F}, {1.2F, -8.0F, 0.0F, 140.0F}, {1.5F, -8.0F, 0.0F, 172.0F}, {1.8F, -8.0F, 0.0F, 140.0F}, {2.1F, -8.0F, 0.0F, 172.0F}, {2.4F, -8.0F, 0.0F, 156.0F}};
   private static final float[][] KF_CHEER_LEFT_ARM = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.3F, -8.0F, 0.0F, -140.0F}, {0.6F, -8.0F, 0.0F, -172.0F}, {0.9F, -8.0F, 0.0F, -140.0F}, {1.2F, -8.0F, 0.0F, -172.0F}, {1.5F, -8.0F, 0.0F, -140.0F}, {1.8F, -8.0F, 0.0F, -172.0F}, {2.1F, -8.0F, 0.0F, -140.0F}, {2.4F, -8.0F, 0.0F, -156.0F}};

   private static final float[] KF_OUT = new float[3];

   /**
    * Astral Collection keyframes: rows {timeSec, pitchDeg, yawDeg, rollDeg} sorted by time; smoothstep between keys,
    * clamped at both ends. Returns radians in a shared scratch array (render thread only, no allocation).
    */
   private static float[] kf(float[][] k, float t) {
      float[] a = k[0];
      float[] b = k[k.length - 1];
      float f = 0.0F;
      if (t <= a[0]) {
         b = a;
      } else if (t < b[0]) {
         for (int i = 1; i < k.length; i++) {
            if (t <= k[i][0]) {
               a = k[i - 1];
               b = k[i];
               f = (t - a[0]) / (b[0] - a[0]);
               f = f * f * (3.0F - 2.0F * f);
               break;
            }
         }
      } else {
         a = b;
      }

      float d = (float) Math.PI / 180.0F;
      float[] o = KF_OUT;
      o[0] = (a[1] + (b[1] - a[1]) * f) * d;
      o[1] = (a[2] + (b[2] - a[2]) * f) * d;
      o[2] = (a[3] + (b[3] - a[3]) * f) * d;
      return o;
   }

   private EmoteManager() {
   }

   public static Emote current() {
      return current;
   }

   public static boolean isPlaying() {
      return current != null;
   }

   public static float elapsed() {
      return current == null ? 0.0F : (float)(System.nanoTime() - startNanos) / 1.0E9F;
   }

   public static void play(Emote e) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && e != null) {
         boolean wasPlaying = current != null;
         current = e;
         startNanos = System.nanoTime();
         if (!wasPlaying && Cosmetics.emoteThirdPerson.get() && mc.options.getCameraType().isFirstPerson()) {
            previousPerspective = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         }
      }
   }

   public static void stop() {
      if (current != null) {
         current = null;
         Minecraft mc = Minecraft.getInstance();
         if (previousPerspective != null && mc.options != null && mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT) {
            mc.options.setCameraType(previousPerspective);
         }

         previousPerspective = null;
      }
   }

   public static void tick(Minecraft mc) {
      if (current != null) {
         if (mc.player != null && mc.level != null) {
            float t = elapsed();
            boolean moving = mc.player.input != null
               && (mc.player.input.getMoveVector().lengthSquared() > 1.0E-4F || mc.player.input.keyPresses.jump());
            if (t > 0.35F && moving || mc.options.keyAttack.isDown() || t > current.duration) {
               stop();
            }
         } else {
            current = null;
            previousPerspective = null;
         }
      }
   }

   public static void applyPose(HumanoidModel<?> m, int entityId) {
      Emote e = current;
      if (e != null) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null && entityId == mc.player.getId()) {
            float t = elapsed();
            float w = Math.min(1.0F, t / 0.22F);
            if (!e.loop) {
               w = Math.min(w, Math.max(0.0F, (e.duration - t) / 0.22F));
            }

            w = w * w * (3.0F - 2.0F * w);
            if (!(w <= 0.0F)) {
               float pi = (float) Math.PI;
               switch (e) {
                  case WAVE:
                     set(m.rightArm, -2.75F, 0.0F, -0.35F + Mth.sin(t * 11.0F) * 0.38F, w);
                     set(m.leftArm, 0.05F, 0.0F, 0.08F, w);
                     set(m.head, -0.12F, 0.15F, 0.0F, w);
                     break;
                  case DAB:
                     set(m.leftArm, -0.15F, 0.0F, -(pi / 2.0F + 0.65F), w);
                     set(m.rightArm, -1.75F, -0.95F, 0.1F, w);
                     set(m.head, 0.6F, 0.55F, 0.0F, w);
                     break;
                  case CLAP:
                     float c = Math.abs(Mth.sin(t * pi * 2.4F));
                     set(m.rightArm, -1.3F, -(0.12F + 0.42F * c), 0.0F, w);
                     set(m.leftArm, -1.3F, 0.12F + 0.42F * c, 0.0F, w);
                     set(m.head, 0.1F, 0.0F, 0.0F, w);
                     break;
                  case TPOSE:
                     set(m.rightArm, 0.0F, 0.0F, pi / 2.0F, w);
                     set(m.leftArm, 0.0F, 0.0F, -pi / 2.0F, w);
                     set(m.head, 0.0F, 0.0F, 0.0F, w);
                     break;
                  case DANCE:
                     float s = Mth.sin(t * 6.0F);
                     set(m.body, 0.0F, Mth.sin(t * 3.0F) * 0.3F, 0.0F, w);
                     set(m.rightArm, -1.4F - 1.2F * s, 0.0F, -0.35F, w);
                     set(m.leftArm, -1.4F + 1.2F * s, 0.0F, 0.35F, w);
                     set(m.head, Mth.sin(t * 12.0F) * 0.12F, Mth.sin(t * 3.0F) * 0.45F, 0.0F, w);
                     set(m.rightLeg, Math.min(0.0F, s) * 0.55F, 0.0F, 0.05F, w);
                     set(m.leftLeg, Math.min(0.0F, -s) * 0.55F, 0.0F, -0.05F, w);
                     break;
                  case BOW:
                     float k = Mth.sin(Math.min(1.0F, t / (e.duration * 0.5F)) * pi);
                     float b = k * w;
                     m.body.xRot = Mth.lerp(b, m.body.xRot, 0.55F);
                     m.head.xRot = Mth.lerp(b, m.head.xRot, 0.5F);
                     m.head.y = Mth.lerp(b, m.head.y, 4.2F);
                     m.body.y = Mth.lerp(b, m.body.y, 3.2F);
                     m.rightArm.y = Mth.lerp(b, m.rightArm.y, 5.2F);
                     m.leftArm.y = Mth.lerp(b, m.leftArm.y, 5.2F);
                     m.rightArm.xRot = Mth.lerp(b, m.rightArm.xRot, 0.45F);
                     m.leftArm.xRot = Mth.lerp(b, m.leftArm.xRot, -0.9F);
                     m.leftArm.yRot = Mth.lerp(b, m.leftArm.yRot, 0.6F);
                     m.rightLeg.z = Mth.lerp(b, m.rightLeg.z, 4.0F);
                     m.leftLeg.z = Mth.lerp(b, m.leftLeg.z, 4.0F);
                     m.rightLeg.y = Mth.lerp(b, m.rightLeg.y, 12.2F);
                     m.leftLeg.y = Mth.lerp(b, m.leftLeg.y, 12.2F);
                     break;
                  case FACEPALM: {
                     float[] rHead = kf(KF_FACEPALM_HEAD, t);
                     set(m.head, rHead[0], rHead[1], rHead[2], w);
                     float[] rBody = kf(KF_FACEPALM_BODY, t);
                     set(m.body, rBody[0], rBody[1], rBody[2], w);
                     float[] rRightArm = kf(KF_FACEPALM_RIGHT_ARM, t);
                     set(m.rightArm, rRightArm[0], rRightArm[1], rRightArm[2], w);
                     float[] rLeftArm = kf(KF_FACEPALM_LEFT_ARM, t);
                     set(m.leftArm, rLeftArm[0], rLeftArm[1], rLeftArm[2], w);
                     break;
                  }
                  case VICTORY: {
                     float[] rHead = kf(KF_VICTORY_HEAD, t);
                     set(m.head, rHead[0], rHead[1], rHead[2], w);
                     float[] rRightArm = kf(KF_VICTORY_RIGHT_ARM, t);
                     set(m.rightArm, rRightArm[0], rRightArm[1], rRightArm[2], w);
                     float[] rLeftArm = kf(KF_VICTORY_LEFT_ARM, t);
                     set(m.leftArm, rLeftArm[0], rLeftArm[1], rLeftArm[2], w);
                     float[] rRightLeg = kf(KF_VICTORY_RIGHT_LEG, t);
                     set(m.rightLeg, rRightLeg[0], rRightLeg[1], rRightLeg[2], w);
                     float[] rLeftLeg = kf(KF_VICTORY_LEFT_LEG, t);
                     set(m.leftLeg, rLeftLeg[0], rLeftLeg[1], rLeftLeg[2], w);
                     break;
                  }
                  case SALUTE: {
                     float[] rHead = kf(KF_SALUTE_HEAD, t);
                     set(m.head, rHead[0], rHead[1], rHead[2], w);
                     float[] rRightArm = kf(KF_SALUTE_RIGHT_ARM, t);
                     set(m.rightArm, rRightArm[0], rRightArm[1], rRightArm[2], w);
                     float[] rLeftArm = kf(KF_SALUTE_LEFT_ARM, t);
                     set(m.leftArm, rLeftArm[0], rLeftArm[1], rLeftArm[2], w);
                     float[] rRightLeg = kf(KF_SALUTE_RIGHT_LEG, t);
                     set(m.rightLeg, rRightLeg[0], rRightLeg[1], rRightLeg[2], w);
                     float[] rLeftLeg = kf(KF_SALUTE_LEFT_LEG, t);
                     set(m.leftLeg, rLeftLeg[0], rLeftLeg[1], rLeftLeg[2], w);
                     break;
                  }
                  case SHRUG: {
                     float[] rHead = kf(KF_SHRUG_HEAD, t);
                     set(m.head, rHead[0], rHead[1], rHead[2], w);
                     float[] rRightArm = kf(KF_SHRUG_RIGHT_ARM, t);
                     set(m.rightArm, rRightArm[0], rRightArm[1], rRightArm[2], w);
                     float[] rLeftArm = kf(KF_SHRUG_LEFT_ARM, t);
                     set(m.leftArm, rLeftArm[0], rLeftArm[1], rLeftArm[2], w);
                     break;
                  }
                  case THINK: {
                     float[] rHead = kf(KF_THINK_HEAD, t);
                     set(m.head, rHead[0], rHead[1], rHead[2], w);
                     float[] rRightArm = kf(KF_THINK_RIGHT_ARM, t);
                     set(m.rightArm, rRightArm[0], rRightArm[1], rRightArm[2], w);
                     float[] rLeftArm = kf(KF_THINK_LEFT_ARM, t);
                     set(m.leftArm, rLeftArm[0], rLeftArm[1], rLeftArm[2], w);
                     break;
                  }
                  case CHEER: {
                     float[] rHead = kf(KF_CHEER_HEAD, t);
                     set(m.head, rHead[0], rHead[1], rHead[2], w);
                     float[] rBody = kf(KF_CHEER_BODY, t);
                     set(m.body, rBody[0], rBody[1], rBody[2], w);
                     float[] rRightArm = kf(KF_CHEER_RIGHT_ARM, t);
                     set(m.rightArm, rRightArm[0], rRightArm[1], rRightArm[2], w);
                     float[] rLeftArm = kf(KF_CHEER_LEFT_ARM, t);
                     set(m.leftArm, rLeftArm[0], rLeftArm[1], rLeftArm[2], w);
                     break;
                  }
               }

            }
         }
      }
   }

   private static void set(ModelPart p, float pitch, float yaw, float roll, float w) {
      p.xRot = Mth.lerp(w, p.xRot, pitch);
      p.yRot = Mth.lerp(w, p.yRot, yaw);
      p.zRot = Mth.lerp(w, p.zRot, roll);
   }
}
