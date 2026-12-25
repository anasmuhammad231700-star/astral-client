package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.NumberSetting;

public class PerformanceModule extends Module {
    public final NumberSetting particleCap = this.add(new NumberSetting("particleCap", 1000.0, 100.0, 4000.0, 100.0));
    public final BoolSetting cullEntities = this.add(new BoolSetting("cullEntities", true));
    public final NumberSetting entityDistance = this.add(new NumberSetting("entityDistance", 48.0, 16.0, 128.0, 8.0).suffix("m"));
    public final BoolSetting cullPlayers = this.add(new BoolSetting("cullPlayers", false));
    public final BoolSetting cullTiles = this.add(new BoolSetting("cullTiles", true));
    public final NumberSetting tileDistance = this.add(new NumberSetting("tileDistance", 40.0, 16.0, 64.0, 4.0).suffix("m"));
    public final BoolSetting noFog = this.add(new BoolSetting("noFog", false));
    public final BoolSetting menuFpsCap = this.add(new BoolSetting("menuFpsCap", true));
    public final NumberSetting menuFps = this.add(new NumberSetting("menuFps", 60.0, 15.0, 144.0, 5.0));
    public final NumberSetting chunkBudget = this.add(new NumberSetting("chunkBudget", 0.0, 0.0, 16.0, 1.0).suffix("ms"));

    public PerformanceModule() {
        super("performance", Category.PERFORMANCE, false);
    }
}
