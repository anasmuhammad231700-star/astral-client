package com.astralclient.compat;

import com.astralclient.AstralClient;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Shortcut to ReplayMod's Replay Viewer (ReplayMod by CrushedPixel / johni0702, GPL-3.0, installed separately by the
 * launcher from Modrinth). No compile-time dependency: the viewer is opened by reflection exactly the way ReplayMod's
 * own main-menu button does it, {@code new GuiReplayViewer(ReplayModReplay.instance).display()}.
 * Builds checked: 1.21.11 (Fabric) has ReplayMod; 26.4 has none yet (newest is 26.3); 1.8.9 is Forge-only.
 */
public final class ReplayCompat {
   public static final String MOD_ID = "replaymod";
   private static final String VIEWER = "com.replaymod.replay.gui.screen.GuiReplayViewer";
   private static final String REPLAY_MODULE = "com.replaymod.replay.ReplayModReplay";

   private ReplayCompat() {
   }

   public static boolean installed() {
      return FabricLoader.getInstance().isModLoaded(MOD_ID);
   }

   /** ReplayMod build available for this Minecraft version on Modrinth (see pvp-mods.json). */
   public static boolean availableForThisVersion() {
      // Modrinth has no ReplayMod build for 26.4 yet (checked 29 Dec 2026: newest is 26.3-2.6.28); the shortcut still
      // works by itself the day a 26.4 build is installed, since it only looks for the "replaymod" mod id.
      return installed();
   }

   /** Why the shortcut is unavailable on this Minecraft version (shown in Astral settings). */
   public static String unavailableText() {
      return net.minecraft.client.resources.language.I18n.get("astralclient.replay.unavailable", com.astralclient.data.GameInfo.mcVersion());
   }

   public static String version() {
      return FabricLoader.getInstance().getModContainer(MOD_ID).map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");
   }

   /** Opens the Replay Viewer; returns false (and logs why) when ReplayMod is missing or its API changed. */
   public static boolean openViewer() {
      if (!installed()) {
         return false;
      }
      try {
         Class<?> mod = Class.forName(REPLAY_MODULE);
         Object instance = mod.getField("instance").get(null);
         if (instance == null) {
            AstralClient.LOGGER.warn("Astral: ReplayMod is loaded but not initialised yet");
            return false;
         }
         Object viewer = Class.forName(VIEWER).getConstructor(mod).newInstance(instance);
         viewer.getClass().getMethod("display").invoke(viewer);
         return true;
      } catch (Throwable t) {
         AstralClient.LOGGER.warn("Astral: cannot open the Replay Viewer: {}", t.toString());
         return false;
      }
   }
}
