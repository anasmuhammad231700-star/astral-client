package com.astralclient.modules.pvp;

import com.astralclient.AstralClient;
import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import com.astralclient.setting.NumberSetting;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;

public class ReachDisplayModule extends TextHudModule {
    private final NumberSetting resetAfter = this.add(new NumberSetting("resetAfter", 3.0, 1.0, 10.0, 1.0).suffix("s"));
    private static double lastReach = -1.0;
    private static long lastHit;

    public ReachDisplayModule() {
        super("reach", Category.PVP, false, 2, 0, 0, 84);
        this.updateInterval = 100;
    }

    public static void onAttack(MinecraftClient mc, Entity target) {
        if (mc.player != null) {
            double ex = mc.player.x;
            double ey = mc.player.y + mc.player.getEyeHeight();
            double ez = mc.player.z;
            Box b = target.getBoundingBox();
            double x = MathHelper.clamp(ex, b.minX, b.maxX);
            double y = MathHelper.clamp(ey, b.minY, b.maxY);
            double z = MathHelper.clamp(ez, b.minZ, b.maxZ);
            double dx = ex - x;
            double dy = ey - y;
            double dz = ez - z;
            lastReach = Math.sqrt(dx * dx + dy * dy + dz * dz);
            lastHit = System.currentTimeMillis();
        }
    }

    @Override
    protected String compute(MinecraftClient mc) {
        return !(lastReach < 0.0) && !(System.currentTimeMillis() - lastHit > this.resetAfter.get() * 1000.0)
            ? AstralClient.tr("astralclient.hud.reach") + ": " + String.format(Locale.ROOT, "%.2f", lastReach)
            : AstralClient.tr("astralclient.hud.reach") + ": -";
    }
}
