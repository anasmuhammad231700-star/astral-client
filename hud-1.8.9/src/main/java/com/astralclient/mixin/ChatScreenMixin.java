package com.astralclient.mixin;

import com.astralclient.chat.BetterChat;
import com.astralclient.chat.ChatLog;
import com.astralclient.chat.ChatSearch;
import com.astralclient.gui.Font;
import com.astralclient.gui.GuiGraphics;
import com.astralclient.module.Modules;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * v1.5 Better Chat on the 1.8.9 chat screen, same behaviour as 1.21.11 / 26.4: open animation, rounded input bar, chat
 * search (Ctrl+F or the search button) and copy (search result click / Enter, Ctrl+Shift+C = newest message). While
 * searching, Enter never sends: the input is only a query.
 */
@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin extends Screen {
   @Shadow
   protected TextFieldWidget chatField;
   @Unique
   private final ChatSearch astral$search = new ChatSearch();
   @Unique
   private boolean astral$pushed;
   @Unique
   private int astral$mx;
   @Unique
   private int astral$my;
   @Unique
   private Font astral$font;

   @Inject(method = "render", at = @At("HEAD"), require = 0)
   private void astral$renderHead(int mx, int my, float delta, CallbackInfo ci) {
      this.astral$pushed = false;
      this.astral$mx = mx;
      this.astral$my = my;
      if (!ChatSearch.enabled()) {
         return;
      }
      this.astral$search.beginFrame();
      float off = this.astral$search.openOffset();
      if (off > 0.01F) {
         GlStateManager.pushMatrix();
         GlStateManager.translate(0.0F, off, 0.0F);
         this.astral$pushed = true;
      }
   }

   @Inject(method = "render", at = @At("RETURN"), require = 0)
   private void astral$renderTail(int mx, int my, float delta, CallbackInfo ci) {
      if (ChatSearch.enabled()) {
         if (this.astral$font == null || this.astral$font.tr != MinecraftClient.getInstance().textRenderer) {
            this.astral$font = new Font(MinecraftClient.getInstance().textRenderer);
         }
         GlStateManager.disableLighting();
         this.astral$search.drawPanel(GuiGraphics.INSTANCE, this.astral$font, this.width, this.height - 14, this.chatField.getText(), mx, my);
         GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
      }
      if (this.astral$pushed) {
         GlStateManager.popMatrix();
         this.astral$pushed = false;
      }
   }

   @WrapOperation(
      method = "render",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screen/ChatScreen;fill(IIIII)V", ordinal = 0),
      require = 0
   )
   private void astral$inputBar(int x1, int y1, int x2, int y2, int color, Operation<Void> op) {
      if (ChatSearch.enabled() && Modules.CHAT.roundedInput.get()) {
         this.astral$search.drawInputBar(GuiGraphics.INSTANCE, x1, y1, x2, y2, this.astral$mx, this.astral$my);
         GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
         GlStateManager.enableTexture();
      } else {
         op.call(x1, y1, x2, y2, color);
      }
   }

   @Unique
   private void astral$toggleSearch() {
      ChatSearch s = this.astral$search;
      if (!s.active) {
         s.toggle(this.chatField.getText());
         this.chatField.setText("");
      } else {
         s.toggle(null);
         this.chatField.setText(s.savedDraft);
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
   private void astral$key(char chr, int code, CallbackInfo ci) {
      if (!ChatSearch.enabled()) {
         return;
      }
      boolean ctrl = Screen.hasControlDown();
      boolean shift = Screen.hasShiftDown();
      ChatSearch s = this.astral$search;
      if (ChatSearch.searchOn() && code == Keyboard.KEY_F && ctrl && !shift) {
         this.astral$toggleSearch();
         ci.cancel();
         return;
      }
      if (ChatSearch.copyOn() && code == Keyboard.KEY_C && ctrl && shift) {
         this.astral$copy(s.active ? s.selected() : ChatLog.latest());
         ci.cancel();
         return;
      }
      if (s.active) {
         if (code == Keyboard.KEY_ESCAPE) {
            this.astral$toggleSearch();
            ci.cancel();
         } else if (code == Keyboard.KEY_RETURN || code == Keyboard.KEY_NUMPADENTER) {
            if (ChatSearch.copyOn()) {
               this.astral$copy(s.selected());
            }
            ci.cancel();
         } else if (code == Keyboard.KEY_UP) {
            s.move(-1);
            ci.cancel();
         } else if (code == Keyboard.KEY_DOWN) {
            s.move(1);
            ci.cancel();
         } else if (code == Keyboard.KEY_TAB) {
            ci.cancel();
         }
      }
   }

   @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true, require = 0)
   private void astral$click(int mx, int my, int button, CallbackInfo ci) {
      if (!ChatSearch.enabled() || button != 0) {
         return;
      }
      ChatSearch s = this.astral$search;
      if (s.iconAt(mx, my)) {
         this.astral$toggleSearch();
         ci.cancel();
         return;
      }
      int row = s.rowAt(mx, my);
      if (row >= 0) {
         s.sel = row;
         if (ChatSearch.copyOn()) {
            this.astral$copy(s.rowText(row));
         }
         ci.cancel();
      }
   }
}
