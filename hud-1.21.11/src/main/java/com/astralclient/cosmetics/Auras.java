package com.astralclient.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

/**
 * Aura particles (COSMETICS_SPEC.md 6): client-side, owned by the cosmetics code (no vanilla particle types), one
 * emitter per player with an aura, ticked at 20 TPS. Fixed-size arrays, no allocation per tick or frame once an
 * emitter exists. Particles live in world space (they trail behind a walking player).
 */
public final class Auras {
   public static final int STARDUST = 0;
   public static final int EMBER = 1;
   private static final int MAX = 40;
   private static final double MAX_DIST_SQ = 32.0 * 32.0;
   private static final int FULL_BRIGHT = 15728880;
   public static final Identifier[] TEX = new Identifier[]{
      Identifier.fromNamespaceAndPath("astralclient", "textures/cosmetic/aura/aura_stardust.png"),
      Identifier.fromNamespaceAndPath("astralclient", "textures/cosmetic/aura/aura_ember.png")
   };
   private static RenderType[] types;
   private static final Int2ObjectOpenHashMap<Emitter> EMITTERS = new Int2ObjectOpenHashMap<>();
   /** Same emitters as a plain array (iterated without iterators on the render path). */
   private static final Emitter[] ALL = new Emitter[256];
   private static int count;
   private static final Geo[] GEO = new Geo[]{new Geo(STARDUST), new Geo(EMBER)};
   private static final Vector3f RIGHT = new Vector3f();
   private static final Vector3f UP = new Vector3f();
   private static long seed = 0x9E3779B97F4A7C15L;
   private static int tickNo;

   private Auras() {
   }

   public static int typeOf(String aura) {
      if ("aura_stardust".equals(aura)) {
         return STARDUST;
      } else {
         return "aura_ember".equals(aura) ? EMBER : -1;
      }
   }

   private static float rnd() {
      long x = seed;
      x ^= x << 13;
      x ^= x >>> 7;
      x ^= x << 17;
      seed = x;
      return (x >>> 40) / (float)(1 << 24);
   }

   private static float rnd(float a, float b) {
      return a + (b - a) * rnd();
   }

   /** Sprite frame (0-3) for a life fraction, per aura (spec table). */
   public static int frame(int type, float f) {
      if (type == STARDUST) {
         return f < 0.25F ? 0 : f < 0.55F ? 1 : f < 0.85F ? 2 : 3;
      } else {
         return f < 0.3F ? 0 : f < 0.6F ? 1 : f < 0.85F ? 2 : 3;
      }
   }

   private static void clearAll() {
      EMITTERS.clear();
      for (int i = 0; i < count; i++) {
         ALL[i] = null;
      }

      count = 0;
   }

   static final class Emitter {
      int id;
      int type = -1;
      int n;
      float acc;
      int lastSeen;
      double px;
      double py;
      double pz;
      final double[] x = new double[MAX];
      final double[] y = new double[MAX];
      final double[] z = new double[MAX];
      final double[] ox = new double[MAX];
      final double[] oy = new double[MAX];
      final double[] oz = new double[MAX];
      final double[] cx = new double[MAX];
      final double[] cz = new double[MAX];
      final float[] vy = new float[MAX];
      final float[] ang = new float[MAX];
      final float[] dang = new float[MAX];
      final float[] rad = new float[MAX];
      final float[] age = new float[MAX];
      final float[] life = new float[MAX];
      final float[] size = new float[MAX];
      final float[] ph = new float[MAX];

      void spawn(double fx, double fy, double fz) {
         if (this.n >= MAX) {
            return;
         }

         int i = this.n++;
         float a = rnd() * (float)(Math.PI * 2.0);
         float r;
         float h;
         if (this.type == STARDUST) {
            r = rnd(0.55F, 0.75F);
            h = rnd(0.0F, 1.9F);
            this.vy[i] = rnd(0.010F, 0.020F);
            this.dang[i] = 2.0F * (float)Math.PI / 180.0F;
            this.life[i] = rnd(30.0F, 45.0F);
            this.size[i] = rnd(0.10F, 0.16F);
         } else {
            r = rnd(0.30F, 0.60F);
            h = rnd(0.0F, 0.6F);
            this.vy[i] = rnd(0.030F, 0.050F);
            this.dang[i] = 0.0F;
            this.life[i] = rnd(20.0F, 32.0F);
            this.size[i] = rnd(0.08F, 0.12F);
         }

         this.cx[i] = fx;
         this.cz[i] = fz;
         this.ang[i] = a;
         this.rad[i] = r;
         this.ph[i] = rnd() * 6.2831855F;
         this.age[i] = 0.0F;
         this.x[i] = this.ox[i] = fx + Mth.cos(a) * r;
         this.y[i] = this.oy[i] = fy + h;
         this.z[i] = this.oz[i] = fz + Mth.sin(a) * r;
      }

