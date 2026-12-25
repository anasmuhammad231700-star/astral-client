package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.modules.util.FreelookModule;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Free Look: nomi sopra i giocatori (e frecce/item piatti) girati verso la telecamera libera,
 *  non verso dove guarda il player, altrimenti si vedono di taglio e "spariscono". */
@Mixin(EntityRenderDispatcher.class)
public class FreelookNametagMixin {
    @Shadow public float yaw;
    @Shadow public float pitch;

    @Inject(method = "updateCamera(Lnet/minecraft/world/World;Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/entity/Entity;Lnet/minecraft/entity/Entity;Lnet/minecraft/client/option/GameOptions;F)V",
            at = @At("TAIL"), require = 0)
    private void astral$freelookCamera(World world, TextRenderer tr, Entity camera, Entity target, GameOptions options, float tickDelta, CallbackInfo ci) {
        FreelookModule fl = Modules.FREELOOK;
        if (!fl.isActive()) return;
        this.yaw = fl.yaw + (options.perspective == 2 ? 180.0F : 0.0F);
        this.pitch = fl.pitch;
    }
}
