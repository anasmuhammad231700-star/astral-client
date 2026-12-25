package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.modules.pvp.ComboCounterModule;
import com.astralclient.modules.pvp.ReachDisplayModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeMixin {
   @Inject(method = "attack", at = @At("HEAD"))
   private void astral$attack(Player player, Entity target, CallbackInfo ci) {
      Minecraft mc = Minecraft.getInstance();
      if (player == mc.player) {
         ReachDisplayModule.onAttack(mc, target);
         ComboCounterModule.onAttack(target);
         com.astralclient.modules.hud.StatsModule.onAttack(target);
         com.astralclient.modules.hud.MatchStatsModule.onAttack(target);
         if (Modules.PARTICLES.isEnabled()) {
            Modules.PARTICLES.onAttack(target);
         }
      }
   }
}
