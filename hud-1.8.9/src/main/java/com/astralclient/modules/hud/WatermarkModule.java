package com.astralclient.modules.hud;

import com.astralclient.AstralClient;
import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.setting.BoolSetting;
import com.astralclient.util.Gfx;
import com.astralclient.util.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;

public class WatermarkModule extends HudModule {
    private final BoolSetting gradient = this.add(new BoolSetting("gradient", true));
    private final BoolSetting showVersion = this.add(new BoolSetting("showVersion", false));
    private static final String NAME = "Astral Client";
    private Ui.Gradient gradientName;
    private String versionText;

    public WatermarkModule() {
        super("watermark", Category.HUD, true, 0, 0, 0, 0, false);
        this.updateInterval = 1000;
    }

    @Override
    protected void refresh(MinecraftClient mc) {
        if (this.gradientName == null) {
            this.gradientName = new Ui.Gradient(mc.textRenderer, "Astral Client");
            this.versionText = " " + AstralClient.VERSION;
        }

        this.width = 20 + mc.textRenderer.getStringWidth("Astral Client") + 4;
        if (this.showVersion.get()) {
            this.width = this.width + mc.textRenderer.getStringWidth(this.versionText);
        }

        this.height = 18;
    }

    @Override
    public void render(TextRenderer tr, MinecraftClient mc) {
        Gfx.texture(AstralClient.LOGO, 1, 1, 16, 16);
        int tx = 20;
        if (this.gradientName != null) {
            if (this.gradient.get()) {
                this.gradientName.draw(tr, tx, 5, this.shadowOn());
            } else {
                this.text(tr, "Astral Client", tx, 5, this.color.get());
            }

            tx += this.gradientName.width;
            if (this.showVersion.get()) {
                this.text(tr, this.versionText, tx, 5, -7501648);
            }
        }
    }
}
