package com.astralclient.network;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * v1.6.2: the 32-char lowercase hex key of a player UUID (badge / cosmetics maps), cached. It is looked up for every
 * player nametag, tab-list row and cape every frame; building it each time (toString + replace + toLowerCase = three
 * Strings per call) was the main per-frame allocation of the Astral HUD in multiplayer. Bounded: cleared at 4096 ids.
 */
public final class UuidKey {
   private static final Map<UUID, String> CACHE = new ConcurrentHashMap<UUID, String>();
   private static final char[] HEX = "0123456789abcdef".toCharArray();

   private UuidKey() {
   }

   public static String of(UUID id) {
      if (id == null) {
         return "";
      }
      String k = CACHE.get(id);
      if (k == null) {
         k = build(id);
         if (CACHE.size() >= 4096) {
            CACHE.clear();
         }
         CACHE.put(id, k);
      }
      return k;
   }

   /** Same text as id.toString().replace("-", "").toLowerCase(). */
   static String build(UUID id) {
      char[] c = new char[32];
      long hi = id.getMostSignificantBits();
      long lo = id.getLeastSignificantBits();
      for (int i = 0; i < 16; i++) {
         c[15 - i] = HEX[(int)(hi >>> (i * 4)) & 15];
         c[31 - i] = HEX[(int)(lo >>> (i * 4)) & 15];
      }
      return new String(c);
   }
}
