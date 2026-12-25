package com.astralclient.modules.hud;

import com.astralclient.AstralClient;
import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ColorSetting;
import com.astralclient.util.Gfx;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.util.math.MathHelper;

public class CompassModule extends HudModule {
    private static final String[] LABELS = new String[]{"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
    private static final String[] DEG = new String[360];
    private final BoolSetting showDegrees = this.add(new BoolSetting("showDegrees", true));
    private final ColorSetting accent = this.add(new ColorSetting("accentColor", ColorSetting.INDIGO));

    public CompassModule() {
        super("compass", Category.HUD, false, 1, 0, 0, 0, true);
        this.updateInterval = 50;
        this.width = 180;
        this.height = 22;
    }

    @Override
    protected void refresh(MinecraftClient mc) {
        this.width = 180;
        this.height = this.showDegrees.get() ? 22 : 13;
    }

    @Override
    public void render(TextRenderer tr, MinecraftClient mc) {
        float yaw = mc.player != null ? mc.player.prevYaw + (mc.player.yaw - mc.player.prevYaw) * AstralClient.tickDelta() : 180.0F;
        float heading = ((yaw + 180.0F) % 360.0F + 360.0F) % 360.0F;
        int cx = this.width / 2;
        float ppd = this.width / 180.0F;

        for (int a = 0; a < 360; a += 15) {
            float rel = MathHelper.wrapDegrees(a - heading);
            if (!(rel < -88.0F) && !(rel > 88.0F)) {
                int x = cx + Math.round(rel * ppd);
                if (a % 45 == 0) {
                    String l = LABELS[a / 45];
                    int c = a % 90 == 0 ? this.color.get() : -4606762;
                    this.text(tr, l, x - tr.getStringWidth(l) / 2, 3, c);
                } else {
                    Gfx.fill(x, 5, x + 1, 9, -1426063361);
                }
            }
        }

        Gfx.fill(cx, 0, cx + 1, 12, this.accent.get());
        if (this.showDegrees.get()) {
            String d = DEG[Math.round(heading) % 360];
            this.text(tr, d, cx - tr.getStringWidth(d) / 2, 13, this.accent.get());
        }
    }

    static {
        for (int i = 0; i < 360; i++) {
            DEG[i] = String.valueOf(i);
        }
    }
}
