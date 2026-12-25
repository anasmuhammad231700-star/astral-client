package com.astralclient.module;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public final class ModuleTags {
   private static final Set<String> NEW = set(
      "bossbar",
      "cooldowns",
      "direction",
      "titles",
      "potioncounter",
      "stopwatch",
      "itemtracker",
      "oldanimations",
      "itemphysics",
      "items2d",
      "shinypots",
      "fov",
      "hitbox",
      "chunkborders",
      "tabeditor",
      "scrolltooltips",
      "autotext",
      "snaplook",
      "autotip",
      "menublur",
      "performance",
      "motionblur", "wavycapes", "clearwater", "nofog", "novignette", "nopumpkin", "notoasts", "stats", "lowhealth", "totemcounter", "arrowcounter", "shieldstatus", "biome", "lightlevel", "vanillahud", "fpsboost", "matchstats", "bwstats"
   );
   private static final Set<String> SERVER = set(
      "ping", "server", "scoreboard", "bossbar", "titles", "tabeditor", "autogg", "autotext", "autotip", "nickhider", "chat", "bwstats"
   );
   private static final Set<String> FPS = set(
      "fps", "memory", "fullbright", "particles", "lowfire", "items2d", "shinypots", "timechanger", "weatherchanger", "performance", "menublur", "fpsboost", "nofog", "clearwater", "novignette", "notoasts", "motionblur"
   );
   private static final Set<String> MECHANIC = set(
      "togglesprint",
      "zoom",
      "freelook",
      "snaplook",
      "crosshair",
      "hitcolor",
      "nohurtcam",
      "reach",
      "combo",
      "cooldowns",
      "oldanimations",
      "hitbox",
      "chunkborders",
      "waypoints",
      "screenshot",
      "scrolltooltips",
      "itemphysics",
      "nametag",
      "tnttimer",
      "lowshield",
      "fov",
      "blockoutline",
      "keystrokes",
      "cps"
   );

   private ModuleTags() {
   }

   private static Set<String> set(String... s) {
      return new HashSet<>(Arrays.asList(s));
   }

   public static boolean isNew(Module m) {
      return NEW.contains(m.id);
   }

   public static boolean matches(Module m, ModuleTags.Filter f) {
      switch (f) {
         case ALL:
            return true;
         case NEW:
            return NEW.contains(m.id);
         case HUD:
            return m instanceof HudModule || m.category == Category.HUD;
         case SERVER:
            return SERVER.contains(m.id) || "hypixel".equals(m.category.id);
         case MECHANIC:
            return MECHANIC.contains(m.id) || (m.category == Category.PVP || m.category == Category.UTILITY) && m.category != Category.PERFORMANCE && !SERVER.contains(m.id) && !FPS.contains(m.id);
         case FPS:
            return FPS.contains(m.id) || m.category == Category.PERFORMANCE || m.category == Category.VISUAL && !MECHANIC.contains(m.id);
         default:
            return true;
      }
   }

   public static enum Filter {
      ALL("all"),
      NEW("new"),
      HUD("hud"),
      SERVER("server"),
      MECHANIC("mechanic"),
      FPS("fps");

      public final String id;

      private Filter(String id) {
         this.id = id;
      }

      public String nameKey() {
         return "astralclient.filter." + this.id;
      }
   }
}
