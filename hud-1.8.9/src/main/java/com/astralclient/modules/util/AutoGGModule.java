package com.astralclient.modules.util;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.NumberSetting;
import com.astralclient.setting.StringSetting;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;

public class AutoGGModule extends Module {
    private static final String[] TRIGGERS = new String[]{
        "1st Killer -",
        "1st Place -",
        "Winner:",
        "Winners:",
        "Winners -",
        "Winner -",
        "Winning Team -",
        "Winning Team:",
        "WINNER!",
        "Reward Summary",
        "Top Survivors",
        "1st Place:",
        "You won! Want to play again?"
    };
    public final StringSetting message = this.add(new StringSetting("message", "gg", 64));
    public final NumberSetting delay = this.add(new NumberSetting("delay", 1.0, 0.0, 5.0, 0.5).suffix("s"));
    public final BoolSetting onlyHypixel = this.add(new BoolSetting("onlyHypixel", true));
    private long sendAt = -1L;
    private long lastSent;

    public AutoGGModule() {
        super("autogg", Category.HYPIXEL, false);
    }

    public void onGameMessage(String raw) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (this.onlyHypixel.get()) {
            ServerInfo s = mc.getCurrentServerEntry();
            if (s == null || s.address == null || !s.address.toLowerCase(Locale.ROOT).contains("hypixel")) {
                return;
            }
        }

        String line = raw.trim();

        for (String t : TRIGGERS) {
            if (line.startsWith(t)) {
                long now = System.currentTimeMillis();
                if (now - this.lastSent > 15000L && this.sendAt < 0L) {
                    this.sendAt = now + (long)(this.delay.get() * 1000.0);
                }

                return;
            }
        }
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (this.sendAt >= 0L && System.currentTimeMillis() >= this.sendAt) {
            this.sendAt = -1L;
            this.lastSent = System.currentTimeMillis();
            if (mc.player != null) {
                String m = this.message.get().trim();
                if (!m.isEmpty()) {
                    mc.player.sendChatMessage(m);
                }
            }
        }
    }
}
