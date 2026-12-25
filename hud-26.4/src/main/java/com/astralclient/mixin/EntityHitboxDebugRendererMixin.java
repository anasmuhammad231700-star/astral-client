package com.astralclient.mixin;

import com.astralclient.module.Modules;
import net.minecraft.client.renderer.debug.EntityHitboxDebugRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** When the Hitbox module is on, Astral draws its own coloured hitboxes (see WorldOverlay) instead of the vanilla gizmos. */
@Mixin(EntityHitboxDebugRenderer.class)
public class EntityHitboxDebugRendererMixin {
   @Inject(method = "showHitboxes", at = @At("HEAD"), cancellable = true, require = 0)
   private void astral$hitbox(Entity entity, float partialTick, boolean server, CallbackInfo ci) {
      if (Modules.HITBOX.isEnabled()) {
         ci.cancel();
      }
   }
}
