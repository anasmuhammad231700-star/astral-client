package com.astralclient.mixin.v5;

import com.astralclient.modules.hud.StatsModule;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stats module counters (kills via attack tracking, blocks broken / placed). */
@Mixin(ClientPlayerInteractionManager.class)
public class V5InteractionManagerMixin {
    @Inject(method = "attackEntity", at = @At("HEAD"), require = 0)
    private void astral$statsAttack(PlayerEntity player, Entity target, CallbackInfo ci) {
        StatsModule.onAttack(target);
        com.astralclient.modules.pvp.MatchStatsModule.onAttack(target);
    }

    @Inject(method = "breakBlock", at = @At("RETURN"), require = 0)
    private void astral$statsBreak(BlockPos pos, Direction dir, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) StatsModule.broken++;
    }

    @Inject(method = "onRightClick", at = @At("RETURN"), require = 0)
    private void astral$statsPlace(ClientPlayerEntity p, ClientWorld w, ItemStack stack, BlockPos pos, Direction dir, Vec3d hit, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && stack != null && stack.getItem() instanceof BlockItem) StatsModule.placed++;
    }
}
