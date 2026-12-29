package com.astralclient.hypixel;

import com.astralclient.AstralClient;
import com.astralclient.config.ClientSettings;
import com.astralclient.data.GameInfo;
import com.astralclient.module.Module;
import com.astralclient.module.Modules;
import com.astralclient.util.HudToast;
import com.astralclient.gui.Notice;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.resource.language.I18n;

/**
 * "Hypixel safe" profile. While connected to *.hypixel.net (or hypixel.io) and the setting is on, every Astral module
 * that does not fit an allowed category of Hypixel's Allowed Modifications policy
 * (https://support.hypixel.net/hc/en-us/articles/6472550754962-Hypixel-Allowed-Modifications) is paused, and a toast
 * says so. Paused modules keep their saved switch: they come back by themselves when you leave Hypixel. Module-by-module
 * reasons: HYPIXEL.md in the repository.
 */
public final class HypixelSafe {
   /** Modules paused on Hypixel (ids; a module that does not exist in this Minecraft version is simply skipped). */
   public static final Set<String> BLOCKED = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(
      "freelook",    // changes the player's perspective in live gameplay
      "reach",       // shows the distance to the player you hit ("player distance/range")
      "tnttimer",    // fuse countdown: information the game does not give you
      "waypoints",   // world markers with distance through walls (mini-map style information)
      "saturation",  // hidden hunger value the vanilla HUD does not show
      "nofog",       // removes lava / water / powder snow / distance fog: see further than intended
      "clearwater",  // clearer water: see further underwater than intended
      "nopumpkin",   // removes the carved-pumpkin view restriction
      "autogg",      // sends chat automatically
      "autotext",    // chat macros on a key
      "autotip",     // sends /tip commands automatically
      "hitdelayfix"  // removes the 1.8 missed-hit delay: changes combat behaviour
   )));
   /** Development test only (V16Test, -Dastral.v16test): pretend to be connected to this host. Always null in play. */
   public static volatile String testHost;
   private static boolean active;
   private static final List<Module> paused = new ArrayList<>();

   private HypixelSafe() {
   }

   public static boolean isHypixelHost(String host) {
      return host != null && (host.equals("hypixel.net") || host.endsWith(".hypixel.net") || host.equals("hypixel.io") || host.endsWith(".hypixel.io"));
   }

   public static boolean onHypixel(MinecraftClient mc) {
      if (testHost != null && com.astralclient.V16Test.ENABLED) {
         return mc.world != null && isHypixelHost(testHost);
      }
      if (mc.world == null || mc.isIntegratedServerRunning()) {
         return false;
      }
      ServerInfo sd = mc.getCurrentServerEntry();
      return sd != null && isHypixelHost(GameInfo.hostOf(sd.address));
   }

   public static boolean active() {
      return active;
   }

   public static int activeCount() {
      return active ? paused.size() + 1000 : 0;
   }

   /** Ids of the modules paused right now (enabled by the user but held off on Hypixel). */
   public static List<String> disabledIds() {
      List<String> out = new ArrayList<>();
      for (Module m : paused) {
         out.add(m.id);
      }
      return out;
   }

   public static boolean isBlocked(Module m) {
      return BLOCKED.contains(m.id);
   }

   public static void tick(MinecraftClient mc) {
      boolean want = ClientSettings.hypixelSafe.get() && onHypixel(mc);
      if (want == active) {
         return;
      }
      active = want;
      if (want) {
         paused.clear();
         for (Module m : Modules.ALL) {
            if (BLOCKED.contains(m.id)) {
               boolean wasOn = m.isEnabled();
               if (wasOn) {
                  try {
                     m.onDisable();
                  } catch (Throwable t) {
                     AstralClient.LOGGER.warn("Astral Hypixel safe: {} onDisable failed: {}", m.id, t.toString());
                  }
                  paused.add(m);
               }
               m.hypixelBlocked = true;
            }
         }
         AstralClient.LOGGER.info("Astral Hypixel safe: connected to Hypixel, paused {}", disabledIds());
         HudToast.show(HudToast.Kind.SHIELD, I18n.translate("astralclient.hypixel.toastTitle", new Object[0]),
            paused.isEmpty() ? I18n.translate("astralclient.hypixel.toastNone", new Object[0]) : I18n.translate(paused.size() == 1 ? "astralclient.hypixel.toastPaused1" : "astralclient.hypixel.toastPaused", paused.size()));
      } else {
         int n = paused.size();
         for (Module m : Modules.ALL) {
            if (m.hypixelBlocked) {
               m.hypixelBlocked = false;
               if (m.isEnabled()) {
                  try {
                     m.onEnable();
                  } catch (Throwable t) {
                     AstralClient.LOGGER.warn("Astral Hypixel safe: {} onEnable failed: {}", m.id, t.toString());
                  }
               }
            }
         }
         paused.clear();
         AstralClient.LOGGER.info("Astral Hypixel safe: left Hypixel, modules restored");
         if (n > 0) {
            HudToast.show(HudToast.Kind.SHIELD, I18n.translate("astralclient.hypixel.toastTitle", new Object[0]), I18n.translate(n == 1 ? "astralclient.hypixel.toastRestored1" : "astralclient.hypixel.toastRestored", n));
         }
      }
   }

   /** A paused module was toggled: say why it stays off. */
   public static void explainBlocked(Module m) {
      String msg = I18n.translate("astralclient.hypixel.blocked", new Object[]{m.name()});
      Notice.show(msg, false);
      HudToast.show(HudToast.Kind.SHIELD, I18n.translate("astralclient.hypixel.toastTitle", new Object[0]), msg);
   }
}
