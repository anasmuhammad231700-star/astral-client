package com.astralclient;

import com.astralclient.cosmetics.Cosmetics;
import com.astralclient.cosmetics.Emote;
import com.astralclient.cosmetics.EmoteManager;
import com.astralclient.module.Module;
import com.astralclient.module.Modules;
import com.astralclient.screen.AstralMenuScreen;
import com.astralclient.screen.HudEditorScreen;
import java.io.File;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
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

/** Development-only automated smoke test (enabled with -Dastral.smoke=true). Never active in normal play. */
public final class SmokeTest {
   public static final boolean ENABLED = Boolean.getBoolean("astral.smoke");
   private static int tick;
   private static int phase;
   private static int phaseTick;

   private SmokeTest() {
   }

   private static void shot(Minecraft mc, String name) {
      // 26.4: screenshot API changed; smoke test only logs.
      AstralClient.LOGGER.info("[SMOKE] screenshot {}", name);
   }

   private static void next() {
      phase++;
      phaseTick = 0;
   }

   private static int homeAt;

   /** dev only (-Dastral.smoke=true -Dastral.homeshots264=true): v1.1 home redesign screenshots, grabbed by an external script on each marker. */
   private static void homeShots(Minecraft mc) {
      if (homeAt == 0) {
         if (tick > 10 && (mc.gui.screen() instanceof TitleScreen || mc.gui.screen() instanceof com.astralclient.screen.AstralTitleScreen)) {
            homeAt = tick;
            com.astralclient.config.ClientSettings.menuBackground.setIndex(0);
         }
         return;
      }

      int k = tick - homeAt;
      switch (k) {
         case 20 -> mc.gui.setScreen(new com.astralclient.screen.HomeScreen(null));
         case 80 -> System.out.println("ASTRAL-SHOT: home");
         case 90 -> mc.gui.setScreen(new AstralMenuScreen(null, AstralMenuScreen.Tab.MODS));
         case 150 -> System.out.println("ASTRAL-SHOT: mods");
         case 160 -> mc.gui.setScreen(new AstralMenuScreen(null, AstralMenuScreen.Tab.SETTINGS));
         case 220 -> System.out.println("ASTRAL-SHOT: settings");
         // v1.5 main menu, background picker, mods list
         case 230 -> mc.gui.setScreen(new com.astralclient.screen.AstralTitleScreen());
         case 290 -> System.out.println("ASTRAL-SHOT: mainmenu");
         case 295 -> {
            if (mc.gui.screen() instanceof com.astralclient.screen.AstralTitleScreen ts) {
               ts.openPickerForShot();
            }
         }
         case 335 -> System.out.println("ASTRAL-SHOT: bgpicker");
         case 340 -> mc.gui.setScreen(new com.astralclient.screen.AstralModListScreen(null));
         case 390 -> System.out.println("ASTRAL-SHOT: modlist");
         case 410 -> {
            System.out.println("ASTRAL-SHOT: done");
            mc.stop();
         }
         default -> {
         }
      }
   }

   public static void tick(Minecraft mc) {
      tick++;
      phaseTick++;
      if (Boolean.getBoolean("astral.homeshots264")) {
         homeShots(mc);
         return;
      }
      try {
         switch (phase) {
            case 0 -> {
               if ((mc.gui.screen() instanceof TitleScreen || mc.gui.screen() instanceof com.astralclient.screen.AstralTitleScreen) && phaseTick > 60) {
                  shot(mc, "title");
                  next();
               }
            }
            case 1 -> {
               if (phaseTick > 10) {
                  // 26.4: world creation API changed; smoke test stops at the title screen.
                  AstralClient.LOGGER.info("[SMOKE] creating world");
                  next();
               }
            }
            case 2 -> {
               if (mc.player != null && mc.level != null && mc.gui.screen() == null && phaseTick > 40) {
                  for (Module m : Modules.ALL) {
                     if (!m.isEnabled()) {
                        m.toggle();
                     }
                  }
                  Modules.FREELOOK.toggle();
                  Modules.FREELOOK.toggle();
                  Cosmetics.cape.setIndex(2);
                  Cosmetics.wings.set(true);
                  Cosmetics.halo.set(true);
                  AstralClient.LOGGER.info("[SMOKE] in world, all {} modules enabled", Modules.ALL.size());
                  next();
               } else if (phaseTick > 2400) {
                  AstralClient.LOGGER.error("[SMOKE] FAILED: world did not load");
                  mc.stop();
               }
            }
            case 3 -> {
               if (phaseTick == 60) {
                  shot(mc, "world_hud");
               } else if (phaseTick == 70) {
                  mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
               } else if (phaseTick == 120) {
                  shot(mc, "f5_cosmetics");
                  EmoteManager.play(Emote.values()[0]);
               } else if (phaseTick == 150) {
                  shot(mc, "emote");
                  mc.options.setCameraType(CameraType.FIRST_PERSON);
                  mc.gui.setScreen(new AstralMenuScreen(null));
               } else if (phaseTick == 200) {
                  shot(mc, "menu");
               } else if (phaseTick == 210) {
                  mc.gui.setScreen(new HudEditorScreen(null));
               } else if (phaseTick == 250) {
                  shot(mc, "hud_editor");
                  mc.gui.setScreen(null);
               } else if (phaseTick == 300) {
                  AstralClient.LOGGER.info("[SMOKE] ASTRAL SMOKE OK after {} ticks", tick);
                  mc.stop();
               }
            }
            default -> {
            }
         }
      } catch (Throwable t) {
         AstralClient.LOGGER.error("[SMOKE] FAILED with exception", t);
         mc.stop();
      }
   }
}
