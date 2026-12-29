package com.astralclient;

import com.astralclient.config.AstralConfig;
import com.astralclient.cosmetics.Emotes;
import com.astralclient.module.Module;
import com.astralclient.module.Modules;
import com.astralclient.modules.hud.StopwatchModule;
import com.astralclient.modules.util.AutoTextModule;
import com.astralclient.modules.util.FreelookModule;
import com.astralclient.modules.util.SnaplookModule;
import com.astralclient.modules.util.ZoomModule;
import com.astralclient.modules.visual.ChunkBordersModule;
import com.astralclient.modules.visual.NametagModule;
import com.astralclient.screen.AstralMenuScreen;
import com.astralclient.screen.EmoteWheelScreen;
import com.astralclient.util.Gfx;
import com.astralclient.util.Ui;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.legacyfabric.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.legacyfabric.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.legacyfabric.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.legacyfabric.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.legacyfabric.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.util.Identifier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class AstralClient implements ClientModInitializer {
    public static final String MOD_ID = "astralclient";
    public static final Logger LOGGER = LogManager.getLogger("Astral Client");
    /** The in-game logo (menus, home screen, HUD editor). Swap this one path for a new mark (work/branding/v1.1/ingame/). */
    public static final String LOGO_PATH = "textures/gui/astral_mark.png";
    public static final Identifier LOGO = new Identifier("astralclient", LOGO_PATH);
    public static final String VERSION = readVersion();
    public static final String WINDOW_TITLE = "Astral Client 1.8.9";
    public static final KeyBinding MENU_KEY = new KeyBinding("key.astralclient.menu", 54, "key.categories.astralclient");
    public static final KeyBinding EMOTE_KEY = new KeyBinding("key.astralclient.emote", 48, "key.categories.astralclient");
    public static int langStamp;
    private static String lastLang;
    private static boolean keysApplied;
    private static boolean[] toggleWas = new boolean[0];
    private static float tickDelta;
    private static String titleHint;
    private static int titleLang = -1;

    private static String readVersion() {
        try {
            ModContainer c = FabricLoader.getInstance().getModContainer("astralclient").orElse(null);
            if (c != null) {
                return c.getMetadata().getVersion().getFriendlyString().replaceAll("-mc.*$", "");
            }
        } catch (Throwable var1) {
        }

        return "0.3.0";
    }

    @Override
    public void onInitializeClient() {
        KeyBindingHelper.registerKeyBinding(MENU_KEY);
        KeyBindingHelper.registerKeyBinding(ZoomModule.KEY);
        KeyBindingHelper.registerKeyBinding(FreelookModule.KEY);
        KeyBindingHelper.registerKeyBinding(EMOTE_KEY);
        KeyBindingHelper.registerKeyBinding(SnaplookModule.KEY);
        KeyBindingHelper.registerKeyBinding(NametagModule.KEY);
        KeyBindingHelper.registerKeyBinding(ChunkBordersModule.KEY);
        KeyBindingHelper.registerKeyBinding(StopwatchModule.KEY);
        KeyBindingHelper.registerKeyBinding(StopwatchModule.RESET);

        for (KeyBinding k : AutoTextModule.KEYS) {
            KeyBindingHelper.registerKeyBinding(k);
        }

        AstralConfig.load();
        com.astralclient.bench.Benchmark.initFromFlag();
        ClientTickEvents.END_CLIENT_TICK.register(new EndTick() {
            public void onEndTick(MinecraftClient client) {
                AstralClient.tick(client);
            }
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(new ClientStopping() {
            public void onClientStopping(MinecraftClient client) {
                AstralConfig.save();
            }
        });
        com.astralclient.data.SessionFile.writeStartup();
        LOGGER.info("Astral Client {} (1.8.9) caricato: {} moduli", VERSION, Modules.ALL.size());
    }

    public static String tr(String key) {
        return I18n.translate(key);
    }

    public static float tickDelta() {
        return tickDelta;
    }

    public static void setTickDelta(float d) {
        tickDelta = d;
    }

    private static void tick(MinecraftClient mc) {
        if (mc.options != null) {
            if (!keysApplied) {
                keysApplied = true;
                AstralConfig.applyKeys();
            }

            String lang = mc.options.language;
            if (lang != null && !lang.equals(lastLang)) {
                lastLang = lang;
                langStamp++;
            }
        }

        while (MENU_KEY.wasPressed()) {
            if (mc.currentScreen == null) {
                // come Lunar: prima la schermata home (Mods / Cosmetici / Impostazioni / Profilo), disattivabile
                mc.setScreen(com.astralclient.module.Modules.CLIENT.menuHub.get()
                    ? new com.astralclient.screen.HomeScreen(null)
                    : new AstralMenuScreen(null));
            }
        }

        // per-module toggle keys (unbound by default): edge-detected every tick, acted on only in game
        java.util.List<Module> all = com.astralclient.module.Modules.ALL;
        if (toggleWas.length != all.size()) {
            toggleWas = new boolean[all.size()];
        }

        for (int i = 0; i < all.size(); i++) {
            Module m = all.get(i);
            com.astralclient.setting.KeySetting tk = m.toggleKey;
            boolean down = tk != null && tk.binding.getCode() != 0 && tk.isDown();
            if (down && !toggleWas[i] && mc.currentScreen == null && mc.player != null) {
                m.toggle();
                AstralConfig.save();
                mc.inGameHud.setOverlayMessage(m.name() + ": " + net.minecraft.client.resource.language.I18n.translate(m.isEnabled() ? "astralclient.menu.enabled" : "astralclient.menu.disabled"), false);
            }

            toggleWas[i] = down;
        }

        while (EMOTE_KEY.wasPressed()) {
            if (mc.currentScreen == null && mc.player != null) {
                mc.setScreen(new EmoteWheelScreen(true));
            }
        }

        Emotes.tick(mc);
        com.astralclient.network.AstralNetwork.tick(mc);
        com.astralclient.cosmetics.AuraParticles.tick(mc);

        // v1.6: Hypixel safe first (pauses modules before they tick), then the launcher files and the benchmark
        com.astralclient.hypixel.HypixelSafe.tick(mc);
        com.astralclient.data.StatusFile.tick(mc);
        com.astralclient.data.SessionFile.tick(mc);
        com.astralclient.bench.Benchmark.tick(mc);
        for (Module m : Modules.ALL) {
            if (m.isEnabled() || m.tickAlways()) {
                m.onTick(mc);
            }
        }

        com.astralclient.util.MenuKeyGuard.tickTitle(mc);
        com.astralclient.util.MenuKeyGuard.tickOpen(mc);
        if (V16Test.ENABLED) {
            V16Test.tick(mc);
        } else if (DevSmokeTest.ON) {
            DevSmokeTest.tick(mc);
        }
    }

    public static void renderTitleBranding(MinecraftClient mc) {
        TextRenderer tr = mc.textRenderer;
        if (titleHint == null || titleLang != langStamp) {
            titleLang = langStamp;
            titleHint = "v" + VERSION + " - " + tr("astralclient.title.hint");
        }

        int nameW = (int)(tr.getStringWidth("Astral Client") * 1.25F);
        int w = 30 + Math.max(nameW, tr.getStringWidth(titleHint)) + 6;
        Gfx.fill(2, 2, 2 + w, 28, -1341716977);
        Ui.gradientBar(2, 27, 2 + w, 28);
        Gfx.texture(LOGO, 5, 4, 20, 20);
        Gfx.push();
        Gfx.translate(30.0F, 5.0F);
        Gfx.scale(1.25F);
        int x = Ui.gradientText(tr, "Astral", 0, 0, true);
        Gfx.text(tr, " Client", x, 0, -1, true);
        Gfx.pop();
        Gfx.text(tr, titleHint, 30, 17, -4609793, false);
    }
}
