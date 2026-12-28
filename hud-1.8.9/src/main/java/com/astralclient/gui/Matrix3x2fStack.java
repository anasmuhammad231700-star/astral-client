package com.astralclient.gui;

import com.mojang.blaze3d.platform.GlStateManager;

/**
 * 1.8.9 stand-in for the 1.21.11 GUI pose stack (JOML Matrix3x2fStack): 2D push/pop/translate/scale/rotate mapped onto the
 * fixed-function modelview matrix. Pending shape batches are flushed first so draw order and transforms stay correct.
 */
public final class Matrix3x2fStack {
   public void pushMatrix() {
      ShapeRenderState.flushAll();
      GlStateManager.pushMatrix();
   }

   public void popMatrix() {
      ShapeRenderState.flushAll();
      GlStateManager.popMatrix();
   }

   public void translate(float x, float y) {
      ShapeRenderState.flushAll();
      GlStateManager.translate(x, y, 0.0F);
   }

   public void scale(float x, float y) {
      ShapeRenderState.flushAll();
      GlStateManager.scale(x, y, 1.0F);
   }

   /** radians, like JOML */
   public void rotate(float rad) {
      ShapeRenderState.flushAll();
      GlStateManager.rotate((float)Math.toDegrees(rad), 0.0F, 0.0F, 1.0F);
   }
}
