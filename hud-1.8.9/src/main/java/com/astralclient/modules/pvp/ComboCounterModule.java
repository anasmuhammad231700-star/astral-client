package com.astralclient.modules.pvp;

import com.astralclient.AstralClient;
import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

public class ComboCounterModule extends TextHudModule {
    private static int combo;
    private static long lastHit;
    private int lastShown = -1;
    private int lastLang = -1;

    public ComboCounterModule() {
        super("combo", Category.PVP, false, 2, 0, 0, 98);
        this.updateInterval = 100;
    }

    public static void onAttack(Entity target) {
        if (!(target instanceof LivingEntity) || ((LivingEntity)target).hurtTime <= 0) {
            long now = System.currentTimeMillis();
            if (now - lastHit > 2500L) {
                combo = 0;
            }

            combo++;
            lastHit = now;
        }
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player != null) {
            if (mc.player.hurtTime == mc.player.maxHurtTime && mc.player.hurtTime > 0) {
                combo = 0;
            }

            if (System.currentTimeMillis() - lastHit > 2500L) {
                combo = 0;
            }
        }
    }

    @Override
    protected String compute(MinecraftClient mc) {
        if (combo == this.lastShown && this.lastLang == AstralClient.langStamp && !this.text.isEmpty()) {
            return this.text;
        } else {
            this.lastShown = combo;
            this.lastLang = AstralClient.langStamp;
            return combo == 0 ? AstralClient.tr("astralclient.hud.noCombo") : AstralClient.tr("astralclient.hud.combo") + ": " + combo;
        }
    }
}
