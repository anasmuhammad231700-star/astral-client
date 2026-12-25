package com.astralclient.modules.hud;

import com.astralclient.AstralClient;
import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.HungerManager;

public class SaturationModule extends TextHudModule {
    public SaturationModule() {
        super("saturation", Category.HUD, false, 2, 0, 0, 56);
        this.updateInterval = 250;
    }

    @Override
    protected String compute(MinecraftClient mc) {
        if (mc.player == null) {
            return this.text;
        } else {
            HungerManager h = mc.player.getHungerManager();
            return AstralClient.tr("astralclient.hud.food")
                + ": "
                + h.getFoodLevel()
                + "  "
                + AstralClient.tr("astralclient.hud.saturation")
                + ": "
                + String.format(Locale.ROOT, "%.1f", h.getSaturationLevel());
        }
    }
}
