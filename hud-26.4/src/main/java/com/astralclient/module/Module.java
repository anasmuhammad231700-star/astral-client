package com.astralclient.module;

import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.Setting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

public abstract class Module {
   public final String id;
   public final Category category;
   public final BoolSetting enabled;
   public final List<Setting> settings = new ArrayList<>();

   protected Module(String id, Category category, boolean enabledByDefault) {
      this.id = id;
      this.category = category;
      this.enabled = new BoolSetting("enabled", enabledByDefault);
      this.enabled.onChange = () -> {
         if (this.hypixelBlocked) {
            return;
         }
         if (this.enabled.get()) {
            this.onEnable();
         } else {
            this.onDisable();
         }
      };
   }

   protected <S extends Setting> S add(S s) {
      this.settings.add(s);
      return s;
   }

   /** Set by Hypixel safe while connected to Hypixel: the module is off without touching its saved switch. */
   public boolean hypixelBlocked;

   public final boolean isEnabled() {
      return this.enabled.get() && !this.hypixelBlocked;
   }

   public void toggle() {
      if (this.hypixelBlocked) {
         com.astralclient.hypixel.HypixelSafe.explainBlocked(this);
         return;
      }
      this.enabled.toggle();
   }

   public void onEnable() {
   }

   public void onDisable() {
   }

   public void onTick(Minecraft mc) {
   }

   public boolean tickAlways() {
      return false;
   }

   public String nameKey() {
      return "astralclient.module." + this.id;
   }

   public String descKey() {
      return "astralclient.module." + this.id + ".desc";
   }

   public String name() {
      return I18n.get(this.nameKey(), new Object[0]);
   }

   public String icon() {
      return ModuleIcons.of(this);
   }

   /** Optional per-module toggle key (added by Modules for modules without key settings of their own). */
   public com.astralclient.setting.KeySetting toggleKey;

   public final void addToggleKey() {
      if (this.toggleKey != null) {
         return;
      }

      for (Setting s : this.settings) {
         if (s instanceof com.astralclient.setting.KeySetting) {
            return;
         }
      }

      // not registered with the vanilla options (keeps Controls clean); polled in AstralClient.tick
      this.toggleKey = new com.astralclient.setting.KeySetting("toggleKey", new net.minecraft.client.KeyMapping(
         "key.astralclient.toggle." + this.id, com.mojang.blaze3d.platform.InputConstants.Type.KEYBOARD, com.astralclient.util.Keys.UNBOUND, com.astralclient.util.Keys.CATEGORY));
      this.settings.add(this.toggleKey);
   }

   public void resetSettings() {
      for (Setting s : this.settings) {
         s.reset();
      }
   }
}
