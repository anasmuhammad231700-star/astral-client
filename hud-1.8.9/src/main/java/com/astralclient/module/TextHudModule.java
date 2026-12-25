package com.astralclient.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;

public abstract class TextHudModule extends HudModule {
    protected String text = "";

    protected TextHudModule(String id, Category category, boolean def, int ax, int ay, int ox, int oy) {
        super(id, category, def, ax, ay, ox, oy, true);
    }

    protected abstract String compute(MinecraftClient var1);

    protected int textColor() {
        return this.color.get();
    }

    @Override
    protected void refresh(MinecraftClient mc) {
        String t = this.compute(mc);
        if (t == null) {
            t = "";
        }

        if (!t.equals(this.text)) {
            this.text = t;
        }

        this.width = mc.textRenderer.getStringWidth(this.text) + 8;
        this.height = 12;
    }

    @Override
    public void render(TextRenderer tr, MinecraftClient mc) {
        this.text(tr, this.text, 4, 2, this.textColor());
    }
}
