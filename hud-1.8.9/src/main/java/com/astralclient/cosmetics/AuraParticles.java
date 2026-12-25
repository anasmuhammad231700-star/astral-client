package com.astralclient.cosmetics;

import com.mojang.blaze3d.platform.GLX;
import com.mojang.blaze3d.platform.GlStateManager;
import java.util.List;
import java.util.Random;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

/**
 * Astral Collection auras (COSMETICS_SPEC.md section 6): client-side particles owned by the cosmetics code, no vanilla
 * particle types. One emitter per player with an aura, ticked at 20 TPS from the client tick; particles live in world space
 * (they stay behind as a trail). Purely visual: no collision, no interaction, no information about anything.
 *
 * Storage is a fixed struct-of-arrays pool: nothing is allocated after class init. Rate limits: per-player spawn rate from
 * the spec, max 40 alive per player, MAX alive overall, spawn backlog capped.
 */
public final class AuraParticles {
    private static final int MAX = 640;
    private static final int PER_PLAYER = 40;
    private static final double RANGE2 = 32.0 * 32.0;
    private static final float ORBIT = 2.0F * (float) Math.PI / 180.0F;
    private static final float ORBIT_COS = (float) Math.cos(ORBIT);
    private static final float ORBIT_SIN = (float) Math.sin(ORBIT);

    private static final double[] X = new double[MAX], Y = new double[MAX], Z = new double[MAX];
    private static final double[] PX = new double[MAX], PY = new double[MAX], PZ = new double[MAX];
    private static final double[] CX = new double[MAX], CZ = new double[MAX];
    private static final float[] VX = new float[MAX], VY = new float[MAX], VZ = new float[MAX];
    private static final float[] SIZE = new float[MAX], SEED = new float[MAX];
    private static final int[] AGE = new int[MAX], LIFE = new int[MAX], TYPE = new int[MAX], SLOT = new int[MAX];
    private static int count;

    private static final int EM = 96;
    private static final int[] EM_ID = new int[EM];
    private static final float[] EM_ACC = new float[EM];
    private static final int[] EM_ALIVE = new int[EM];
    private static final long[] EM_SEEN = new long[EM];
    private static long tickNo;
    private static Object lastWorld;

    private static final Random RNG = new Random();

    static {
        for (int i = 0; i < EM; i++) {
            EM_ID[i] = Integer.MIN_VALUE;
        }
    }

    private AuraParticles() {
    }

    public static void clear() {
        count = 0;
        for (int i = 0; i < EM; i++) {
            EM_ID[i] = Integer.MIN_VALUE;
            EM_ACC[i] = 0.0F;
            EM_ALIVE[i] = 0;
        }
    }

    /** Client tick (20 TPS). */
    public static void tick(MinecraftClient mc) {
        try {
            if (mc.world == null || mc.player == null) {
                if (count > 0 || lastWorld != null) {
                    clear();
                }
                lastWorld = null;
                return;
            }
            if (mc.world != lastWorld) {
                lastWorld = mc.world;
                clear();
            }
            if (mc.isPaused()) {
                return;
            }
            tickNo++;
            update();
            spawn(mc);
        } catch (Throwable t) {
            clear();
        }
    }

    private static void update() {
        for (int i = 0; i < EM; i++) {
            EM_ALIVE[i] = 0;
        }
        int i = 0;
        while (i < count) {
            AGE[i]++;
            if (AGE[i] >= LIFE[i]) {
                remove(i);
                continue;
            }
            PX[i] = X[i];
            PY[i] = Y[i];
            PZ[i] = Z[i];
            if (TYPE[i] == CosmeticIds.AURA_STARDUST) {
                VX[i] *= 0.99F;
                VY[i] *= 0.99F;
                VZ[i] *= 0.99F;
                X[i] += VX[i];
                Y[i] += VY[i];
                Z[i] += VZ[i];
                // tangential orbit: 2 deg / tick around the vertical axis through the spawn centre
                double dx = X[i] - CX[i], dz = Z[i] - CZ[i];
                X[i] = CX[i] + dx * ORBIT_COS - dz * ORBIT_SIN;
                Z[i] = CZ[i] + dx * ORBIT_SIN + dz * ORBIT_COS;
            } else {
                VX[i] *= 0.96F;
                VY[i] *= 0.96F;
                VZ[i] *= 0.96F;
                X[i] += VX[i] + 0.01F * (float) Math.sin(AGE[i] * 0.6F + SEED[i]);
                Y[i] += VY[i];
                Z[i] += VZ[i];
            }
            int s = SLOT[i];
            if (s >= 0 && s < EM) {
                EM_ALIVE[s]++;
            }
            i++;
        }
    }

