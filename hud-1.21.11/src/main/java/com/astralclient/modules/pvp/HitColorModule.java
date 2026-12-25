package com.astralclient.modules.pvp;

import com.astralclient.mixin.OverlayTextureAccessor;
import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.NumberSetting;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;

public class HitColorModule extends Module {
   private static final int VANILLA_ABGR = -1308622593;
   private final ColorSetting color = this.add(new ColorSetting("color", -7639809));
   private final NumberSetting opacity = this.add(new NumberSetting("opacity", 70.0, 10.0, 100.0, 5.0).suffix("%"));
   private boolean dirty = true;
   private boolean applied;

   public HitColorModule() {
      super("hitcolor", Category.PVP, false);
      this.color.onChange = () -> this.dirty = true;
      this.opacity.onChange = () -> this.dirty = true;
   }

   @Override
   public void onEnable() {
      this.dirty = true;
   }

   @Override
   public void onDisable() {
      this.dirty = true;
   }

   @Override
   public boolean tickAlways() {
      return true;
   }

   @Override
   public void onTick(Minecraft mc) {
      if (this.dirty && mc.gameRenderer != null) {
         if (!this.isEnabled() && !this.applied) {
            this.dirty = false;
         } else {
            this.dirty = false;
            int argb;
            if (this.isEnabled()) {
               int a = (int)(this.opacity.get() * 2.55);
               argb = a << 24 | this.color.get() & 16777215;
               this.applied = true;
            } else {
               argb = -1291911168;
               this.applied = false;
            }

            DynamicTexture tex = ((OverlayTextureAccessor)mc.gameRenderer.overlayTexture()).astral$getTexture();
            NativeImage img = tex.getPixels();
            if (img != null) {
               for (int y = 0; y < 8; y++) {
                  for (int x = 0; x < 16; x++) {
                     img.setPixel(x, y, argb);
                  }
               }

               tex.upload();
            }
         }
      }
   }
}
