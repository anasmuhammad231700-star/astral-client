package com.astralclient.util;

import java.util.IdentityHashMap;
import java.util.Map;

public final class Anim {
    private final Map<Object, float[]> values = new IdentityHashMap<>();
    private long last;
    public float dt;

    public void frame() {
        long now = System.nanoTime();
        this.dt = this.last == 0L ? 0.0F : Math.min(0.1F, (float)(now - this.last) / 1.0E9F);
        this.last = now;
    }

    public float approach(Object key, float target, float speed) {
        float[] v = this.values.get(key);
        if (v == null) {
            v = new float[]{target};
            this.values.put(key, v);
            return target;
        } else {
            v[0] += (target - v[0]) * (1.0F - (float)Math.exp(-this.dt * speed));
            if (Math.abs(target - v[0]) < 0.001F) {
                v[0] = target;
            }

            return v[0];
        }
    }

    public void set(Object key, float value) {
        float[] v = this.values.get(key);
        if (v == null) {
            this.values.put(key, new float[]{value});
        } else {
            v[0] = value;
        }
    }

    public void clear() {
        this.values.clear();
    }

    public static float clamp01(float t) {
        return t < 0.0F ? 0.0F : (t > 1.0F ? 1.0F : t);
    }

    public static float easeOut(float t) {
        t = clamp01(t);
        float u = 1.0F - t;
        return 1.0F - u * u * u;
    }

    public static float easeInOut(float t) {
        t = clamp01(t);
        return t < 0.5F ? 4.0F * t * t * t : 1.0F - (float)Math.pow(-2.0F * t + 2.0F, 3.0) / 2.0F;
    }

    public static float easeOutBack(float t) {
        t = clamp01(t);
        float c1 = 1.70158F;
        float c3 = c1 + 1.0F;
        return 1.0F + c3 * (float)Math.pow(t - 1.0F, 3.0) + c1 * (float)Math.pow(t - 1.0F, 2.0);
    }
}
