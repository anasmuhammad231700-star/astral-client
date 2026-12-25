package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.NumberSetting;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.opengl.GL11;

public class HitboxModule extends Module {
    public final BoolSetting alwaysShow = this.add(new BoolSetting("alwaysShow", false));
    public final BoolSetting onlyPlayers = this.add(new BoolSetting("onlyPlayers", false));
    public final ColorSetting color = this.add(new ColorSetting("color", -1));
    public final NumberSetting thickness = this.add(new NumberSetting("thickness", 1.5, 1.0, 5.0, 0.5).suffix("px"));
    public final BoolSetting lookLine = this.add(new BoolSetting("lookLine", true));
    public final BoolSetting eyeLine = this.add(new BoolSetting("eyeLine", true));

    public HitboxModule() {
        super("hitbox", Category.VISUAL, false);
    }

    public boolean skip(Entity e) {
        return this.onlyPlayers.get() && !(e instanceof PlayerEntity);
    }

    public void draw(Entity e, double x, double y, double z, float tickDelta) {
        GlStateManager.depthMask(false);
        GlStateManager.disableTexture();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(770, 771, 1, 0);
        GL11.glLineWidth(this.thickness.getF());
        Box bb = e.getBoundingBox();
        double ox = x - e.x;
        double oy = y - e.y;
        double oz = z - e.z;
        int c = this.color.get();
        int r = c >> 16 & 0xFF;
        int g = c >> 8 & 0xFF;
        int b = c & 0xFF;
        int a = Math.max(60, c >>> 24);
        Tessellator t = Tessellator.getInstance();
        BufferBuilder buf = t.getBuffer();
        double x1 = bb.minX + ox;
        double y1 = bb.minY + oy;
        double z1 = bb.minZ + oz;
        double x2 = bb.maxX + ox;
        double y2 = bb.maxY + oy;
        double z2 = bb.maxZ + oz;
        buf.begin(1, VertexFormats.POSITION_COLOR);
        double[][] ed = new double[][]{
            {x1, y1, z1, x2, y1, z1},
            {x2, y1, z1, x2, y1, z2},
            {x2, y1, z2, x1, y1, z2},
            {x1, y1, z2, x1, y1, z1},
            {x1, y2, z1, x2, y2, z1},
            {x2, y2, z1, x2, y2, z2},
            {x2, y2, z2, x1, y2, z2},
            {x1, y2, z2, x1, y2, z1},
            {x1, y1, z1, x1, y2, z1},
            {x2, y1, z1, x2, y2, z1},
            {x2, y1, z2, x2, y2, z2},
            {x1, y1, z2, x1, y2, z2}
        };

        for (double[] l : ed) {
            buf.vertex(l[0], l[1], l[2]).color(r, g, b, a).next();
            buf.vertex(l[3], l[4], l[5]).color(r, g, b, a).next();
        }

        if (e instanceof LivingEntity && this.eyeLine.get()) {
            double ey = y + e.getEyeHeight();
            buf.vertex(x1, ey, z1).color(255, 60, 60, 255).next();
            buf.vertex(x2, ey, z1).color(255, 60, 60, 255).next();
            buf.vertex(x2, ey, z1).color(255, 60, 60, 255).next();
            buf.vertex(x2, ey, z2).color(255, 60, 60, 255).next();
            buf.vertex(x2, ey, z2).color(255, 60, 60, 255).next();
            buf.vertex(x1, ey, z2).color(255, 60, 60, 255).next();
            buf.vertex(x1, ey, z2).color(255, 60, 60, 255).next();
            buf.vertex(x1, ey, z1).color(255, 60, 60, 255).next();
        }

        if (e instanceof LivingEntity && this.lookLine.get()) {
            Vec3d v = e.getRotationVector(tickDelta);
            double ey = y + e.getEyeHeight();
            buf.vertex(x, ey, z).color(124, 160, 255, 255).next();
            buf.vertex(x + v.x * 2.0, ey + v.y * 2.0, z + v.z * 2.0).color(124, 160, 255, 255).next();
        }

        t.draw();
        GL11.glLineWidth(1.0F);
        GlStateManager.enableTexture();
        GlStateManager.enableLighting();
        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        GlStateManager.depthMask(true);
    }

    @Override
    public void onTick(MinecraftClient mc) {
    }
}
