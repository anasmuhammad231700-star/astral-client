package com.astralclient.mixin;

import com.astralclient.module.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerInventory;
import org.lwjgl.opengl.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({MinecraftClient.class})
public class MinecraftClientMixin {
    @Redirect(
        method = {"setPixelFormat"},
        at = @At(
            value = "INVOKE",
            target = "Lorg/lwjgl/opengl/Display;setTitle(Ljava/lang/String;)V",
            remap = false
        )
    )
    private void astral$title(String title) {
        Display.setTitle("Astral Client 1.8.9");
    }

    @Redirect(
        method = {"tick"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/player/PlayerInventory;scrollInHotbar(I)V"
        )
    )
    private void astral$scroll(PlayerInventory inv, int amount) {
        if (!Modules.ZOOM.onScroll(amount)) {
            inv.scrollInHotbar(amount);
        }
    }

    /** v1.6 benchmark: one call per game-loop frame (frame time = time between two calls). */
    @org.spongepowered.asm.mixin.injection.Inject(method = "runGameLoop", at = @At("HEAD"), require = 0)
    private void astral$frame(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        com.astralclient.bench.Benchmark.onFrame();
    }

    /** v1.5: a third-party menu (OneConfig/OneClient...) opened by the Astral menu key is replaced by the Astral menu. */
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true, require = 0)
    private net.minecraft.client.gui.screen.Screen astral$ownMenuKey(net.minecraft.client.gui.screen.Screen next) {
        return com.astralclient.util.MenuKeyGuard.filter((MinecraftClient)(Object)this, next);
    }
}