      void step() {
         int i = 0;
         while (i < this.n) {
            this.age[i] += 1.0F;
            if (this.age[i] >= this.life[i]) {
               this.remove(i);
               continue;
            }

            this.ox[i] = this.x[i];
            this.oy[i] = this.y[i];
            this.oz[i] = this.z[i];
            if (this.type == STARDUST) {
               this.ang[i] += this.dang[i];
               this.dang[i] *= 0.99F;
               this.x[i] = this.cx[i] + Mth.cos(this.ang[i]) * this.rad[i];
               this.z[i] = this.cz[i] + Mth.sin(this.ang[i]) * this.rad[i];
               this.y[i] += this.vy[i];
               this.vy[i] *= 0.99F;
            } else {
               this.y[i] += this.vy[i];
               this.vy[i] *= 0.96F;
               this.x[i] += 0.01F * Mth.sin(this.age[i] * 0.6F + this.ph[i]);
            }

            i++;
         }
      }

      private void remove(int i) {
         int last = --this.n;
         if (i != last) {
            this.x[i] = this.x[last];
            this.y[i] = this.y[last];
            this.z[i] = this.z[last];
            this.ox[i] = this.ox[last];
            this.oy[i] = this.oy[last];
            this.oz[i] = this.oz[last];
            this.cx[i] = this.cx[last];
            this.cz[i] = this.cz[last];
            this.vy[i] = this.vy[last];
            this.ang[i] = this.ang[last];
            this.dang[i] = this.dang[last];
            this.rad[i] = this.rad[last];
            this.age[i] = this.age[last];
            this.life[i] = this.life[last];
            this.size[i] = this.size[last];
            this.ph[i] = this.ph[last];
         }
      }
   }

   /** Client tick (20 TPS). */
   public static void tick(Minecraft mc) {
      try {
         tickInner(mc);
      } catch (Throwable t) {
         clearAll();
      }
   }

   private static void tickInner(Minecraft mc) {
      if (mc.level == null || mc.player == null) {
         if (count > 0 || !EMITTERS.isEmpty()) {
            clearAll();
         }

         return;
      }

      tickNo++;
      Entity camE = mc.getCameraEntity() != null ? mc.getCameraEntity() : mc.player;
      double camX = camE.getX();
      double camY = camE.getY();
      double camZ = camE.getZ();
      List<? extends Player> players = mc.level.players();
      for (int k = 0; k < players.size(); k++) {
         Player p = players.get(k);
         if (p == null || p.isRemoved() || p.isInvisible() || p.isSpectator()) {
            continue;
         }

         double dx = p.getX() - camX;
         double dy = p.getY() - camY;
         double dz = p.getZ() - camZ;
         if (dx * dx + dy * dy + dz * dz > MAX_DIST_SQ) {
            continue;
         }

         Cosmetics.State s = Cosmetics.stateFor(p);
         int type = s == null ? -1 : typeOf(s.aura());
         if (type < 0) {
            continue;
         }

         boolean firstPerson = p == mc.player && mc.options.getCameraType().isFirstPerson();
         if (firstPerson && !Cosmetics.auraFirstPerson.get()) {
            continue;
         }

         Emitter e = EMITTERS.get(p.getId());
         if (e == null) {
            if (count >= ALL.length) {
               continue;
            }

            e = new Emitter();
            e.id = p.getId();
            EMITTERS.put(e.id, e);
            ALL[count++] = e;
         }

         if (e.type != type) {
            e.type = type;
            e.n = 0;
            e.acc = 0.0F;
         }

         e.lastSeen = tickNo;
         e.px = p.getX();
         e.py = p.getY();
         e.pz = p.getZ();
         double mx = p.getX() - p.xo;
         double mz = p.getZ() - p.zo;
         boolean moving = mx * mx + mz * mz > 4.0E-4;
         float rate = type == STARDUST ? (moving ? 12.0F : 6.0F) : (moving ? 14.0F : 8.0F);
         if (firstPerson) {
            rate *= 0.5F;
         }

         e.acc = Math.min(e.acc + rate / 20.0F, 4.0F);
         while (e.acc >= 1.0F) {
            e.acc -= 1.0F;
            e.spawn(p.getX(), p.getY(), p.getZ());
         }
      }

      for (int i = count - 1; i >= 0; i--) {
         Emitter e = ALL[i];
         e.step();
         if (e.n == 0 && tickNo - e.lastSeen > 40) {
            EMITTERS.remove(e.id);
            ALL[i] = ALL[--count];
            ALL[count] = null;
         }
      }
   }

