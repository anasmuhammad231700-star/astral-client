package com.astralclient.data;

import com.astralclient.module.Modules;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.multiplayer.ServerData;

/** Version-specific game facts shared by status.json, session.json and the benchmark (1.21.11). */
public final class GameInfo {
   /** Mod ids of known client performance mods (ids from the jars listed in perf-mods.json, plus common ones). */
   public static final Set<String> PERF_MOD_IDS = new HashSet<>(Arrays.asList(
      "sodium", "lithium", "ferritecore", "immediatelyfast", "entityculling", "moreculling", "dynamic_fps", "badoptimizations",
      "krypton", "modernfix", "c2me", "starlight", "sodium-extra", "lazydfu", "enhancedblockentities", "cullleaves",
      "memoryleakfix", "noisium", "vmp", "phosphor", "phosphor-legacy", "windows-priority-boost", "fpsplus", "exordium",
      "fastquit", "smoothboot", "clumps", "betterfpsdist"
   ));

   private GameInfo() {
   }

   public static String mcVersion() {
      return SharedConstants.getCurrentVersion().name();
   }

   public static String loader() {
      return "fabric";
   }

   /** "menu" (no world), "singleplayer" (integrated server, also when opened to LAN) or "multiplayer". */
   public static String state(Minecraft mc) {
      if (mc.level == null) {
         return "menu";
      }
      return mc.hasSingleplayerServer() ? "singleplayer" : "multiplayer";
   }

   /** Host name of the current multiplayer server (lower case, no port); null for LAN, Realms or unknown. */
   public static String serverHost(Minecraft mc) {
      if (mc.level == null || mc.hasSingleplayerServer()) {
         return null;
      }
      ServerData sd = mc.getCurrentServer();
      if (sd == null || sd.isLan()) {
         return null;
      }
      return hostOf(sd.ip);
   }

   public static String hostOf(String address) {
      if (address == null) {
         return null;
      }
      String h = address.trim().toLowerCase(Locale.ROOT);
      if (h.startsWith("[")) {
         // [ipv6]:port: never published (an IP, not a host name)
         return null;
      }
      int colon = h.indexOf(':');
      if (colon >= 0) {
         h = h.substring(0, colon);
      }
      while (h.endsWith(".")) {
         h = h.substring(0, h.length() - 1);
      }
      return h.matches("[a-z0-9.\\-]{1,80}") ? h : null;
   }

   public static String language(Minecraft mc) {
      return mc.options != null ? mc.options.languageCode : "";
   }

   /** Video settings that change FPS, flat (string / number / boolean) for the launcher. */
   public static JsonObject settingsSummary(Minecraft mc) {
      JsonObject s = new JsonObject();
      Options o = mc.options;
      s.addProperty("renderDistance", o.renderDistance().get());
      s.addProperty("simulationDistance", o.simulationDistance().get());
      s.addProperty("graphics", o.graphicsPreset().get().name().toLowerCase(Locale.ROOT));
      int fps = o.framerateLimit().get();
      s.addProperty("maxFps", fps >= 260 ? "unlimited" : String.valueOf(fps));
      s.addProperty("vsync", o.enableVsync().get());
      s.addProperty("fullscreen", o.fullscreen().get());
      s.addProperty("guiScale", o.guiScale().get());
      s.addProperty("particles", o.particles().get().name().toLowerCase(Locale.ROOT));
      s.addProperty("clouds", o.cloudStatus().get().name().toLowerCase(Locale.ROOT));
      s.addProperty("biomeBlend", o.biomeBlendRadius().get());
      s.addProperty("entityShadows", o.entityShadows().get());
      s.addProperty("resolution", mc.getWindow().getWidth() + "x" + mc.getWindow().getHeight());
      s.addProperty("astralFpsBoost", Modules.FPS_BOOST.isEnabled());
      s.addProperty("maxMemoryMb", Runtime.getRuntime().maxMemory() / (1024L * 1024L));
      return s;
   }

   /** Installed performance mods: [{id, name, version}]. */
   public static JsonArray perfMods() {
      JsonArray a = new JsonArray();
      for (ModContainer c : FabricLoader.getInstance().getAllMods()) {
         String id = c.getMetadata().getId();
         if (PERF_MOD_IDS.contains(id)) {
            JsonObject m = new JsonObject();
            m.addProperty("id", id);
            m.addProperty("name", c.getMetadata().getName());
            m.addProperty("version", c.getMetadata().getVersion().getFriendlyString());
            a.add(m);
         }
      }
      return a;
   }

   /** Top-level mods other than Minecraft, Java, the loader and Fabric API modules: [{id, version}]. */
   public static JsonArray otherMods() {
      JsonArray a = new JsonArray();
      for (ModContainer c : FabricLoader.getInstance().getAllMods()) {
         String id = c.getMetadata().getId();
         if (c.getContainingMod().isPresent() || id.equals("java") || id.equals("minecraft") || id.equals("fabricloader")
            || id.startsWith("fabric-") && !id.equals("fabric-api") || id.startsWith("legacy-fabric-") && !id.equals("legacy-fabric-api")
            || id.equals("mixinextras") || id.equals("astralclient")) {
            continue;
         }
         JsonObject m = new JsonObject();
         m.addProperty("id", id);
         m.addProperty("version", c.getMetadata().getVersion().getFriendlyString());
         a.add(m);
      }
      return a;
   }

   public static String loaderVersion() {
      return FabricLoader.getInstance().getModContainer("fabricloader")
         .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");
   }

   /** Opens a folder in the system file manager. */
   public static void openFolder(java.nio.file.Path dir) {
      try {
         java.nio.file.Files.createDirectories(dir);
      } catch (java.io.IOException ignored) {
      }
      net.minecraft.util.Util.getPlatform().openFile(dir.toFile());
   }

   public static int moduleCount() {
      return Modules.ALL.size();
   }
}
