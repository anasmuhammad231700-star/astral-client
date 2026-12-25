package com.astralclient.modules.hypixel;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.NumberSetting;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;

public class AutoTipModule extends Module {
    public final NumberSetting interval = this.add(new NumberSetting("interval", 20.0, 15.0, 60.0, 5.0).suffix("min"));
    private long next;

    public AutoTipModule() {
        super("autotip", Category.HYPIXEL, false);
    }

    @Override
    public void onEnable() {
        this.next = System.currentTimeMillis() + 60000L;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player != null) {
            ServerInfo s = mc.getCurrentServerEntry();
            if (s != null && s.address != null && s.address.toLowerCase(Locale.ROOT).contains("hypixel")) {
                long now = System.currentTimeMillis();
                if (this.next == 0L) {
                    this.next = now + 60000L;
                }

                if (now >= this.next) {
                    this.next = now + (long)(this.interval.get() * 60000.0);
                    mc.player.sendChatMessage("/tip all");
                }
            }
        }
    }
}
