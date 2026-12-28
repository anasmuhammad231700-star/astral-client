package com.astralclient.gui;

/** 1.8.9 stand-in for net.minecraft.client.resources.language.I18n (1.21.11 name and signature). */
public final class I18n {
   private I18n() {
   }

   public static String get(String key, Object... args) {
      return net.minecraft.client.resource.language.I18n.translate(key, args);
   }
}
