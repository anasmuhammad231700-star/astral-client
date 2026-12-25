package com.astralclient.modules.util;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.KeySetting;
import com.astralclient.setting.StringSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;

public class AutoTextModule extends Module {
    public static final int SLOTS = 5;
    public static final KeyBinding[] KEYS = new KeyBinding[5];
    public final StringSetting[] messages = new StringSetting[5];
    public final KeySetting[] keys = new KeySetting[5];
    private long last;

    public AutoTextModule() {
        super("autotext", Category.UTILITY, false);

        for (int i = 0; i < 5; i++) {
            this.messages[i] = this.add(new StringSetting("text" + (i + 1), "", 100));
            this.keys[i] = this.add(new KeySetting("textKey" + (i + 1), KEYS[i]));
        }
    }

    @Override
    public void onTick(MinecraftClient mc) {
        for (int i = 0; i < 5; i++) {
            while (KEYS[i].wasPressed()) {
                String m = this.messages[i].get().trim();
                long now = System.currentTimeMillis();
                if (!m.isEmpty() && mc.player != null && mc.currentScreen == null && now - this.last >= 1000L) {
                    this.last = now;
                    mc.player.sendChatMessage(m);
                }
            }
        }
    }

    static {
        for (int i = 0; i < 5; i++) {
            KEYS[i] = new KeyBinding("key.astralclient.autotext" + (i + 1), 0, "key.categories.astralclient");
        }
    }
}
