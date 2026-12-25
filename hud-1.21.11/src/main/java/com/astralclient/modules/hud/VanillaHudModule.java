package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.NumberSetting;

/** Hide or rescale vanilla HUD parts (hotbar, XP, hearts, hunger, armor, air, item name). Applied in HudRenderer. */
public class VanillaHudModule extends Module {
   public final NumberSetting hotbarScale = this.add(new NumberSetting("hotbarScale", 1.0, 0.5, 1.5, 0.05));
   public final BoolSetting hideHotbar = this.add(new BoolSetting("hideHotbar", false));
   public final BoolSetting hideXpLevel = this.add(new BoolSetting("hideXpLevel", false));
   public final BoolSetting hideXpBar = this.add(new BoolSetting("hideXpBar", false));
   public final BoolSetting hideHealth = this.add(new BoolSetting("hideHealth", false));
   public final BoolSetting hideFood = this.add(new BoolSetting("hideFood", false));
   public final BoolSetting hideArmor = this.add(new BoolSetting("hideArmor", false));
   public final BoolSetting hideAir = this.add(new BoolSetting("hideAir", false));
   public final BoolSetting hideItemName = this.add(new BoolSetting("hideItemName", false));

   public VanillaHudModule() {
      super("vanillahud", Category.HUD, false);
   }
}
