package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.server.packs.repository.Pack;

public class PackDisplayModule extends TextHudModule {
   public PackDisplayModule() {
      super("pack", Category.HUD, false, 0, 2, 0, 14);
      this.updateInterval = 3000;
   }

   @Override
   protected String compute(Minecraft mc) {
      String name = null;

      for (Pack p : mc.getResourcePackRepository().getSelectedPacks()) {
         String id = p.getId();
         if (!id.equals("vanilla") && !id.startsWith("fabric") && !id.equals("mod_resources")) {
            name = p.getTitle().getString();
         }
      }

      if (name == null) {
         name = I18n.get("astralclient.hud.defaultPack", new Object[0]);
      }

      return I18n.get("astralclient.hud.pack", new Object[0]) + ": " + name;
   }
}
