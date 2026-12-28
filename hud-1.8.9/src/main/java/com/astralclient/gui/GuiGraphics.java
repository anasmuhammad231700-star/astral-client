package com.astralclient.gui;

import com.mojang.blaze3d.platform.GlStateManager;
import java.nio.FloatBuffer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.Window;
import net.minecraft.util.Identifier;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/**
 * 1.8.9 stand-in for the 1.21.11 {@code GuiGraphics}, so the Astral menus share one source with 1.21.11 / 26.4.
 * Same coordinate system (GUI units, pose applied), same semantics for fill / text / blit / scissor (the scissor rectangle
 * is mapped through the current pose, like 1.21.11 enableScissor).
 */
public final class GuiGraphics {
   public static final GuiGraphics INSTANCE = new GuiGraphics();
   private final Matrix3x2fStack pose = new Matrix3x2fStack();
   private final FloatBuffer mv = BufferUtils.createFloatBuffer(16);
   private final int[][] scissorStack = new int[8][4];
   private int scissorDepth;

   private GuiGraphics() {
   }

   public Matrix3x2fStack pose() {
      return this.pose;
   }

   public void fill(int x1, int y1, int x2, int y2, int color) {
      if (x2 < x1) {
         int t = x1;
         x1 = x2;
         x2 = t;
      }

      if (y2 < y1) {
         int t = y1;
         y1 = y2;
         y2 = t;
      }

      if (x1 == x2 || y1 == y2 || color >>> 24 == 0) {
         return;
      }

      ShapeRenderState v = new ShapeRenderState(this);
      v.vertex(x2, y1, color);
      v.vertex(x1, y1, color);
      v.vertex(x1, y2, color);
      v.vertex(x2, y2, color);
      v.submit(this);
   }

   public void fillGradient(int x1, int y1, int x2, int y2, int top, int bottom) {
      if (x1 >= x2 || y1 >= y2) {
         return;
      }

      ShapeRenderState v = new ShapeRenderState(this);
      v.vertex(x2, y1, top);
      v.vertex(x1, y1, top);
      v.vertex(x1, y2, bottom);
      v.vertex(x2, y2, bottom);
      v.submit(this);
   }

   public int drawString(Font font, String s, int x, int y, int color, boolean shadow) {
      if (s == null || s.isEmpty() || color >>> 24 < 4) {
         return x;
      }

      GlStateManager.enableBlend();
      GlStateManager.enableTexture();
      GlStateManager.blendFuncSeparate(770, 771, 1, 0);
      int r = font.tr.draw(s, (float)x, (float)y, color, shadow);
      GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
      return r;
   }

   public int drawString(Font font, Component c, int x, int y, int color, boolean shadow) {
      return this.drawString(font, c.getString(), x, y, color, shadow);
   }

   /** Textured quad: region (u, v, rw, rh) of a tw x th texture drawn into (x, y, w, h); color carries the alpha/tint. */
   public void blit(Object pipeline, Identifier id, int x, int y, float u, float v, int w, int h, int rw, int rh, int tw, int th, int color) {
      this.blitF(id, x, y, w, h, u / tw, v / th, (u + rw) / tw, (v + rh) / th, color);
   }

   public void blit(Object pipeline, Identifier id, int x, int y, float u, float v, int w, int h, int tw, int th, int color) {
      this.blit(pipeline, id, x, y, u, v, w, h, w, h, tw, th, color);
   }

   public void blitF(Identifier id, float x, float y, float w, float h, float u0, float v0, float u1, float v1, int color) {
      if (color >>> 24 == 0) {
         return;
      }

      MinecraftClient.getInstance().getTextureManager().bindTexture(id);
      GlStateManager.enableTexture();
      GlStateManager.enableBlend();
      GlStateManager.disableAlphaTest();
      GlStateManager.blendFuncSeparate(770, 771, 1, 0);
      GlStateManager.color((color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, (color >>> 24) / 255.0F);
      Tessellator t = Tessellator.getInstance();
      BufferBuilder b = t.getBuffer();
      b.begin(7, VertexFormats.POSITION_TEXTURE);
      b.vertex(x, y + h, 0.0).texture(u0, v1).next();
      b.vertex(x + w, y + h, 0.0).texture(u1, v1).next();
      b.vertex(x + w, y, 0.0).texture(u1, v0).next();
      b.vertex(x, y, 0.0).texture(u0, v0).next();
      t.draw();
      GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
      GlStateManager.enableAlphaTest();
   }

   /** Clip to a rectangle given in current pose coordinates (nested calls intersect, like 1.21.11). */
   public void enableScissor(int x1, int y1, int x2, int y2) {
      MinecraftClient mc = MinecraftClient.getInstance();
      this.mv.clear();
      GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, this.mv);
      float m00 = this.mv.get(0);
      float m01 = this.mv.get(1);
      float m10 = this.mv.get(4);
      float m11 = this.mv.get(5);
      float m30 = this.mv.get(12);
      float m31 = this.mv.get(13);
      float ax = m00 * x1 + m10 * y1 + m30;
      float ay = m01 * x1 + m11 * y1 + m31;
      float bx = m00 * x2 + m10 * y2 + m30;
      float by = m01 * x2 + m11 * y2 + m31;
      int sf = new Window(mc).getScaleFactor();
      int px1 = Math.round(Math.min(ax, bx) * sf);
      int px2 = Math.round(Math.max(ax, bx) * sf);
      int py1 = Math.round(Math.min(ay, by) * sf);
      int py2 = Math.round(Math.max(ay, by) * sf);
      if (this.scissorDepth > 0) {
         int[] p = this.scissorStack[this.scissorDepth - 1];
         px1 = Math.max(px1, p[0]);
         py1 = Math.max(py1, p[1]);
         px2 = Math.min(px2, p[2]);
         py2 = Math.min(py2, p[3]);
      }

      if (this.scissorDepth < this.scissorStack.length) {
         int[] s = this.scissorStack[this.scissorDepth];
         s[0] = px1;
         s[1] = py1;
         s[2] = px2;
         s[3] = py2;
         this.scissorDepth++;
      }

      this.apply(mc, px1, py1, px2, py2);
   }

   public void disableScissor() {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (this.scissorDepth > 0) {
         this.scissorDepth--;
      }

      if (this.scissorDepth == 0) {
         GL11.glDisable(GL11.GL_SCISSOR_TEST);
      } else {
         int[] p = this.scissorStack[this.scissorDepth - 1];
         this.apply(mc, p[0], p[1], p[2], p[3]);
      }
   }

   /** Drops any scissor left by an interrupted frame (called at the start of each Astral frame). */
   public void resetScissor() {
      this.scissorDepth = 0;
      GL11.glDisable(GL11.GL_SCISSOR_TEST);
   }

   private void apply(MinecraftClient mc, int px1, int py1, int px2, int py2) {
      GL11.glEnable(GL11.GL_SCISSOR_TEST);
      GL11.glScissor(px1, mc.height - py2, Math.max(0, px2 - px1), Math.max(0, py2 - py1));
   }
}
