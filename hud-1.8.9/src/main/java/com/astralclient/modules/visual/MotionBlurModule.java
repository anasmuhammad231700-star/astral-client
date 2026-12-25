package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.NumberSetting;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.opengl.GL11;

/**
 * Motion blur by frame accumulation: the previous (already blended) frame is kept in a texture and
 * drawn over the new world frame with alpha = strength, then the result is copied back. Applied before
 * the HUD is drawn, so the HUD stays sharp. Off by default.
 */
public class MotionBlurModule extends Module {
    public final NumberSetting strength = this.add(new NumberSetting("blurStrength", 50.0, 5.0, 90.0, 5.0).suffix("%"));
    private int tex = -1, tw, th;
    private boolean primed;
    private int lastPerspective = -1;

    public MotionBlurModule() {
        super("motionblur", Category.VISUAL, false);
    }

    @Override
    public void onDisable() {
        this.primed = false;
    }

    public void apply(MinecraftClient mc, int sw, int sh) {
        if (!this.isEnabled() || mc.world == null) {
            this.primed = false;
            return;
        }
        // Free Look switches the camera to third person and moves it independently of the player:
        // accumulating frames across that switch left a black frame stuck on screen (bug report 20/12).
        // Pause the blur while Free Look is held and restart clean whenever the perspective changes.
        if (com.astralclient.module.Modules.FREELOOK.isActive()) {
            this.primed = false;
            return;
        }
        int persp = mc.options.perspective;
        if (persp != this.lastPerspective) {
            this.lastPerspective = persp;
            this.primed = false;
        }
        int w = mc.width, h = mc.height;
        if (w <= 0 || h <= 0) return;
        if (this.tex == -1 || w != this.tw || h != this.th) {
            if (this.tex != -1) GL11.glDeleteTextures(this.tex);
            this.tex = GL11.glGenTextures();
            GlStateManager.bindTexture(this.tex);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGB8, w, h, 0, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, (java.nio.ByteBuffer) null);
            this.tw = w;
            this.th = h;
            this.primed = false;
        }
        GlStateManager.bindTexture(this.tex);
        if (this.primed && mc.currentScreen == null) {
            float a = (float) this.strength.get() / 100.0F;
            GlStateManager.enableTexture();
            GlStateManager.enableBlend();
            GlStateManager.disableAlphaTest();
            GlStateManager.disableDepthTest();
            GlStateManager.blendFuncSeparate(770, 771, 1, 0);
            GlStateManager.color(1.0F, 1.0F, 1.0F, a);
            GL11.glBegin(GL11.GL_QUADS);
            GL11.glTexCoord2f(0.0F, 1.0F); GL11.glVertex2f(0.0F, 0.0F);
            GL11.glTexCoord2f(0.0F, 0.0F); GL11.glVertex2f(0.0F, sh);
            GL11.glTexCoord2f(1.0F, 0.0F); GL11.glVertex2f(sw, sh);
            GL11.glTexCoord2f(1.0F, 1.0F); GL11.glVertex2f(sw, 0.0F);
            GL11.glEnd();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.disableBlend();
            GlStateManager.enableAlphaTest();
            GlStateManager.enableDepthTest();
        }
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, w, h);
        this.primed = true;
    }
}
