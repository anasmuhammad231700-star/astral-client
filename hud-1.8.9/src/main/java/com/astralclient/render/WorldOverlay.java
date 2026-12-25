package com.astralclient.render;

import com.astralclient.config.Waypoint;
import com.astralclient.module.Modules;
import com.astralclient.modules.util.WaypointsModule;
import com.astralclient.modules.visual.TntTimerModule;
import com.mojang.blaze3d.platform.GlStateManager;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.TntEntity;
import org.lwjgl.opengl.GL11;

public final class WorldOverlay {
    private static String cachedKey = "";
    private static String cachedDim = "";
    private static long keyTime;

    private WorldOverlay() {
    }

    public static void render(float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world != null && mc.player != null) {
            com.astralclient.cosmetics.AuraParticles.render(mc, tickDelta);
            boolean wp = Modules.WAYPOINTS.isEnabled() && !WaypointsModule.WAYPOINTS.isEmpty();
            boolean tnt = Modules.TNT.isEnabled();
            boolean chunks = Modules.CHUNK_BORDERS.isEnabled();
            if (wp || tnt || chunks) {
                Entity cam = mc.getCameraEntity();
                if (cam != null) {
                    double cx = cam.prevTickX + (cam.x - cam.prevTickX) * tickDelta;
                    double cy = cam.prevTickY + (cam.y - cam.prevTickY) * tickDelta;
                    double cz = cam.prevTickZ + (cam.z - cam.prevTickZ) * tickDelta;
                    EntityRenderDispatcher erd = mc.getEntityRenderManager();
                    boolean front = mc.options.perspective == 2;
                    GlStateManager.pushMatrix();
                    GlStateManager.disableLighting();
                    GlStateManager.disableFog();
                    if (chunks) {
                        Modules.CHUNK_BORDERS.render(mc, cx, cy, cz);
                    }

                    if (wp) {
                        long now = System.currentTimeMillis();
                        if (now - keyTime > 1000L) {
                            keyTime = now;
                            cachedKey = WaypointsModule.worldKey(mc);
                            cachedDim = WaypointsModule.dimension(mc);
                        }

                        double max = Modules.WAYPOINTS.maxDistance.get();

                        for (int i = 0; i < WaypointsModule.WAYPOINTS.size(); i++) {
                            Waypoint w = WaypointsModule.WAYPOINTS.get(i);
                            if (w.visible && cachedKey.equals(w.world) && cachedDim.equals(w.dimension)) {
                                double dx = w.x + 0.5 - cx;
                                double dy = w.y + 0.5 - cy;
                                double dz = w.z + 0.5 - cz;
                                double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                                if (!(dist > max)) {
                                    double k = dist > 96.0 ? 96.0 / dist : 1.0;
                                    float rx = (float)(dx * k);
                                    float ry = (float)(dy * k);
                                    float rz = (float)(dz * k);
                                    if (Modules.WAYPOINTS.showBeam.get()) {
                                        beam(rx, rz, (float)cy, w.color);
                                    }

                                    String label = w.label((int)dist, Modules.WAYPOINTS.showDistance.get());
                                    float scale = (float)(Modules.WAYPOINTS.labelScale.get() * Math.max(0.025, 0.0045 * dist * k));
                                    label(mc.textRenderer, erd, front, rx, ry + 0.6F, rz, label, w.color | 0xFF000000, scale);
                                }
                            }
                        }
                    }

                    if (tnt) {
                        double r = Modules.TNT.range.get();
                        double r2 = r * r;
                        List<Entity> list = mc.world.loadedEntities;

                        for (int ix = 0; ix < list.size(); ix++) {
                            Entity e = list.get(ix);
                            if (e instanceof TntEntity) {
                                TntEntity t = (TntEntity)e;
                                double ex = t.prevTickX + (t.x - t.prevTickX) * tickDelta;
                                double ey = t.prevTickY + (t.y - t.prevTickY) * tickDelta;
                                double ez = t.prevTickZ + (t.z - t.prevTickZ) * tickDelta;
                                double dx = ex - cx;
                                double dy = ey + 1.3 - cy;
                                double dz = ez - cz;
                                double d2 = dx * dx + dy * dy + dz * dz;
                                if (!(d2 > r2)) {
                                    int fuse = t.fuseTimer;
                                    label(
                                        mc.textRenderer,
                                        erd,
                                        front,
                                        (float)dx,
                                        (float)dy,
                                        (float)dz,
                                        TntTimerModule.label(fuse),
                                        TntTimerModule.color(fuse),
                                        (float)Math.max(0.025, 0.004 * Math.sqrt(d2))
                                    );
                                }
                            }
                        }
                    }

                    GlStateManager.enableLighting();
                    GlStateManager.enableTexture();
                    GlStateManager.enableDepthTest();
                    GlStateManager.depthMask(true);
                    GlStateManager.disableBlend();
                    GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                    GlStateManager.popMatrix();
                }
            }
        }
    }

    private static void beam(float rx, float rz, float camY, int color) {
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        GlStateManager.disableTexture();
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(770, 771, 1, 0);
        GlStateManager.depthMask(false);
        GL11.glLineWidth(2.0F);
        int r = color >> 16 & 0xFF;
        int g = color >> 8 & 0xFF;
        int bl = color & 0xFF;
        b.begin(1, VertexFormats.POSITION_COLOR);
        b.vertex(rx, 0.0F - camY, rz).color(r, g, bl, 204).next();
        b.vertex(rx, 256.0F - camY, rz).color(r, g, bl, 204).next();
        t.draw();
        GlStateManager.depthMask(true);
        GlStateManager.enableTexture();
    }

    private static void label(TextRenderer tr, EntityRenderDispatcher erd, boolean front, float x, float y, float z, String text, int color, float scale) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GL11.glNormal3f(0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(-erd.yaw, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(front ? -erd.pitch : erd.pitch, 1.0F, 0.0F, 0.0F);
        GlStateManager.scale(-scale, -scale, scale);
        GlStateManager.depthMask(false);
        GlStateManager.disableDepthTest();
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(770, 771, 1, 0);
        int j = tr.getStringWidth(text) / 2;
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        GlStateManager.disableTexture();
        b.begin(7, VertexFormats.POSITION_COLOR);
        b.vertex(-j - 2, -2.0, 0.0).color(0.0F, 0.0F, 0.0F, 0.55F).next();
        b.vertex(-j - 2, 9.0, 0.0).color(0.0F, 0.0F, 0.0F, 0.55F).next();
        b.vertex(j + 2, 9.0, 0.0).color(0.0F, 0.0F, 0.0F, 0.55F).next();
        b.vertex(j + 2, -2.0, 0.0).color(0.0F, 0.0F, 0.0F, 0.55F).next();
        t.draw();
        GlStateManager.enableTexture();
        tr.draw(text, -j, 0, color);
        GlStateManager.enableDepthTest();
        GlStateManager.depthMask(true);
        GlStateManager.popMatrix();
    }
}
