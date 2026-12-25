package com.astralclient.util;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL11;

public final class Gfx {
    private static final String[] CHARS = new String[256];
    public static float alpha;

    private Gfx() {
    }

    // Quad batching: while batching is on, fill/hGradient/vGradient append to one POSITION_COLOR buffer that is drawn in a
    // single call on flush(). Every textured/text/matrix/scissor call flushes first, so draw order is preserved.
    private static boolean batching;
    private static boolean building;

    public static void beginBatch() {
        batching = true;
    }

    public static void endBatch() {
        flush();
        batching = false;
    }

    public static void flush() {
        if (building) {
            building = false;
            begin();
            Tessellator.getInstance().draw();
            end();
        }
    }

    private static void quad(int x1, int y1, int x2, int y2, int tl, int tr, int bl, int br) {
        BufferBuilder b = Tessellator.getInstance().getBuffer();
        if (!building) {
            b.begin(7, VertexFormats.POSITION_COLOR);
            building = true;
        }
        b.vertex(x2, y1, 0.0).color(tr >> 16 & 0xFF, tr >> 8 & 0xFF, tr & 0xFF, tr >>> 24).next();
        b.vertex(x1, y1, 0.0).color(tl >> 16 & 0xFF, tl >> 8 & 0xFF, tl & 0xFF, tl >>> 24).next();
        b.vertex(x1, y2, 0.0).color(bl >> 16 & 0xFF, bl >> 8 & 0xFF, bl & 0xFF, bl >>> 24).next();
        b.vertex(x2, y2, 0.0).color(br >> 16 & 0xFF, br >> 8 & 0xFF, br & 0xFF, br >>> 24).next();
    }

    public static int a(int color) {
        if (alpha >= 0.999F) {
            return color;
        } else {
            int al = (int)((color >>> 24) * Math.max(0.0F, alpha));
            return al << 24 | color & 16777215;
        }
    }

    public static String ch(char c) {
        return c < 256 ? CHARS[c] : String.valueOf(c);
    }

    public static void fill(int x1, int y1, int x2, int y2, int color) {
        color = a(color);
        if (x1 < x2 && y1 < y2 && color >>> 24 != 0) {
            if (batching) {
                quad(x1, y1, x2, y2, color, color, color, color);
                return;
            }
            GlStateManager.disableAlphaTest();
            DrawableHelper.fill(x1, y1, x2, y2, color);
            GlStateManager.enableAlphaTest();
        }
    }

    public static void hGradient(int x1, int y1, int x2, int y2, int left, int right) {
        if (x1 < x2 && y1 < y2) {
            left = a(left);
            right = a(right);
            if (batching) {
                quad(x1, y1, x2, y2, left, right, left, right);
                return;
            }
            Tessellator t = Tessellator.getInstance();
            BufferBuilder b = t.getBuffer();
            GlStateManager.disableTexture();
            GlStateManager.enableBlend();
            GlStateManager.disableAlphaTest();
            GlStateManager.blendFuncSeparate(770, 771, 1, 0);
            GlStateManager.shadeModel(7425);
            b.begin(7, VertexFormats.POSITION_COLOR);
            b.vertex(x2, y1, 0.0).color(right >> 16 & 0xFF, right >> 8 & 0xFF, right & 0xFF, right >>> 24).next();
            b.vertex(x1, y1, 0.0).color(left >> 16 & 0xFF, left >> 8 & 0xFF, left & 0xFF, left >>> 24).next();
            b.vertex(x1, y2, 0.0).color(left >> 16 & 0xFF, left >> 8 & 0xFF, left & 0xFF, left >>> 24).next();
            b.vertex(x2, y2, 0.0).color(right >> 16 & 0xFF, right >> 8 & 0xFF, right & 0xFF, right >>> 24).next();
            t.draw();
            GlStateManager.shadeModel(7424);
            GlStateManager.disableBlend();
            GlStateManager.enableAlphaTest();
            GlStateManager.enableTexture();
        }
    }

