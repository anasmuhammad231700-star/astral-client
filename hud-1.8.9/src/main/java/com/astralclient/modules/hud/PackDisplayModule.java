package com.astralclient.modules.hud;

import com.astralclient.AstralClient;
import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.resource.ResourcePackLoader.Entry;

public class PackDisplayModule extends TextHudModule {
    public PackDisplayModule() {
        super("pack", Category.HUD, false, 0, 2, 0, 14);
        this.updateInterval = 3000;
    }

    @Override
    protected String compute(MinecraftClient mc) {
        String name = null;
        List<Entry> packs = mc.getResourcePackLoader().getSelectedResourcePacks();
        if (!packs.isEmpty()) {
            name = packs.get(0).getName();
        }

        if (name == null) {
            name = AstralClient.tr("astralclient.hud.defaultPack");
        }

        if (name.endsWith(".zip")) {
            name = name.substring(0, name.length() - 4);
        }

        return AstralClient.tr("astralclient.hud.pack") + ": " + name;
    }
}
