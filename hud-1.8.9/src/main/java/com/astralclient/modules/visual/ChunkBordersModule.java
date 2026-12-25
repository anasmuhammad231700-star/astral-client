package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.KeySetting;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import org.lwjgl.opengl.GL11;

public class ChunkBordersModule extends Module {
    public static final KeyBinding KEY = new KeyBinding("key.astralclient.chunkborders", 0, "key.categories.astralclient");
    public final KeySetting key = this.add(new KeySetting("key", KEY));

    public ChunkBordersModule() {
        super("chunkborders", Category.VISUAL, false);
    }

    @Override
    public boolean tickAlways() {
        return true;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        while (KEY.wasPressed()) {
            this.toggle();
        }
    }

    public void render(MinecraftClient mc, double cx, double cy, double cz) {
        int chunkX = (int)Math.floor(cx) >> 4;
        int chunkZ = (int)Math.floor(cz) >> 4;
        double bx = chunkX * 16 - cx;
        double bz = chunkZ * 16 - cz;
        double y0 = -cy;
        double y1 = 256.0 - cy;
        GlStateManager.disableTexture();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(770, 771, 1, 0);
        GL11.glLineWidth(1.5F);
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        b.begin(1, VertexFormats.POSITION_COLOR);

        for (int i = -16; i <= 32; i += 16) {
            for (int j = -16; j <= 32; j += 16) {
                b.vertex(bx + i, y0, bz + j).color(255, 70, 70, 140).next();
                b.vertex(bx + i, y1, bz + j).color(255, 70, 70, 140).next();
            }
        }

        int pc = 0;

        for (int k = 0; k <= 16; k += 2) {
            int[] col = k % 16 == 0 ? new int[]{124, 160, 255} : new int[]{255, 220, 80};
            line(b, bx + k, y0, bz, bx + k, y1, bz, col);
            line(b, bx + k, y0, bz + 16.0, bx + k, y1, bz + 16.0, col);
            line(b, bx, y0, bz + k, bx, y1, bz + k, col);
            line(b, bx + 16.0, y0, bz + k, bx + 16.0, y1, bz + k, col);
        }

        int py = (int)Math.floor(cy);

        for (int y = Math.max(0, py - 24); y <= Math.min(256, py + 24); y += 2) {
            double yy = y - cy;
            int[] col = y % 16 == 0 ? new int[]{124, 160, 255} : new int[]{255, 220, 80};
            line(b, bx, yy, bz, bx + 16.0, yy, bz, col);
            line(b, bx + 16.0, yy, bz, bx + 16.0, yy, bz + 16.0, col);
            line(b, bx + 16.0, yy, bz + 16.0, bx, yy, bz + 16.0, col);
            line(b, bx, yy, bz + 16.0, bx, yy, bz, col);
        }

        t.draw();
        GL11.glLineWidth(1.0F);
        GlStateManager.enableTexture();
        GlStateManager.disableBlend();
    }

    private static void line(BufferBuilder b, double x1, double y1, double z1, double x2, double y2, double z2, int[] c) {
        b.vertex(x1, y1, z1).color(c[0], c[1], c[2], 150).next();
        b.vertex(x2, y2, z2).color(c[0], c[1], c[2], 150).next();
    }
}
