package com.astralclient.modules.hud;

import com.astralclient.AstralClient;
import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.setting.BoolSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.biome.Biome;

public class CoordinatesModule extends HudModule {
    private static final String[] DIRS = new String[]{"south", "west", "north", "east"};
    private static final String[] ABBR = new String[]{"S", "W", "N", "E"};
    private static final String[] AXIS = new String[]{"+Z", "-X", "-Z", "+X"};
    private final BoolSetting showBiome = this.add(new BoolSetting("showBiome", true));
    private final BoolSetting showDirection = this.add(new BoolSetting("showDirection", true));
    private final String[] lines = new String[5];
    private int count;
    private int lx = Integer.MIN_VALUE;
    private int ly;
    private int lz;
    private int lastDir = -1;
    private int lastLang = -1;
    private String lastBiome = "";
    private String dirLine = "";

    public CoordinatesModule() {
        super("coords", Category.HUD, false, 0, 0, 0, 62, true);
        this.updateInterval = 100;
    }

    @Override
    protected void refresh(MinecraftClient mc) {
        if (mc.player != null && mc.world != null) {
            int px = MathHelper.floor(mc.player.x);
            int py = MathHelper.floor(mc.player.y);
            int pz = MathHelper.floor(mc.player.z);
            if (px != this.lx || py != this.ly || pz != this.lz || this.count == 0) {
                this.lx = px;
                this.ly = py;
                this.lz = pz;
                this.lines[0] = "X: " + this.lx;
                this.lines[1] = "Y: " + this.ly;
                this.lines[2] = "Z: " + this.lz;
                if (this.showBiome.get()) {
                    Biome b = mc.world.getBiome(new BlockPos(px, py, pz));
                    this.lastBiome = b != null ? b.name : "?";
                }
            }

            boolean langChanged = this.lastLang != AstralClient.langStamp;
            this.lastLang = AstralClient.langStamp;
            this.count = 3;
            if (this.showBiome.get()) {
                this.lines[this.count++] = AstralClient.tr("astralclient.hud.biome") + ": " + this.lastBiome;
            }

            if (this.showDirection.get()) {
                int d = MathHelper.floor(mc.player.yaw * 4.0F / 360.0F + 0.5) & 3;
                if (d != this.lastDir || langChanged) {
                    this.lastDir = d;
                    this.dirLine = I18n.translate("astralclient.hud.facing")
                        + ": "
                        + I18n.translate("astralclient.dir." + DIRS[d])
                        + " ("
                        + ABBR[d]
                        + ", "
                        + AXIS[d]
                        + ")";
                }

                this.lines[this.count++] = this.dirLine;
            }

            int w = 0;

            for (int i = 0; i < this.count; i++) {
                w = Math.max(w, mc.textRenderer.getStringWidth(this.lines[i]));
            }

            this.width = w + 8;
            this.height = this.count * 10 + 3;
        } else {
            if (this.count == 0) {
                this.lines[0] = "X: 0";
                this.lines[1] = "Y: 64";
                this.lines[2] = "Z: 0";
                this.count = 3;
                this.width = 50;
                this.height = 33;
            }
        }
    }

    @Override
    public void render(TextRenderer tr, MinecraftClient mc) {
        for (int i = 0; i < this.count; i++) {
            this.text(tr, this.lines[i], 4, 2 + i * 10, this.color.get());
        }
    }
}
