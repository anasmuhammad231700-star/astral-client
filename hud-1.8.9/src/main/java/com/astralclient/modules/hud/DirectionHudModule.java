package com.astralclient.modules.hud;

import com.astralclient.AstralClient;
import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ColorSetting;
import com.astralclient.util.Gfx;
import com.astralclient.util.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.util.math.MathHelper;

public class DirectionHudModule extends HudModule {
    private static final String[] LABELS = new String[]{"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
    private final BoolSetting showDegrees = this.add(new BoolSetting("showDegrees", false));
    private final ColorSetting accent = this.add(new ColorSetting("accentColor", ColorSetting.INDIGO));

    public DirectionHudModule() {
        super("direction", Category.HUD, false, 1, 0, 0, 2, true);
        this.updateInterval = 100;
        this.width = 140;
        this.height = 14;
    }

    @Override
    protected void refresh(MinecraftClient mc) {
        this.width = 140;
        this.height = this.showDegrees.get() ? 23 : 14;
    }

    @Override
    public void render(TextRenderer tr, MinecraftClient mc) {
        float yaw = mc.player != null ? mc.player.prevYaw + (mc.player.yaw - mc.player.prevYaw) * AstralClient.tickDelta() : 0.0F;
        float heading = (yaw % 360.0F + 360.0F) % 360.0F;
        int cx = this.width / 2;
        float ppd = this.width / 150.0F;

        for (int a = 0; a < 360; a += 15) {
            float rel = MathHelper.wrapDegrees(a - heading);
            if (!(rel < -74.0F) && !(rel > 74.0F)) {
                int x = cx + Math.round(rel * ppd);
                float fade = 1.0F - Math.abs(rel) / 75.0F;
                if (a % 45 == 0) {
                    String l = LABELS[a / 45];
                    int c = a % 90 == 0 ? this.color.get() : -4606762;
                    this.text(tr, l, x - tr.getStringWidth(l) / 2 + (l.length() == 1 ? 1 : 0), 3, Ui.alpha(c, 0.25F + fade * 0.75F));
                } else {
                    Gfx.fill(x, 6, x + 1, 9, Ui.alpha(-1, fade * 0.6F));
                }
            }
        }

        Gfx.fill(cx - 2, 0, cx + 3, 1, this.accent.get());
        Gfx.fill(cx - 1, 1, cx + 2, 2, this.accent.get());
        Gfx.fill(cx, 2, cx + 1, 3, this.accent.get());
        if (this.showDegrees.get()) {
            String d = Math.round((heading + 180.0F) % 360.0F) + "°";
            this.text(tr, d, cx - tr.getStringWidth(d) / 2, 14, this.accent.get());
        }
    }
}
