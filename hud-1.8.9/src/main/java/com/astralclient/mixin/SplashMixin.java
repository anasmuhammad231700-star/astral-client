package com.astralclient.mixin;

import com.astralclient.gui.AstralSkin;
import com.astralclient.gui.AstralSplash;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.TextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * v1.6.4 Astral startup screen on 1.8.9: replaces the single Mojang logo frame (loadLogo) and is drawn again when the
 * game reaches each later startup stage, so the bar shows the stage really reached (no timer, no fake progress).
 */
@Mixin(MinecraftClient.class)
public abstract class SplashMixin {
   private void astral$stage(float p) {
      if (AstralSplash.enabled()) {
         try {
            AstralSkin.splashFrame((MinecraftClient)(Object)this, p);
         } catch (Throwable ignored) {
         }
      }
   }

   @Inject(method = "loadLogo", at = @At("HEAD"), cancellable = true)
   private void astral$logo(TextureManager tm, CallbackInfo ci) {
      if (AstralSplash.enabled()) {
         this.astral$stage(0.1F);
         ci.cancel();
      }
   }

   @Inject(method = "initializeGame", at = @At(value = "NEW", target = "net/minecraft/client/sound/SoundManager"), require = 0)
   private void astral$sound(CallbackInfo ci) {
      this.astral$stage(0.2F);
   }

   @Inject(method = "initializeGame", at = @At(value = "NEW", target = "net/minecraft/client/texture/SpriteAtlasTexture"), require = 0)
   private void astral$atlas(CallbackInfo ci) {
      this.astral$stage(0.35F);
   }

   @Inject(method = "initializeGame", at = @At(value = "NEW", target = "net/minecraft/client/render/model/BakedModelManager"), require = 0)
   private void astral$models(CallbackInfo ci) {
      this.astral$stage(0.6F);
   }

   @Inject(method = "initializeGame", at = @At(value = "NEW", target = "net/minecraft/client/render/GameRenderer"), require = 0)
   private void astral$renderer(CallbackInfo ci) {
      this.astral$stage(0.8F);
   }

   @Inject(method = "initializeGame", at = @At(value = "NEW", target = "net/minecraft/client/render/WorldRenderer"), require = 0)
   private void astral$world(CallbackInfo ci) {
      this.astral$stage(0.9F);
   }

   @Inject(method = "initializeGame", at = @At(value = "NEW", target = "net/minecraft/client/gui/hud/InGameHud"), require = 0)
   private void astral$hud(CallbackInfo ci) {
      this.astral$stage(1.0F);
   }
}
