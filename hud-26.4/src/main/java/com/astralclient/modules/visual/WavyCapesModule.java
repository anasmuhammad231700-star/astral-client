package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.NumberSetting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Wavy Capes. Astral capes get a real cloth simulation (port of the 1.8.9 Verlet chain): a chain of
 * points hanging from the shoulders, pushed by gravity, the wind of your own movement, jumps / falls
 * and a travelling flutter, solved at a fixed 120 Hz step so it looks the same at any FPS. The cape is
 * drawn as a smooth bent strip mesh with the vanilla cape UVs. Other capes keep the light flutter on
 * top of the vanilla swing.
 */
public class WavyCapesModule extends Module {
   public final NumberSetting intensity = this.add(new NumberSetting("intensity", 1.0, 0.2, 2.5, 0.1));
   public final NumberSetting speed = this.add(new NumberSetting("waveSpeed", 1.0, 0.3, 3.0, 0.1));

   private static final int PTS = 24;
   private static final int MAX_SEG = 40;
   private static final float H = 16.0F;
   private static final float LEN = H / (PTS - 1);
   private static final float STEP = 1.0F / 120.0F;
   private static final int MAX_STEPS = 24;
   private static final float GRAVITY = 140.0F;
   private static final float REST_TILT = GRAVITY * 0.105F; // ~6 degrees like vanilla
   private static final float DAMP = (float)Math.exp(-1.6 * STEP);
   private static final float TW = 64.0F;
   private static final float TH = 32.0F;
   private static final float PX = 1.0F / 16.0F;
   private static final float CROUCH_SLOPE = 0.47F; // ~25 degrees, keeps the cape off the legs when sneaking

   private final Int2ObjectOpenHashMap<CapeState> states = new Int2ObjectOpenHashMap<>();
   private long lastCleanup;

   public WavyCapesModule() {
      super("wavycapes", Category.VISUAL, false);
   }

   // ------------------------------------------------------------------ vanilla capes: light flutter

   public void apply(AvatarRenderState s, int entityId) {
      if (!this.isEnabled() || !s.showCape) {
         return;
      }

      if (s.skin != null && s.skin.cape() != null && isAstral(s.skin.cape().texturePath())) {
         return; // simulated mesh instead
      }

      float t = (System.nanoTime() / 1.0E9F) * 6.0F * this.speed.getF() + entityId * 1.7F;
      float moving = Math.clamp(s.capeLean / 25.0F, 0.0F, 1.0F);
      float amp = this.intensity.getF() * (2.0F + 5.0F * moving);
      s.capeFlap += Mth.sin(t) * amp + Mth.sin(t * 2.3F) * amp * 0.35F;
      s.capeLean += Math.abs(Mth.sin(t * 0.5F)) * amp * 0.6F;
   }

   public static boolean isAstral(Identifier tex) {
      return tex != null && "astralclient".equals(tex.getNamespace());
   }

   // ------------------------------------------------------------------ simulation

   private static final class CapeState {
      final float[] y = new float[PTS];
      final float[] z = new float[PTS];
      final float[] py = new float[PTS];
      final float[] pz = new float[PTS];
      final float[] ry = new float[PTS];
      final float[] rz = new float[PTS];
      // smooth mesh samples (spine position + normal), filled at submit time
      final float[] sy = new float[MAX_SEG + 1];
      final float[] sz = new float[MAX_SEG + 1];
      final float[] ny = new float[MAX_SEG + 1];
      final float[] nz = new float[MAX_SEG + 1];
      final Geo[] geos = new Geo[]{new Geo(), new Geo()};
      int geoIdx;
      int seg = MAX_SEG;
      long last;
      long seen;
      float acc;
      double lx;
      double ly;
      double lz;
      float vFwd;
      float vUp;
      float slope;
      float time;

      CapeState() {
         for (Geo g : this.geos) {
            g.st = this;
         }
      }

      void reset(AvatarRenderState s, long now) {
         for (int i = 0; i < PTS; i++) {
            this.y[i] = this.py[i] = i * LEN * 0.995F;
            this.z[i] = this.pz[i] = i * LEN * 0.105F;
         }

         this.last = now;
         this.acc = 0.0F;
         this.lx = s.x;
         this.ly = s.y;
         this.lz = s.z;
         this.vFwd = 0.0F;
         this.vUp = 0.0F;
         this.slope = s.isCrouching ? CROUCH_SLOPE : 0.0F;
      }
   }

   /** Reusable geometry callback (no allocation per frame); two per cape for a second render in the same frame (menu preview). */
   private static final class Geo implements SubmitNodeCollector.CustomGeometryRenderer {
      CapeState st;
      int light;

