package com.astralclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class ColorSetting extends Setting {
    /** Astral indigo (design system accent): default accent colour for new configs. */
    public static final int INDIGO = 0xFF7C8CFF;
    /**
     * Swatches of the colour picker. Append only: never reorder (waypoint colours cycle over the first
     * {@link #LEGACY_PRESETS} entries, and saved values are plain ARGB so they never depend on this order).
     */
    public static final int[] PRESETS = new int[]{-1, -14494738, -7643914, -1292135, -11870592, -340971, -290244, -1096636, -10443270, -6052957, -15658735, INDIGO};
    /** Number of presets before indigo was appended (0.5.0 list). */
    public static final int LEGACY_PRESETS = 11;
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
