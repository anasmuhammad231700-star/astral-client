package com.astralclient.gui;

/** 1.8.9 stand-in: the shared menu code passes RenderPipelines.GUI_TEXTURED to GuiGraphics.blit; 1.8.9 ignores it. */
public final class RenderPipelines {
   public static final Object GUI_TEXTURED = new Object();

   private RenderPipelines() {
   }
}
