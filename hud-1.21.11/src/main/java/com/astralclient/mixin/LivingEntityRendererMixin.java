package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.modules.visual.NametagModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
   @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z", at = @At("HEAD"), cancellable = true, require = 0)
   private void astral$nametags(LivingEntity entity, double distSq, CallbackInfoReturnable<Boolean> cir) {
      NametagModule m = Modules.NAMETAG;
      if (m.isEnabled()) {
         if (m.hidden && entity instanceof Player) {
            cir.setReturnValue(false);
         } else if (m.showOwn.get()) {
            Minecraft mc = Minecraft.getInstance();
            if (entity == mc.player
               && entity == mc.getCameraEntity()
               && !mc.options.getCameraType().isFirstPerson()
               && Minecraft.renderNames()
               && !entity.isInvisible()) {
               cir.setReturnValue(true);
            }
         }
      }
   }
}