    public static int text(TextRenderer tr, String s, int x, int y, int color, boolean shadow) {
        flush();
        color = a(color);
        if (color >>> 24 < 4) {
            return x;
        } else {
            GlStateManager.enableBlend();
            GlStateManager.blendFuncSeparate(770, 771, 1, 0);
            int r = tr.draw(s, x, y, color, shadow);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            return r;
        }
    }

    public static void centered(TextRenderer tr, String s, int cx, int y, int color, boolean shadow) {
        text(tr, s, cx - tr.getStringWidth(s) / 2, y, color, shadow);
    }

    public static void texture(Identifier id, int x, int y, int w, int h) {
        flush();
        MinecraftClient.getInstance().getTextureManager().bindTexture(id);
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0F, 1.0F, 1.0F, alpha);
        DrawableHelper.drawTexture(x, y, 0.0F, 0.0F, w, h, w, h);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    public static void textureSmooth(Identifier id, int x, int y, int w, int h) {
        flush();
        MinecraftClient.getInstance().getTextureManager().bindTexture(id);
        GL11.glTexParameteri(3553, 10241, 9729);
        GL11.glTexParameteri(3553, 10240, 9729);
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0F, 1.0F, 1.0F, alpha);
        DrawableHelper.drawTexture(x, y, 0.0F, 0.0F, w, h, w, h);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    public static void region(Identifier id, int x, int y, int u, int v, int w, int h) {
        flush();
        MinecraftClient.getInstance().getTextureManager().bindTexture(id);
        GlStateManager.enableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        DrawableHelper.drawTexture(x, y, u, v, w, h, 256.0F, 256.0F);
    }

