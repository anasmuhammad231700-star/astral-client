package com.astralclient.util;

import java.lang.management.ManagementFactory;
import java.lang.reflect.Method;

/**
 * Memory figures for the Memory HUD module, the home screen and the Settings tab.
 * Heap numbers come from Runtime (always available). The machine's physical RAM comes from
 * com.sun.management.OperatingSystemMXBean, looked up by reflection so the class still loads on JVMs
 * without it; when it is missing or fails, {@link #systemTotalMb()} returns -1 and callers hide that part.
 * Values are sampled at most every 500 ms, so calling the getters every frame is cheap.
 */
public final class SystemInfo {
   private static final long SAMPLE_NS = 500_000_000L;
   private static long sampledAt;
   private static long usedMb;
   private static long committedMb;
   private static long maxMb;
   private static int usedPct;
   private static long systemTotalMb = -2L;

   private SystemInfo() {
   }

   private static void sample() {
      long now = System.nanoTime();
      if (sampledAt != 0L && now - sampledAt < SAMPLE_NS) {
         return;
      }

      sampledAt = now;
      Runtime r = Runtime.getRuntime();
      long total = r.totalMemory();
      long max = r.maxMemory();
      if (max == Long.MAX_VALUE || max <= 0L) {
         max = total;
      }

      usedMb = (total - r.freeMemory()) >> 20;
      committedMb = total >> 20;
      maxMb = Math.max(1L, max >> 20);
      usedPct = (int)Math.min(100L, Math.max(0L, usedMb * 100L / maxMb));
   }

   /** Heap in use, MB. */
   public static long usedMb() {
      sample();
      return usedMb;
   }

   /** Heap the JVM has reserved from the OS right now, MB. */
   public static long committedMb() {
      sample();
      return committedMb;
   }

   /** Allocated heap (-Xmx), MB. */
   public static long allocatedMb() {
      sample();
      return maxMb;
   }

   /** Used heap as a percentage of the allocated heap, 0..100. */
   public static int usedPercent() {
      sample();
      return usedPct;
   }

   /** Physical RAM of the machine in MB, or -1 when the JVM does not expose it. Read once. */
   public static long systemTotalMb() {
      if (systemTotalMb == -2L) {
         systemTotalMb = readSystemTotal();
      }

      return systemTotalMb;
   }

   private static long readSystemTotal() {
      try {
         Object os = ManagementFactory.getOperatingSystemMXBean();
         Class<?> api = Class.forName("com.sun.management.OperatingSystemMXBean");
         if (!api.isInstance(os)) {
            return -1L;
         }

         // Java 14+ name first, then the Java 8 name (deprecated later, still present)
         String[] names = new String[]{"getTotalMemorySize", "getTotalPhysicalMemorySize"};
         for (String n : names) {
            try {
               Method m = api.getMethod(n);
               Object v = m.invoke(os);
               if (v instanceof Long && (Long)v > 0L) {
                  return (Long)v >> 20;
               }
            } catch (NoSuchMethodException ignored) {
            }
         }
      } catch (Throwable ignored) {
      }

      return -1L;
   }

   /** "512 MB" below 1 GB, else "1.8 GB" / "16.0 GB". */
   public static String formatMb(long mb) {
      if (mb < 0L) {
         return "?";
      } else if (mb < 1024L) {
         return mb + " MB";
      } else {
         long tenths = Math.round(mb / 102.4);
         return tenths / 10L + "." + tenths % 10L + " GB";
      }
   }
}
