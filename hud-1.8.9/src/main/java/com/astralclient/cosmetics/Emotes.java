package com.astralclient.cosmetics;

import com.astralclient.module.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.model.ModelPart;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;

public final class Emotes {
    private static Emotes.Emote current;
    private static long start;
    private static int savedPerspective = -1;
    private static double sx;
    private static double sz;
    public static boolean firstPersonArm;

    private static final float[][] KF_FACEPALM_HEAD = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.35F, 24.0F, 0.0F, 0.0F}, {0.7F, 26.0F, -9.0F, 0.0F}, {1.05F, 26.0F, 9.0F, 0.0F}, {1.4F, 26.0F, -9.0F, 0.0F}, {1.75F, 26.0F, 7.0F, 0.0F}, {2.1F, 24.0F, 0.0F, 0.0F}};
    private static final float[][] KF_FACEPALM_BODY = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.4F, 8.0F, 0.0F, 0.0F}, {2.6F, 8.0F, 0.0F, 0.0F}};
    private static final float[][] KF_FACEPALM_RIGHT_ARM = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.35F, -128.0F, -38.0F, 0.0F}, {2.2F, -128.0F, -38.0F, 0.0F}, {2.6F, 0.0F, 0.0F, 0.0F}};
    private static final float[][] KF_FACEPALM_LEFT_ARM = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.4F, -8.0F, 0.0F, -6.0F}, {2.6F, -8.0F, 0.0F, -6.0F}};
    private static final float[][] KF_VICTORY_HEAD = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.3F, -22.0F, 0.0F, 0.0F}, {2.8F, -22.0F, 0.0F, 0.0F}};
    private static final float[][] KF_VICTORY_RIGHT_ARM = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.3F, -10.0F, 0.0F, 152.0F}, {0.6F, -10.0F, 0.0F, 128.0F}, {0.9F, -10.0F, 0.0F, 152.0F}, {1.2F, -10.0F, 0.0F, 128.0F}, {1.5F, -10.0F, 0.0F, 152.0F}, {2.8F, -10.0F, 0.0F, 152.0F}};
    private static final float[][] KF_VICTORY_LEFT_ARM = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.3F, -10.0F, 0.0F, -152.0F}, {0.6F, -10.0F, 0.0F, -128.0F}, {0.9F, -10.0F, 0.0F, -152.0F}, {1.2F, -10.0F, 0.0F, -128.0F}, {1.5F, -10.0F, 0.0F, -152.0F}, {2.8F, -10.0F, 0.0F, -152.0F}};
    private static final float[][] KF_VICTORY_RIGHT_LEG = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.3F, 0.0F, 0.0F, 8.0F}, {2.8F, 0.0F, 0.0F, 8.0F}};
    private static final float[][] KF_VICTORY_LEFT_LEG = {{0.0F, 0.0F, 0.0F, 0.0F}, {0.3F, 0.0F, 0.0F, -8.0F}, {2.8F, 0.0F, 0.0F, -8.0F}};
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

    /** Scratch output of kf() (render thread only, no per-frame allocation). */
    private static final float[] KF_OUT = new float[3];

    /** Astral Collection keyframes: rows {timeSec, pitchDeg, yawDeg, rollDeg} sorted by time; smoothstep between keys; radians into KF_OUT. */
    private static void kf(float[][] k, float t) {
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
        KF_OUT[0] = (a[1] + (b[1] - a[1]) * f) * d;
        KF_OUT[1] = (a[2] + (b[2] - a[2]) * f) * d;
        KF_OUT[2] = (a[3] + (b[3] - a[3]) * f) * d;
    }

    private Emotes() {
    }

    public static Emotes.Emote current() {
        return current;
    }

    public static void play(Emotes.Emote e) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            current = e;
            start = System.currentTimeMillis();
            sx = mc.player.x;
            sz = mc.player.z;
            if (Modules.CLIENT.emoteCamera.get() && mc.options.perspective == 0 && savedPerspective < 0) {
                savedPerspective = 0;
                mc.options.perspective = 2;
            }
        }
    }

    public static void stop() {
        current = null;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (savedPerspective >= 0) {
            mc.options.perspective = savedPerspective;
            savedPerspective = -1;
        }
    }

    public static void tick(MinecraftClient mc) {
        if (current != null) {
            if (mc.player == null) {
                stop();
            } else {
                long el = System.currentTimeMillis() - start;
                double dx = mc.player.x - sx;
                double dz = mc.player.z - sz;
                boolean moved = dx * dx + dz * dz > 0.04 || mc.options.attackKey.isPressed() || mc.options.jumpKey.isPressed();
                if (el > current.duration || moved) {
                    stop();
                }
            }
        }
    }

    private static float blend(long el, int dur) {
        float in = Math.min(1.0F, (float)el / 250.0F);
        float out = Math.min(1.0F, (float)(dur - el) / 250.0F);
        float b = Math.max(0.0F, Math.min(in, out));
        return b * b * (3.0F - 2.0F * b);
    }

    public static void apply(PlayerEntityModel m, Entity entity) {
        if (current != null && !firstPersonArm) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (entity == mc.player) {
                long el = System.currentTimeMillis() - start;
                if (el <= current.duration) {
                    float b = blend(el, current.duration);
                    float t = (float)el / 1000.0F;
                    float pi = (float) Math.PI;
                    switch (current) {
                        case WAVE:
                            set(m.rightArm, b, 0.0F, 0.0F, 2.6F + MathHelper.sin(t * 10.0F) * 0.35F);
                            set(m.head, b, -0.1F, 0.15F, 0.0F);
                            break;
                        case DAB:
                            set(m.rightArm, b, -0.35F, 0.0F, 2.25F);
                            set(m.leftArm, b, -1.55F, 1.0F, 0.0F);
                            set(m.head, b, 0.55F, 0.75F, 0.1F);
                            set(m.body, b, 0.12F, 0.15F, 0.0F);
                            break;
                        case CLAP:
                            float c = 0.18F + Math.abs(MathHelper.sin(t * 9.0F)) * 0.42F;
                            set(m.rightArm, b, -1.3F, -c, 0.0F);
                            set(m.leftArm, b, -1.3F, c, 0.0F);
                            break;
                        case TPOSE:
                            set(m.rightArm, b, 0.0F, 0.0F, pi / 2.0F);
                            set(m.leftArm, b, 0.0F, 0.0F, -pi / 2.0F);
                            set(m.rightLeg, b, 0.0F, 0.0F, 0.0F);
                            set(m.leftLeg, b, 0.0F, 0.0F, 0.0F);
                            set(m.head, b, 0.0F, 0.0F, 0.0F);
                            break;
                        case DANCE:
                            float s = MathHelper.sin(t * 8.0F);
                            float s2 = MathHelper.sin(t * 4.0F);
                            set(m.rightArm, b, -0.3F, 0.0F, 1.4F + s * 1.1F);
                            set(m.leftArm, b, -0.3F, 0.0F, -1.4F + s * 1.1F);
                            set(m.rightLeg, b, s * 0.45F, 0.0F, 0.05F);
                            set(m.leftLeg, b, -s * 0.45F, 0.0F, -0.05F);
                            set(m.head, b, 0.1F, s2 * 0.35F, s * 0.15F);
                            set(m.body, b, 0.0F, s2 * 0.25F, 0.0F);
                            break;
                        case SALUTE:
                            set(m.rightArm, b, -2.35F, -0.55F, 0.35F);
                            set(m.head, b, -0.05F, 0.0F, 0.0F);
                            break;
                        case FACEPALM: {
                            kf(KF_FACEPALM_HEAD, t);
                            set(m.head, b, KF_OUT[0], KF_OUT[1], KF_OUT[2]);
                            kf(KF_FACEPALM_BODY, t);
                            set(m.body, b, KF_OUT[0], KF_OUT[1], KF_OUT[2]);
                            kf(KF_FACEPALM_RIGHT_ARM, t);
                            set(m.rightArm, b, KF_OUT[0], KF_OUT[1], KF_OUT[2]);
                            kf(KF_FACEPALM_LEFT_ARM, t);
                            set(m.leftArm, b, KF_OUT[0], KF_OUT[1], KF_OUT[2]);
                            break;
                        }
                        case VICTORY: {
                            kf(KF_VICTORY_HEAD, t);
                            set(m.head, b, KF_OUT[0], KF_OUT[1], KF_OUT[2]);
                            kf(KF_VICTORY_RIGHT_ARM, t);
                            set(m.rightArm, b, KF_OUT[0], KF_OUT[1], KF_OUT[2]);
                            kf(KF_VICTORY_LEFT_ARM, t);
                            set(m.leftArm, b, KF_OUT[0], KF_OUT[1], KF_OUT[2]);
                            kf(KF_VICTORY_RIGHT_LEG, t);
                            set(m.rightLeg, b, KF_OUT[0], KF_OUT[1], KF_OUT[2]);
                            kf(KF_VICTORY_LEFT_LEG, t);
                            set(m.leftLeg, b, KF_OUT[0], KF_OUT[1], KF_OUT[2]);
                            break;
                        }
                        case SHRUG: {
                            kf(KF_SHRUG_HEAD, t);
                            set(m.head, b, KF_OUT[0], KF_OUT[1], KF_OUT[2]);
                            kf(KF_SHRUG_RIGHT_ARM, t);
                            set(m.rightArm, b, KF_OUT[0], KF_OUT[1], KF_OUT[2]);
                            kf(KF_SHRUG_LEFT_ARM, t);
                            set(m.leftArm, b, KF_OUT[0], KF_OUT[1], KF_OUT[2]);
                            break;
                        }
                        case THINK: {
                            kf(KF_THINK_HEAD, t);
                            set(m.head, b, KF_OUT[0], KF_OUT[1], KF_OUT[2]);
                            kf(KF_THINK_RIGHT_ARM, t);
                            set(m.rightArm, b, KF_OUT[0], KF_OUT[1], KF_OUT[2]);
                            kf(KF_THINK_LEFT_ARM, t);
                            set(m.leftArm, b, KF_OUT[0], KF_OUT[1], KF_OUT[2]);
                            break;
                        }
                        case CHEER: {
                            kf(KF_CHEER_HEAD, t);
                            set(m.head, b, KF_OUT[0], KF_OUT[1], KF_OUT[2]);
                            kf(KF_CHEER_BODY, t);
                            set(m.body, b, KF_OUT[0], KF_OUT[1], KF_OUT[2]);
                            kf(KF_CHEER_RIGHT_ARM, t);
                            set(m.rightArm, b, KF_OUT[0], KF_OUT[1], KF_OUT[2]);
                            kf(KF_CHEER_LEFT_ARM, t);
                            set(m.leftArm, b, KF_OUT[0], KF_OUT[1], KF_OUT[2]);
                            break;
                        }
                    }

                    PlayerEntityModel.copyModelPart(m.leftLeg, m.leftPants);
                    PlayerEntityModel.copyModelPart(m.rightLeg, m.rightPants);
                    PlayerEntityModel.copyModelPart(m.leftArm, m.leftSleeve);
                    PlayerEntityModel.copyModelPart(m.rightArm, m.rightSleeve);
                    PlayerEntityModel.copyModelPart(m.body, m.jacket);
                    PlayerEntityModel.copyModelPart(m.head, m.hat);
                }
            }
        }
    }

    private static void set(ModelPart p, float b, float x, float y, float z) {
        p.posX = p.posX + (x - p.posX) * b;
        p.posY = p.posY + (y - p.posY) * b;
        p.posZ = p.posZ + (z - p.posZ) * b;
    }

    public static enum Emote {
        WAVE("wave", "smile", 3000),
        DAB("dab", "star", 2200),
        CLAP("clap", "heart", 3000),
        TPOSE("tpose", "person", 3000),
        DANCE("dance", "speed", 5000),
        SALUTE("salute", "flag", 2500),
        FACEPALM("facepalm", "eye", 2600),
        VICTORY("victory", "crown", 2800),
        SHRUG("shrug", "arrow", 2200),
        THINK("think", "chat", 3200),
        CHEER("cheer", "sun", 3000);

        public final String id;
        public final String icon;
        public final int duration;

        private Emote(String id, String icon, int duration) {
            this.id = id;
            this.icon = icon;
            this.duration = duration;
        }

        public String nameKey() {
            return "astralclient.emote." + this.id;
        }
    }
}
