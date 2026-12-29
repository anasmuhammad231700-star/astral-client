package com.astralclient.data;

import com.astralclient.AstralClient;
import com.astralclient.config.ClientSettings;
import com.astralclient.module.Module;
import com.astralclient.module.Modules;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.Date;
import net.minecraft.client.MinecraftClient;

/**
 * {@code <gameDir>/astral/session.json}: crash context for the launcher's crash report. Written at startup and again
 * (at most once a second) whenever the set of enabled modules or the Hypixel-safe state changes, so a crash report
 * always carries what was really on. No account names, tokens or server addresses.
 */
public final class SessionFile {
   private static final long STARTED = System.currentTimeMillis();
   private static String lastSig;
   private static int ticks;

   private SessionFile() {
   }

   public static void writeStartup() {
      lastSig = signature();
      write(null);
   }

   public static void tick(MinecraftClient mc) {
      if (++ticks % 20 != 0) {
         return;
      }
      String sig = signature();
      if (!sig.equals(lastSig)) {
         lastSig = sig;
         write(mc);
      }
   }

   private static String signature() {
      StringBuilder b = new StringBuilder(256);
      for (Module m : Modules.ALL) {
         if (m.isEnabled()) {
            b.append(m.id).append(',');
         }
      }
      b.append('|').append(com.astralclient.hypixel.HypixelSafe.activeCount());
      return b.toString();
   }

   private static void write(MinecraftClient mc) {
      JsonObject o = new JsonObject();
      o.addProperty("schema", 1);
      o.addProperty("mcVersion", GameInfo.mcVersion());
      o.addProperty("modVersion", AstralClient.VERSION);
      o.addProperty("loader", GameInfo.loader());
      o.addProperty("loaderVersion", GameInfo.loaderVersion());
      o.addProperty("java", System.getProperty("java.version", ""));
      o.addProperty("os", System.getProperty("os.name", "") + " " + System.getProperty("os.arch", ""));
      if (mc != null) {
         o.addProperty("language", GameInfo.language(mc));
      }
      o.addProperty("moduleCount", GameInfo.moduleCount());
      JsonArray en = new JsonArray();
      for (Module m : Modules.ALL) {
         if (m.isEnabled()) {
            en.add(new JsonPrimitive(m.id));
         }
      }
      o.add("enabledModules", en);
      JsonArray hs = new JsonArray();
      for (String id : com.astralclient.hypixel.HypixelSafe.disabledIds()) {
         hs.add(new JsonPrimitive(id));
      }
      o.add("hypixelSafeDisabled", hs);
      o.addProperty("hypixelSafe", ClientSettings.hypixelSafe.get());
      o.add("mods", GameInfo.otherMods());
      o.addProperty("startedAt", com.astralclient.bench.Benchmark.iso(new Date(STARTED)));
      o.addProperty("updatedAt", com.astralclient.bench.Benchmark.iso(new Date()));
      AstralFiles.writeAsync("session.json", o);
   }
}
