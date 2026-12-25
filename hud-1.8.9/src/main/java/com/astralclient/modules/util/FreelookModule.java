package com.astralclient.modules.util;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.KeySetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.util.math.MathHelper;

public class FreelookModule extends Module {
    public static final KeyBinding KEY = new KeyBinding("key.astralclient.freelook", 56, "key.categories.astralclient");
    public final KeySetting key = this.add(new KeySetting("key", KEY));
    public final BoolSetting toggleMode = this.add(new BoolSetting("toggleMode", false));
    public final BoolSetting invertPitch = this.add(new BoolSetting("invertPitch", false));
    private boolean active;
    private boolean toggled;
    private boolean wasDown;
    private int saved = -1;
    public float yaw;
    public float pitch;

    public FreelookModule() {
        super("freelook", Category.UTILITY, false);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        boolean down = this.key.isDown();
        if (this.toggleMode.get()) {
            if (down && !this.wasDown && mc.currentScreen == null) {
                this.toggled = !this.toggled;
            }
        } else {
            this.toggled = down;
        }

        this.wasDown = down;
        boolean want = this.toggled && mc.player != null && mc.currentScreen == null;
        if (want && !this.active) {
            this.start(mc);
        } else if (!want && this.active && mc.currentScreen == null) {
            this.stop(mc);
        }
    }

    private void start(MinecraftClient mc) {
        this.active = true;
        this.yaw = mc.player.yaw;
        this.pitch = mc.player.pitch;
        this.saved = mc.options.perspective;
        if (this.saved == 0) {
            mc.options.perspective = 1;
        }
    }

    private void stop(MinecraftClient mc) {
        this.active = false;
        this.toggled = false;
        if (this.saved >= 0) {
            mc.options.perspective = this.saved;
        }

        this.saved = -1;
    }

    @Override
    public void onDisable() {
        if (this.active) {
            this.stop(MinecraftClient.getInstance());
        }
    }

    public boolean isActive() {
        return this.isEnabled() && this.active;
    }

    public void look(float dx, float dy) {
        this.yaw += dx * 0.15F;
        this.pitch = MathHelper.clamp(this.pitch + (this.invertPitch.get() ? dy : -dy) * 0.15F, -90.0F, 90.0F);
    }
}
