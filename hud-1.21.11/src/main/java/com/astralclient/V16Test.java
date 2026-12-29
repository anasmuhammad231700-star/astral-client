package com.astralclient;

import com.astralclient.bench.Benchmark;
import com.astralclient.hypixel.HypixelSafe;
import com.astralclient.module.Modules;
import com.astralclient.screen.AstralMenuScreen;
import com.astralclient.screen.BenchmarkResultScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * Development-only v1.6 in-game test driver (-Dastral.v16test=true; never active in normal play). Creates a flat
 * world and walks through the v1.6 screens, logging "[V16] <step>" markers that the external harness
 * (work/v16mods/run16.sh) waits for before taking real X screenshots and sending real XTest keys / clicks.
 * Run it together with -Dastral.benchmark=<s> to exercise the JVM-flag benchmark path first.
 */
public final class V16Test {
   public static final boolean ENABLED = Boolean.getBoolean("astral.v16test");
   private static int phase;
   private static int t;

   private V16Test() {
   }

   private static void step(String name) {
      AstralClient.LOGGER.info("[V16] {}", name);
   }

   private static void next() {
      phase++;
      t = 0;
   }

   public static void tick(Minecraft mc) {
      t++;
      try {
         switch (phase) {
            case 0 -> {
               if ((mc.screen instanceof TitleScreen || mc.screen instanceof com.astralclient.screen.AstralTitleScreen) && t > 60) {
                  Modules.CROSSHAIR.enabled.set(true);
                  Modules.CROSSHAIR.dynamic.set(true);
                  Modules.KEYSTROKES.enabled.set(true);
                  Modules.CPS.enabled.set(true);
                  step("title");
                  LevelSettings ls = new LevelSettings("AstralV16", GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                     new GameRules(FeatureFlags.DEFAULT_FLAGS), WorldDataConfiguration.DEFAULT);
                  mc.createWorldOpenFlows().createFreshLevel("AstralV16_" + System.currentTimeMillis(), ls, new WorldOptions(4242L, false, false),
                     reg -> reg.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen());
                  next();
               }
            }
            case 1 -> {
               // benchmark armed by the JVM flag starts by itself once the world is shown; wait for its result screen
               if (mc.screen instanceof BenchmarkResultScreen && t > 2) {
                  step("bench-result");
                  next();
               } else if (Benchmark.phase() == Benchmark.Phase.RUNNING && t % 200 == 0) {
                  step("bench-running");
               } else if (Benchmark.phase() == Benchmark.Phase.IDLE && mc.player != null && mc.screen == null && t > 200) {
                  step("no-benchmark");
                  next();
               } else if (t > 6000) {
                  step("FAILED world/benchmark timeout");
                  mc.stop();
               }
            }
            case 2 -> {
               if (t == 100) {
                  mc.setScreen(null);
               } else if (t == 140) {
                  step("world-keystrokes");
               } else if (t == 400) {
                  mc.setScreen(new AstralMenuScreen(null, Modules.CROSSHAIR));
               } else if (t == 460) {
                  step("menu-crosshair");
               } else if (t == 560) {
                  mc.setScreen(new AstralMenuScreen(null, Modules.KEYSTROKES));
               } else if (t == 620) {
                  step("menu-keystrokes");
               } else if (t == 720) {
                  AstralMenuScreen s = new AstralMenuScreen(null, AstralMenuScreen.Tab.SETTINGS);
                  mc.setScreen(s);
               } else if (t == 740) {
                  scrollMenu(mc, 330.0F);
               } else if (t == 800) {
                  step("menu-tools");
               } else if (t == 900) {
                  mc.setScreen(null);
                  HypixelSafe.testHost = "mc.hypixel.net";
               } else if (t == 930) {
                  step("hypixel-on " + HypixelSafe.active() + " paused=" + HypixelSafe.disabledIds());
               } else if (t == 1000) {
                  HypixelSafe.testHost = null;
               } else if (t == 1030) {
                  step("hypixel-off " + HypixelSafe.active());
               } else if (t == 1100) {
                  step("done");
               }
            }
            default -> {
            }
         }
      } catch (Throwable e) {
         AstralClient.LOGGER.error("[V16] FAILED", e);
      }
   }

   /** Scrolls the open Astral menu's content (test only, via its private scroll fields). */
   private static void scrollMenu(Minecraft mc, float y) {
      try {
         Object s = mc.screen;
         for (String f : new String[]{"scrollTarget", "scroll"}) {
            java.lang.reflect.Field fld = AstralMenuScreen.class.getDeclaredField(f);
            fld.setAccessible(true);
            fld.setFloat(s, y);
         }
      } catch (Throwable e) {
         AstralClient.LOGGER.warn("[V16] scroll failed: {}", e.toString());
      }
   }
}
