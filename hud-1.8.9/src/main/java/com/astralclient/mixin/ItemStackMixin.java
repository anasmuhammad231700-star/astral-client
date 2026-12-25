package com.astralclient.mixin;

import com.astralclient.module.Modules;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ItemStack.class})
public class ItemStackMixin {
    @Inject(
        method = {"hasEnchantmentGlint"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void astral$shiny(CallbackInfoReturnable<Boolean> cir) {
        if (Modules.SHINY_POTS.isEnabled() && (((ItemStack)(Object)this)).getItem() == Items.POTION) {
            cir.setReturnValue(true);
        }
    }
}
