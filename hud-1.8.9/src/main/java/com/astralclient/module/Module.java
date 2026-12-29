package com.astralclient.module;

import com.astralclient.AstralClient;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.Setting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.resource.language.I18n;

public abstract class Module {
    public final String id;
    public final Category category;
    public final BoolSetting enabled;
    public final List<Setting> settings = new ArrayList<>();
    private int langStamp = -1;
    private String cachedName = "";
    private String cachedDesc = "";
    private String iconName;

    protected Module(String id, Category category, boolean enabledByDefault) {
        this.id = id;
        this.category = category;
        this.enabled = new BoolSetting("enabled", enabledByDefault);
        this.enabled.onChange = new Runnable() {
            @Override
            public void run() {
                if (Module.this.hypixelBlocked) {
                    return;
                }
                if (Module.this.enabled.get()) {
                    Module.this.onEnable();
                } else {
                    Module.this.onDisable();
                }
            }
        };
    }

    protected <S extends Setting> S add(S s) {
        this.settings.add(s);
        return s;
    }

    /** Set by Hypixel safe while connected to Hypixel: the module is off without touching its saved switch. */
    public boolean hypixelBlocked;

    public final boolean isEnabled() {
        return this.enabled.get() && !this.hypixelBlocked;
    }

    public void toggle() {
        if (this.hypixelBlocked) {
            com.astralclient.hypixel.HypixelSafe.explainBlocked(this);
            return;
        }
        this.enabled.toggle();
    }

    public void onEnable() {
    }

    public void onDisable() {
    }

    public void onTick(MinecraftClient mc) {
    }

    public boolean tickAlways() {
        return false;
    }

    public String icon() {
        return this.iconName != null ? this.iconName : this.category.icon;
    }

    public Module withIcon(String name) {
        this.iconName = name;
        return this;
    }

    public boolean listed() {
        return true;
    }

    public String nameKey() {
        return "astralclient.module." + this.id;
    }

    public String descKey() {
        return "astralclient.module." + this.id + ".desc";
    }

    private void ensureLang() {
        if (this.langStamp != AstralClient.langStamp) {
            this.langStamp = AstralClient.langStamp;
            this.cachedName = I18n.translate(this.nameKey());
            this.cachedDesc = I18n.translate(this.descKey());
        }
    }

    public String name() {
        this.ensureLang();
        return this.cachedName;
    }

    public String description() {
        this.ensureLang();
        return this.cachedDesc;
    }

    /** Optional per-module toggle key (added by Modules for listed modules without key settings of their own). */
    public com.astralclient.setting.KeySetting toggleKey;

    public final void addToggleKey() {
        if (this.toggleKey != null || !this.listed()) {
            return;
        }

        for (Setting s : this.settings) {
            if (s instanceof com.astralclient.setting.KeySetting) {
                return;
            }
        }

        net.minecraft.client.option.KeyBinding kb = new net.minecraft.client.option.KeyBinding("key.astralclient.toggle." + this.id, 0, "key.categories.astralclient");
        com.astralclient.util.KeyDetach.detach(kb);
        this.toggleKey = new com.astralclient.setting.KeySetting("toggleKey", kb);
        this.settings.add(this.toggleKey);
    }

    public void resetSettings() {
        for (Setting s : this.settings) {
            s.reset();
        }
    }
}