      @Override
      public void render(PoseStack.Pose pose, VertexConsumer vc) {
         CapeState s = this.st;
         int seg = s.seg;
         int l = this.light;
         for (int i = 0; i < seg; i++) {
            float ya = H * i / seg;
            float yb = H * (i + 1) / seg;
            float va = (ya + 1.0F) / TH;
            float vb = (yb + 1.0F) / TH;
            float ay = s.sy[i];
            float az = s.sz[i];
            float by = s.sy[i + 1];
            float bz = s.sz[i + 1];
            float any = s.ny[i];
            float anz = s.nz[i];
            float bny = s.ny[i + 1];
            float bnz = s.nz[i + 1];
            // outer face (vanilla NORTH, the design seen from behind): u = x + 6
            v(vc, pose, -5.0F, ay + any, az + anz, 11.0F / TW, va, l, 0.0F, any, anz);
            v(vc, pose, 5.0F, ay + any, az + anz, 1.0F / TW, va, l, 0.0F, any, anz);
            v(vc, pose, 5.0F, by + bny, bz + bnz, 1.0F / TW, vb, l, 0.0F, bny, bnz);
            v(vc, pose, -5.0F, by + bny, bz + bnz, 11.0F / TW, vb, l, 0.0F, bny, bnz);
            // inner face (vanilla SOUTH, towards the body): u = 17 - x
            v(vc, pose, 5.0F, ay, az, 22.0F / TW, va, l, 0.0F, -any, -anz);
            v(vc, pose, -5.0F, ay, az, 12.0F / TW, va, l, 0.0F, -any, -anz);
            v(vc, pose, -5.0F, by, bz, 12.0F / TW, vb, l, 0.0F, -bny, -bnz);
            v(vc, pose, 5.0F, by, bz, 22.0F / TW, vb, l, 0.0F, -bny, -bnz);
            // edge at local x=-5 (vanilla WEST, ends up at +X): u = -z
            v(vc, pose, 5.0F, ay + any, az + anz, 1.0F / TW, va, l, 1.0F, 0.0F, 0.0F);
            v(vc, pose, 5.0F, ay, az, 0.0F, va, l, 1.0F, 0.0F, 0.0F);
            v(vc, pose, 5.0F, by, bz, 0.0F, vb, l, 1.0F, 0.0F, 0.0F);
            v(vc, pose, 5.0F, by + bny, bz + bnz, 1.0F / TW, vb, l, 1.0F, 0.0F, 0.0F);
            // edge at local x=+5 (vanilla EAST, ends up at -X): u = 12 + z
            v(vc, pose, -5.0F, ay, az, 12.0F / TW, va, l, -1.0F, 0.0F, 0.0F);
            v(vc, pose, -5.0F, ay + any, az + anz, 11.0F / TW, va, l, -1.0F, 0.0F, 0.0F);
            v(vc, pose, -5.0F, by + bny, bz + bnz, 11.0F / TW, vb, l, -1.0F, 0.0F, 0.0F);
            v(vc, pose, -5.0F, by, bz, 12.0F / TW, vb, l, -1.0F, 0.0F, 0.0F);
         }

         // top edge (vanilla DOWN at y=0): u = x + 6, v = -z ; normal = -tangent
         float ty0 = s.nz[0];
         float tz0 = -s.ny[0];
         v(vc, pose, -5.0F, s.sy[0], s.sz[0], 11.0F / TW, 0.0F, l, 0.0F, -ty0, -tz0);
         v(vc, pose, 5.0F, s.sy[0], s.sz[0], 1.0F / TW, 0.0F, l, 0.0F, -ty0, -tz0);
         v(vc, pose, 5.0F, s.sy[0] + s.ny[0], s.sz[0] + s.nz[0], 1.0F / TW, 1.0F / TH, l, 0.0F, -ty0, -tz0);
         v(vc, pose, -5.0F, s.sy[0] + s.ny[0], s.sz[0] + s.nz[0], 11.0F / TW, 1.0F / TH, l, 0.0F, -ty0, -tz0);
         // bottom edge (vanilla UP at y=16): u = x + 16, v = -z ; normal = +tangent
         float ey = s.sy[seg];
         float ez = s.sz[seg];
         float eny = s.ny[seg];
         float enz = s.nz[seg];
         float ty1 = enz;
         float tz1 = -eny;
         v(vc, pose, -5.0F, ey + eny, ez + enz, 21.0F / TW, 1.0F / TH, l, 0.0F, ty1, tz1);
         v(vc, pose, 5.0F, ey + eny, ez + enz, 11.0F / TW, 1.0F / TH, l, 0.0F, ty1, tz1);
         v(vc, pose, 5.0F, ey, ez, 11.0F / TW, 0.0F, l, 0.0F, ty1, tz1);
         v(vc, pose, -5.0F, ey, ez, 21.0F / TW, 0.0F, l, 0.0F, ty1, tz1);
      }

