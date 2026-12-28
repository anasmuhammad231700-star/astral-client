package com.astralclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class ModeSetting extends Setting {
    public final String[] modes;
    private int index;
    public final int def;

    public ModeSetting(String id, int def, String... modes) {
        super(id);
        this.modes = modes;
        this.def = def;
        this.index = def;
    }

    public int index() {
        return this.index;
    }

    public String get() {
        return this.modes[this.index];
    }

    public boolean is(String m) {
        return this.modes[this.index].equals(m);
    }

    public void setIndex(int i) {
        if (i >= 0 && i < this.modes.length && i != this.index) {
            this.index = i;
            this.changed();
        }
    }

    public void cycle(int dir) {
        this.index = Math.floorMod(this.index + dir, this.modes.length);
        this.changed();
    }

    public String modeKey() {
        return "astralclient.mode." + this.modes[this.index];
    }

    @Override
    public JsonElement save() {
        return new JsonPrimitive(this.modes[this.index]);
    }

    @Override
    public void load(JsonElement e) {
        if (e != null && e.isJsonPrimitive()) {
            String s = e.getAsString();

            for (int i = 0; i < this.modes.length; i++) {
                if (this.modes[i].equals(s)) {
                    this.index = i;
                }
            }
        }
    }

    @Override
    public void reset() {
        this.index = this.def;
        this.changed();
    }
}
