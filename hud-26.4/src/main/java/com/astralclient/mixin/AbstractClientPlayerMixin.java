package com.astralclient.mixin;

import com.astralclient.cosmetics.Cosmetics;
import com.astralclient.module.Modules;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public class AbstractClientPlayerMixin {
   @Unique
   private PlayerSkin astral$skinIn;
   @Unique
   private Identifier astral$capeIn;
   @Unique
   private PlayerSkin astral$skinOut;

   @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true, require = 0)
   private void astral$cape(CallbackInfoReturnable<PlayerSkin> cir) {
      Identifier cape = Cosmetics.capeFor((Player)(Object)this);
      if (cape != null) {
         PlayerSkin s = cir.getReturnValue();
         if (s != null) {
            // cached per player: a new skin record only when the skin or the cape frame changes
            if (s != this.astral$skinIn || cape != this.astral$capeIn || this.astral$skinOut == null) {
               this.astral$skinOut = new PlayerSkin(s.body(), new ClientAsset.ResourceTexture(cape, cape), s.elytra(), s.model(), s.secure());
               this.astral$skinIn = s;
               this.astral$capeIn = cape;
            }

            cir.setReturnValue(this.astral$skinOut);
         }
      }
   }

   @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true, require = 0)
   private void astral$fov(boolean firstPerson, float effectScale, CallbackInfoReturnable<Float> cir) {
      if (Modules.FOV.isEnabled()) {
         cir.setReturnValue(Modules.FOV.applyMultiplier(cir.getReturnValueF()));
      }
   }
}
