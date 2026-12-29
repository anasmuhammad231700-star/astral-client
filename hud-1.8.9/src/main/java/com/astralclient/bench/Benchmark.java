package com.astralclient.bench;

import com.astralclient.AstralClient;
import com.astralclient.data.AstralFiles;
import com.astralclient.data.GameInfo;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;

/**
 * Built-in FPS benchmark. Started by the JVM flag {@code -Dastral.benchmark=<seconds>} (default 30, runs once as soon
 * as a world is loaded) or by the button in Astral settings. Every frame's duration is taken from System.nanoTime at
 * the start of each game-loop frame (Minecraft.runTick). The first 5 s are a warm-up and are not measured; then
 * {@code seconds} of frames are recorded and summarised: average FPS (frames / measured time), 1% and 0.1% low (FPS
 * equivalent of the mean of the slowest 1% / 0.1% of frames), minimum FPS (slowest single frame), frame-time
 * average / median / p99 / max. The result goes to {@code <gameDir>/astral/benchmarks/<timestamp>.json} and is shown
 * on the result screen. With {@code -Dastral.benchmark.quit=true} the game closes 8 s after writing the file.
 */
public final class Benchmark {
   public static final int DEFAULT_SECONDS = 30;
   public static final int WARMUP_SECONDS = 5;
   public static final String PROP = "astral.benchmark";

   public enum Phase { IDLE, WAITING, WARMUP, RUNNING }

   private static Phase phase = Phase.IDLE;
   private static int seconds = DEFAULT_SECONDS;
   private static boolean fromFlag;
   private static boolean quitAfter;
   private static long phaseStartNs;
   private static long lastFrameNs;
   private static float[] frames = new float[8192];
   private static int count;
   private static boolean screenSeen;
   private static Result last;
   private static long quitAtMs;

   private Benchmark() {
   }

   /** Reads -Dastral.benchmark once at startup. */
   public static void initFromFlag() {
      String v = System.getProperty(PROP);
      if (v == null) {
         return;
      }
      int s = DEFAULT_SECONDS;
      try {
         if (!v.trim().isEmpty() && !v.equalsIgnoreCase("true")) {
            s = Integer.parseInt(v.trim());
         }
      } catch (NumberFormatException e) {
         AstralClient.LOGGER.warn("Astral benchmark: invalid -D{}={}, using {} s", PROP, v, DEFAULT_SECONDS);
      }
      seconds = clampSeconds(s);
      fromFlag = true;
      quitAfter = Boolean.getBoolean(PROP + ".quit");
      phase = Phase.WAITING;
      AstralClient.LOGGER.info("Astral benchmark armed by JVM flag: {} s (+{} s warm-up), starts when a world is loaded", seconds, WARMUP_SECONDS);
   }

   public static int clampSeconds(int s) {
      return Math.max(5, Math.min(600, s));
   }

   /** Settings button: starts now if in a world, otherwise as soon as one is loaded. */
   public static void request(int secs) {
      seconds = clampSeconds(secs);
      fromFlag = false;
      quitAfter = false;
      phase = Phase.WAITING;
   }

   public static void cancel() {
      phase = Phase.IDLE;
      count = 0;
   }

   public static Phase phase() {
      return phase;
   }

   public static boolean active() {
      return phase == Phase.WARMUP || phase == Phase.RUNNING;
   }

   public static int seconds() {
      return seconds;
   }

   public static Result last() {
      return last;
   }

   /** Seconds elapsed in the current phase. */
   public static float elapsed() {
      return phase == Phase.WARMUP || phase == Phase.RUNNING ? (System.nanoTime() - phaseStartNs) / 1.0E9F : 0.0F;
   }

