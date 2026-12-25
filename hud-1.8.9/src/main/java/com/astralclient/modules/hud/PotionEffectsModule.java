package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.render.HudRenderer;
import com.astralclient.setting.BoolSetting;
import com.astralclient.util.Gfx;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.util.Identifier;

public class PotionEffectsModule extends HudModule {
    private static final Identifier INVENTORY = new Identifier("textures/gui/container/inventory.png");
    private static final int MAX = 16;
    private final BoolSetting showIcons = this.add(new BoolSetting("showIcons", true));
    private final BoolSetting effectColor = this.add(new BoolSetting("effectColor", false));
    private final BoolSetting blink = this.add(new BoolSetting("blink", true));
    private final int[] icons = new int[16];
    private final String[] names = new String[16];
    private final String[] times = new String[16];
    private final int[] colors = new int[16];
    private final boolean[] ending = new boolean[16];
    private int count;

    public PotionEffectsModule() {
        super("potions", Category.HUD, true, 2, 1, 0, 0, true);
        this.updateInterval = 250;
    }

    @Override
    protected void refresh(MinecraftClient mc) {
        this.count = 0;
        int w = 0;
        if (mc.player != null) {
            for (StatusEffectInstance e : mc.player.getStatusEffectInstances()) {
                if (this.count >= 16) {
                    break;
                }

                int id = e.getEffectId();
                if (id >= 0 && id < StatusEffect.STATUS_EFFECTS.length) {
                    StatusEffect type = StatusEffect.STATUS_EFFECTS[id];
                    if (type != null) {
                        w = Math.max(w, this.add(mc, type, e.getAmplifier(), StatusEffect.getFormattedDuration(e), e.getDuration() < 200));
                    }
                }
            }
        }

        if (this.count == 0 && HudRenderer.editing) {
            w = Math.max(w, this.add(mc, StatusEffect.SPEED, 1, "1:30", false));
            w = Math.max(w, this.add(mc, StatusEffect.STRENGTH, 0, "0:08", true));
        }

        int iconW = this.showIcons.get() ? 20 : 0;
        this.width = iconW + w + 8;
        this.height = Math.max(12, this.count * 20);
    }

    private int add(MinecraftClient mc, StatusEffect type, int amp, String time, boolean end) {
        String n = I18n.translate(type.getTranslationKey());
        if (amp > 0) {
            n = n + " " + I18n.translate("enchantment.level." + (amp + 1));
        }

        this.icons[this.count] = type.hasIcon() ? type.getIconLevel() : -1;
        this.names[this.count] = n;
        this.times[this.count] = time;
        this.colors[this.count] = this.effectColor.get() ? 0xFF000000 | type.getColor() : this.color.get();
        this.ending[this.count] = end;
        this.count++;
        return Math.max(mc.textRenderer.getStringWidth(n), mc.textRenderer.getStringWidth(time));
    }

    @Override
    public boolean shouldRender(MinecraftClient mc) {
        return this.count > 0;
    }

    @Override
    public void render(TextRenderer tr, MinecraftClient mc) {
        boolean blinkOff = this.blink.get() && System.currentTimeMillis() / 300L % 2L == 0L;
        int tx = this.showIcons.get() ? 22 : 4;

        for (int i = 0; i < this.count; i++) {
            int y = i * 20;
            if (this.showIcons.get() && this.icons[i] >= 0) {
                int l = this.icons[i];
                Gfx.region(INVENTORY, 2, y + 1, l % 8 * 18, 198 + l / 8 * 18, 18, 18);
            }

            this.text(tr, this.names[i], tx, y + 1, this.colors[i]);
            if (!this.ending[i] || !blinkOff) {
                this.text(tr, this.times[i], tx, y + 11, this.ending[i] ? -1096636 : -4606762);
            }
        }
    }
}
