package com.astralclient.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.gui.GuiPipeline;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

/**
 * Arbitrary coloured quads (POSITION_COLOR, QUADS) submitted to the 1.21.6+ GUI render state.
 * Triangles are emitted as degenerate quads, exactly as the old immediate-mode code did.
 */
public final class ShapeRenderState implements GuiElementRenderState {
   private final Matrix3x2f pose;
   private final ScreenRectangle scissor;
   private float[] xy = new float[64];
   private int[] col = new int[32];
   private int n;
   private float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
   private ScreenRectangle bounds;
   private final Vector2f tmp = new Vector2f();

   public ShapeRenderState(GuiGraphicsExtractor ctx) {
      this.pose = new Matrix3x2f(ctx.pose());
      this.scissor = ctx.scissorStack.peek();
   }

   public ShapeRenderState vertex(float x, float y, int color) {
      if (this.n == this.col.length) {
         this.col = java.util.Arrays.copyOf(this.col, this.n * 2);
         this.xy = java.util.Arrays.copyOf(this.xy, this.n * 4);
      }
      this.xy[this.n * 2] = x;
      this.xy[this.n * 2 + 1] = y;
      this.col[this.n] = color;
      this.n++;
      Vector2f v = this.pose.transformPosition(x, y, this.tmp);
      this.minX = Math.min(this.minX, v.x);
      this.minY = Math.min(this.minY, v.y);
      this.maxX = Math.max(this.maxX, v.x);
      this.maxY = Math.max(this.maxY, v.y);
      return this;
   }

   public boolean isEmpty() {
      return this.n < 4;
   }

   public void submit(GuiGraphicsExtractor ctx) {
      if (this.n < 4) {
         return;
      }
      int x0 = (int)Math.floor(this.minX);
      int y0 = (int)Math.floor(this.minY);
      int x1 = (int)Math.ceil(this.maxX);
      int y1 = (int)Math.ceil(this.maxY);
      ScreenRectangle b = new ScreenRectangle(x0, y0, Math.max(1, x1 - x0), Math.max(1, y1 - y0));
      this.bounds = this.scissor != null ? this.scissor.intersection(b) : b;
      if (this.bounds == null) {
         return;
      }
      ctx.guiRenderState.addGuiElement(this);
   }

   @Override
   public void buildVertices(VertexConsumer consumer) {
      int quads = this.n / 4 * 4;
      for (int i = 0; i < quads; i++) {
         consumer.addVertexWith2DPose(this.pose, this.xy[i * 2], this.xy[i * 2 + 1]).setColor(this.col[i]);
      }
   }

   @Override
   public GuiPipeline pipeline() {
      return GuiPipeline.DEFAULT;
   }

   @Override
   public TextureSetup textureSetup() {
      return TextureSetup.noTexture();
   }

   @Override
   public ScreenRectangle scissorArea() {
      return this.scissor;
   }

   @Override
   public ScreenRectangle bounds() {
      return this.bounds;
   }
}