   /** Called at the start of every frame (MinecraftClient.runGameLoop HEAD). */
   public static void onFrame() {
      if (phase != Phase.WARMUP && phase != Phase.RUNNING) {
         lastFrameNs = 0L;
         return;
      }
      long now = System.nanoTime();
      if (phase == Phase.RUNNING && lastFrameNs != 0L) {
         if (count == frames.length) {
            frames = Arrays.copyOf(frames, frames.length * 2);
         }
         frames[count++] = (now - lastFrameNs) / 1.0E6F;
      }
      lastFrameNs = now;
   }

   /** Called every client tick (20/s) to move between phases. */
   public static void tick(MinecraftClient mc) {
      if (quitAtMs != 0L && System.currentTimeMillis() >= quitAtMs) {
         quitAtMs = 0L;
         mc.scheduleStop();
         return;
      }
      boolean inWorld = mc.world != null && mc.player != null;
      switch (phase) {
         case WAITING:
            if (inWorld && mc.currentScreen == null) {
               phase = Phase.WARMUP;
               phaseStartNs = System.nanoTime();
               lastFrameNs = 0L;
               screenSeen = false;
            }
            break;
         case WARMUP:
            if (!inWorld) {
               abort();
            } else if (System.nanoTime() - phaseStartNs >= WARMUP_SECONDS * 1_000_000_000L) {
               phase = Phase.RUNNING;
               phaseStartNs = System.nanoTime();
               lastFrameNs = 0L;
               count = 0;
            }
            break;
         case RUNNING:
            if (!inWorld) {
               abort();
               break;
            }
            if (mc.currentScreen != null) {
               screenSeen = true;
            }
            if (System.nanoTime() - phaseStartNs >= seconds * 1_000_000_000L) {
               finish(mc);
            }
            break;
         default:
            break;
      }
   }

   private static void abort() {
      AstralClient.LOGGER.warn("Astral benchmark aborted: left the world");
      phase = Phase.IDLE;
      count = 0;
      com.astralclient.util.HudToast.show(com.astralclient.util.HudToast.Kind.WARN,
         net.minecraft.client.resource.language.I18n.translate("astralclient.bench.title", new Object[0]),
         net.minecraft.client.resource.language.I18n.translate("astralclient.bench.aborted", new Object[0]));
   }

