package com.astralclient.module;

public enum Category {
   HUD("hud"),
   PVP("pvp"),
   VISUAL("visual"),
   UTILITY("utility"),
   PERFORMANCE("performance");

   public final String id;

   private Category(String id) {
      this.id = id;
   }

   public String nameKey() {
      return "astralclient.category." + this.id;
   }
}