    private static void remove(int i) {
        int last = --count;
        if (i != last) {
            X[i] = X[last]; Y[i] = Y[last]; Z[i] = Z[last];
            PX[i] = PX[last]; PY[i] = PY[last]; PZ[i] = PZ[last];
            CX[i] = CX[last]; CZ[i] = CZ[last];
            VX[i] = VX[last]; VY[i] = VY[last]; VZ[i] = VZ[last];
            SIZE[i] = SIZE[last]; SEED[i] = SEED[last];
            AGE[i] = AGE[last]; LIFE[i] = LIFE[last]; TYPE[i] = TYPE[last]; SLOT[i] = SLOT[last];
        }
    }

    private static void purge(int entityId) {
        int s = -1;
        for (int i = 0; i < EM; i++) {
            if (EM_ID[i] == entityId) {
                s = i;
                break;
            }
        }
        if (s < 0) {
            return;
        }
        int i = 0;
        while (i < count) {
            if (SLOT[i] == s) {
                remove(i);
            } else {
                i++;
            }
        }
        EM_ALIVE[s] = 0;
        EM_ACC[s] = 0.0F;
    }

    private static int slot(int entityId) {
        int free = -1;
        int stale = -1;
        long oldest = Long.MAX_VALUE;
        for (int i = 0; i < EM; i++) {
            if (EM_ID[i] == entityId) {
                return i;
            }
            if (EM_ID[i] == Integer.MIN_VALUE) {
                if (free < 0) free = i;
            } else if (EM_SEEN[i] < oldest) {
                oldest = EM_SEEN[i];
                stale = i;
            }
        }
        int s = free >= 0 ? free : (stale >= 0 && oldest < tickNo - 20 ? stale : -1);
        if (s >= 0) {
            EM_ID[s] = entityId;
            EM_ACC[s] = 0.0F;
            EM_ALIVE[s] = 0;
        }
        return s;
    }

    private static void spawn(MinecraftClient mc) {
        Entity cam = mc.getCameraEntity();
        if (cam == null) {
            cam = mc.player;
        }
        List<?> players = mc.world.playerEntities;
        for (int n = 0; n < players.size(); n++) {
            Object o = players.get(n);
            if (!(o instanceof PlayerEntity)) {
                continue;
            }
            PlayerEntity p = (PlayerEntity) o;
            int type = Cosmetics.auraFor(p);
            if (type == 0) {
                continue;
            }
            if (p.isInvisible() || p.isSpectator()) {
                // an invisible player's trail must not give their position away: drop what is already in the air
                purge(p.getEntityId());
                continue;
            }
            if (cam.squaredDistanceTo(p) > RANGE2) {
                continue;
            }
            float mul = 1.0F;
            if (p == mc.player && mc.options.perspective == 0) {
                if (Cosmetics.firstPersonHide.get()) {
                    continue;
                }
                mul = 0.5F;
            }
            int s = slot(p.getEntityId());
            if (s < 0) {
                continue;
            }
            EM_SEEN[s] = tickNo;
            double mx = p.x - p.prevX, mz = p.z - p.prevZ;
            boolean moving = mx * mx + mz * mz > 0.0016;
            float perSec = type == CosmeticIds.AURA_STARDUST ? (moving ? 12.0F : 6.0F) : (moving ? 14.0F : 8.0F);
            EM_ACC[s] = Math.min(EM_ACC[s] + perSec * mul / 20.0F, 2.0F);
            while (EM_ACC[s] >= 1.0F && EM_ALIVE[s] < PER_PLAYER && count < MAX) {
                EM_ACC[s] -= 1.0F;
                EM_ALIVE[s]++;
                emit(p, type, s);
            }
        }
    }

    private static void emit(PlayerEntity p, int type, int s) {
        int i = count++;
        double ang = RNG.nextDouble() * Math.PI * 2.0;
        double r;
        double h;
        if (type == CosmeticIds.AURA_STARDUST) {
            r = 0.55 + RNG.nextDouble() * 0.20;
            h = RNG.nextDouble() * 1.9;
            VY[i] = 0.010F + RNG.nextFloat() * 0.010F;
            LIFE[i] = 30 + RNG.nextInt(16);
            SIZE[i] = 0.10F + RNG.nextFloat() * 0.06F;
        } else {
            r = 0.30 + RNG.nextDouble() * 0.30;
            h = RNG.nextDouble() * 0.6;
            VY[i] = 0.030F + RNG.nextFloat() * 0.020F;
            LIFE[i] = 20 + RNG.nextInt(13);
            SIZE[i] = 0.08F + RNG.nextFloat() * 0.04F;
        }
        VX[i] = 0.0F;
        VZ[i] = 0.0F;
        X[i] = PX[i] = p.x + Math.cos(ang) * r;
        Y[i] = PY[i] = p.y + h;
        Z[i] = PZ[i] = p.z + Math.sin(ang) * r;
        CX[i] = p.x;
        CZ[i] = p.z;
        SEED[i] = RNG.nextFloat() * 6.2831855F;
        AGE[i] = 0;
        TYPE[i] = type;
        SLOT[i] = s;
    }

