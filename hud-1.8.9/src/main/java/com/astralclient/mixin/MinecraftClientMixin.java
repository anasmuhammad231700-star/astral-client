package com.astralclient.mixin;

import com.astralclient.module.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerInventory;
import org.lwjgl.opengl.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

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
}
