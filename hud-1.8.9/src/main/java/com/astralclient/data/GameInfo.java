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
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.GameOptions;

/** Version-specific game facts shared by status.json, session.json and the benchmark (1.8.9). */
public final class GameInfo {
   /** Mod ids of known client performance mods (ids from the jars listed in perf-mods.json, plus common ones). */
   public static final Set<String> PERF_MOD_IDS = new HashSet<String>(Arrays.asList(
      "sodium", "lithium", "ferritecore", "immediatelyfast", "entityculling", "moreculling", "dynamic_fps", "badoptimizations",
      "krypton", "modernfix", "c2me", "starlight", "sodium-extra", "lazydfu", "enhancedblockentities", "cullleaves",
      "memoryleakfix", "noisium", "vmp", "phosphor", "phosphor-legacy", "windows-priority-boost", "fpsplus", "exordium",
      "fastquit", "smoothboot", "clumps", "betterfpsdist"
   ));

   private GameInfo() {
   }

   public static String mcVersion() {
      return "1.8.9";
   }

   public static String loader() {
      return "legacy-fabric";
   }

   /** "menu" (no world), "singleplayer" (integrated server, also when opened to LAN) or "multiplayer". */
   public static String state(MinecraftClient mc) {
      if (mc.world == null) {
         return "menu";
      }
      return mc.isIntegratedServerRunning() ? "singleplayer" : "multiplayer";
   }

   /** Host name of the current multiplayer server (lower case, no port); null for LAN or unknown. */
   public static String serverHost(MinecraftClient mc) {
      if (mc.world == null || mc.isIntegratedServerRunning()) {
         return null;
      }
      ServerInfo sd = mc.getCurrentServerEntry();
      if (sd == null || sd.isLocal()) {
         return null;
      }
      return hostOf(sd.address);
   }

   public static String hostOf(String address) {
      if (address == null) {
         return null;
      }
      String h = address.trim().toLowerCase(Locale.ROOT);
      if (h.startsWith("[")) {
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

   public static String language(MinecraftClient mc) {
      return mc.options != null ? mc.options.language : "";
   }

   /** Video settings that change FPS, flat (string / number / boolean) for the launcher. */
   public static JsonObject settingsSummary(MinecraftClient mc) {
      JsonObject s = new JsonObject();
      GameOptions o = mc.options;
      s.addProperty("renderDistance", o.viewDistance);
      s.addProperty("graphics", o.fancyGraphics ? "fancy" : "fast");
      s.addProperty("maxFps", o.maxFramerate >= 260 ? "unlimited" : String.valueOf(o.maxFramerate));
      s.addProperty("vsync", o.vsync);
      s.addProperty("fullscreen", o.fullscreen);
      s.addProperty("guiScale", o.guiScale);
      s.addProperty("particles", o.particle == 0 ? "all" : (o.particle == 1 ? "decreased" : "minimal"));
      s.addProperty("clouds", o.cloudMode == 0 ? "off" : (o.cloudMode == 1 ? "fast" : "fancy"));
      s.addProperty("entityShadows", o.entityShadows);
      s.addProperty("resolution", mc.width + "x" + mc.height);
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
      for (ModContainer c : FabricLoader.getInstance().getAllMods()) {
         if (c.getMetadata().getId().equals("fabricloader")) {
            return c.getMetadata().getVersion().getFriendlyString();
         }
      }
      return "";
   }

   /** Opens a folder in the system file manager. */
   public static void openFolder(java.nio.file.Path dir) {
      try {
         java.nio.file.Files.createDirectories(dir);
         org.lwjgl.Sys.openURL(dir.toUri().toString());
      } catch (Throwable ignored) {
      }
   }

   public static int moduleCount() {
      return Modules.ALL.size();
   }
}
