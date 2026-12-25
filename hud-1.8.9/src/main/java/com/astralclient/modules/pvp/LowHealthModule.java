package com.astralclient.modules.pvp;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.NumberSetting;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.opengl.GL11;

/** Red pulsing vignette when health drops under X hearts. */
public class LowHealthModule extends Module {
    public final NumberSetting hearts = this.add(new NumberSetting("hearts", 4.0, 1.0, 10.0, 0.5));
    public final NumberSetting intensity = this.add(new NumberSetting("intensity", 60.0, 10.0, 100.0, 5.0).suffix("%"));
    public final BoolSetting pulse = this.add(new BoolSetting("pulse", true));

    public LowHealthModule() {
        super("lowhealth", Category.PVP, false);
    }

    public void render(MinecraftClient mc, int sw, int sh) {
        if (!this.isEnabled() || mc.player == null) return;
        float hp = mc.player.getHealth() / 2.0F;
        float lim = this.hearts.getF();
        if (hp <= 0.0F || hp > lim) return;
        float a = (float) this.intensity.get() / 100.0F * (0.45F + 0.55F * (1.0F - hp / lim));
        if (this.pulse.get()) a *= 0.7F + 0.3F * (float) Math.sin(System.currentTimeMillis() / 160.0);
        float band = Math.min(sw, sh) * 0.28F;
        GlStateManager.disableTexture();
        GlStateManager.enableBlend();
        GlStateManager.disableAlphaTest();
        GlStateManager.blendFuncSeparate(770, 771, 1, 0);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        GL11.glBegin(GL11.GL_QUADS);
        quad(0, 0, sw, 0, sw, band, 0, band, a, a, 0, 0);
        quad(0, sh - band, sw, sh - band, sw, sh, 0, sh, 0, 0, a, a);
        quad(0, 0, band, 0, band, sh, 0, sh, a, 0, 0, a);
        quad(sw - band, 0, sw, 0, sw, sh, sw - band, sh, 0, a, a, 0);
        GL11.glEnd();
        // glColor diretto: la cache di GlStateManager non lo sa, quindi forziamo il reset
        // (altrimenti tutto ciò che segue, es. in Free Look, viene disegnato grigio/rosso)
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.color(0.0F, 0.0F, 0.0F, 0.0F);
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableAlphaTest();
        GlStateManager.enableTexture();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void quad(float x1, float y1, float x2, float y2, float x3, float y3, float x4, float y4, float a1, float a2, float a3, float a4) {
        GL11.glColor4f(0.85F, 0.0F, 0.0F, a1); GL11.glVertex2f(x1, y1);
        GL11.glColor4f(0.85F, 0.0F, 0.0F, a4); GL11.glVertex2f(x4, y4);
        GL11.glColor4f(0.85F, 0.0F, 0.0F, a3); GL11.glVertex2f(x3, y3);
        GL11.glColor4f(0.85F, 0.0F, 0.0F, a2); GL11.glVertex2f(x2, y2);
    }
}
