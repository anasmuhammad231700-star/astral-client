package com.astralclient.modules.hud;

import com.astralclient.AstralClient;
import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import com.astralclient.modules.visual.TimeChangerModule;
import net.minecraft.client.MinecraftClient;

public class DayCounterModule extends TextHudModule {
    private long lastDay = -1L;
    private int lastLang = -1;

    public DayCounterModule() {
        super("daycounter", Category.HUD, false, 2, 0, 0, 42);
        this.updateInterval = 1000;
    }

    @Override
    protected String compute(MinecraftClient mc) {
        if (mc.world == null) {
            return this.text.isEmpty() ? AstralClient.tr("astralclient.hud.day") + " 0" : this.text;
        } else {
            TimeChangerModule.bypass = true;
            long day = mc.world.getTimeOfDay() / 24000L;
            TimeChangerModule.bypass = false;
            if (day == this.lastDay && this.lastLang == AstralClient.langStamp && !this.text.isEmpty()) {
                return this.text;
            } else {
                this.lastDay = day;
                this.lastLang = AstralClient.langStamp;
                return AstralClient.tr("astralclient.hud.day") + " " + day;
            }
        }
    }
}
