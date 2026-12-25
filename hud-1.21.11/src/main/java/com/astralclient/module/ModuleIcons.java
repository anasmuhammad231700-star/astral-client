package com.astralclient.module;

import java.util.HashMap;
import java.util.Map;

public final class ModuleIcons {
   private static final Map<String, String> ICONS = new HashMap<>();

   private ModuleIcons() {
   }

   public static String of(Module m) {
      String s = ICONS.get(m.id);
      if (s != null) {
         return s;
      } else {
         return switch (m.category) {
            case HUD -> "▭";
            case PVP -> "⚔";
            case VISUAL -> "◈";
            case UTILITY -> "⚙";
            case PERFORMANCE -> "⚡";
         };
      }
   }

   static {
      String[][] t = new String[][]{
         {"watermark", "✦"},
         {"bwstats", "✫"},
         {"matchstats", "⚔"},
         {"fpsboost", "🚀"},
         {"vanillahud", "▤"},
         {"lightlevel", "💡"},
         {"biome", "⛰"},
         {"shieldstatus", "🛡"},
         {"arrowcounter", "➵"},
         {"totemcounter", "☥"},
         {"stats", "📊"},
         {"lowhealth", "♥"},
         {"notoasts", "🔕"},
         {"nopumpkin", "🎃"},
         {"novignette", "▢"},
         {"nofog", "☁"},
         {"clearwater", "💧"},
         {"wavycapes", "⚑"},
         {"motionblur", "≋"},
         {"fps", "⚡"},
         {"cps", "⦿"},
         {"keystrokes", "⊞"},
         {"coords", "⌖"},
         {"armor", "⛨"},
         {"potions", "⚗"},
         {"ping", "⇅"},
         {"server", "☁"},
         {"clock", "⌚"},
         {"memory", "▤"},
         {"speed", "➹"},
         {"playtime", "⌛"},
         {"daycounter", "☀"},
         {"saturation", "♨"},
         {"itemcounter", "➶"},
         {"pack", "❒"},
         {"compass", "✵"},
         {"scoreboard", "☰"},
         {"bossbar", "☠"},
         {"cooldowns", "⏲"},
         {"direction", "➤"},
         {"titles", "T"},
         {"potioncounter", "⚱"},
         {"stopwatch", "⏱"},
         {"itemtracker", "✚"},
         {"togglesprint", "»"},
         {"crosshair", "✛"},
         {"hitcolor", "❤"},
         {"nohurtcam", "◎"},
         {"lowfire", "☄"},
         {"lowshield", "⛉"},
         {"particles", "✧"},
         {"reach", "↔"},
         {"combo", "✪"},
         {"fullbright", "☼"},
         {"blockoutline", "▢"},
         {"timechanger", "☾"},
         {"weatherchanger", "☂"},
         {"nametag", "✎"},
         {"tnttimer", "✹"},
         {"oldanimations", "⚔"},
         {"itemphysics", "⬇"},
         {"items2d", "▣"},
         {"shinypots", "✨"},
         {"fov", "◔"},
         {"hitbox", "⬚"},
         {"chunkborders", "▩"},
         {"zoom", "⌕"},
         {"freelook", "◉"},
         {"chat", "✉"},
         {"autogg", "☺"},
         {"nickhider", "◐"},
         {"screenshot", "⎙"},
         {"waypoints", "⚑"},
         {"tabeditor", "☷"},
         {"scrolltooltips", "⇕"},
         {"autotext", "⌘"},
         {"snaplook", "↺"}
      };

      for (String[] e : t) {
         ICONS.put(e[0], e[1]);
      }
   }
}
