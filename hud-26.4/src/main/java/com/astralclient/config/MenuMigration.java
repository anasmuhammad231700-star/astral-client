package com.astralclient.config;

/**
 * v1.6.2 (mod 0.7.1): one-time repair of the Astral main menu for configs written by older mods.
 * Up to 0.7.0 the title screen fell back to the vanilla one when "Astral main menu" was off OR when "Vanilla panorama"
 * was picked as background, and the vanilla screen has no way back to the picker. From 0.7.1 the vanilla panorama is
 * one of the backgrounds of the Astral menu (the saved choice is kept) and a config saved before 0.7.1 gets the Astral
 * main menu switched on once. Turning it off again afterwards is respected (the config is then saved as 0.7.1+).
 * Pure Java (no Minecraft classes) so it is unit-tested on its own: tools/menu/MenuMigrationTest.java.
 */
public final class MenuMigration {
   public static final int[] FIXED_IN = {0, 7, 1};

   private MenuMigration() {
   }

   /** true when the config was saved by a mod older than 0.7.1 (missing or unreadable version = older). */
   public static boolean savedBeforeFix(String saved) {
      int[] v = parse(saved);
      if (v == null) {
         return true;
      }
      for (int i = 0; i < FIXED_IN.length; i++) {
         int a = i < v.length ? v[i] : 0;
         if (a != FIXED_IN[i]) {
            return a < FIXED_IN[i];
         }
      }
      return false;
   }

   /** The value customMainMenu must have after loading a config saved by version saved. */
   public static boolean mainMenuAfterLoad(String saved, boolean loaded) {
      return loaded || savedBeforeFix(saved);
   }

   /** "0.7.0-mc1.21.11" -> {0, 7, 0}; null when there is no leading x.y[.z] number. */
   static int[] parse(String s) {
      if (s == null) {
         return null;
      }
      String t = s.trim();
      int end = 0;
      while (end < t.length() && (Character.isDigit(t.charAt(end)) || t.charAt(end) == '.')) {
         end++;
      }
      String num = t.substring(0, end);
      if (num.isEmpty() || num.startsWith(".")) {
         return null;
      }
      String[] parts = num.split("\\.");
      int[] out = new int[parts.length];
      try {
         for (int i = 0; i < parts.length; i++) {
            out[i] = Integer.parseInt(parts[i]);
         }
      } catch (NumberFormatException e) {
         return null;
      }
      return out;
   }
}
