package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ModeSetting;
import com.astralclient.util.SystemInfo;
import net.minecraft.client.MinecraftClient;

/** Java heap in use vs allocated (-Xmx), as "RAM 1234 / 4096 MB (30%)", the used MB only, or the percentage only. */
public class MemoryModule extends TextHudModule {
    private final ModeSetting format = this.add(new ModeSetting("memFormat", 0, "memFull", "memUsed", "memPercent"));
    private final BoolSetting label = this.add(new BoolSetting("showLabel", true));
    private final BoolSetting warnColor = this.add(new BoolSetting("memWarnColor", true));

    public MemoryModule() {
        super("memory", Category.HUD, false, 2, 0, 0, 14);
        this.updateInterval = 1000;
    }

    @Override
    protected String compute(MinecraftClient mc) {
        long used = SystemInfo.usedMb();
        long max = SystemInfo.allocatedMb();
        int pct = SystemInfo.usedPercent();
        String p = this.label.get() ? "RAM " : "";
        switch (this.format.index()) {
            case 1:
                return p + used + " MB";
            case 2:
                return p + pct + "%";
            default:
                return p + used + " / " + max + " MB (" + pct + "%)";
        }
    }

    @Override
    protected int textColor() {
        if (this.warnColor.get()) {
            int pct = SystemInfo.usedPercent();
            if (pct >= 92) {
                return 0xFFF06272;
            } else if (pct >= 80) {
                return 0xFFF5B740;
            }
        }

        return super.textColor();
    }
}
