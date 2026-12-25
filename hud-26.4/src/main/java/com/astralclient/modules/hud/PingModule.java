package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import com.astralclient.setting.BoolSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

public class PingModule extends TextHudModule {
   private final BoolSetting dynamicColor = this.add(new BoolSetting("dynamicColor", true));
   private int ping = -2;

   public PingModule() {
      super("ping", Category.HUD, false, 0, 0, 0, 48);
      this.updateInterval = 1000;
   }

   @Override
   protected String compute(Minecraft mc) {
      int p = 0;
      if (mc.player != null && mc.getConnection() != null) {
         PlayerInfo e = mc.getConnection().getPlayerInfo(mc.player.getUUID());
         if (e != null) {
            p = e.getLatency();
         }
      }

      if (p == this.ping && !this.text.isEmpty()) {
         return this.text;
      } else {
         this.ping = p;
         return p + " ms";
      }
   }

   @Override
   protected int textColor() {
      if (!this.dynamicColor.get()) {
         return this.color.get();
      } else {
         return this.ping < 80 ? -11870592 : (this.ping < 150 ? -340971 : -1096636);
      }
   }
}
