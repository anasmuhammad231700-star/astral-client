package com.astralclient.modules.hud;

import com.astralclient.AstralClient;
import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;

/** Block light level at the player's feet (mobs spawn at 7 or less). */
public class LightLevelModule extends TextHudModule {
    public LightLevelModule() {
        super("lightlevel", Category.HUD, false, 0, 0, 2, 132);
        this.updateInterval = 250;
    }

    @Override
    protected String compute(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return this.text;
        BlockPos pos = new BlockPos(mc.player.x, mc.player.getBoundingBox().minY, mc.player.z);
        int block = mc.world.getLightAtPos(LightType.BLOCK, pos);
        return AstralClient.tr("astralclient.hud.light") + ": " + block + (block <= 7 ? " \u00a7c\u26a0" : "");
    }

    @Override
    protected int textColor() {
        return this.text.contains("\u26a0") ? 0xFFFF6B6B : this.color.get();
    }
}
