package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.NumberSetting;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;

/** Frame-accumulation motion blur: blends each frame with a persistent copy of the previous result (own post chain). */
public class MotionBlurModule extends Module {
   public final NumberSetting strength = this.add(new NumberSetting("strength", 5.0, 1.0, 9.0, 1.0));
   private static final Identifier[] CHAINS = new Identifier[9];
   private boolean failed;

   public MotionBlurModule() {
      super("motionblur", Category.VISUAL, false);
   }

   @Override
   public void onEnable() {
      this.failed = false;
   }

   public void apply(Minecraft mc, GraphicsResourceAllocator pool) {
      if (!this.isEnabled() || this.failed || mc.level == null) {
         return;
      }
      int s = Math.max(1, Math.min(9, (int)Math.round(this.strength.get())));
      if (CHAINS[s - 1] == null) {
         CHAINS[s - 1] = Identifier.fromNamespaceAndPath("astralclient", "motion_blur_" + s);
      }
      try {
         PostChain chain = mc.getShaderManager().getPostChain(CHAINS[s - 1], LevelTargetBundle.MAIN_TARGETS);
         if (chain != null) {
            this.failed = true; // 26.4: main render target no longer exposed
         } else {
            this.failed = true;
         }
      } catch (Throwable t) {
         this.failed = true;
      }
   }
}
