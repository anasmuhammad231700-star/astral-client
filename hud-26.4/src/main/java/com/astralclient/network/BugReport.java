package com.astralclient.network;

import com.astralclient.AstralClient;
import com.astralclient.module.Module;
import com.astralclient.module.Modules;
import com.google.gson.JsonObject;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.IntConsumer;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;

/** Sends a bug report to the Astral worker: POST {text, mc, name, mods} as JSON, off the render thread. */
public final class BugReport {
   public static final String URL = "https://astral-cosmetics.anasmuhammad231700.workers.dev/v1/bug";
   public static final int MAX_CHARS = 600;
   public static final int MIN_CHARS = 3;
   private static final AtomicBoolean SENDING = new AtomicBoolean();
   private static volatile long lastSent;
   private static HttpClient client;

   private BugReport() {
   }

   public static boolean sending() {
      return SENDING.get();
   }

   /** Seconds the user still has to wait before another report (simple anti-spam), 0 if none. */
   public static int cooldownSeconds() {
      long left = 20000L - (System.currentTimeMillis() - lastSent);
      return left <= 0L ? 0 : (int)((left + 999L) / 1000L);
   }

   /**
    * Starts the upload. {@code done} receives the HTTP status (0 = network error) on a background
    * thread. Returns false when the text is invalid or a report is already in flight.
    */
   public static boolean send(String rawText, IntConsumer done) {
      String text = sanitize(rawText);
      if (text.length() < MIN_CHARS || cooldownSeconds() > 0 || !SENDING.compareAndSet(false, true)) {
         return false;
      }

      final String json = buildJson(text);
      Thread t = new Thread(() -> {
         int code = 0;
         try {
            code = post(json);
         } catch (Throwable e) {
            AstralClient.LOGGER.debug("Astral bug report failed", e);
         } finally {
            if (code >= 200 && code < 300) {
               lastSent = System.currentTimeMillis();
            }
            SENDING.set(false);
         }

         if (done != null) {
            try {
               done.accept(code);
            } catch (Throwable ignored) {
            }
         }
      }, "Astral-BugReport");
      t.setDaemon(true);
      t.start();
      return true;
   }

   public static String sanitize(String s) {
      if (s == null) {
         return "";
      }

      StringBuilder b = new StringBuilder(Math.min(s.length(), MAX_CHARS));
      for (int i = 0; i < s.length() && b.length() < MAX_CHARS; i++) {
         char c = s.charAt(i);
         b.append(c < ' ' || c == 127 ? ' ' : c);
      }

      return b.toString().trim();
   }

   private static String buildJson(String text) {
      Minecraft mc = Minecraft.getInstance();
      String name = "?";
      try {
         if (mc != null && mc.getUser() != null) {
            name = mc.getUser().getName();
         }
      } catch (Throwable ignored) {
      }

      StringBuilder mods = new StringBuilder();
      for (Module m : Modules.ALL) {
         if (m.isEnabled()) {
            if (mods.length() > 0) {
               mods.append(',');
            }
            mods.append(m.id);
         }
      }

      JsonObject o = new JsonObject();
      o.addProperty("text", text);
      o.addProperty("mc", SharedConstants.getCurrentVersion().name());
      o.addProperty("name", name == null ? "?" : name);
      o.addProperty("mods", mods.toString());
      return o.toString();
   }

   private static synchronized HttpClient client() {
      if (client == null) {
         client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NORMAL).build();
      }
      return client;
   }

   private static int post(String json) throws Exception {
      HttpRequest req = HttpRequest.newBuilder(URI.create(URL))
         .timeout(Duration.ofSeconds(8))
         .header("Content-Type", "application/json; charset=utf-8")
         .header("User-Agent", "AstralClient/" + AstralClient.VERSION)
         .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
         .build();
      HttpResponse<Void> r = client().send(req, HttpResponse.BodyHandlers.discarding());
      return r.statusCode();
   }
}
