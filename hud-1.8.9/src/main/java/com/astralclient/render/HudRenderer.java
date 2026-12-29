package com.astralclient.render;

import com.astralclient.module.HudModule;
import com.astralclient.module.Modules;
import com.astralclient.screen.HudEditorScreen;
import com.astralclient.util.Gfx;
import com.astralclient.util.Res;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;

public final class HudRenderer {
    public static boolean editing;

    private HudRenderer() {
    }

    public static void onHudRender(float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null && !mc.options.hudHidden) {
            Res.update(mc);
            GlStateManager.disableLighting();
            GlStateManager.disableDepthTest();
            if (Modules.CROSSHAIR.isEnabled()) {
                Modules.CROSSHAIR.render(mc);
            }

            com.astralclient.bench.BenchmarkHud.render(mc);
            com.astralclient.util.HudToast.render(mc);
            if (!mc.options.debugEnabled && !(mc.currentScreen instanceof HudEditorScreen)) {
                renderAll(mc, false);
                GlStateManager.enableDepthTest();
                GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            } else {
                GlStateManager.enableDepthTest();
            }
        }
    }

    public static void renderAll(MinecraftClient mc, boolean editor) {
        long now = System.currentTimeMillis();
        int sw = Res.width;
        int sh = Res.height;

        for (HudModule m : Modules.HUD) {
            if (m.isEnabled()) {
                m.update(now, mc);
                if (editor || m.shouldRender(mc)) {
                    renderModule(mc, m, sw, sh);
                }
            }
        }
    }

    public static void renderModule(MinecraftClient mc, HudModule m, int sw, int sh) {
        float s = m.getScale();
        int x = m.screenX(sw);
        int y = m.screenY(sh);
        Gfx.push();
        Gfx.translate(x, y);
        if (s != 1.0F) {
            Gfx.scale(s);
        }

        if (m.background.get() && !m.drawsOwnBackground()) {
            Gfx.fill(0, 0, m.getWidth(), m.getHeight(), m.bgColor());
        }

        m.render(mc.textRenderer, mc);
        Gfx.pop();
    }
}
