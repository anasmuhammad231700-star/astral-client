package com.astralclient.modules.hud;

import com.astralclient.AstralClient;
import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.setting.BoolSetting;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

/** Session stats: kills, deaths, K/D, blocks broken/placed and session time (since game start). */
public class StatsModule extends HudModule {
    public final BoolSetting showKills = this.add(new BoolSetting("statsKills", true));
    public final BoolSetting showDeaths = this.add(new BoolSetting("statsDeaths", true));
    public final BoolSetting showKd = this.add(new BoolSetting("statsKd", true));
    public final BoolSetting showBlocks = this.add(new BoolSetting("statsBlocks", false));
    public final BoolSetting showTime = this.add(new BoolSetting("statsTime", true));

    public static int kills, deaths, broken, placed;
    private static final long START = System.currentTimeMillis();
    private static Entity lastTarget;
    private static long lastHitAt;
    private static boolean wasDead;
    private final List<String> lines = new ArrayList<>();

    public StatsModule() {
        super("stats", Category.HUD, false, 0, 0, 2, 120, true);
        this.updateInterval = 250;
    }

    /** Called from the attack hook: remember who we hit, a player at 0 HP within 3 s counts as our kill. */
    public static void onAttack(Entity target) {
        if (target instanceof PlayerEntity) {
            lastTarget = target;
            lastHitAt = System.currentTimeMillis();
        }
    }

    @Override
    public boolean tickAlways() {
        return true;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null) {
            lastTarget = null;
            return;
        }
        boolean dead = mc.player.getHealth() <= 0.0F;
        if (dead && !wasDead) deaths++;
        wasDead = dead;
        if (lastTarget != null) {
            if (System.currentTimeMillis() - lastHitAt > 3000L) {
                lastTarget = null;
            } else if (lastTarget instanceof LivingEntity && ((LivingEntity) lastTarget).getHealth() <= 0.0F) {
                kills++;
                lastTarget = null;
            }
        }
    }

    @Override
    protected void refresh(MinecraftClient mc) {
        this.lines.clear();
        if (this.showKills.get()) this.lines.add(AstralClient.tr("astralclient.hud.kills") + ": " + kills);
        if (this.showDeaths.get()) this.lines.add(AstralClient.tr("astralclient.hud.deaths") + ": " + deaths);
        if (this.showKd.get()) this.lines.add("K/D: " + String.format(Locale.ROOT, "%.2f", deaths == 0 ? (double) kills : (double) kills / deaths));
        if (this.showBlocks.get()) {
            this.lines.add(AstralClient.tr("astralclient.hud.broken") + ": " + broken);
            this.lines.add(AstralClient.tr("astralclient.hud.placed") + ": " + placed);
        }
        if (this.showTime.get()) {
            long s = (System.currentTimeMillis() - START) / 1000L;
            this.lines.add(AstralClient.tr("astralclient.hud.session") + ": " + String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60));
        }
        int w = 30;
        for (String l : this.lines) w = Math.max(w, mc.textRenderer.getStringWidth(l));
        this.width = w + 8;
        this.height = Math.max(1, this.lines.size()) * 10 + 2;
    }

    @Override
    public void render(TextRenderer tr, MinecraftClient mc) {
        int y = 2;
        for (String l : this.lines) {
            this.text(tr, l, 4, y, this.color.get());
            y += 10;
        }
    }
}
