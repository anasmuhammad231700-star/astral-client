package com.astralclient.modules.pvp;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.ParticleType;
import net.minecraft.entity.Entity;

public class ParticlesModule extends Module {
    public final NumberSetting multiplier = this.add(new NumberSetting("multiplier", 2.0, 1.0, 10.0, 1.0).suffix("x"));
    public final BoolSetting alwaysSharpness = this.add(new BoolSetting("alwaysSharpness", false));
    public final BoolSetting alwaysCrit = this.add(new BoolSetting("alwaysCrit", false));

    public ParticlesModule() {
        super("particles", Category.PVP, false);
    }

    public void extra(Entity target, boolean crit) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int n = this.multiplier.getI() - 1;

        for (int i = 0; i < n; i++) {
            mc.particleManager.addEmitter(target, crit ? ParticleType.CRIT : ParticleType.CRIT_MAGIC);
        }
    }

    public void onAttack(Entity target) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (this.alwaysSharpness.get()) {
            for (int i = 0; i < this.multiplier.getI(); i++) {
                mc.particleManager.addEmitter(target, ParticleType.CRIT_MAGIC);
            }
        }

        if (this.alwaysCrit.get()) {
            for (int i = 0; i < this.multiplier.getI(); i++) {
                mc.particleManager.addEmitter(target, ParticleType.CRIT);
            }
        }
    }
}
