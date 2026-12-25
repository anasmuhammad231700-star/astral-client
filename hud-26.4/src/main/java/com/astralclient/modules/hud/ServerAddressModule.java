package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.language.I18n;

public class ServerAddressModule extends TextHudModule {
   public ServerAddressModule() {
      super("server", Category.HUD, false, 2, 0, 0, 70);
      this.updateInterval = 2000;
   }

   @Override
   protected String compute(Minecraft mc) {
      ServerData s = mc.getCurrentServer();
      return s != null ? s.ip : I18n.get("astralclient.hud.singleplayer", new Object[0]);
   }
}
