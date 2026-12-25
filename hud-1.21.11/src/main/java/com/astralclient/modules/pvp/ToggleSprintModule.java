package com.astralclient.modules.pvp;

import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import com.astralclient.render.HudRenderer;
import com.astralclient.setting.BoolSetting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

public class ToggleSprintModule extends TextHudModule {
   public final BoolSetting toggleSprint = this.add(new BoolSetting("toggleSprint", true));
   public final BoolSetting toggleSneak = this.add(new BoolSetting("toggleSneak", false));
   private final BoolSetting showText = this.add(new BoolSetting("showText", true));
   public static boolean sprintOn;
   public static boolean sneakOn;
   public static KeyMapping sprintKey;
   public static KeyMapping sneakKey;
   private String sprintToggled;
   private String sneakToggled;
   private String sprintHeld;
   private String sneakHeld;

   public ToggleSprintModule() {
      super("togglesprint", Category.PVP, false, 0, 2, 0, 0);
      this.updateInterval = 100;
   }

   @Override
   public void onTick(Minecraft mc) {
      sprintKey = mc.options.keySprint;
      sneakKey = mc.options.keyShift;
      if (this.toggleSprint.get()) {
         while (sprintKey.consumeClick()) {
            sprintOn = !sprintOn;
         }
      } else {
         sprintOn = false;
      }

      if (this.toggleSneak.get()) {
         while (sneakKey.consumeClick()) {
            sneakOn = !sneakOn;
         }
      } else {
         sneakOn = false;
      }

      if (mc.player == null) {
         sprintOn = false;
         sneakOn = false;
      }
   }

   @Override
   public void onDisable() {
      sprintOn = false;
      sneakOn = false;
   }

   public static boolean forced(Object key) {
      return sprintOn && key == sprintKey || sneakOn && key == sneakKey;
   }

   @Override
   protected String compute(Minecraft mc) {
      if (this.sprintToggled == null || HudRenderer.editing) {
         this.sprintToggled = I18n.get("astralclient.hud.sprintToggled", new Object[0]);
         this.sneakToggled = I18n.get("astralclient.hud.sneakToggled", new Object[0]);
         this.sprintHeld = I18n.get("astralclient.hud.sprintHeld", new Object[0]);
         this.sneakHeld = I18n.get("astralclient.hud.sneakHeld", new Object[0]);
      }

      if (HudRenderer.editing) {
         return this.sprintToggled;
      } else if (!this.showText.get() || mc.player == null) {
         return "";
      } else if (sneakOn) {
         return this.sneakToggled;
      } else if (mc.player.isShiftKeyDown()) {
         return this.sneakHeld;
      } else if (sprintOn) {
         return this.sprintToggled;
      } else {
         return mc.player.isSprinting() ? this.sprintHeld : "";
      }
   }

   @Override
   public boolean shouldRender(Minecraft mc) {
      return !this.text.isEmpty();
   }
}