      private static void v(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, float u, float vv, int light, float nx, float ny, float nz) {
         vc.addVertex(pose, x * PX, y * PX, z * PX).setColor(-1).setUv(u, vv).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
      }
   }

   private void simulate(CapeState st, float fwd, float up) {
      float k = this.intensity.getF();
      float sp = this.speed.getF();
      st.time += STEP;
      float t = st.time;
      float run = Math.clamp(Math.abs(fwd) / 5.6F, 0.0F, 1.4F);
      float windZ = Math.clamp(fwd, -3.0F, 8.0F) * 34.0F * k;
      float ay0 = Math.clamp(GRAVITY + up * 22.0F * k, GRAVITY * -0.12F, GRAVITY * 2.2F);
      for (int i = 1; i < PTS; i++) {
         float f = (float)i / (PTS - 1);
         float w = 0.35F + 0.65F * f;
         float flutter = (Mth.sin(t * 10.5F * sp - i * 0.5F) + 0.45F * Mth.sin(t * 17.0F * sp - i * 0.95F)) * (8.0F + 300.0F * run) * k * f;
         float az = REST_TILT + windZ * w + flutter;
         float ay = ay0 + flutter * 0.25F;
         float vy = (st.y[i] - st.py[i]) * DAMP;
         float vz = (st.z[i] - st.pz[i]) * DAMP;
         st.py[i] = st.y[i];
         st.pz[i] = st.z[i];
         st.y[i] += vy + ay * STEP * STEP;
         st.z[i] += vz + az * STEP * STEP;
      }

      for (int it = 0; it < 8; it++) {
         st.y[0] = 0.0F;
         st.z[0] = 0.0F;
         for (int i = 1; i < PTS; i++) {
            float dy = st.y[i] - st.y[i - 1];
            float dz = st.z[i] - st.z[i - 1];
            float d = (float)Math.sqrt(dy * dy + dz * dz);
            if (d < 1.0E-4F) {
               dy = LEN;
               dz = 0.0F;
               d = LEN;
            }

            float c = (d - LEN) / d;
            if (i == 1) {
               st.y[i] -= dy * c;
               st.z[i] -= dz * c;
            } else {
               st.y[i - 1] += dy * c * 0.5F;
               st.z[i - 1] += dz * c * 0.5F;
               st.y[i] -= dy * c * 0.5F;
               st.z[i] -= dz * c * 0.5F;
            }
         }
      }

      // exact length pass from the shoulders down + body collision, without adding energy
      for (int i = 1; i < PTS; i++) {
         float dy = st.y[i] - st.y[i - 1];
         float dz = st.z[i] - st.z[i - 1];
         float d = (float)Math.sqrt(dy * dy + dz * dz);
         if (d < 1.0E-4F) {
            dy = LEN;
            dz = 0.0F;
            d = LEN;
         }

         float ny = st.y[i - 1] + dy / d * LEN;
         float nz = st.z[i - 1] + dz / d * LEN;
         float minZ = Math.max(0.0F, ny) * st.slope;
         if (nz < minZ) {
            nz = minZ;
         }

         if (ny < -H * 0.9F) {
            ny = -H * 0.9F; // never flips over the head
         }

         st.py[i] += ny - st.y[i];
         st.pz[i] += nz - st.z[i];
         st.y[i] = ny;
         st.z[i] = nz;
      }
   }

