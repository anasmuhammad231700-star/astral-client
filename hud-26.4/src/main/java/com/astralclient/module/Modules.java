package com.astralclient.module;

import com.astralclient.modules.hud.ArmorModule;
import com.astralclient.modules.hud.BossBarModule;
import com.astralclient.modules.hud.ClockModule;
import com.astralclient.modules.hud.CompassModule;
import com.astralclient.modules.hud.CooldownsModule;
import com.astralclient.modules.hud.CoordinatesModule;
import com.astralclient.modules.hud.CpsModule;
import com.astralclient.modules.hud.DayCounterModule;
import com.astralclient.modules.hud.DirectionModule;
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
import com.astralclient.modules.pvp.ComboCounterModule;
import com.astralclient.modules.pvp.CrosshairModule;
import com.astralclient.modules.pvp.HitColorModule;
import com.astralclient.modules.pvp.LowFireModule;
import com.astralclient.modules.pvp.LowShieldModule;
import com.astralclient.modules.pvp.NoHurtCamModule;
import com.astralclient.modules.pvp.ParticlesModule;
import com.astralclient.modules.pvp.ReachDisplayModule;
import com.astralclient.modules.pvp.ToggleSprintModule;
import com.astralclient.modules.util.AutoGGModule;
import com.astralclient.modules.util.AutoTextModule;
import com.astralclient.modules.util.ChatTweaksModule;
import com.astralclient.modules.util.FreelookModule;
import com.astralclient.modules.util.NickHiderModule;
import com.astralclient.modules.util.ScreenshotHelperModule;
import com.astralclient.modules.util.ScrollableTooltipsModule;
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
import com.astralclient.modules.visual.NametagModule;
import com.astralclient.modules.visual.OldAnimationsModule;
import com.astralclient.modules.visual.ShinyPotsModule;
import com.astralclient.modules.visual.TimeChangerModule;
import com.astralclient.modules.visual.TntTimerModule;
import com.astralclient.modules.visual.WeatherChangerModule;
import com.astralclient.modules.visual.MotionBlurModule;
import com.astralclient.modules.visual.WavyCapesModule;
import com.astralclient.modules.visual.ClearWaterModule;
import com.astralclient.modules.visual.NoFogModule;
import com.astralclient.modules.visual.NoVignetteModule;
import com.astralclient.modules.visual.NoPumpkinModule;
import com.astralclient.modules.util.NoToastsModule;
import com.astralclient.modules.pvp.LowHealthWarningModule;
import com.astralclient.modules.hud.StatsModule;
import com.astralclient.modules.hud.TotemCounterModule;
import com.astralclient.modules.hud.ArrowCounterModule;
import com.astralclient.modules.hud.ShieldStatusModule;
import com.astralclient.modules.hud.BiomeModule;
import com.astralclient.modules.hud.LightLevelModule;
import com.astralclient.modules.hud.VanillaHudModule;
import com.astralclient.modules.perf.FpsBoostModule;
import com.astralclient.modules.hud.MatchStatsModule;
import com.astralclient.modules.util.BedwarsStatsModule;
import java.util.ArrayList;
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
   public static final BossBarModule BOSS_BAR = new BossBarModule();
   public static final CooldownsModule COOLDOWNS = new CooldownsModule();
   public static final DirectionModule DIRECTION = new DirectionModule();
   public static final TitlesModule TITLES = new TitlesModule();
   public static final PotionCounterModule POTION_COUNTER = new PotionCounterModule();
   public static final StopwatchModule STOPWATCH = new StopwatchModule();
   public static final ItemTrackerModule ITEM_TRACKER = new ItemTrackerModule();
   public static final ToggleSprintModule TOGGLE_SPRINT = new ToggleSprintModule();
   public static final CrosshairModule CROSSHAIR = new CrosshairModule();
   public static final HitColorModule HIT_COLOR = new HitColorModule();
   public static final NoHurtCamModule NO_HURT_CAM = new NoHurtCamModule();
   public static final LowFireModule LOW_FIRE = new LowFireModule();
   public static final LowShieldModule LOW_SHIELD = new LowShieldModule();
   public static final ParticlesModule PARTICLES = new ParticlesModule();
   public static final ReachDisplayModule REACH = new ReachDisplayModule();
   public static final ComboCounterModule COMBO = new ComboCounterModule();
   public static final FullbrightModule FULLBRIGHT = new FullbrightModule();
   public static final BlockOutlineModule BLOCK_OUTLINE = new BlockOutlineModule();
   public static final TimeChangerModule TIME = new TimeChangerModule();
   public static final WeatherChangerModule WEATHER = new WeatherChangerModule();
   public static final NametagModule NAMETAG = new NametagModule();
   public static final TntTimerModule TNT = new TntTimerModule();
   public static final OldAnimationsModule OLD_ANIMATIONS = new OldAnimationsModule();
   public static final ItemPhysicsModule ITEM_PHYSICS = new ItemPhysicsModule();
   public static final Items2DModule ITEMS_2D = new Items2DModule();
   public static final ShinyPotsModule SHINY_POTS = new ShinyPotsModule();
   public static final FovModule FOV = new FovModule();
   public static final HitboxModule HITBOX = new HitboxModule();
   public static final ChunkBordersModule CHUNK_BORDERS = new ChunkBordersModule();
   public static final ZoomModule ZOOM = new ZoomModule();
   public static final FreelookModule FREELOOK = new FreelookModule();
   public static final ChatTweaksModule CHAT = new ChatTweaksModule();
   public static final AutoGGModule AUTO_GG = new AutoGGModule();
   public static final NickHiderModule NICK = new NickHiderModule();
   public static final ScreenshotHelperModule SCREENSHOT = new ScreenshotHelperModule();
   public static final WaypointsModule WAYPOINTS = new WaypointsModule();
   public static final TabEditorModule TAB_EDITOR = new TabEditorModule();
   public static final ScrollableTooltipsModule SCROLL_TOOLTIPS = new ScrollableTooltipsModule();
   public static final AutoTextModule AUTO_TEXT = new AutoTextModule();
   public static final SnaplookModule SNAPLOOK = new SnaplookModule();
   public static final MotionBlurModule MOTION_BLUR = new MotionBlurModule();
   public static final WavyCapesModule WAVY_CAPES = new WavyCapesModule();
   public static final ClearWaterModule CLEAR_WATER = new ClearWaterModule();
   public static final NoFogModule NO_FOG = new NoFogModule();
   public static final NoVignetteModule NO_VIGNETTE = new NoVignetteModule();
   public static final NoPumpkinModule NO_PUMPKIN = new NoPumpkinModule();
   public static final NoToastsModule NO_TOASTS = new NoToastsModule();
   public static final LowHealthWarningModule LOW_HEALTH = new LowHealthWarningModule();
   public static final StatsModule STATS = new StatsModule();
   public static final TotemCounterModule TOTEM_COUNTER = new TotemCounterModule();
   public static final ArrowCounterModule ARROW_COUNTER = new ArrowCounterModule();
   public static final ShieldStatusModule SHIELD_STATUS = new ShieldStatusModule();
   public static final BiomeModule BIOME = new BiomeModule();
   public static final LightLevelModule LIGHT_LEVEL = new LightLevelModule();
   public static final VanillaHudModule VANILLA_HUD = new VanillaHudModule();
   public static final FpsBoostModule FPS_BOOST = new FpsBoostModule();
   /** Modules whose vanilla hooks no longer exist in 26.4. */
   public static final List<Module> UNSUPPORTED = new ArrayList<>(List.of(HIT_COLOR, MOTION_BLUR, TIME));
   public static final MatchStatsModule MATCH_STATS = new MatchStatsModule();
   public static final BedwarsStatsModule BW_STATS = new BedwarsStatsModule();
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
         List.of(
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
            BOSS_BAR,
            COOLDOWNS,
            DIRECTION,
            TITLES,
            POTION_COUNTER,
            STOPWATCH,
            ITEM_TRACKER,
            TOGGLE_SPRINT,
            CROSSHAIR,
            HIT_COLOR,
            NO_HURT_CAM,
            LOW_FIRE,
            LOW_SHIELD,
            PARTICLES,
            REACH,
            COMBO,
            FULLBRIGHT,
            BLOCK_OUTLINE,
            TIME,
            WEATHER,
            NAMETAG,
            TNT,
            OLD_ANIMATIONS,
            ITEM_PHYSICS,
            ITEMS_2D,
            SHINY_POTS,
            FOV,
            HITBOX,
            CHUNK_BORDERS,
            ZOOM,
            FREELOOK,
            CHAT,
            AUTO_GG,
            NICK,
            SCREENSHOT,
            WAYPOINTS,
            TAB_EDITOR,
            SCROLL_TOOLTIPS,
            AUTO_TEXT,
            SNAPLOOK,
            MOTION_BLUR,
            WAVY_CAPES,
            CLEAR_WATER,
            NO_FOG,
            NO_VIGNETTE,
            NO_PUMPKIN,
            NO_TOASTS,
            LOW_HEALTH,
            STATS,
            TOTEM_COUNTER,
            ARROW_COUNTER,
            SHIELD_STATUS,
            BIOME,
            LIGHT_LEVEL,
            VANILLA_HUD,
            FPS_BOOST,
            MATCH_STATS,
            BW_STATS
         )
      );
      // Moduli non disponibili su 26.4 (API di rendering rimosse da Mojang): nascosti dal menu.
      all.removeAll(UNSUPPORTED);
      List<HudModule> hud = new ArrayList<>();

      for (Module m : all) {
         if (m instanceof HudModule h) {
            hud.add(h);
         }
      }

      for (Module m : all) {
         m.addToggleKey();
      }

      ALL = Collections.unmodifiableList(all);
      HUD = Collections.unmodifiableList(hud);
   }
}
