package com.astralclient.modules.visual;

import com.astralclient.mixin.GameRendererAccessor;
import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.screen.AstralScreen;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.NumberSetting;
import com.mojang.blaze3d.platform.GLX;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.util.Identifier;

public class MenuBlurModule extends Module {
    private static final Identifier BLUR = new Identifier("shaders/post/blur.json");
    public final BoolSetting blur = this.add(new BoolSetting("blur", true));
    public final BoolSetting allScreens = this.add(new BoolSetting("allScreens", true));
    public final NumberSetting dim = this.add(new NumberSetting("dim", 45.0, 0.0, 90.0, 5.0).suffix("%"));
    private boolean active;
    private boolean failed;

    public MenuBlurModule() {
        super("menublur", Category.VISUAL, true);
    }

    @Override
    public boolean tickAlways() {
        return true;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        boolean want = this.isEnabled()
            && this.blur.get()
            && mc.world != null
            && mc.currentScreen != null
            && !(mc.currentScreen instanceof ChatScreen)
            && (this.allScreens.get() || mc.currentScreen instanceof AstralScreen)
            && GLX.areShadersSupported();
        GameRenderer gr = mc.gameRenderer;
        if (gr != null) {
            if (want && !this.active && !this.failed) {
                if (gr.getShader() == null) {
                    try {
                        ((GameRendererAccessor)gr).astral$loadShader(BLUR);
                        this.active = gr.getShader() != null;
                        if (!this.active) {
                            this.failed = true;
                        }
                    } catch (Throwable var5) {
                        this.active = false;
                        this.failed = true;
                    }
                }
            } else if (!want && this.active) {
                this.active = false;
                if (gr.getShader() != null) {
                    gr.disableShader();
                }
            }
        }
    }
}
