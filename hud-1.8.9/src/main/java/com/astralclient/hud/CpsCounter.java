package com.astralclient.hud;

public final class CpsCounter {
    private static final int CAP = 64;
    private static final long[] LEFT = new long[64];
    private static final long[] RIGHT = new long[64];
    private static int li;
    private static int ri;

    private CpsCounter() {
    }

    public static void click(int button) {
        long now = System.currentTimeMillis();
        if (button == 0) {
            LEFT[li] = now;
            li = (li + 1) % 64;
        } else if (button == 1) {
            RIGHT[ri] = now;
            ri = (ri + 1) % 64;
        }
    }

    private static int count(long[] q) {
        long limit = System.currentTimeMillis() - 1000L;
        int n = 0;

        for (long t : q) {
            if (t >= limit) {
                n++;
            }
        }

        return n;
    }

    public static int left() {
        return count(LEFT);
    }

    public static int right() {
        return count(RIGHT);
    }
}
