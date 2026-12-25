package com.astralclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class ColorSetting extends Setting {
   public static final int[] PRESETS = new int[]{-1, -8588289, -7639809, -41006, -11870592, -340971, -290244, -1096636, -10443270, -6052957, -15658735, 0xFF7C8CFF};
   /** Astral indigo (design system accent): appended last so the indices of the older presets never shift. */
   public static final int INDIGO = 0xFF7C8CFF;
   private int value;
   public final int def;

   public ColorSetting(String id, int def) {
      super(id);
      this.def = def;
      this.value = def;
   }

   public int get() {
      return this.value;
   }

   public void set(int v) {
      if (v != this.value) {
         this.value = v;
         this.changed();
      }
   }

   @Override
   public JsonElement save() {
      return new JsonPrimitive(String.format("#%08X", this.value));
   }

   @Override
   public void load(JsonElement e) {
      if (e != null && e.isJsonPrimitive()) {
         try {
            String s = e.getAsString();
            this.value = (int)Long.parseLong(s.startsWith("#") ? s.substring(1) : s, 16);
         } catch (Exception var3) {
         }
      }
   }

   @Override
   public void reset() {
      this.set(this.def);
   }
}
