package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.render.HudRenderer;
import com.astralclient.setting.BoolSetting;
import com.astralclient.util.Gfx;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.entity.boss.BossBar;

public class BossBarModule extends HudModule {
    public final BoolSetting hide = this.add(new BoolSetting("hide", false));
    public final BoolSetting showName = this.add(new BoolSetting("showName", true));
    private String name = "";
    private float percent;

    public BossBarModule() {
        super("bossbar", Category.HUD, false, 1, 0, 0, 12, false);
        this.updateInterval = 50;
        this.width = 184;
        this.height = 18;
    }

    @Override
    protected void refresh(MinecraftClient mc) {
        if (!HudRenderer.editing || BossBar.name != null && BossBar.framesToLive > 0) {
            this.name = BossBar.name == null ? "" : BossBar.name;
            this.percent = BossBar.percent;
        } else {
            this.name = "Wither";
            this.percent = 0.7F;
        }

        this.width = 184;
        this.height = this.showName.get() ? 18 : 7;
    }

    @Override
    public boolean shouldRender(MinecraftClient mc) {
        return !this.hide.get() && BossBar.name != null && BossBar.framesToLive > 0;
    }

    @Override
    public void render(TextRenderer tr, MinecraftClient mc) {
        int by = this.showName.get() ? 11 : 1;
        Gfx.region(DrawableHelper.GUI_ICONS_TEXTURE, 1, by, 0, 74, 182, 5);
        int fill = (int)(this.percent * 183.0F);
        if (fill > 0) {
            Gfx.region(DrawableHelper.GUI_ICONS_TEXTURE, 1, by, 0, 79, Math.min(182, fill), 5);
        }

        if (this.showName.get()) {
            this.text(tr, this.name, (this.width - tr.getStringWidth(this.name)) / 2, 1, this.color.get());
        }
    }
}
