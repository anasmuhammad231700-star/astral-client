package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.nio.ByteBuffer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FogRenderer.class)
public class FogRendererMixin {
   @Unique
   private static FogType astral$type;

   @WrapOperation(
      method = "setupFog",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/fog/FogRenderer;getFogType(Lnet/minecraft/client/Camera;)Lnet/minecraft/world/level/material/FogType;"),
      require = 0
   )
   private FogType astral$captureType(FogRenderer self, Camera camera, Operation<FogType> original) {
      FogType t = original.call(self, camera);
      astral$type = t;
      return t;
   }

   @WrapOperation(
      method = "updateBuffer(Lnet/minecraft/client/renderer/fog/FogData;)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/fog/FogRenderer;updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"),
      require = 0
   )
   private void astral$fog(FogRenderer self, ByteBuffer buf, int off, Vector4f color, float es, float ee, float rs, float re, float sky, float cloud, Operation<Void> original) {
      // v1.6.2: nothing to do (and no effect lookups every frame) unless Clear Water or No Fog is on
      if (!Modules.CLEAR_WATER.isEnabled() && !Modules.NO_FOG.isEnabled()) {
         original.call(self, buf, off, color, es, ee, rs, re, sky, cloud);
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      boolean effect = mc.player != null && (mc.player.hasEffect(MobEffects.BLINDNESS) || mc.player.hasEffect(MobEffects.DARKNESS));
      if (!effect) {
         if (astral$type == FogType.WATER && Modules.CLEAR_WATER.isEnabled()) {
            float c = Modules.CLEAR_WATER.clarity.getF();
            es = Mth.lerp(c, es, re * 0.3F);
            ee = Mth.lerp(c, ee, re);
         } else if ((astral$type == FogType.ATMOSPHERIC || astral$type == FogType.NONE) && Modules.NO_FOG.isEnabled()) {
            es = 1.0E7F;
            ee = 2.0E7F;
            if (Modules.NO_FOG.distanceFog.get()) {
               rs = 1.0E7F;
               re = 2.0E7F;
               sky = 2.0E7F;
               cloud = 2.0E7F;
            }
         }
      }
      original.call(self, buf, off, color, es, ee, rs, re, sky, cloud);
   }
}