   private static void finish(MinecraftClient mc) {
      long measuredNs = System.nanoTime() - phaseStartNs;
      phase = Phase.IDLE;
      if (count < 2) {
         abort();
         return;
      }
      Result r = Result.compute(Arrays.copyOf(frames, count), measuredNs / 1.0E9);
      r.seconds = seconds;
      r.screenOpened = screenSeen;
      r.at = new Date();
      r.mcVersion = GameInfo.mcVersion();
      r.modVersion = AstralClient.VERSION;
      r.settings = GameInfo.settingsSummary(mc);
      r.perfMods = GameInfo.perfMods();
      count = 0;
      String name = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.ROOT).format(r.at) + ".json";
      Path file = AstralFiles.dir().resolve("benchmarks").resolve(name);
      r.file = file;
      r.saved = AstralFiles.writeNow(file, AstralFiles.toJson(r.toJson(fromFlag)));
      last = r;
      AstralClient.LOGGER.info("Astral benchmark: avg {} FPS, 1% low {}, 0.1% low {}, min {} ({} frames) -> {}",
         r.avgFps, r.low1, r.low01, r.min, r.frames, r.saved ? file : "NOT SAVED");
      mc.setScreen(new com.astralclient.screen.BenchmarkResultScreen(mc.currentScreen, r));
      if (fromFlag && quitAfter) {
         quitAtMs = System.currentTimeMillis() + 8000L;
      }
   }

   /** One finished run. */
   public static final class Result {
      public double avgFps;
      public double low1;
      public double low01;
      public double min;
      public double max;
      public double frameTimeAvg;
      public double frameTimeP50;
      public double frameTimeP99;
      public double frameTimeMax;
      public int frames;
      public double measuredSeconds;
      public int seconds;
      public boolean screenOpened;
      public Date at;
      public String mcVersion = "";
      public String modVersion = "";
      public JsonObject settings = new JsonObject();
      public JsonArray perfMods = new JsonArray();
      public float[] graph = new float[0];
      public boolean saved;
      public Path file;

      static Result compute(float[] ft, double measuredSeconds) {
         Result r = new Result();
         int n = ft.length;
         r.frames = n;
         r.measuredSeconds = measuredSeconds;
         float[] sorted = ft.clone();
         Arrays.sort(sorted);
         double sum = 0.0;
         for (float f : ft) {
            sum += f;
         }
         r.avgFps = round1(n / measuredSeconds);
         r.frameTimeAvg = round2(sum / n);
         r.frameTimeP50 = round2(sorted[n / 2]);
         r.frameTimeP99 = round2(sorted[Math.min(n - 1, (int)Math.ceil(n * 0.99) - 1)]);
         r.frameTimeMax = round2(sorted[n - 1]);
         r.low1 = round1(1000.0 / meanOfSlowest(sorted, 0.01));
         r.low01 = round1(1000.0 / meanOfSlowest(sorted, 0.001));
         r.min = round1(1000.0 / Math.max(0.001, sorted[n - 1]));
         r.max = round1(1000.0 / Math.max(0.001, sorted[0]));
         // graph: up to 240 buckets in time order, each the slowest frame of its bucket (spikes stay visible)
         int buckets = Math.min(240, n);
         r.graph = new float[buckets];
         for (int b = 0; b < buckets; b++) {
            int from = (int)((long)b * n / buckets);
            int to = Math.max(from + 1, (int)((long)(b + 1) * n / buckets));
            float m = 0.0F;
            for (int i = from; i < to; i++) {
               m = Math.max(m, ft[i]);
            }
            r.graph[b] = m;
         }
         return r;
      }

      private static double meanOfSlowest(float[] sorted, double fraction) {
         int n = sorted.length;
         int k = Math.max(1, (int)Math.round(n * fraction));
         double s = 0.0;
         for (int i = n - k; i < n; i++) {
            s += sorted[i];
         }
         return Math.max(0.001, s / k);
      }

      private static double round1(double v) {
         return Math.round(v * 10.0) / 10.0;
      }

      private static double round2(double v) {
         return Math.round(v * 100.0) / 100.0;
      }

      JsonObject toJson(boolean flag) {
         JsonObject o = new JsonObject();
         o.addProperty("schema", 1);
         o.addProperty("createdAt", iso(this.at));
         o.addProperty("mcVersion", this.mcVersion);
         o.addProperty("modVersion", this.modVersion);
         o.addProperty("startedBy", flag ? "jvmFlag" : "settings");
         o.addProperty("seconds", this.seconds);
         o.addProperty("warmupSeconds", WARMUP_SECONDS);
         o.addProperty("measuredSeconds", round2(this.measuredSeconds));
         o.addProperty("frames", this.frames);
         o.addProperty("avgFps", this.avgFps);
         o.addProperty("low1", this.low1);
         o.addProperty("low01", this.low01);
         o.addProperty("min", this.min);
         o.addProperty("max", this.max);
         o.addProperty("frameTimeMs", this.frameTimeAvg);
         JsonObject ftj = new JsonObject();
         ftj.addProperty("avg", this.frameTimeAvg);
         ftj.addProperty("p50", this.frameTimeP50);
         ftj.addProperty("p99", this.frameTimeP99);
         ftj.addProperty("max", this.frameTimeMax);
         o.add("frameTime", ftj);
         JsonArray g = new JsonArray();
         for (float f : this.graph) {
            g.add(new com.google.gson.JsonPrimitive(round2(f)));
         }
         o.add("frameTimes", g);
         o.addProperty("screenOpenedDuringRun", this.screenOpened);
         o.add("settings", this.settings);
         o.add("perfMods", this.perfMods);
         return o;
      }
   }

   public static String iso(Date d) {
      SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.ROOT);
      return f.format(d);
   }
}
