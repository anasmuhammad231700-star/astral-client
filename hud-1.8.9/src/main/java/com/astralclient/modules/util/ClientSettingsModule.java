package com.astralclient.modules.util;

import com.astralclient.AstralClient;
import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.ModeSetting;
import com.astralclient.setting.NumberSetting;
import com.astralclient.setting.KeySetting;
import com.astralclient.setting.Setting;
import com.astralclient.setting.StringSetting;

public class ClientSettingsModule extends Module {
    /** Favorite module ids (comma separated), toggled with the star on each mod card. Hidden from the settings page. */
    public final StringSetting favorites = (StringSetting) this.add((Setting) new StringSetting("favorites", "", 4096).hide());
    public final BoolSetting animations = this.add(new BoolSetting("animations", true));
    /** v1.1 home: smooth Inter font in the Astral menus (off = vanilla pixel font) */
    public final BoolSetting smoothFont = this.add(new BoolSetting("smoothFont", true));
    public final BoolSetting smoothScroll = this.add(new BoolSetting("smoothScroll", true));
    public final BoolSetting menuHub = this.add(new BoolSetting("menuHub", true));
    public final KeySetting menuKey = this.add(new KeySetting("menuKey", AstralClient.MENU_KEY));
    public final KeySetting emoteKey = this.add(new KeySetting("emoteKey", AstralClient.EMOTE_KEY));
    public final BoolSetting emoteCamera = this.add(new BoolSetting("emoteCamera", true));
    // v1.1 menu settings
    public final ModeSetting menuScale = this.add(new ModeSetting("menuScale", 0, "scaleNormal", "scaleSmall", "scaleLarge"));
    public final ColorSetting accent = this.add(new ColorSetting("accentColor", ColorSetting.INDIGO));
    public final BoolSetting chromaAccent = this.add(new BoolSetting("chromaAccent", false));
    public final NumberSetting chromaSpeed = this.add(new NumberSetting("chromaSpeed", 1.0, 0.2, 5.0, 0.1).suffix("x"));
    public final BoolSetting hudShadow = this.add(new BoolSetting("hudTextShadow", true));
    /** v1.5: same client options as 1.21.11 / 26.4 */
    public final BoolSetting titleBranding = this.add(new BoolSetting("titleBranding", true));
    public final BoolSetting cardDescriptions = this.add(new BoolSetting("cardDescriptions", true));
    public final BoolSetting customMainMenu = this.add(new BoolSetting("customMainMenu", true));
    public final ModeSetting menuBackground = this.add(new ModeSetting("menuBackground", 0, "bgNebula", "bgNight", "bgObsidian", "bgGradient", "bgVanilla"));
    public final BoolSetting menuParallax = this.add(new BoolSetting("menuParallax", true));
    /** v1.6: write the multiplayer server host into astral/status.json (Discord Rich Presence / friends) */
    public final BoolSetting showServerStatus = this.add(new BoolSetting("showServerStatus", true));
    /** v1.6: pause modules that Hypixel's Allowed Modifications policy does not allow while connected to Hypixel */
    public final BoolSetting hypixelSafe = this.add(new BoolSetting("hypixelSafe", true));
    /** v1.6.4: vanilla Options screens drawn with the Astral design system (all vanilla options kept) */
    public final BoolSetting astralOptionsScreen = this.add(new BoolSetting("astralOptionsScreen", true));
    /** v1.6.4: Astral startup screen instead of the Mojang logo */
    public final BoolSetting astralLoadingScreen = this.add(new BoolSetting("astralLoadingScreen", true));

    public ClientSettingsModule() {
        super("client", Category.UTILITY, true);
    }

    @Override
    public boolean listed() {
        return false;
    }

    public float menuScaleFactor() {
        switch (this.menuScale.index()) {
            case 1:
                return 0.85F;
            case 2:
                return 1.2F;
            default:
                return 1.0F;
        }
    }

    /** The accent as opaque ARGB: the saved colour, or a slow hue cycle when Chroma accent is on. */
    public int accentArgb() {
        if (!this.chromaAccent.get()) {
            return this.accent.get() | 0xFF000000;
        }

        double t = System.nanoTime() / 1.0E9 * 0.08 * this.chromaSpeed.get();
        float h = (float)(t - Math.floor(t));
        float r = Math.abs(h * 6.0F - 3.0F) - 1.0F;
        float g = 2.0F - Math.abs(h * 6.0F - 2.0F);
        float b = 2.0F - Math.abs(h * 6.0F - 4.0F);
        r = 1.0F - 0.55F + 0.55F * Math.max(0.0F, Math.min(1.0F, r));
        g = 1.0F - 0.55F + 0.55F * Math.max(0.0F, Math.min(1.0F, g));
        b = 1.0F - 0.55F + 0.55F * Math.max(0.0F, Math.min(1.0F, b));
        return 0xFF000000 | Math.round(r * 255.0F) << 16 | Math.round(g * 255.0F) << 8 | Math.round(b * 255.0F);
    }

    /** Puts every client setting except the key binds and favourites back to its default. */
    public void resetToDefaults() {
        for (Setting s : this.settings) {
            if (s != this.enabled && s != this.favorites && !(s instanceof KeySetting)) {
                s.reset();
            }
        }
    }
}
