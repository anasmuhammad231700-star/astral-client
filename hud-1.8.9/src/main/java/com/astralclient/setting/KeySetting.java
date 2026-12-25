package com.astralclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

public class KeySetting extends Setting {
    public final KeyBinding binding;
    private final int defCode;
    private Integer pending;
    private int cachedCode = Integer.MIN_VALUE;
    private String cachedName = "";

    public KeySetting(String id, KeyBinding binding) {
        super(id);
        this.binding = binding;
        this.defCode = binding.getDefaultCode();
    }

    public void bind(int code) {
        this.binding.setCode(code);
        KeyBinding.updateKeysByCode();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options != null) {
            mc.options.save();
        }

        this.changed();
    }

    public void applyPending() {
        if (this.pending != null) {
            if (this.pending != this.binding.getCode()) {
                this.binding.setCode(this.pending);
                KeyBinding.updateKeysByCode();
            }

            this.pending = null;
        }
    }

    public boolean isDown() {
        int c = this.binding.getCode();
        if (c == 0) {
            return false;
        } else {
            try {
                return c < 0 ? Mouse.isCreated() && Mouse.isButtonDown(c + 100) : Keyboard.isCreated() && c < 256 && Keyboard.isKeyDown(c);
            } catch (Exception var3) {
                return false;
            }
        }
    }

    public String displayName() {
        int c = this.binding.getCode();
        if (c != this.cachedCode) {
            this.cachedCode = c;
            this.cachedName = c == 0 ? "-" : GameOptions.getFormattedNameForKeyCode(c);
        }

        return this.cachedName;
    }

    @Override
    public JsonElement save() {
        return new JsonPrimitive(this.binding.getCode());
    }

    @Override
    public void load(JsonElement e) {
        if (e != null && e.isJsonPrimitive()) {
            try {
                this.pending = e.getAsInt();
            } catch (Exception var3) {
            }
        }
    }

    @Override
    public void reset() {
        this.bind(this.defCode);
    }
}
