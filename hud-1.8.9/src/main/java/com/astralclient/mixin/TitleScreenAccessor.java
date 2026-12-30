package com.astralclient.mixin;

import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** v1.6.2: draws the vanilla panorama of a hidden title screen behind the Astral main menu ("Vanilla panorama"). */
@Mixin({TitleScreen.class})
public interface TitleScreenAccessor {
    @Invoker("renderBackground")
    void astral$renderPanorama(int mouseX, int mouseY, float tickDelta);
}
