package com.astralclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class BoolSetting extends Setting {
    private boolean value;
    public final boolean def;

    public BoolSetting(String id, boolean def) {
        super(id);
        this.def = def;
        this.value = def;
    }

    public boolean get() {
        return this.value;
    }

    public void set(boolean v) {
        if (v != this.value) {
            this.value = v;
            this.changed();
        }
    }

    public void toggle() {
        this.set(!this.value);
    }

    @Override
    public JsonElement save() {
        return new JsonPrimitive(this.value);
    }

    @Override
    public void load(JsonElement e) {
        if (e != null && e.isJsonPrimitive()) {
            this.value = e.getAsBoolean();
        }
    }

    @Override
    public void reset() {
        this.set(this.def);
    }
}