   /**
    * Draws the simulated cape for an Astral cape. Called from the cape layer with the pose stack at the
    * player model root. Returns true when the vanilla cape must be skipped.
    */
   public boolean submit(PoseStack ms, SubmitNodeCollector out, int light, AvatarRenderState s, PlayerModel parent, boolean chestplate, Identifier tex, boolean backpack) {
      if (!this.isEnabled() || s == null || parent == null || tex == null) {
         return false;
      }

      long now = System.nanoTime();
      this.cleanup(now);
      CapeState st = this.states.get(s.id);
      if (st == null) {
         st = new CapeState();
         st.reset(s, now);
         this.states.put(s.id, st);
      }

      st.seen = now;
      float dt = (now - st.last) / 1.0E9F;
      if (dt > 0.0005F) {
         st.last = now;
         if (dt > 0.5F) {
            st.reset(s, now); // was off screen: start again from rest
            dt = 0.0F;
         }

         double dx = s.x - st.lx;
         double dy = s.y - st.ly;
         double dz = s.z - st.lz;
         st.lx = s.x;
         st.ly = s.y;
         st.lz = s.z;
         if (dt > 0.0F) {
            if (dx * dx + dy * dy + dz * dz > 64.0) {
               dx = dy = dz = 0.0; // teleport
            }

            float yaw = s.bodyRot * ((float)Math.PI / 180.0F);
            float rawFwd = (float)((-dx * Mth.sin(yaw) + dz * Mth.cos(yaw)) / dt);
            float rawUp = (float)(dy / dt);
            float a = 1.0F - (float)Math.exp(-dt / 0.09F);
            st.vFwd += (Math.clamp(rawFwd, -20.0F, 20.0F) - st.vFwd) * a;
            st.vUp += (Math.clamp(rawUp, -40.0F, 40.0F) - st.vUp) * a;
            float targetSlope = s.isCrouching ? CROUCH_SLOPE : 0.0F;
            st.slope += (targetSlope - st.slope) * (1.0F - (float)Math.exp(-dt / 0.08F));
            st.acc += dt;
            int steps = 0;
            while (st.acc >= STEP && steps < MAX_STEPS) {
               this.simulate(st, st.vFwd, st.vUp);
               st.acc -= STEP;
               steps++;
            }

            if (steps == MAX_STEPS) {
               st.acc = 0.0F;
            }
         }

         // smooth mesh: fewer strips far away
         double d2 = s.distanceToCameraSq;
         int seg = d2 < 256.0 ? MAX_SEG : d2 < 1600.0 ? 20 : 10;
         st.seg = seg;
         // render between two physics steps: interpolate so 144/240 Hz screens stay perfectly smooth
         float alpha = Math.clamp(st.acc / STEP, 0.0F, 1.0F);
         float[] ry = st.ry;
         float[] rz = st.rz;
         for (int i = 0; i < PTS; i++) {
            ry[i] = st.py[i] + (st.y[i] - st.py[i]) * alpha;
            rz[i] = st.pz[i] + (st.z[i] - st.pz[i]) * alpha;
         }

         ry[0] = 0.0F;
         rz[0] = 0.0F;
         for (int j = 0; j <= seg; j++) {
            float fi = (float)j / seg * (PTS - 1);
            int a = Math.min(PTS - 2, (int)fi);
            float u = fi - a;
            st.sy[j] = ry[a] + (ry[a + 1] - ry[a]) * u;
            st.sz[j] = rz[a] + (rz[a + 1] - rz[a]) * u;
            // tangent from neighbouring segments, blended for smooth shading
            int a0 = Math.max(0, a - 1);
            int a1 = Math.min(PTS - 1, a + 2);
            float t1y = ry[a + 1] - ry[a];
            float t1z = rz[a + 1] - rz[a];
            float t2y = u < 0.5F ? ry[a + 1] - ry[a0] : ry[a1] - ry[a];
            float t2z = u < 0.5F ? rz[a + 1] - rz[a0] : rz[a1] - rz[a];
            float ty = t1y * 0.6F + t2y * 0.2F;
            float tz = t1z * 0.6F + t2z * 0.2F;
            float tl = (float)Math.sqrt(ty * ty + tz * tz);
            if (tl < 1.0E-5F) {
               ty = 1.0F;
               tz = 0.0F;
               tl = 1.0F;
            }

            ty /= tl;
            tz /= tl;
            // normal pointing away from the body
            st.ny[j] = -tz;
            st.nz[j] = ty;
         }
      }

      Geo g = st.geos[st.geoIdx];
      st.geoIdx = (st.geoIdx + 1) % st.geos.length;
      g.light = light;
      ms.pushPose();
      if (chestplate) {
         ms.translate(0.0F, -0.053125F, 0.06875F);
      }

      parent.body.translateAndRotate(ms);
      ms.translate(0.0F, 0.0F, backpack ? 0.125F + com.astralclient.cosmetics.CapeOffsets.BACKPACK_PX / 16.0F : 0.125F);
      float side = s.capeLean2 / 2.0F;
      if (side != 0.0F) {
         ms.rotate(Axis.ZP.rotationDegrees(Math.clamp(side, -40.0F, 40.0F)));
      }

      out.submitCustomGeometry(ms, RenderTypes.entitySolid(tex), g);
      ms.popPose();
      return true;
   }

   private void cleanup(long now) {
      if (now - this.lastCleanup < 2_000_000_000L) {
         return;
      }

      this.lastCleanup = now;
      ObjectIterator<Int2ObjectMap.Entry<CapeState>> it = this.states.int2ObjectEntrySet().fastIterator();
      while (it.hasNext()) {
         if (now - it.next().getValue().seen > 5_000_000_000L) {
            it.remove();
         }
      }

      if (this.states.size() > 256) {
         this.states.clear();
      }
   }

   @Override
   public void onDisable() {
      this.states.clear();
   }
}
