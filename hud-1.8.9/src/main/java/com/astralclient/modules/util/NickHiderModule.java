package com.astralclient.modules.util;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.StringSetting;
import net.minecraft.client.MinecraftClient;

public class NickHiderModule extends Module {
    public final StringSetting nick = this.add(new StringSetting("nick", "You", 32));
    private String name;

    public NickHiderModule() {
        super("nickhider", Category.UTILITY, false);
    }

    public String apply(String in) {
        if (in != null && this.isEnabled()) {
            if (this.name == null) {
                MinecraftClient mc = MinecraftClient.getInstance();
                if (mc.getSession() == null) {
                    return in;
                }

                this.name = mc.getSession().getUsername();
                if (this.name == null) {
                    return in;
                }
            }

            return !this.name.isEmpty() && in.indexOf(this.name) >= 0 ? in.replace(this.name, this.nick.get()) : in;
        } else {
            return in;
        }
    }
}
