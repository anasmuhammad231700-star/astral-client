package com.astralclient.mixin;

import com.astralclient.util.MenuKeyGuard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** v1.5 (26.4: screens are set on Gui): a third-party menu (OneConfig/OneClient...) opened by the Astral menu key is replaced by the Astral menu. */
@Mixin(Gui.class)
public class GuiScreenMixin {
   @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true, require = 0)
   private Screen astral$ownMenuKey(Screen next) {
      return MenuKeyGuard.filter(Minecraft.getInstance(), next);
   }
}
