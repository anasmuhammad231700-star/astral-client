package com.astralclient.modules.util;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.KeySetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;

public class SnaplookModule extends Module {
    public static final KeyBinding KEY = new KeyBinding("key.astralclient.snaplook", 47, "key.categories.astralclient");
    public final KeySetting key = this.add(new KeySetting("key", KEY));
    public final BoolSetting toggleMode = this.add(new BoolSetting("toggleMode", false));
    private int saved = -1;
    private boolean wasDown;
    private boolean toggled;

    public SnaplookModule() {
        super("snaplook", Category.UTILITY, false);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        boolean down = this.key.isDown() && mc.currentScreen == null;
        if (this.toggleMode.get()) {
            if (down && !this.wasDown) {
                this.toggled = !this.toggled;
            }
        } else {
            this.toggled = down;
        }

        this.wasDown = down;
        if (this.toggled && this.saved < 0 && mc.player != null) {
            this.saved = mc.options.perspective;
            mc.options.perspective = 2;
        } else if (!this.toggled && this.saved >= 0) {
            mc.options.perspective = this.saved;
            this.saved = -1;
        }
    }

    @Override
    public void onDisable() {
        if (this.saved >= 0) {
            MinecraftClient.getInstance().options.perspective = this.saved;
            this.saved = -1;
        }

        this.toggled = false;
    }
}
