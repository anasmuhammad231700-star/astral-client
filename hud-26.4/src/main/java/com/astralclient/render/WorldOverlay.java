package com.astralclient.render;

import com.astralclient.config.Waypoint;
import com.astralclient.module.Modules;
import com.astralclient.modules.util.WaypointsModule;
import com.astralclient.modules.visual.TntTimerModule;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import com.astralclient.modules.visual.ChunkBordersModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.phys.Vec3;

public final class WorldOverlay {
   private static String cachedKey = "";
   private static String cachedDim = "";
   private static long keyTime;

   private WorldOverlay() {
   }

   public static void render(LevelSubmitContext ctx) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && mc.player != null) {
         boolean wp = Modules.WAYPOINTS.isEnabled() && !WaypointsModule.WAYPOINTS.isEmpty();
         boolean tnt = Modules.TNT.isEnabled();
         boolean chunks = Modules.CHUNK_BORDERS.isEnabled();
         boolean boxes = Modules.HITBOX.isEnabled()
            && (Modules.HITBOX.alwaysShow.get() || mc.debugEntries.isCurrentlyEnabled(net.minecraft.client.gui.components.debug.DebugScreenEntries.ENTITY_HITBOXES));
         if (wp || tnt || chunks || boxes) {
            CameraRenderState cam = ctx.levelState().cameraRenderState;
            if (cam != null && cam.pos != null) {
               Vec3 cp = cam.pos;
               SubmitNodeCollector out = ctx.submitNodeCollector();
               PoseStack ps = ctx.poseStack() != null ? ctx.poseStack() : new PoseStack();
               if (chunks) {
                  chunkBorders(out, ps, cp, mc);
               }

               if (boxes) {
                  hitboxes(out, ps, cp, mc);
               }

               if (wp) {
                  long now = System.currentTimeMillis();
                  if (now - keyTime > 1000L) {
                     keyTime = now;
                     cachedKey = WaypointsModule.worldKey(mc);
                     cachedDim = WaypointsModule.dimension(mc);
                  }

                  double max = Modules.WAYPOINTS.maxDistance.get();

                  for (Waypoint w : WaypointsModule.WAYPOINTS) {
                     if (w.visible && cachedKey.equals(w.world) && cachedDim.equals(w.dimension)) {
                        double wx = w.x + 0.5;
                        double wy = w.y + 0.5;
                        double wz = w.z + 0.5;
                        double dx = wx - cp.x;
                        double dy = wy - cp.y;
                        double dz = wz - cp.z;
                        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                        if (!(dist > max)) {
                           double k = dist > 96.0 ? 96.0 / dist : 1.0;
                           float rx = (float)(dx * k);
                           float ry = (float)(dy * k);
                           float rz = (float)(dz * k);
                           if (Modules.WAYPOINTS.showBeam.get()) {
                              beam(out, ps, rx, rz, (float)cp.y, w.color, mc);
                           }

                           String label = w.label((int)dist, Modules.WAYPOINTS.showDistance.get());
                           float scale = (float)(Modules.WAYPOINTS.labelScale.get() * Math.max(0.025, 0.0045 * dist * k));
                           label(mc.font, out, ps, cam, rx, ry + 0.6F, rz, label, w.color | 0xFF000000, scale);
                        }
                     }
                  }
               }

               if (tnt) {
                  double r = Modules.TNT.range.get();
                  double r2 = r * r;

                  for (Entity e : mc.level.entitiesForRendering()) {
                     if (e instanceof PrimedTnt t) {
                        double dx = t.getX() - cp.x;
                        double dy = t.getY() + 1.3 - cp.y;
                        double dz = t.getZ() - cp.z;
                        if (!(dx * dx + dy * dy + dz * dz > r2)) {
                           int fuse = t.getFuse();
                           label(
                              mc.font,
                              out,
                              ps,
                              cam,
                              (float)dx,
                              (float)dy,
                              (float)dz,
                              TntTimerModule.label(fuse),
                              TntTimerModule.color(fuse),
                              (float)Math.max(0.025, 0.004 * Math.sqrt(dx * dx + dy * dy + dz * dz))
                           );
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void chunkBorders(SubmitNodeCollector out, PoseStack ps, Vec3 cp, Minecraft mc) {
      ChunkBordersModule m = Modules.CHUNK_BORDERS;
      int col = m.color.get() | 0xFF000000;
      int dim = col & 16777215 | 1711276032;
      int faint = 1442799570;
      int cx = (int)Math.floor(cp.x) >> 4 << 4;
      int cz = (int)Math.floor(cp.z) >> 4 << 4;
      double py = mc.player.getY();
      int half = m.height.getI();
      float y1 = (float)(Math.max((double)mc.level.getMinY(), Math.floor(py) - half) - cp.y);
      float y2 = (float)(Math.min((double)mc.level.getMaxY(), Math.floor(py) + half) - cp.y);
      float x0 = (float)(cx - cp.x);
      float z0 = (float)(cz - cp.z);
      boolean grid = m.grid.get();
      boolean neighbours = m.neighbours.get();
      float lw = Math.max(1.0F, mc.getWindow().getWidth() / 1920.0F * 1.5F);
      out.submitCustomGeometry(ps, RenderTypes.lines(), (e, vc) -> {
         for (int i = 0; i <= 1; i++) {
            for (int j = 0; j <= 1; j++) {
               line(vc, e, x0 + i * 16, y1, z0 + j * 16, x0 + i * 16, y2, z0 + j * 16, col, lw);
            }
         }

         if (grid) {
            for (int k = 2; k < 16; k += 2) {
               line(vc, e, x0 + k, y1, z0, x0 + k, y2, z0, dim, lw);
               line(vc, e, x0 + k, y1, z0 + 16.0F, x0 + k, y2, z0 + 16.0F, dim, lw);
               line(vc, e, x0, y1, z0 + k, x0, y2, z0 + k, dim, lw);
               line(vc, e, x0 + 16.0F, y1, z0 + k, x0 + 16.0F, y2, z0 + k, dim, lw);
            }

            for (float y = (float)(Math.ceil(y1 + cp.y) - cp.y); y <= y2; y += 2.0F) {
               int c = Math.floorMod((int)Math.round(y + cp.y), 16) == 0 ? col : dim;
               line(vc, e, x0, y, z0, x0 + 16.0F, y, z0, c, lw);
               line(vc, e, x0, y, z0 + 16.0F, x0 + 16.0F, y, z0 + 16.0F, c, lw);
               line(vc, e, x0, y, z0, x0, y, z0 + 16.0F, c, lw);
               line(vc, e, x0 + 16.0F, y, z0, x0 + 16.0F, y, z0 + 16.0F, c, lw);
            }
         }

         if (neighbours) {
            for (int i = -1; i <= 2; i++) {
               for (int j = -1; j <= 2; j++) {
                  if (i < 0 || i > 1 || j < 0 || j > 1) {
                     line(vc, e, x0 + i * 16, y1, z0 + j * 16, x0 + i * 16, y2, z0 + j * 16, faint, lw);
                  }
               }
            }
         }
      });
   }

   private static void line(com.mojang.blaze3d.vertex.VertexConsumer vc, PoseStack.Pose e, float xa, float ya, float za, float xb, float yb, float zb, int c, float lw) {
      float nx = xb - xa;
      float ny = yb - ya;
      float nz = zb - za;
      float l = (float)Math.sqrt(nx * nx + ny * ny + nz * nz);
      if (l != 0.0F) {
         vc.addVertex(e, xa, ya, za).setColor(c).setNormal(e, nx / l, ny / l, nz / l).setLineWidth(lw);
         vc.addVertex(e, xb, yb, zb).setColor(c).setNormal(e, nx / l, ny / l, nz / l).setLineWidth(lw);
      }
   }

   private static void hitboxes(SubmitNodeCollector out, PoseStack ps, Vec3 cp, Minecraft mc) {
      com.astralclient.modules.visual.HitboxModule m = Modules.HITBOX;
      float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
      int col = m.color.get() | 0xFF000000;
      boolean eye = m.eyeLine.get();
      boolean look = m.lookVector.get();
      float lw = Math.max(1.0F, mc.getWindow().getWidth() / 1920.0F * 1.5F);
      java.util.List<float[]> lines = new java.util.ArrayList<>();
      java.util.List<Integer> colors = new java.util.ArrayList<>();
      for (Entity e : mc.level.entitiesForRendering()) {
         if (e.isInvisible() || !m.shows(e)) {
            continue;
         }
         if (e == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson()) {
            continue;
         }
         Vec3 lerp = e.getPosition(pt).subtract(e.position());
         net.minecraft.world.phys.AABB b = e.getBoundingBox().move(lerp).move(-cp.x, -cp.y, -cp.z);
         if (b.getCenter().lengthSqr() > 64.0 * 64.0) {
            continue;
         }
         box(lines, colors, b, col);
         if (eye && e instanceof net.minecraft.world.entity.LivingEntity) {
            double ey = b.minY + e.getEyeHeight();
            box(lines, colors, new net.minecraft.world.phys.AABB(b.minX, ey - 0.01, b.minZ, b.maxX, ey + 0.01, b.maxZ), -49088);
         }
         if (look) {
            Vec3 v = e.getViewVector(pt).scale(2.0);
            double ex = (b.minX + b.maxX) / 2.0;
            double ey = b.minY + e.getEyeHeight();
            double ez = (b.minZ + b.maxZ) / 2.0;
            lines.add(new float[]{(float)ex, (float)ey, (float)ez, (float)(ex + v.x), (float)(ey + v.y), (float)(ez + v.z)});
            colors.add(-8588289);
         }
      }
      if (lines.isEmpty()) {
         return;
      }
      out.submitCustomGeometry(ps, RenderTypes.lines(), (pose, vc) -> {
         for (int i = 0; i < lines.size(); i++) {
            float[] l = lines.get(i);
            line(vc, pose, l[0], l[1], l[2], l[3], l[4], l[5], colors.get(i), lw);
         }
      });
   }

   private static void box(java.util.List<float[]> lines, java.util.List<Integer> colors, net.minecraft.world.phys.AABB b, int c) {
      float x0 = (float)b.minX, y0 = (float)b.minY, z0 = (float)b.minZ, x1 = (float)b.maxX, y1 = (float)b.maxY, z1 = (float)b.maxZ;
      float[][] ls = {
         {x0, y0, z0, x1, y0, z0}, {x0, y0, z1, x1, y0, z1}, {x0, y0, z0, x0, y0, z1}, {x1, y0, z0, x1, y0, z1},
         {x0, y1, z0, x1, y1, z0}, {x0, y1, z1, x1, y1, z1}, {x0, y1, z0, x0, y1, z1}, {x1, y1, z0, x1, y1, z1},
         {x0, y0, z0, x0, y1, z0}, {x1, y0, z0, x1, y1, z0}, {x0, y0, z1, x0, y1, z1}, {x1, y0, z1, x1, y1, z1}
      };
      for (float[] l : ls) {
         lines.add(l);
         colors.add(c);
      }
   }

   private static void beam(SubmitNodeCollector out, PoseStack ps, float rx, float rz, float camY, int color, Minecraft mc) {
      int bottom = mc.level.getMinY();
      int top = mc.level.getMaxY();
      float y1 = bottom - camY;
      float y2 = top - camY;
      int c = color & 16777215 | -872415232;
      float lw = Math.max(2.5F, mc.getWindow().getWidth() / 1920.0F * 2.5F);
      out.submitCustomGeometry(ps, RenderTypes.lines(), (pose, vc) -> {
         vc.addVertex(pose, rx, y1, rz).setColor(c).setNormal(pose, 0.0F, 1.0F, 0.0F).setLineWidth(lw);
         vc.addVertex(pose, rx, y2, rz).setColor(c).setNormal(pose, 0.0F, 1.0F, 0.0F).setLineWidth(lw);
      });
   }

   private static void label(
      Font tr, SubmitNodeCollector out, PoseStack ps, CameraRenderState cam, float x, float y, float z, String text, int color, float scale
   ) {
      ps.pushPose();
      ps.translate(x, y, z);
      ps.rotate(cam.orientation);
      ps.scale(scale, -scale, scale);
      float w = tr.width(text) / 2.0F;
      out.submitText(ps, -w, 0.0F, FormattedCharSequence.forward(text, Style.EMPTY), false, DisplayMode.SEE_THROUGH, 15728880, color, -1879048192, 0);
      ps.popPose();
   }
}
