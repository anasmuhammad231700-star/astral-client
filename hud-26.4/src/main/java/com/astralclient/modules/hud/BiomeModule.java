package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.Identifier;

public class BiomeModule extends TextHudModule {
   public BiomeModule() {
      super("biome", Category.HUD, false, 0, 0, 2, 176);
      this.updateInterval = 500;
   }

   @Override
   protected String compute(Minecraft mc) {
      if (mc.player == null || mc.level == null) {
         return "";
      }
      return mc.level.getBiome(mc.player.blockPosition()).unwrapKey().map(k -> {
         Identifier id = k.identifier();
         String key = "biome." + id.getNamespace() + "." + id.getPath();
         return I18n.get("astralclient.hud.biome") + ": " + (net.minecraft.locale.Language.getInstance().has(key) ? I18n.get(key) : id.getPath());
      }).orElse("");
   }
}
