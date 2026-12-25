package com.astralclient.util;

import com.astralclient.config.ClientSettings;

/**
 * Own scale for the Astral menus: the largest whole pixel scale (at most the vanilla GUI scale) at which a
 * minW x minH layout fits, times the "Menu size" setting. Screens draw in width x height units and map them
 * to the GUI with a pose scale of uiK around (gcx, gcy).
 */
public final class MenuScale {
   public float uiK = 1.0F;
   public float gcx;
   public float gcy;
   public int width;
   public int height;

   public void compute(int pxW, int pxH, int guiW, int guiH, int minW, int minH, int fitW, int fitH) {
      pxW = Math.max(1, pxW);
      pxH = Math.max(1, pxH);
      guiW = Math.max(1, guiW);
      guiH = Math.max(1, guiH);
      int g = Math.max(1, Math.round((float)pxW / guiW));
      int m = 1;
      while (pxW / (m + 1) >= minW && pxH / (m + 1) >= minH) {
         m++;
      }

      m = Math.min(m, g);
      float s = m * ClientSettings.menuScaleFactor();
      // never larger than the vanilla GUI scale (the backdrop must still cover the screen), never so large the layout breaks
      s = Math.min(s, g);
      s = Math.min(s, Math.min(pxW / (float)fitW, pxH / (float)fitH));
      s = Math.max(0.5F, s);
      this.gcx = guiW / 2.0F;
      this.gcy = guiH / 2.0F;
      this.uiK = s / g;
      if (Math.abs(this.uiK - 1.0F) < 0.001F) {
         this.uiK = 1.0F;
         this.width = guiW;
         this.height = guiH;
      } else {
         this.width = (int)Math.ceil(pxW / (double)s);
         this.height = (int)Math.ceil(pxH / (double)s);
      }
   }
}
