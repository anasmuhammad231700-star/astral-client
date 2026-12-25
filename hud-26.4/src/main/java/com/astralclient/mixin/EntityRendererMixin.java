package com.astralclient.mixin;

import com.astralclient.module.Modules;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nick Hider + Astral logo next to player names (F5 / freelook). */
@Mixin(EntityRenderer.class)
public class EntityRendererMixin {
   @Inject(method = "getNameTag", at = @At("RETURN"), cancellable = true, require = 0)
   private void astral$nameTag(Entity entity, CallbackInfoReturnable<Component> cir) {
      Component c = cir.getReturnValue();
      if (c == null) {
         return;
      }
      Component out = Modules.NICK.isEnabled() ? Modules.NICK.apply(c) : c;
      if (entity instanceof Player p) {
         out = Modules.NAMETAG.decorate(p, out);
      }
      if (out != c) {
         cir.setReturnValue(out);
      }
   }
}
