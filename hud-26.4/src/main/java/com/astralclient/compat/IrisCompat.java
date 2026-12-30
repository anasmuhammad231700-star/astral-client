package com.astralclient.compat;

import com.astralclient.AstralClient;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.TitleScreen;

/**
 * v1.6.2: Iris finishes loading (Iris.onLoadingComplete: shader pack and its settings) from a mixin on the vanilla title
 * screen's init (static flag iris$hasFirstInit). The Astral main menu replaces that screen before its init runs, so with
 * Iris installed the same one-time call is made when the Astral main menu opens, and Iris's own flag is set so the call
 * never happens twice (e.g. when the vanilla title screen is shown later). Without Iris, or when Iris changes this, nothing
 * happens. Reflection only: Iris is not a compile dependency.
 */
public final class IrisCompat {
   private static boolean done;

   private IrisCompat() {
   }

   public static void onAstralTitle() {
      if (done) {
         return;
      }
      done = true;
      if (!FabricLoader.getInstance().isModLoaded("iris")) {
         return;
      }
      try {
         Field flag = null;
         for (Field f : TitleScreen.class.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers()) && f.getType() == boolean.class && f.getName().contains("hasFirstInit")) {
               flag = f;
            }
         }
         if (flag == null) {
            AstralClient.LOGGER.info("Astral: Iris title-screen hook not found, nothing to do");
            return;
         }
         flag.setAccessible(true);
         if (flag.getBoolean(null)) {
            return;
         }
         Class.forName("net.irisshaders.iris.Iris").getMethod("onLoadingComplete").invoke(null);
         flag.setBoolean(null, true);
         AstralClient.LOGGER.info("Astral: Iris loading completed from the Astral main menu");
      } catch (Throwable t) {
         AstralClient.LOGGER.warn("Astral: Iris compat failed: {}", t.toString());
      }
   }
}
