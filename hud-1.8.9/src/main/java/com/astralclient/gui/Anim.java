package com.astralclient.gui;

import java.util.HashMap;
import java.util.Map;

public final class Anim {
   private Anim() {
   }

   public static float clamp01(float t) {
      return t < 0.0F ? 0.0F : (t > 1.0F ? 1.0F : t);
   }

   public static float easeOutCubic(float t) {
      t = clamp01(t);
      float u = 1.0F - t;
      return 1.0F - u * u * u;
   }

   public static float easeInCubic(float t) {
      t = clamp01(t);
      return t * t * t;
   }

   public static float easeOutBack(float t) {
      t = clamp01(t);
      float c1 = 1.70158F;
      float c3 = c1 + 1.0F;
      float u = t - 1.0F;
      return 1.0F + c3 * u * u * u + c1 * u * u;
   }

   public static float approach(float current, float target, float speed, float dt) {
      float v = target + (current - target) * (float)Math.exp(-speed * dt);
      return Math.abs(v - target) < 0.0015F ? target : v;
   }

   public static final class Values {
      private final Map<Object, float[]> values;

      public Values() {
         this(false);
      }

      /** identity=true keys by reference (Components, labels): no hashCode/equals work per frame. */
      public Values(boolean identity) {
         this.values = identity ? new java.util.IdentityHashMap<Object, float[]>() : new HashMap<Object, float[]>();
      }

      public float get(Object key, float target, float speed, float dt, float initial) {
         float[] v = this.values.get(key);
         if (v == null) {
            // allocated once per key, never per frame
            v = new float[]{initial};
            this.values.put(key, v);
         }

         v[0] = Anim.approach(v[0], target, speed, dt);
         return v[0];
      }

      public float get(Object key, float target, float speed, float dt) {
         return this.get(key, target, speed, dt, target);
      }

      public void clear() {
         this.values.clear();
      }
   }
}
