package com.astralclient.compat;

import com.astralclient.screen.AstralMenuScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * v1.5: Mod Menu integration (1.21.11 / 26.4; 1.8.9 has no Mod Menu and uses the Astral mods list instead).
 * The "Configure" button of Astral Client in Mod Menu opens the Astral settings (ClickGUI) with Mod Menu as parent.
 * Loaded only by Mod Menu through the "modmenu" entrypoint, so the API is a compile-only dependency.
 */
public class ModMenuIntegration implements ModMenuApi {
   @Override
   public ConfigScreenFactory<?> getModConfigScreenFactory() {
      return AstralMenuScreen::new;
   }
}
