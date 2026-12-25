package com.astralclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.util.Locale;

public class NumberSetting extends Setting {
    private double value;
    public final double def;
    public final double min;
    public final double max;
    public final double step;
    public String suffix = "";

    public NumberSetting(String id, double def, double min, double max, double step) {
        super(id);
        this.def = def;
        this.min = min;
        this.max = max;
        this.step = step;
        this.value = def;
    }

    public NumberSetting suffix(String s) {
        this.suffix = s;
        return this;
    }

    public double get() {
        return this.value;
    }

    public float getF() {
        return (float)this.value;
    }

    public int getI() {
        return (int)Math.round(this.value);
    }

    public void set(double v) {
        double c = Math.max(this.min, Math.min(this.max, v));
        if (this.step > 0.0) {
            c = Math.round((c - this.min) / this.step) * this.step + this.min;
        }

        c = Math.max(this.min, Math.min(this.max, c));
        if (c != this.value) {
            this.value = c;
            this.changed();
        }
    }

    public void setRaw(double v) {
        double c = Math.max(this.min, Math.min(this.max, v));
        if (c != this.value) {
            this.value = c;
            this.changed();
        }
    }

    public double fraction() {
        return (this.value - this.min) / (this.max - this.min);
    }

    public String display() {
        if (this.step >= 1.0) {
            return Math.round(this.value) + this.suffix;
        } else {
            return this.step >= 0.1
                ? String.format(Locale.ROOT, "%.1f", this.value) + this.suffix
                : String.format(Locale.ROOT, "%.2f", this.value) + this.suffix;
        }
    }

    @Override
    public JsonElement save() {
        return new JsonPrimitive(this.value);
    }

    @Override
    public void load(JsonElement e) {
        if (e != null && e.isJsonPrimitive()) {
            this.value = Math.max(this.min, Math.min(this.max, e.getAsDouble()));
        }
    }

    @Override
    public void reset() {
        this.value = this.def;
        this.changed();
    }
}
