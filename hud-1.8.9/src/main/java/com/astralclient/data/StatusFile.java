package com.astralclient.data;

import com.astralclient.config.ClientSettings;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import net.minecraft.client.MinecraftClient;

/**
 * {@code <gameDir>/astral/status.json} for the launcher (Discord Rich Presence, friends):
 * {@code {"state":"menu|singleplayer|multiplayer","server":host|null,"showServer":bool,"mcVersion":..,"updatedAt":ms}}.
 * Written when the state / server / privacy choice changes and every 15 s (heartbeat). The server host is written
 * only in multiplayer and only while "Show server on Discord/friends" is on; LAN and Realms never publish an address.
 */
public final class StatusFile {
   private static final long HEARTBEAT_MS = 15_000L;
   private static String lastKey = "";
   private static long lastWrite;

   private StatusFile() {
   }

   public static void tick(MinecraftClient mc) {
      String state = GameInfo.state(mc);
      boolean show = ClientSettings.showServerStatus.get();
      String server = "multiplayer".equals(state) && show ? GameInfo.serverHost(mc) : null;
      String key = state + '|' + server + '|' + show;
      long now = System.currentTimeMillis();
      if (key.equals(lastKey) && now - lastWrite < HEARTBEAT_MS) {
         return;
      }
      lastKey = key;
      lastWrite = now;
      JsonObject o = new JsonObject();
      o.addProperty("schema", 1);
      o.addProperty("state", state);
      if (server != null) {
         o.addProperty("server", server);
      } else {
         o.add("server", JsonNull.INSTANCE);
      }
      o.addProperty("showServer", show);
      o.addProperty("mcVersion", GameInfo.mcVersion());
      o.addProperty("modVersion", com.astralclient.AstralClient.VERSION);
      o.addProperty("updatedAt", now);
      AstralFiles.writeAsync("status.json", o);
   }
}
