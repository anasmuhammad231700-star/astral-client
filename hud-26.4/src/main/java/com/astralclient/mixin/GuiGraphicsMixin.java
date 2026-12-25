package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.modules.util.ScrollableTooltipsModule;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphicsExtractor.class)
public class GuiGraphicsMixin {
   @Unique
   private boolean astral$itemTooltip;
   @Unique
   private boolean astral$pushed;

   @Inject(method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V", at = @At("HEAD"), require = 0)
   private void astral$itemTooltip(Font font, ItemStack stack, int x, int y, CallbackInfo ci) {
      ScrollableTooltipsModule m = Modules.SCROLL_TOOLTIPS;
      if (m.isEnabled()) {
         m.track(stack);
         this.astral$itemTooltip = true;
      }
   }

   @Inject(
      method = "tooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;I)V",
      at = @At("HEAD"),
      require = 0
   )
   private void astral$tooltipHead(Font font, List<ClientTooltipComponent> list, int x, int y, ClientTooltipPositioner pos, Identifier style, int extra, CallbackInfo ci) {
      this.astral$pushed = false;
      ScrollableTooltipsModule m = Modules.SCROLL_TOOLTIPS;
      if (this.astral$itemTooltip && m.isEnabled() && (m.offsetX != 0 || m.offsetY != 0)) {
         ((GuiGraphicsExtractor)(Object)this).pose().pushMatrix();
         ((GuiGraphicsExtractor)(Object)this).pose().translate(m.offsetX, m.offsetY);
         this.astral$pushed = true;
      }
      this.astral$itemTooltip = false;
   }

   @Inject(
      method = "tooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;I)V",
      at = @At("RETURN"),
      require = 0
   )
   private void astral$tooltipReturn(Font font, List<ClientTooltipComponent> list, int x, int y, ClientTooltipPositioner pos, Identifier style, int extra, CallbackInfo ci) {
      if (this.astral$pushed) {
         ((GuiGraphicsExtractor)(Object)this).pose().popMatrix();
         this.astral$pushed = false;
      }
   }
}
