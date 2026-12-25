package com.astralclient.setting;

import com.google.gson.JsonElement;

public abstract class Setting {
    public final String id;
    public boolean hidden;
    public Runnable onChange;

    protected Setting(String id) {
        this.id = id;
    }

    public String nameKey() {
        return "astralclient.setting." + this.id;
    }

    public abstract JsonElement save();

    public abstract void load(JsonElement var1);

    public abstract void reset();

    public Setting hide() {
        this.hidden = true;
        return this;
    }

    protected void changed() {
        if (this.onChange != null) {
            this.onChange.run();
        }
    }
}
