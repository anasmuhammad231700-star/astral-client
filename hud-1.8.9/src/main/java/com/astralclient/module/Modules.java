package com.astralclient.module;

import com.astralclient.modules.hud.StatsModule;
import com.astralclient.modules.hud.LightLevelModule;
import com.astralclient.modules.hud.VanillaHudModule;
import com.astralclient.modules.pvp.LowHealthModule;
import com.astralclient.modules.pvp.HitDelayFixModule;
import com.astralclient.modules.pvp.MouseDelayFixModule;
import com.astralclient.modules.visual.MotionBlurModule;
import com.astralclient.modules.visual.WavyCapesModule;
import com.astralclient.modules.visual.ClearWaterModule;
import com.astralclient.modules.visual.NoVignetteModule;
import com.astralclient.modules.visual.NoPumpkinModule;
import com.astralclient.modules.util.BorderlessModule;

import com.astralclient.modules.hud.ArmorModule;
import com.astralclient.modules.hud.BossBarModule;
import com.astralclient.modules.hud.ClockModule;
import com.astralclient.modules.hud.CompassModule;
import com.astralclient.modules.hud.CooldownsModule;
import com.astralclient.modules.hud.CoordinatesModule;
import com.astralclient.modules.hud.CpsModule;
import com.astralclient.modules.hud.DayCounterModule;
import com.astralclient.modules.hud.DirectionHudModule;
import com.astralclient.modules.hud.FpsModule;
import com.astralclient.modules.hud.ItemCounterModule;
import com.astralclient.modules.hud.ItemTrackerModule;
import com.astralclient.modules.hud.KeystrokesModule;
import com.astralclient.modules.hud.MemoryModule;
import com.astralclient.modules.hud.PackDisplayModule;
import com.astralclient.modules.hud.PingModule;
import com.astralclient.modules.hud.PlaytimeModule;
import com.astralclient.modules.hud.PotionCounterModule;
import com.astralclient.modules.hud.PotionEffectsModule;
import com.astralclient.modules.hud.SaturationModule;
import com.astralclient.modules.hud.ScoreboardModule;
import com.astralclient.modules.hud.ServerAddressModule;
import com.astralclient.modules.hud.SpeedModule;
import com.astralclient.modules.hud.StopwatchModule;
import com.astralclient.modules.hud.TitlesModule;
import com.astralclient.modules.hud.WatermarkModule;
import com.astralclient.modules.hypixel.AutoTipModule;
import com.astralclient.modules.pvp.ComboCounterModule;
import com.astralclient.modules.pvp.CrosshairModule;
import com.astralclient.modules.pvp.HitColorModule;
import com.astralclient.modules.pvp.LowFireModule;
import com.astralclient.modules.pvp.NoHurtCamModule;
import com.astralclient.modules.pvp.ParticlesModule;
import com.astralclient.modules.pvp.ReachDisplayModule;
import com.astralclient.modules.pvp.ToggleSprintModule;
import com.astralclient.modules.util.AutoGGModule;
import com.astralclient.modules.util.AutoTextModule;
import com.astralclient.modules.util.ChatTweaksModule;
import com.astralclient.modules.util.ClientSettingsModule;
import com.astralclient.modules.util.FreelookModule;
import com.astralclient.modules.util.NickHiderModule;
import com.astralclient.modules.util.ScreenshotHelperModule;
import com.astralclient.modules.util.ScrollTooltipsModule;
import com.astralclient.modules.util.SnaplookModule;
import com.astralclient.modules.util.TabEditorModule;
import com.astralclient.modules.util.WaypointsModule;
import com.astralclient.modules.util.ZoomModule;
import com.astralclient.modules.visual.BlockOutlineModule;
import com.astralclient.modules.visual.ChunkBordersModule;
import com.astralclient.modules.visual.FovModule;
import com.astralclient.modules.visual.FullbrightModule;
import com.astralclient.modules.visual.HitboxModule;
import com.astralclient.modules.visual.ItemPhysicsModule;
import com.astralclient.modules.visual.Items2DModule;
import com.astralclient.modules.visual.MenuBlurModule;
import com.astralclient.modules.visual.NametagModule;
import com.astralclient.modules.visual.OldAnimationsModule;
import com.astralclient.modules.visual.PerformanceModule;
import com.astralclient.modules.visual.ShinyPotsModule;
import com.astralclient.modules.visual.TimeChangerModule;
import com.astralclient.modules.visual.TntTimerModule;
import com.astralclient.modules.visual.WeatherChangerModule;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class Modules {
    public static final WatermarkModule WATERMARK = new WatermarkModule();
    public static final FpsModule FPS = new FpsModule();
    public static final CpsModule CPS = new CpsModule();
    public static final KeystrokesModule KEYSTROKES = new KeystrokesModule();
    public static final CoordinatesModule COORDS = new CoordinatesModule();
    public static final ArmorModule ARMOR = new ArmorModule();
    public static final PotionEffectsModule POTIONS = new PotionEffectsModule();
    public static final PingModule PING = new PingModule();
    public static final ServerAddressModule SERVER = new ServerAddressModule();
    public static final ClockModule CLOCK = new ClockModule();
    public static final MemoryModule MEMORY = new MemoryModule();
    public static final SpeedModule SPEED = new SpeedModule();
    public static final PlaytimeModule PLAYTIME = new PlaytimeModule();
    public static final DayCounterModule DAY = new DayCounterModule();
    public static final SaturationModule SATURATION = new SaturationModule();
    public static final ItemCounterModule ITEMS = new ItemCounterModule();
    public static final PackDisplayModule PACK = new PackDisplayModule();
    public static final CompassModule COMPASS = new CompassModule();
    public static final ScoreboardModule SCOREBOARD = new ScoreboardModule();
    public static final ToggleSprintModule TOGGLE_SPRINT = new ToggleSprintModule();
    public static final CrosshairModule CROSSHAIR = new CrosshairModule();
    public static final HitColorModule HIT_COLOR = new HitColorModule();
    public static final NoHurtCamModule NO_HURT_CAM = new NoHurtCamModule();
    public static final LowFireModule LOW_FIRE = new LowFireModule();
    public static final ParticlesModule PARTICLES = new ParticlesModule();
    public static final ReachDisplayModule REACH = new ReachDisplayModule();
    public static final ComboCounterModule COMBO = new ComboCounterModule();
    public static final FullbrightModule FULLBRIGHT = new FullbrightModule();
    public static final BlockOutlineModule BLOCK_OUTLINE = new BlockOutlineModule();
    public static final TimeChangerModule TIME = new TimeChangerModule();
    public static final WeatherChangerModule WEATHER = new WeatherChangerModule();
    public static final NametagModule NAMETAG = new NametagModule();
    public static final TntTimerModule TNT = new TntTimerModule();
    public static final PerformanceModule PERFORMANCE = new PerformanceModule();
    public static final com.astralclient.modules.perf.FpsBoostModule FPS_BOOST = new com.astralclient.modules.perf.FpsBoostModule();
    public static final ZoomModule ZOOM = new ZoomModule();
    public static final FreelookModule FREELOOK = new FreelookModule();
    public static final ChatTweaksModule CHAT = new ChatTweaksModule();
    public static final AutoGGModule AUTO_GG = new AutoGGModule();
    public static final NickHiderModule NICK = new NickHiderModule();
    public static final ScreenshotHelperModule SCREENSHOT = new ScreenshotHelperModule();
    public static final WaypointsModule WAYPOINTS = new WaypointsModule();
    public static final BossBarModule BOSS_BAR = new BossBarModule();
    public static final CooldownsModule COOLDOWNS = new CooldownsModule();
    public static final DirectionHudModule DIRECTION = new DirectionHudModule();
    public static final PotionCounterModule POTION_COUNTER = new PotionCounterModule();
    public static final StopwatchModule STOPWATCH = new StopwatchModule();
    public static final ItemTrackerModule ITEM_TRACKER = new ItemTrackerModule();
    public static final TitlesModule TITLES = new TitlesModule();
    public static final OldAnimationsModule OLD_ANIMATIONS = new OldAnimationsModule();
    public static final MenuBlurModule MENU_BLUR = new MenuBlurModule();
    public static final ItemPhysicsModule ITEM_PHYSICS = new ItemPhysicsModule();
    public static final Items2DModule ITEMS_2D = new Items2DModule();
    public static final ShinyPotsModule SHINY_POTS = new ShinyPotsModule();
    public static final FovModule FOV = new FovModule();
    public static final HitboxModule HITBOX = new HitboxModule();
    public static final ChunkBordersModule CHUNK_BORDERS = new ChunkBordersModule();
    public static final SnaplookModule SNAPLOOK = new SnaplookModule();
    public static final AutoTextModule AUTO_TEXT = new AutoTextModule();
    public static final TabEditorModule TAB_EDITOR = new TabEditorModule();
    public static final ScrollTooltipsModule SCROLL_TOOLTIPS = new ScrollTooltipsModule();
    public static final AutoTipModule AUTO_TIP = new AutoTipModule();
    public static final ClientSettingsModule CLIENT = new ClientSettingsModule();
    public static final StatsModule STATS = new StatsModule();
    public static final LightLevelModule LIGHT_LEVEL = new LightLevelModule();
    public static final VanillaHudModule VANILLA_HUD = new VanillaHudModule();
    public static final LowHealthModule LOW_HEALTH = new LowHealthModule();
    public static final HitDelayFixModule HIT_DELAY_FIX = new HitDelayFixModule();
    public static final MouseDelayFixModule MOUSE_DELAY_FIX = new MouseDelayFixModule();
    public static final MotionBlurModule MOTION_BLUR = new MotionBlurModule();
    public static final ClearWaterModule CLEAR_WATER = new ClearWaterModule();
    public static final NoVignetteModule NO_VIGNETTE = new NoVignetteModule();
    public static final NoPumpkinModule NO_PUMPKIN = new NoPumpkinModule();
    public static final WavyCapesModule WAVY_CAPES = new WavyCapesModule();
    public static final BorderlessModule BORDERLESS = new BorderlessModule();
    public static final com.astralclient.modules.pvp.MatchStatsModule MATCH_STATS = new com.astralclient.modules.pvp.MatchStatsModule();
    public static final com.astralclient.modules.hypixel.HypixelStatsModule HYPIXEL_STATS = new com.astralclient.modules.hypixel.HypixelStatsModule();
    public static final List<Module> ALL;
    public static final List<HudModule> HUD;

    private Modules() {
    }

    public static Module byId(String id) {
        for (Module m : ALL) {
            if (m.id.equals(id)) {
                return m;
            }
        }

        return null;
    }

    static {
        List<Module> all = new ArrayList<>(
            Arrays.asList(
                WATERMARK,
                FPS,
                CPS,
                KEYSTROKES,
                COORDS,
                ARMOR,
                POTIONS,
                PING,
                SERVER,
                CLOCK,
                MEMORY,
                SPEED,
                PLAYTIME,
                DAY,
                SATURATION,
                ITEMS,
                PACK,
                COMPASS,
                SCOREBOARD,
                TOGGLE_SPRINT,
                CROSSHAIR,
                HIT_COLOR,
                NO_HURT_CAM,
                LOW_FIRE,
                PARTICLES,
                REACH,
                COMBO,
                FULLBRIGHT,
                BLOCK_OUTLINE,
                TIME,
                WEATHER,
                NAMETAG,
                TNT,
                PERFORMANCE,
                FPS_BOOST,
                ZOOM,
                FREELOOK,
                CHAT,
                AUTO_GG,
                NICK,
                SCREENSHOT,
                WAYPOINTS,
                BOSS_BAR,
                COOLDOWNS,
                DIRECTION,
                POTION_COUNTER,
                STOPWATCH,
                ITEM_TRACKER,
                TITLES,
                OLD_ANIMATIONS,
                MENU_BLUR,
                ITEM_PHYSICS,
                ITEMS_2D,
                SHINY_POTS,
                FOV,
                HITBOX,
                CHUNK_BORDERS,
                SNAPLOOK,
                AUTO_TEXT,
                TAB_EDITOR,
                SCROLL_TOOLTIPS,
                AUTO_TIP,
                STATS,
                LIGHT_LEVEL,
                VANILLA_HUD,
                LOW_HEALTH,
                HIT_DELAY_FIX,
                MOUSE_DELAY_FIX,
                MOTION_BLUR,
                CLEAR_WATER,
                NO_VIGNETTE,
                NO_PUMPKIN,
                WAVY_CAPES,
                BORDERLESS,
                MATCH_STATS,
                HYPIXEL_STATS,
                CLIENT
            )
        );
        String[][] icons = new String[][]{
            {"watermark", "star"},
            {"fps", "bolt"},
            {"cps", "mouse"},
            {"keystrokes", "keys"},
            {"coords", "pin"},
            {"armor", "shield"},
            {"potions", "potion"},
            {"ping", "bars"},
            {"server", "list"},
            {"clock", "clock"},
            {"memory", "chip"},
            {"speed", "speed"},
            {"playtime", "timer"},
            {"daycounter", "sun"},
            {"saturation", "drop"},
            {"itemcounter", "arrow"},
            {"pack", "layers"},
            {"compass", "compass"},
            {"scoreboard", "list"},
            {"togglesprint", "speed"},
            {"crosshair", "cross"},
            {"hitcolor", "heart"},
            {"nohurtcam", "camera"},
            {"lowfire", "fire"},
            {"particles", "star"},
            {"reach", "arrow"},
            {"combo", "sword"},
            {"fullbright", "sun"},
            {"blockoutline", "box"},
            {"timechanger", "clock"},
            {"weatherchanger", "cloud"},
            {"nametag", "tag"},
            {"tnttimer", "fire"},
            {"performance", "bolt"},
            {"fpsboost", "bolt"},
            {"zoom", "eye"},
            {"freelook", "eye"},
            {"chat", "chat"},
            {"autogg", "chat"},
            {"nickhider", "person"},
            {"screenshot", "camera"},
            {"waypoints", "map"},
            {"bossbar", "crown"},
            {"cooldowns", "timer"},
            {"direction", "dir"},
            {"potioncounter", "potion"},
            {"stopwatch", "timer"},
            {"itemtracker", "box"},
            {"titles", "text"},
            {"oldanimations", "sword"},
            {"menublur", "blur"},
            {"itemphysics", "drop"},
            {"items2d", "layers"},
            {"shinypots", "potion"},
            {"fov", "eye"},
            {"hitbox", "box"},
            {"chunkborders", "grid"},
            {"snaplook", "camera"},
            {"autotext", "text"},
            {"tabeditor", "list"},
            {"scrolltooltips", "list"},
            {"autotip", "heart"},
            {"stats", "sword"},
            {"lightlevel", "sun"},
            {"vanillahud", "layers"},
            {"lowhealth", "heart"},
            {"hitdelayfix", "sword"},
            {"mousedelayfix", "mouse"},
            {"motionblur", "blur"},
            {"clearwater", "drop"},
            {"novignette", "eye"},
            {"nopumpkin", "eye"},
            {"wavycapes", "cape"},
            {"borderless", "layers"},
            {"matchstats", "sword"},
            {"hypixelstats", "crown"}
        };

        for (String[] ic : icons) {
            for (Module m : all) {
                if (m.id.equals(ic[0])) {
                    m.withIcon(ic[1]);
                }
            }
        }

        List<HudModule> hud = new ArrayList<>();

        for (Module mx : all) {
            if (mx instanceof HudModule) {
                hud.add((HudModule)mx);
            }
        }

        for (Module mt : all) {
            mt.addToggleKey();
        }

        ALL = Collections.unmodifiableList(all);
        HUD = Collections.unmodifiableList(hud);
    }
}
