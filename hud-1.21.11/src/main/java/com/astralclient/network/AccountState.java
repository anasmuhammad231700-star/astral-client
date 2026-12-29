package com.astralclient.network;

/**
 * v1.6: is the game running with a verified Microsoft (premium) session?
 * LOCAL features (menu, modules, HUD, FPS Boost, benchmark) never look at this: they work with any session type
 * and when the Astral Worker is unreachable. Only ONLINE features (cosmetics upload / sync of your own cosmetics)
 * use it, so an offline profile never sends a fake token to Mojang or to the Worker.
 * A real Minecraft access token is a JWT ("eyJ..." with two dots); an offline session has a random/placeholder token.
 * The launcher also passes -Dastral.account=offline for offline profiles.
 */
public final class AccountState {
   private AccountState() {
   }

   public static boolean verified(String accessToken) {
      if ("offline".equalsIgnoreCase(System.getProperty("astral.account", ""))) {
         return false;
      }
      if (accessToken == null || accessToken.length() < 60 || !accessToken.startsWith("eyJ")) {
         return false;
      }
      int dots = 0;
      for (int i = 0; i < accessToken.length(); i++) {
         if (accessToken.charAt(i) == '.') {
            dots++;
         }
      }
      return dots == 2;
   }
}
