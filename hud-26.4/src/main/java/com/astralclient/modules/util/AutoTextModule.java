package com.astralclient.modules.util;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.KeySetting;
import com.astralclient.setting.StringSetting;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public class AutoTextModule extends Module {
   public static final int SLOTS = 4;
   public static final KeyMapping[] KEYS = new KeyMapping[4];
   private final StringSetting[] messages = new StringSetting[4];
   private final KeySetting[] keys = new KeySetting[4];
   private final long[] lastSent = new long[4];

   public AutoTextModule() {
      super("autotext", Category.UTILITY, false);

      for (int i = 0; i < 4; i++) {
         this.messages[i] = this.add(new StringSetting("message" + (i + 1), "", 256));
         this.keys[i] = this.add(new KeySetting("key" + (i + 1), KEYS[i]));
      }
   }

   @Override
   public void onTick(Minecraft mc) {
      for (int i = 0; i < 4; i++) {
         if (this.keys[i].consumePress() && mc.gui.screen() == null && mc.player != null && mc.getConnection() != null) {
            String msg = this.messages[i].get().trim();
            long now = System.currentTimeMillis();
            if (!msg.isEmpty() && now - this.lastSent[i] >= 1000L) {
               this.lastSent[i] = now;
               if (msg.startsWith("/")) {
                  mc.getConnection().sendCommand(msg.substring(1));
               } else {
                  mc.getConnection().sendChat(msg);
               }
            }
         }
      }
   }

   static {
      for (int i = 0; i < 4; i++) {
         KEYS[i] = new KeyMapping("key.astralclient.autotext" + (i + 1), Type.KEYBOARD, com.astralclient.util.Keys.UNBOUND, com.astralclient.util.Keys.CATEGORY);
      }
   }
}
