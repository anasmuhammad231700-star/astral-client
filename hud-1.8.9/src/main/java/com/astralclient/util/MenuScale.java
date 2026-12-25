package com.astralclient.util;

import com.astralclient.module.Modules;
import net.minecraft.client.MinecraftClient;

/**
 * Own scale for the Astral menus: the largest whole pixel scale (at most the vanilla GUI scale) at which a
 * minW x minH layout fits, times the "Menu size" setting. Screens draw in width x height units and are scaled by
 * uiK on top of the vanilla GUI scale; scale is the resulting pixels-per-unit (used for scissor via Res.overrideF).
 */
public final class MenuScale {
    public float uiK = 1.0F;
    public float scale = 1.0F;
    public int scaleInt = 1;
    public int width = 1;
    public int height = 1;

    public void compute(MinecraftClient mc, int minW, int minH, int fitW, int fitH) {
        Res.override = 0;
        Res.overrideF = 0.0F;
        Res.update(mc);
        int pxW = Math.max(1, mc.width);
        int pxH = Math.max(1, mc.height);
        int g = Math.max(1, Res.scale);
        int m = 1;
        while (pxW / (m + 1) >= minW && pxH / (m + 1) >= minH) {
            m++;
        }

        m = Math.min(m, g);
        float s = m * Modules.CLIENT.menuScaleFactor();
        s = Math.min(s, g);
        s = Math.min(s, Math.min(pxW / (float)fitW, pxH / (float)fitH));
        s = Math.max(0.5F, s);
        this.scale = s;
        this.scaleInt = Math.max(1, Math.round(s));
        this.uiK = s / g;
        if (Math.abs(this.uiK - 1.0F) < 0.001F) {
            this.uiK = 1.0F;
            this.scale = g;
            this.scaleInt = g;
            this.width = Res.width;
            this.height = Res.height;
        } else {
            this.width = (int)Math.ceil(pxW / (double)s);
            this.height = (int)Math.ceil(pxH / (double)s);
        }
    }
}
