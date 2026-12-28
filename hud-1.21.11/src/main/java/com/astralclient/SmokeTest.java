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
      Screenshot.grab(mc.gameDirectory, "astral_" + name + ".png", mc.getMainRenderTarget(), 1, c -> {});
      AstralClient.LOGGER.info("[SMOKE] screenshot {}", name);
   }

   private static void next() {
      phase++;
      phaseTick = 0;
   }

   public static void tick(Minecraft mc) {
      if (HomeShots.ENABLED) {
         HomeShots.tick(mc);
         return;
      }
      tick++;
      phaseTick++;
      try {
         switch (phase) {
            case 0 -> {
               if ((mc.screen instanceof TitleScreen || mc.screen instanceof com.astralclient.screen.AstralTitleScreen) && phaseTick > 60) {
                  shot(mc, "title");
                  next();
               }
            }
            case 1 -> {
               if (phaseTick > 10) {
                  LevelSettings ls = new LevelSettings("AstralSmoke", GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                     new GameRules(FeatureFlags.DEFAULT_FLAGS), WorldDataConfiguration.DEFAULT);
                  mc.createWorldOpenFlows().createFreshLevel("AstralSmoke" + System.currentTimeMillis(), ls, new WorldOptions(4242L, false, false),
                     reg -> reg.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen());
                  AstralClient.LOGGER.info("[SMOKE] creating world");
                  next();
               }
            }
            case 2 -> {
               if (mc.player != null && mc.level != null && mc.screen == null && phaseTick > 40) {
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
                  mc.setScreen(new AstralMenuScreen(null));
               } else if (phaseTick == 200) {
                  shot(mc, "menu");
               } else if (phaseTick == 210) {
                  mc.setScreen(new HudEditorScreen(null));
               } else if (phaseTick == 250) {
                  shot(mc, "hud_editor");
                  mc.setScreen(null);
               } else if (phaseTick == 260) {
                  // v1.5 Better Chat (enabled with every other module above): name highlight, compacting, search
                  String me = mc.getUser().getName();
                  if (Modules.NICK.isEnabled()) {
                     Modules.NICK.toggle(); // show the real name so the highlight is visible
                  }
                  var chat = mc.gui.getChat();
                  chat.addMessage(net.minecraft.network.chat.Component.literal("Welcome to the Astral test world!"));
                  chat.addMessage(net.minecraft.network.chat.Component.literal("<Alex> anyone up for bedwars?"));
                  chat.addMessage(net.minecraft.network.chat.Component.literal("<Steve_> gg wp"));
                  chat.addMessage(net.minecraft.network.chat.Component.literal("<Steve_> gg wp"));
                  chat.addMessage(net.minecraft.network.chat.Component.literal("[VIP] Notch: hey " + me + ", nice build!"));
                  chat.addMessage(net.minecraft.network.chat.Component.literal("<Alex> gg everyone"));
                  mc.setScreen(new net.minecraft.client.gui.screens.ChatScreen("", false));
               } else if (phaseTick == 290) {
                  shot(mc, "chat_plain");
                  if (mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen cs) {
                     cs.keyPressed(new net.minecraft.client.input.KeyEvent(70, 0, 2));
                     cs.insertText("gg", false);
                  }
               } else if (phaseTick == 330) {
                  shot(mc, "chat");
                  AstralClient.LOGGER.info("[SMOKE] better chat log size {}", com.astralclient.chat.ChatLog.size());
                  mc.setScreen(null);
               } else if (phaseTick == 360) {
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
