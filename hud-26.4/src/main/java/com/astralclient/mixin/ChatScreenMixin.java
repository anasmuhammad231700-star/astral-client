package com.astralclient.mixin;

import com.astralclient.chat.BetterChat;
import com.astralclient.chat.ChatLog;
import com.astralclient.chat.ChatSearch;
import com.astralclient.module.Modules;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * v1.5 Better Chat on the chat screen: open animation, rounded input bar, chat search (Ctrl+F or the search button) and
 * copy (search result click / Enter, Ctrl+Shift+C = newest message). While searching the input is a query and is never
 * sent (handleChatInput is blocked), so chat signing and commands are untouched.
 */
@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin extends net.minecraft.client.gui.screens.Screen {
   @Shadow
   protected EditBox input;
   @Unique
   private final ChatSearch astral$search = new ChatSearch();
   @Unique
   private boolean astral$pushed;
   @Unique
   private int astral$mx;
   @Unique
   private int astral$my;

   protected ChatScreenMixin(Component title) {
      super(title);
   }

   @Inject(method = "extractRenderState", at = @At("HEAD"), require = 0)
   private void astral$renderHead(GuiGraphicsExtractor ctx, CallbackInfo ci) {
      int mx = ctx.mouseX();
      int my = ctx.mouseY();
      this.astral$pushed = false;
      this.astral$mx = mx;
      this.astral$my = my;
      if (!ChatSearch.enabled()) {
         return;
      }
      this.astral$search.beginFrame();
      float off = this.astral$search.openOffset();
      if (off > 0.01F) {
         ctx.pose().pushMatrix();
         ctx.pose().translate(0.0F, off);
         this.astral$pushed = true;
      }
   }

   @Inject(method = "extractRenderState", at = @At("RETURN"), require = 0)
   private void astral$renderTail(GuiGraphicsExtractor ctx, CallbackInfo ci) {
      int mx = ctx.mouseX();
      int my = ctx.mouseY();
      if (ChatSearch.enabled()) {
         if (this.astral$search.active) {
            // own stratum, so the chat text drawn earlier this frame does not show through the panel
            ctx.nextStratum();
         }
         this.astral$search.drawPanel(ctx, this.font, this.width, this.height - 14, this.input.getValue(), mx, my);
      }
      if (this.astral$pushed) {
         ctx.pose().popMatrix();
         this.astral$pushed = false;
      }
   }

   @WrapOperation(
      method = "extractRenderState",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V", ordinal = 0),
      require = 0
   )
   private void astral$inputBar(GuiGraphicsExtractor ctx, int x1, int y1, int x2, int y2, int color, Operation<Void> op) {
      if (ChatSearch.enabled() && Modules.CHAT.roundedInput.get()) {
         this.astral$search.drawInputBar(ctx, x1, y1, x2, y2, this.astral$mx, this.astral$my);
      } else {
         op.call(ctx, x1, y1, x2, y2, color);
      }
   }

   @Unique
   private void astral$toggleSearch() {
      ChatSearch s = this.astral$search;
      if (!s.active) {
         s.toggle(this.input.getValue());
         this.input.setValue("");
      } else {
         s.toggle(null);
         this.input.setValue(s.savedDraft);
      }
   }

   @Unique
   private void astral$copy(String text) {
      if (text != null) {
         BetterChat.copy(text);
         this.astral$search.markCopied();
      }
   }

   @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true, require = 0)
   private void astral$key(KeyEvent e, CallbackInfoReturnable<Boolean> cir) {
      if (!ChatSearch.enabled()) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      int key = com.astralclient.util.Keys.toLegacy(e.key());
      ChatSearch s = this.astral$search;
      if (ChatSearch.searchOn() && key == 70 && e.hasControlDown() && !e.hasShiftDown()) {
         this.astral$toggleSearch();
         cir.setReturnValue(true);
         return;
      }
      if (ChatSearch.copyOn() && key == 67 && e.hasControlDown() && e.hasShiftDown()) {
         this.astral$copy(s.active ? s.selected() : ChatLog.latest());
         cir.setReturnValue(true);
         return;
      }
      if (s.active) {
         if (key == 256) {
            this.astral$toggleSearch();
            cir.setReturnValue(true);
         } else if (key == 257 || key == 335) {
            if (ChatSearch.copyOn()) {
               this.astral$copy(s.selected());
            }
            cir.setReturnValue(true);
         } else if (key == 265) {
            s.move(-1);
            cir.setReturnValue(true);
         } else if (key == 264) {
            s.move(1);
            cir.setReturnValue(true);
         } else if (key == 258) {
            cir.setReturnValue(true);
         }
      }
   }

   @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true, require = 0)
   private void astral$click(MouseButtonEvent e, boolean dbl, CallbackInfoReturnable<Boolean> cir) {
      if (!ChatSearch.enabled() || com.astralclient.util.Keys.mouseToLegacy(e.button()) != 0) {
         return;
      }
      ChatSearch s = this.astral$search;
      if (s.iconAt(e.x(), e.y())) {
         this.astral$toggleSearch();
         cir.setReturnValue(true);
         return;
      }
      int row = s.rowAt(e.x(), e.y());
      if (row >= 0) {
         s.sel = row;
         if (ChatSearch.copyOn()) {
            this.astral$copy(s.rowText(row));
         }
         cir.setReturnValue(true);
      }
   }

   @Inject(method = "handleChatInput", at = @At("HEAD"), cancellable = true, require = 0)
   private void astral$noSendWhileSearching(String text, boolean addToHistory, CallbackInfo ci) {
      if (this.astral$search.active) {
         ci.cancel();
      }
   }
}
