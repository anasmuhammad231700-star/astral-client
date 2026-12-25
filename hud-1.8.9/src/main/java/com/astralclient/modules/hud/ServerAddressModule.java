package com.astralclient.modules.hud;

import com.astralclient.AstralClient;
import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;

public class ServerAddressModule extends TextHudModule {
    public ServerAddressModule() {
        super("server", Category.HUD, false, 2, 0, 0, 70);
        this.updateInterval = 2000;
    }

    @Override
    protected String compute(MinecraftClient mc) {
        ServerInfo s = mc.getCurrentServerEntry();
        return s != null && s.address != null ? s.address : AstralClient.tr("astralclient.hud.singleplayer");
    }
}
