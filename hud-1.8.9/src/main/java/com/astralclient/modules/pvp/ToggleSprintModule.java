package com.astralclient.modules.pvp;

import com.astralclient.AstralClient;
import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import com.astralclient.render.HudRenderer;
import com.astralclient.setting.BoolSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;

public class ToggleSprintModule extends TextHudModule {
    public final BoolSetting toggleSprint = this.add(new BoolSetting("toggleSprint", true));
    public final BoolSetting toggleSneak = this.add(new BoolSetting("toggleSneak", false));
    private final BoolSetting showText = this.add(new BoolSetting("showText", true));
    public static boolean sprintOn;
    public static boolean sneakOn;
    public static KeyBinding sprintKey;
    public static KeyBinding sneakKey;
    private String sprintToggled;
    private String sneakToggled;
    private String sprintHeld;
    private String sneakHeld;
    private int lang = -1;

    public ToggleSprintModule() {
        super("togglesprint", Category.PVP, false, 0, 2, 0, 0);
        this.updateInterval = 100;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        sprintKey = mc.options.sprintKey;
        sneakKey = mc.options.sneakKey;
        if (this.toggleSprint.get()) {
            while (sprintKey.wasPressed()) {
                sprintOn = !sprintOn;
            }
        } else {
            sprintOn = false;
        }

        if (this.toggleSneak.get()) {
            while (sneakKey.wasPressed()) {
                sneakOn = !sneakOn;
            }
        } else {
            sneakOn = false;
        }

        if (mc.player == null) {
            sprintOn = false;
            sneakOn = false;
        }
    }

    @Override
    public void onDisable() {
        sprintOn = false;
        sneakOn = false;
    }

    public static boolean forced(Object key) {
        return sprintOn && key == sprintKey || sneakOn && key == sneakKey;
    }

    @Override
    protected String compute(MinecraftClient mc) {
        if (this.sprintToggled == null || this.lang != AstralClient.langStamp) {
            this.lang = AstralClient.langStamp;
            this.sprintToggled = AstralClient.tr("astralclient.hud.sprintToggled");
            this.sneakToggled = AstralClient.tr("astralclient.hud.sneakToggled");
            this.sprintHeld = AstralClient.tr("astralclient.hud.sprintHeld");
            this.sneakHeld = AstralClient.tr("astralclient.hud.sneakHeld");
        }

        if (HudRenderer.editing) {
            return this.sprintToggled;
        } else if (!this.showText.get() || mc.player == null) {
            return "";
        } else if (sneakOn) {
            return this.sneakToggled;
        } else if (mc.player.isSneaking()) {
            return this.sneakHeld;
        } else if (sprintOn) {
            return this.sprintToggled;
        } else {
            return mc.player.isSprinting() ? this.sprintHeld : "";
        }
    }

    @Override
    public boolean shouldRender(MinecraftClient mc) {
        return !this.text.isEmpty();
    }
}