    public static void item(ItemStack st, int x, int y) {
        flush();
        if (st != null) {
            MinecraftClient mc = MinecraftClient.getInstance();
            GlStateManager.enableRescaleNormal();
            GlStateManager.enableBlend();
            GlStateManager.blendFuncSeparate(770, 771, 1, 0);
            DiffuseLighting.enable();
            mc.getItemRenderer().renderInGuiWithOverrides(st, x, y);
            DiffuseLighting.disable();
            GlStateManager.disableRescaleNormal();
            GlStateManager.disableLighting();
            GlStateManager.enableAlphaTest();
            GlStateManager.disableDepthTest();
            GlStateManager.enableDepthTest();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    public static void vGradient(int x1, int y1, int x2, int y2, int top, int bottom) {
        if (x1 < x2 && y1 < y2) {
            top = a(top);
            bottom = a(bottom);
            if (batching) {
                quad(x1, y1, x2, y2, top, top, bottom, bottom);
                return;
            }
            Tessellator t = Tessellator.getInstance();
            BufferBuilder b = t.getBuffer();
            begin();
            b.begin(7, VertexFormats.POSITION_COLOR);
            b.vertex(x2, y1, 0.0).color(top >> 16 & 0xFF, top >> 8 & 0xFF, top & 0xFF, top >>> 24).next();
            b.vertex(x1, y1, 0.0).color(top >> 16 & 0xFF, top >> 8 & 0xFF, top & 0xFF, top >>> 24).next();
            b.vertex(x1, y2, 0.0).color(bottom >> 16 & 0xFF, bottom >> 8 & 0xFF, bottom & 0xFF, bottom >>> 24).next();
            b.vertex(x2, y2, 0.0).color(bottom >> 16 & 0xFF, bottom >> 8 & 0xFF, bottom & 0xFF, bottom >>> 24).next();
            t.draw();
            end();
        }
    }

    public static void ringSegment(float cx, float cy, float r1, float r2, double a0, double a1, int colIn, int colOut) {
        flush();
        colIn = a(colIn);
        colOut = a(colOut);
        int steps = Math.max(2, (int)Math.ceil(Math.abs(a1 - a0) / 0.08));
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        begin();
        GlStateManager.disableCull();
        b.begin(7, VertexFormats.POSITION_COLOR);

        for (int i = 0; i < steps; i++) {
            double u = a0 + (a1 - a0) * i / steps;
            double v = a0 + (a1 - a0) * (i + 1) / steps;
            float cu = (float)Math.cos(u);
            float su = (float)Math.sin(u);
            float cv = (float)Math.cos(v);
            float sv = (float)Math.sin(v);
            col(b.vertex(cx + cu * r1, cy + su * r1, 0.0), colIn);
            col(b.vertex(cx + cu * r2, cy + su * r2, 0.0), colOut);
            col(b.vertex(cx + cv * r2, cy + sv * r2, 0.0), colOut);
            col(b.vertex(cx + cv * r1, cy + sv * r1, 0.0), colIn);
        }

        t.draw();
        GlStateManager.enableCull();
        end();
    }

    public static void star(float cx, float cy, float r, int c1, int c2) {
        flush();
        c1 = a(c1);
        c2 = a(c2);
        float t = r * 0.3F;
        Tessellator ts = Tessellator.getInstance();
        BufferBuilder b = ts.getBuffer();
        begin();
        GlStateManager.disableCull();
        b.begin(4, VertexFormats.POSITION_COLOR);
        float[][] pts = new float[][]{{0.0F, -r}, {t, -t}, {r, 0.0F}, {t, t}, {0.0F, r}, {-t, t}, {-r, 0.0F}, {-t, -t}};

        for (int i = 0; i < 8; i++) {
            float[] p = pts[i];
            float[] q = pts[(i + 1) % 8];
            col(b.vertex(cx, cy, 0.0), Ui.lerp(c1, c2, 0.5F));
            col(b.vertex(cx + p[0], cy + p[1], 0.0), Ui.lerp(c1, c2, (p[0] + p[1] + 2.0F * r) / (4.0F * r)));
            col(b.vertex(cx + q[0], cy + q[1], 0.0), Ui.lerp(c1, c2, (q[0] + q[1] + 2.0F * r) / (4.0F * r)));
        }

        ts.draw();
        GlStateManager.enableCull();
        end();
    }

    public static void textureUV(Identifier id, float x, float y, float w, float h, float u0, float v0, float u1, float v1) {
        flush();
        MinecraftClient.getInstance().getTextureManager().bindTexture(id);
        GlStateManager.enableTexture();
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0F, 1.0F, 1.0F, alpha);
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        b.begin(7, VertexFormats.POSITION_TEXTURE);
        b.vertex(x, y + h, 0.0).texture(u0, v1).next();
        b.vertex(x + w, y + h, 0.0).texture(u1, v1).next();
        b.vertex(x + w, y, 0.0).texture(u1, v0).next();
        b.vertex(x, y, 0.0).texture(u0, v0).next();
        t.draw();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void col(BufferBuilder b, int c) {
        b.color(c >> 16 & 0xFF, c >> 8 & 0xFF, c & 0xFF, c >>> 24).next();
    }

    private static void begin() {
        GlStateManager.disableTexture();
        GlStateManager.enableBlend();
        GlStateManager.disableAlphaTest();
        GlStateManager.blendFuncSeparate(770, 771, 1, 0);
        GlStateManager.shadeModel(7425);
    }

    private static void end() {
        GlStateManager.shadeModel(7424);
        GlStateManager.disableBlend();
        GlStateManager.enableAlphaTest();
        GlStateManager.enableTexture();
    }

    public static void push() {
        flush();
        GlStateManager.pushMatrix();
    }

    public static void pop() {
        flush();
        GlStateManager.popMatrix();
    }

    public static void translate(float x, float y) {
        flush();
        GlStateManager.translate(x, y, 0.0F);
    }

    public static void scale(float s) {
        flush();
        GlStateManager.scale(s, s, 1.0F);
    }

    public static void scissor(int x1, int y1, int x2, int y2) {
        flush();
        float sf = Res.overrideF > 0.0F ? Res.overrideF : Res.scale;
        MinecraftClient mc = MinecraftClient.getInstance();
        GL11.glEnable(3089);
        GL11.glScissor(Math.round(x1 * sf), mc.height - Math.round(y2 * sf), Math.max(0, Math.round((x2 - x1) * sf)), Math.max(0, Math.round((y2 - y1) * sf)));
    }

    public static void noScissor() {
        flush();
        GL11.glDisable(3089);
    }

    static {
        for (int i = 0; i < 256; i++) {
            CHARS[i] = String.valueOf((char)i);
        }

        alpha = 1.0F;
    }
}
