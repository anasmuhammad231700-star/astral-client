package com.astralclient.network;

import com.astralclient.AstralClient;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Bedwars star + FKDR from the public Hypixel API (user's own key). Everything network-side runs on
 * one daemon thread: at most one request per second, 10 minute cache (also for failures), silent on
 * errors, paused on an invalid key until the key changes and on HTTP 429 until the limit resets.
 * The render thread only reads {@link #get(UUID)} (a map lookup, no allocation).
 */
public final class HypixelStats {
   public static final long CACHE_MS = 600000L;
   private static final long FAIL_RETRY_MS = 120000L;
   private static final long MIN_GAP_MS = 1000L;
   private static final int MAX_QUEUE = 200;
   private static final int MAX_CACHE = 3000;
   private static final ConcurrentHashMap<UUID, Entry> CACHE = new ConcurrentHashMap<>();
   private static final LinkedBlockingDeque<UUID> QUEUE = new LinkedBlockingDeque<>(MAX_QUEUE);
   private static volatile Supplier<String> keySource = () -> "";
   private static volatile String badKey = null;
   private static volatile long pausedUntil;
   private static Thread worker;
   private static HttpClient client;

   private HypixelStats() {
   }

   /** Fetched stats. {@code found} is false for unknown / nicked players and failed lookups. */
   public static final class Entry {
      public volatile long at;
      public volatile boolean pending = true;
      public volatile boolean found;
      public volatile int star;
      public volatile double fkdr;
      /** display cache owned by the render thread */
      public Object display;
      public long displayStamp = -1L;
   }

   public static void setKeySource(Supplier<String> s) {
      keySource = s;
   }

   private static String key() {
      String k = keySource.get();
      return k == null ? "" : k.trim();
   }

   /** True when a syntactically valid key is set and has not been rejected by Hypixel. */
   public static boolean usable() {
      String k = key();
      return isKeyShape(k) && !k.equals(badKey);
   }

   public static boolean keyRejected() {
      String k = key();
      return !k.isEmpty() && k.equals(badKey);
   }

   private static String shapeChecked = "";
   private static boolean shapeOk;

   /** Hypixel keys are dashed UUIDs. Memoised: called from the render thread. */
   private static boolean isKeyShape(String k) {
      if (k.length() != 36) {
         return false;
      }

      String last = shapeChecked;
      if (k.equals(last)) {
         return shapeOk;
      }

      boolean ok = true;
      for (int i = 0; i < 36 && ok; i++) {
         char c = k.charAt(i);
         ok = i == 8 || i == 13 || i == 18 || i == 23 ? c == '-' : Character.digit(c, 16) >= 0;
      }

      shapeOk = ok;
      shapeChecked = k;
      return ok;
   }

   /** Cached stats or null. Queues a (rate limited) lookup when missing or stale. Never blocks. */
   public static Entry get(UUID id) {
      if (id == null || id.version() != 4) {
         return null; // NPCs / fake tab entries on Hypixel use non-v4 UUIDs
      }

      Entry e = CACHE.get(id);
      long now = System.currentTimeMillis();
      if (e == null || !e.pending && now - e.at > CACHE_MS) {
         if (!usable()) {
            return e;
         }

         if (CACHE.size() > MAX_CACHE) {
            CACHE.clear();
         }

         if (e == null) {
            e = new Entry();
            CACHE.put(id, e);
         }

         e.pending = true;
         if (!QUEUE.offerFirst(id)) {
            e.pending = false;
            e.at = now - CACHE_MS + FAIL_RETRY_MS / 4; // queue full: try again a bit later
         }

         ensureWorker();
      }

      return e;
   }

   public static void clearQueue() {
      UUID id;
      while ((id = QUEUE.poll()) != null) {
         Entry e = CACHE.get(id);
         if (e != null && e.pending) {
            e.pending = false;
            if (e.at == 0L) {
               CACHE.remove(id);
            }
         }
      }
   }

   public static void clearAll() {
      clearQueue();
      CACHE.clear();
   }

   private static synchronized void ensureWorker() {
      if (worker != null && worker.isAlive()) {
         return;
      }

      worker = new Thread(HypixelStats::run, "Astral-HypixelStats");
      worker.setDaemon(true);
      worker.setPriority(Thread.MIN_PRIORITY);
      worker.start();
   }

   private static void run() {
      long last = 0L;
      while (true) {
         UUID id;
         try {
            id = QUEUE.poll(60L, TimeUnit.SECONDS);
         } catch (InterruptedException e) {
            return;
         }

         if (id == null) {
            continue;
         }

         Entry e = CACHE.get(id);
         if (e == null) {
            continue;
         }

         try {
            long wait = Math.max(pausedUntil - System.currentTimeMillis(), MIN_GAP_MS - (System.currentTimeMillis() - last));
            if (wait > 0L) {
               Thread.sleep(Math.min(wait, 120000L));
            }

            String k = key();
            if (!isKeyShape(k) || k.equals(badKey)) {
               e.pending = false;
               if (e.at == 0L) {
                  CACHE.remove(id);
               }
               continue;
            }

            last = System.currentTimeMillis();
            fetch(id, e, k);
         } catch (InterruptedException ie) {
            return;
         } catch (Throwable t) {
            e.found = false;
            e.at = System.currentTimeMillis() - CACHE_MS + FAIL_RETRY_MS;
            e.pending = false;
         }
      }
   }

   private static synchronized HttpClient client() {
      if (client == null) {
         client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
      }
      return client;
   }

   private static void fetch(UUID id, Entry e, String key) throws Exception {
      HttpRequest req = HttpRequest.newBuilder(URI.create("https://api.hypixel.net/v2/player?uuid=" + id.toString().replace("-", "")))
         .timeout(Duration.ofSeconds(8))
         .header("API-Key", key)
         .header("User-Agent", "AstralClient/" + AstralClient.VERSION)
         .GET()
         .build();
      HttpResponse<String> r = client().send(req, HttpResponse.BodyHandlers.ofString());
      int code = r.statusCode();
      long now = System.currentTimeMillis();
      if (code == 403) {
         badKey = key; // invalid key: stop until the user changes it
         e.pending = false;
         e.at = now - CACHE_MS + FAIL_RETRY_MS;
         clearQueue();
         return;
      }

      if (code == 429) {
         long reset = 60L;
         Optional<String> h = r.headers().firstValue("RateLimit-Reset");
         if (h.isPresent()) {
            try {
               reset = Math.max(5L, Math.min(300L, Long.parseLong(h.get().trim())));
            } catch (NumberFormatException ignored) {
            }
         }

         pausedUntil = now + reset * 1000L;
         e.pending = false;
         e.at = now - CACHE_MS + reset * 1000L;
         return;
      }

      if (code != 200 || r.body() == null || r.body().length() > 4_000_000) {
         e.found = false;
         e.at = now - CACHE_MS + FAIL_RETRY_MS;
         e.pending = false;
         return;
      }

      JsonElement root = JsonParser.parseString(r.body());
      JsonObject player = obj(root, "player");
      if (player == null) {
         e.found = false; // never joined / nicked
         e.at = now;
         e.pending = false;
         return;
      }

      JsonObject ach = obj(player, "achievements");
      JsonObject bw = obj(obj(player, "stats"), "Bedwars");
      int star = (int)num(ach, "bedwars_level");
      double fk = num(bw, "final_kills_bedwars");
      double fd = num(bw, "final_deaths_bedwars");
      e.star = Math.max(0, star);
      e.fkdr = fd <= 0.0 ? fk : fk / fd;
      e.found = true;
      e.at = now;
      e.pending = false;
   }

   private static JsonObject obj(JsonElement e, String k) {
      if (e == null || !e.isJsonObject()) {
         return null;
      }

      JsonElement v = e.getAsJsonObject().get(k);
      return v != null && v.isJsonObject() ? v.getAsJsonObject() : null;
   }

   private static double num(JsonObject o, String k) {
      if (o == null) {
         return 0.0;
      }

      JsonElement v = o.get(k);
      try {
         return v != null && v.isJsonPrimitive() && v.getAsJsonPrimitive().isNumber() ? v.getAsDouble() : 0.0;
      } catch (Exception ex) {
         return 0.0;
      }
   }
}
