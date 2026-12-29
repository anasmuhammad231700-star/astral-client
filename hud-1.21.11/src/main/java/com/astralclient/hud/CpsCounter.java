package com.astralclient.hud;

/**
 * Clicks per second from real per-click timestamps (System.nanoTime, monotonic) over a sliding 1 s window.
 * Every press is recorded the moment the mouse event arrives (not per tick), so bursts inside one tick are counted
 * exactly. 128 slots per button = room for far more than any human click rate in one second.
 */
public final class CpsCounter {
   private static final int CAP = 128;
   private static final long WINDOW_NS = 1_000_000_000L;
   private static final long[] LEFT = new long[CAP];
   private static final long[] RIGHT = new long[CAP];
   private static int li;
   private static int ri;
   private static int peakL;
   private static int peakR;
   private static volatile long lastLeftNs;

   private CpsCounter() {
   }

   public static synchronized void click(int button) {
      long now = System.nanoTime();
      if (button == 0) {
         LEFT[li] = now;
         li = (li + 1) % CAP;
         lastLeftNs = now;
         peakL = Math.max(peakL, count(LEFT, now));
      } else if (button == 1) {
         RIGHT[ri] = now;
         ri = (ri + 1) % CAP;
         peakR = Math.max(peakR, count(RIGHT, now));
      }
   }

   private static int count(long[] q, long now) {
      int n = 0;
      for (long t : q) {
         // t == 0 = never written; a timestamp counts while it is less than 1 s old
         if (t != 0L && now - t < WINDOW_NS) {
            n++;
         }
      }
      return n;
   }

   public static synchronized int left() {
      return count(LEFT, System.nanoTime());
   }

   public static synchronized int right() {
      return count(RIGHT, System.nanoTime());
   }

   /** Highest 1 s count seen since the game started (left / right). */
   public static synchronized int peakLeft() {
      return peakL;
   }

   public static synchronized int peakRight() {
      return peakR;
   }

   /** Nanoseconds since the last left click (Long.MAX_VALUE when there was none). Used by the dynamic crosshair. */
   public static long sinceLeftNs() {
      long t = lastLeftNs;
      return t == 0L ? Long.MAX_VALUE : System.nanoTime() - t;
   }
}
