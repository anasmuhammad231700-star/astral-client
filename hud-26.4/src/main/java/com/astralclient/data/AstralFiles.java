package com.astralclient.data;

import com.astralclient.AstralClient;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Files Astral writes for the launcher under {@code <gameDir>/astral/} (status.json, session.json, benchmarks/*.json).
 * Writes are atomic (temp file + move) so the launcher never reads a half-written file, and run on one background
 * thread so the render thread never waits on the disk.
 */
public final class AstralFiles {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().serializeNulls().disableHtmlEscaping().create();
   private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "Astral file writer");
      t.setDaemon(true);
      return t;
   });

   private AstralFiles() {
   }

   public static Path dir() {
      return FabricLoader.getInstance().getGameDir().resolve("astral");
   }

   public static String toJson(JsonElement e) {
      return GSON.toJson(e);
   }

   /** Queues an atomic write of the JSON to {@code <gameDir>/astral/<relative>}. */
   public static void writeAsync(String relative, JsonElement json) {
      String text = GSON.toJson(json);
      IO.execute(() -> writeNow(dir().resolve(relative), text));
   }

   /** Atomic write on the calling thread; returns false (and logs) on failure. */
   public static boolean writeNow(Path file, String text) {
      try {
         Files.createDirectories(file.getParent());
         Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
         Files.write(tmp, text.getBytes(StandardCharsets.UTF_8));
         try {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
         }
         return true;
      } catch (IOException | RuntimeException e) {
         AstralClient.LOGGER.warn("Astral: cannot write {}: {}", file, e.toString());
         return false;
      }
   }
}