   /** World render: camera-facing quads relative to the camera. ps = the level pose stack (camera at the origin). */
   public static void render(SubmitNodeCollector out, PoseStack ps, Vec3 cam, Quaternionfc orientation) {
      if (count == 0 || out == null || ps == null || cam == null || orientation == null) {
         return;
      }

      try {
         if (types == null) {
            types = new RenderType[]{CosRender.glow(TEX[0]), CosRender.glow(TEX[1])};
         }

         orientation.transform(1.0F, 0.0F, 0.0F, RIGHT);
         orientation.transform(0.0F, 1.0F, 0.0F, UP);
         float pt = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
         boolean[] has = HAS;
         has[0] = false;
         has[1] = false;
         for (int k = 0; k < count; k++) {
            Emitter e = ALL[k];
            if (e.n > 0 && e.type >= 0) {
               double dx = e.px - cam.x;
               double dy = e.py - cam.y;
               double dz = e.pz - cam.z;
               if (dx * dx + dy * dy + dz * dz <= MAX_DIST_SQ) {
                  has[e.type] = true;
               }
            }
         }

         for (int t = 0; t < 2; t++) {
            if (has[t]) {
               Geo g = GEO[t];
               g.cx = cam.x;
               g.cy = cam.y;
               g.cz = cam.z;
               g.pt = pt;
               g.rx = RIGHT.x;
               g.ry = RIGHT.y;
               g.rz = RIGHT.z;
               g.ux = UP.x;
               g.uy = UP.y;
               g.uz = UP.z;
               out.submitCustomGeometry(ps, types[t], g);
            }
         }
      } catch (Throwable ignored) {
      }
   }

   private static final boolean[] HAS = new boolean[2];

   private static final class Geo implements SubmitNodeCollector.CustomGeometryRenderer {
      final int type;
      double cx;
      double cy;
      double cz;
      float pt;
      float rx;
      float ry;
      float rz;
      float ux;
      float uy;
      float uz;

      Geo(int type) {
         this.type = type;
      }

      @Override
      public void render(PoseStack.Pose pose, VertexConsumer vc) {
         for (int k = 0; k < count; k++) {
            Emitter e = ALL[k];
            if (e == null || e.type != this.type || e.n == 0) {
               continue;
            }

            double ddx = e.px - this.cx;
            double ddy = e.py - this.cy;
            double ddz = e.pz - this.cz;
            if (ddx * ddx + ddy * ddy + ddz * ddz > MAX_DIST_SQ) {
               continue;
            }

            for (int i = 0; i < e.n; i++) {
               float f = Math.min(1.0F, (e.age[i] + this.pt) / e.life[i]);
               // v1.1: soft fade-in (first 12 %), fade-out (last 15 %), stardust twinkle
               float alpha = Math.min(Math.min(1.0F, f / 0.12F), f < 0.85F ? 1.0F : Math.max(0.0F, (1.0F - f) / 0.15F));
               if (this.type == STARDUST) {
                  alpha *= 0.72F + 0.28F * Mth.sin((e.age[i] + this.pt) * 0.9F + e.ph[i]);
               }
               if (alpha <= 0.01F) {
                  continue;
               }

               float x = (float)(e.ox[i] + (e.x[i] - e.ox[i]) * this.pt - this.cx);
               float y = (float)(e.oy[i] + (e.y[i] - e.oy[i]) * this.pt - this.cy);
               float z = (float)(e.oz[i] + (e.z[i] - e.oz[i]) * this.pt - this.cz);
               float h = e.size[i] * 0.5F * (0.55F + 0.45F * Math.min(1.0F, f / 0.18F)) * (f > 0.8F ? 1.0F - (f - 0.8F) * 1.5F : 1.0F);
               float u0 = frame(this.type, f) * 0.25F;
               float u1 = u0 + 0.25F;
               int color = (Math.round(alpha * 255.0F) << 24) | 0xFFFFFF;
               float ax = this.rx * h;
               float ay = this.ry * h;
               float az = this.rz * h;
               float bx = this.ux * h;
               float by = this.uy * h;
               float bz = this.uz * h;
               v(vc, pose, x - ax + bx, y - ay + by, z - az + bz, u0, 0.0F, color);
               v(vc, pose, x - ax - bx, y - ay - by, z - az - bz, u0, 1.0F, color);
               v(vc, pose, x + ax - bx, y + ay - by, z + az - bz, u1, 1.0F, color);
               v(vc, pose, x + ax + bx, y + ay + by, z + az + bz, u1, 0.0F, color);
            }
         }
      }

      private static void v(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, float u, float v, int color) {
         vc.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
      }
   }
}
