package com.astralclient.gui;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;

/**
 * 1.8.9 stand-in for the 1.21.11 render/ShapeRenderState: collects coloured quads (4 vertices each; triangles repeat the
 * last vertex) and draws them in one immediate-mode call on submit. Alpha test and face culling are off while drawing so
 * faint fills (a few % alpha) and either winding render exactly like the 1.21.11 GUI pipeline.
 */
public final class ShapeRenderState {
   private boolean open;

   public ShapeRenderState(GuiGraphics ctx) {
   }

   public void vertex(float x, float y, int c) {
      BufferBuilder b = Tessellator.getInstance().getBuffer();
      if (!this.open) {
         b.begin(7, VertexFormats.POSITION_COLOR);
         this.open = true;
      }

      b.vertex(x, y, 0.0).color(c >> 16 & 0xFF, c >> 8 & 0xFF, c & 0xFF, c >>> 24).next();
   }

   public void submit(GuiGraphics ctx) {
      if (!this.open) {
         return;
      }

      this.open = false;
      GlStateManager.disableTexture();
      GlStateManager.enableBlend();
      GlStateManager.disableAlphaTest();
      GlStateManager.disableCull();
      GlStateManager.blendFuncSeparate(770, 771, 1, 0);
      GlStateManager.shadeModel(7425);
      Tessellator.getInstance().draw();
      GlStateManager.shadeModel(7424);
      GlStateManager.enableAlphaTest();
      GlStateManager.enableTexture();
   }

   /** Shapes are drawn on submit, so nothing is ever pending; kept for the matrix/scissor/text call sites. */
   public static void flushAll() {
   }
}
