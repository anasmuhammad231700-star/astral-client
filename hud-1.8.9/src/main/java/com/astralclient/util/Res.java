package com.astralclient.util;

import net.minecraft.client.MinecraftClient;

public final class Res {
    public static int width = 1;
    public static int height = 1;
    public static int scale = 1;
    /** scala forzata dal menu Astral mentre disegna (0 = normale) */
    public static int override = 0;
    /** exact (fractional) pixels per unit forced by an Astral menu, for scissor; 0 = use scale */
    public static float overrideF = 0.0F;

    private Res() {
    }

    public static void update(MinecraftClient mc) {
        int w = mc.width;
        int h = mc.height;
        int sf = 1;
        int gs = mc.options.guiScale;
        if (gs == 0) {
            gs = 1000;
        }

        while (sf < gs && w / (sf + 1) >= 320 && h / (sf + 1) >= 240) {
            sf++;
        }

        if (mc.forcesUnicodeFont() && sf % 2 != 0 && sf != 1) {
            sf--;
        }

        if (override > 0) sf = override;
        scale = sf;
        width = (int)Math.ceil((double)w / sf);
        height = (int)Math.ceil((double)h / sf);
    }
}
