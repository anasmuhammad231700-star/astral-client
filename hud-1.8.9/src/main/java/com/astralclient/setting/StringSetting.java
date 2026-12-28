package com.astralclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class StringSetting extends Setting {
    private String value;
    public final String def;
    public final int maxLength;
    /** Secret values (API keys) are masked in the menu and never exported in share codes. */
    public boolean secret;

    public StringSetting(String id, String def, int maxLength) {
        super(id);
        this.def = def;
        this.value = def;
        this.maxLength = maxLength;
    }

    public StringSetting secret() {
        this.secret = true;
        return this;
    }

    public String get() {
        return this.value;
    }

    public void set(String v) {
        if (v == null) {
            v = "";
        }

        if (v.length() > this.maxLength) {
            v = v.substring(0, this.maxLength);
        }

        if (!v.equals(this.value)) {
            this.value = v;
            this.changed();
        }
    }

    @Override
    public JsonElement save() {
        return new JsonPrimitive(this.value);
    }

    @Override
    public void load(JsonElement e) {
        if (e != null && e.isJsonPrimitive()) {
            this.set(e.getAsString());
        }
    }

    @Override
    public void reset() {
        this.set(this.def);
    }
}
