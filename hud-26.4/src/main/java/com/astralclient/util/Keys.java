package com.astralclient.util;

import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class Keys {
   public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("astralclient", "main"));

   /**
    * Unbound key value. 26.x uses SDL scancodes, where "unknown" is 0 (InputConstants.UNKNOWN), not GLFW's -1: a key
    * mapping created with -1 makes vanilla KeyMapping.setAll() call InputConstants.isKeyDown(-1) when the mouse is grabbed
    * (entering a world / closing a screen with the window focused) and crash with IndexOutOfBoundsException.
    */
   public static final int UNBOUND = 0;

   private Keys() {
   }

   /** Rebinds every keyboard mapping saved with a negative value (options.txt "key.keyboard.-1", older Astral builds) to unknown. */
   public static void sanitizeUnbound(net.minecraft.client.Options options) {
      if (options == null) {
         return;
      }
      boolean changed = false;
      for (KeyMapping km : options.keyMappings) {
         com.mojang.blaze3d.platform.InputConstants.Key k = net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.getBoundKeyOf(km);
         if (k != null && k.getType() == com.mojang.blaze3d.platform.InputConstants.Type.KEYBOARD && k.getValue() < 0) {
            km.setKey(com.mojang.blaze3d.platform.InputConstants.UNKNOWN);
            changed = true;
         }
      }
      if (changed) {
         KeyMapping.resetMapping();
         options.save();
      }
   }

   /** 26.x uses SDL3 scancodes: translate to the classic GLFW codes the screens were written against. */
   public static int toLegacy(int sdl) {
      if (sdl >= 4 && sdl <= 29) return 65 + (sdl - 4);          // A-Z
      if (sdl >= 30 && sdl <= 38) return 49 + (sdl - 30);        // 1-9
      if (sdl == 39) return 48;                                  // 0
      if (sdl >= 58 && sdl <= 69) return 290 + (sdl - 58);       // F1-F12
      switch (sdl) {
         case 40: return 257;  // enter
         case 41: return 256;  // escape
         case 42: return 259;  // backspace
         case 43: return 258;  // tab
         case 44: return 32;   // space
         case 73: return 260;  // insert
         case 74: return 268;  // home
         case 75: return 266;  // page up
         case 76: return 261;  // delete
         case 77: return 269;  // end
         case 78: return 267;  // page down
         case 79: return 262;  // right
         case 80: return 263;  // left
         case 81: return 264;  // down
         case 82: return 265;  // up
         case 88: return 335;  // keypad enter
         case 224: return 341; // left ctrl
         case 225: return 340; // left shift
         case 226: return 342; // left alt
         case 228: return 345; // right ctrl
         case 229: return 344; // right shift
         case 230: return 346; // right alt
         default: return sdl + 1000; // unknown: never collides with a legacy code
      }
   }

   /** SDL mouse buttons (1 left, 2 middle, 3 right) to GLFW (0 left, 1 right, 2 middle). */
   public static int mouseToLegacy(int sdl) {
      switch (sdl) {
         case 1: return 0;
         case 3: return 1;
         case 2: return 2;
         default: return sdl - 1;
      }
   }

   public static int mouseFromLegacy(int legacy) {
      switch (legacy) {
         case 0: return 1;
         case 1: return 3;
         case 2: return 2;
         default: return legacy + 1;
      }
   }
}
