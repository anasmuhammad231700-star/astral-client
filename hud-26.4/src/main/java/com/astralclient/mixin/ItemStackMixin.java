package com.astralclient.mixin;

import com.astralclient.module.Modules;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.alchemy.PotionContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public class ItemStackMixin {
   @Inject(method = "hasFoil", at = @At("RETURN"), cancellable = true, require = 0)
   private void astral$shinyPots(CallbackInfoReturnable<Boolean> cir) {
      if (!cir.getReturnValueZ() && Modules.SHINY_POTS.isEnabled()) {
         ItemStack self = (ItemStack)(Object)this;
         if (self.getItem() instanceof PotionItem) {
            PotionContents pc = self.get(DataComponents.POTION_CONTENTS);
            if (pc != null && pc.hasEffects()) {
               cir.setReturnValue(true);
            }
         }
      }
   }
}