    /** Sprite frame by life fraction (spec 6 table). */
    private static int frame(int type, float f) {
        if (type == CosmeticIds.AURA_STARDUST) {
            return f < 0.25F ? 0 : f < 0.55F ? 1 : f < 0.85F ? 2 : 3;
        }
        return f < 0.30F ? 0 : f < 0.60F ? 1 : f < 0.85F ? 2 : 3;
    }

    /** World pass (camera transform active): camera-facing translucent quads, full-bright, depth test on, depth write off. */
    public static void render(MinecraftClient mc, float tickDelta) {
        if (count == 0 || mc.world == null) {
            return;
        }
        Entity cam = mc.getCameraEntity();
        if (cam == null) {
            return;
        }
        try {
            double cx = cam.prevTickX + (cam.x - cam.prevTickX) * tickDelta;
            double cy = cam.prevTickY + (cam.y - cam.prevTickY) * tickDelta;
            double cz = cam.prevTickZ + (cam.z - cam.prevTickZ) * tickDelta;
            float rX = Camera.getRotationX();
            float rZ = Camera.getRotationZ();
            float rYZ = Camera.getRotationYZ();
            float rXY = Camera.getRotationXY();
            float rXZ = Camera.getRotationXZ();
            GlStateManager.pushMatrix();
            GlStateManager.enableTexture();
            GlStateManager.disableLighting();
            GlStateManager.disableCull();
            GlStateManager.enableBlend();
            GlStateManager.blendFuncSeparate(770, 771, 1, 0);
            GlStateManager.enableDepthTest();
            GlStateManager.depthMask(false);
            GlStateManager.enableAlphaTest();
            GlStateManager.alphaFunc(516, 0.003921569F);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GLX.gl13MultiTexCoord2f(GLX.lightmapTextureUnit, 240.0F, 240.0F);
            Tessellator t = Tessellator.getInstance();
            BufferBuilder b = t.getBuffer();
            for (int type = 1; type < Cosmetics.AURA_TEX.length; type++) {
                boolean any = false;
                for (int i = 0; i < count; i++) {
                    if (TYPE[i] == type) {
                        any = true;
                        break;
                    }
                }
                if (!any) {
                    continue;
                }
                mc.getTextureManager().bindTexture(Cosmetics.AURA_TEX[type]);
                b.begin(7, VertexFormats.POSITION_TEXTURE_COLOR);
                for (int i = 0; i < count; i++) {
                    if (TYPE[i] != type) {
                        continue;
                    }
                    float f = Math.min(1.0F, (AGE[i] + tickDelta) / LIFE[i]);
                    // v1.1: soft fade-in (first 12 %), fade-out (last 15 %), stardust twinkle
                    float a = Math.min(Math.min(1.0F, f / 0.12F), Math.min(1.0F, (1.0F - f) / 0.15F));
                    if (type == CosmeticIds.AURA_STARDUST) {
                        a *= 0.72F + 0.28F * (float) Math.sin((AGE[i] + tickDelta) * 0.9F + SEED[i]);
                    }
                    if (a <= 0.0F) {
                        continue;
                    }
                    int fr = frame(type, f);
                    float u0 = fr * 0.25F, u1 = u0 + 0.25F;
                    float hs = SIZE[i] * 0.5F * (0.55F + 0.45F * Math.min(1.0F, f / 0.18F)) * (f > 0.8F ? 1.0F - (f - 0.8F) * 1.5F : 1.0F);
                    double x = PX[i] + (X[i] - PX[i]) * tickDelta - cx;
                    double y = PY[i] + (Y[i] - PY[i]) * tickDelta - cy;
                    double z = PZ[i] + (Z[i] - PZ[i]) * tickDelta - cz;
                    b.vertex(x - rX * hs - rXY * hs, y - rZ * hs, z - rYZ * hs - rXZ * hs).texture(u1, 1.0).color(1.0F, 1.0F, 1.0F, a).next();
                    b.vertex(x - rX * hs + rXY * hs, y + rZ * hs, z - rYZ * hs + rXZ * hs).texture(u1, 0.0).color(1.0F, 1.0F, 1.0F, a).next();
                    b.vertex(x + rX * hs + rXY * hs, y + rZ * hs, z + rYZ * hs + rXZ * hs).texture(u0, 0.0).color(1.0F, 1.0F, 1.0F, a).next();
                    b.vertex(x + rX * hs - rXY * hs, y - rZ * hs, z + rYZ * hs - rXZ * hs).texture(u0, 1.0).color(1.0F, 1.0F, 1.0F, a).next();
                }
                t.draw();
            }
        } catch (Throwable ignored) {
        } finally {
            GlStateManager.depthMask(true);
            GlStateManager.alphaFunc(516, 0.1F);
            GlStateManager.disableBlend();
            GlStateManager.enableCull();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.popMatrix();
        }
    }

    public static int alive() {
        return count;
    }
}
