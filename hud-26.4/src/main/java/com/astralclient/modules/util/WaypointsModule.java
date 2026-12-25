package com.astralclient.modules.util;

import com.astralclient.config.Waypoint;
import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.NumberSetting;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

public class WaypointsModule extends Module {
   public static final List<Waypoint> WAYPOINTS = new ArrayList<>();
   public final BoolSetting showBeam = this.add(new BoolSetting("showBeam", true));
   public final BoolSetting showDistance = this.add(new BoolSetting("showDistance", true));
   public final NumberSetting maxDistance = this.add(new NumberSetting("maxDistance", 2000.0, 100.0, 10000.0, 100.0).suffix("m"));
   public final NumberSetting labelScale = this.add(new NumberSetting("labelScale", 1.0, 0.5, 2.5, 0.1).suffix("x"));

   public WaypointsModule() {
      super("waypoints", Category.UTILITY, true);
   }

   public static String worldKey(Minecraft mc) {
      ServerData s = mc.getCurrentServer();
      if (s != null) {
         return "server:" + s.ip.toLowerCase(Locale.ROOT);
      } else {
         return mc.getSingleplayerServer() != null ? "sp:" + mc.getSingleplayerServer().getWorldData().getLevelName() : "unknown";
      }
   }

   public static String dimension(Minecraft mc) {
      return mc.level == null ? "" : mc.level.dimension().identifier().toString();
   }

   public Waypoint addHere(Minecraft mc) {
      if (mc.player != null && mc.level != null) {
         Waypoint w = new Waypoint();
         w.name = "Waypoint " + (WAYPOINTS.size() + 1);
         w.x = mc.player.getBlockX();
         w.y = mc.player.getBlockY();
         w.z = mc.player.getBlockZ();
         w.world = worldKey(mc);
         w.dimension = dimension(mc);
         // fixed 9-colour cycle (presets 1..9): presets appended later must not change which colour a new waypoint gets
         w.color = ColorSetting.PRESETS[1 + WAYPOINTS.size() % 9];
         WAYPOINTS.add(w);
         return w;
      } else {
         return null;
      }
   }
}
