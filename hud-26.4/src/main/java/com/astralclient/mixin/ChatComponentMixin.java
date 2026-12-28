package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.modules.util.ChatTweaksModule;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChatComponent.class)
public class ChatComponentMixin {
   @Unique
   private static final DateTimeFormatter H24 = DateTimeFormatter.ofPattern("HH:mm");
   @Unique
   private static final DateTimeFormatter H24S = DateTimeFormatter.ofPattern("HH:mm:ss");
   @Unique
   private static final DateTimeFormatter H12 = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
   @Unique
   private static final DateTimeFormatter H12S = DateTimeFormatter.ofPattern("h:mm:ss a", Locale.ENGLISH);
   @Shadow
   @Final
   private List<GuiMessage> allMessages;
   @Shadow
   @Final
   private List<GuiMessage.Line> trimmedMessages;
   @Unique
   private String astral$last;
   @Unique
   private int astral$count;

   @ModifyVariable(
      method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V",
      at = @At("HEAD"),
      argsOnly = true,
      require = 0
   )
   private Component astral$message(Component message) {
      Component out = Modules.SCREENSHOT.apply(message);
      out = Modules.NICK.apply(out);
      ChatTweaksModule chat = Modules.CHAT;
      if (!chat.isEnabled()) {
         return out;
      }
      boolean compacted = false;
      if (chat.compact.get()) {
         String raw = out.getString();
         if (raw.equals(this.astral$last) && !raw.isBlank() && !this.allMessages.isEmpty()) {
            this.astral$count++;
            this.allMessages.remove(0);
            if (!this.trimmedMessages.isEmpty()) {
               this.trimmedMessages.remove(0);
               while (!this.trimmedMessages.isEmpty() && !this.trimmedMessages.get(0).endOfEntry()) {
                  this.trimmedMessages.remove(0);
               }
            }
            out = Component.empty().append(out).append(Component.literal(" (x" + this.astral$count + ")").withStyle(ChatFormatting.GRAY));
            compacted = true;
         } else {
            this.astral$last = raw;
            this.astral$count = 1;
         }
      }
      // v1.5 Better Chat: search/copy log, own-name highlight + ping (display only, after signature checks)
      out = com.astralclient.chat.BetterChat.onMessage(out, compacted);
      if (chat.timestamps.get()) {
         boolean s = chat.seconds.get();
         DateTimeFormatter f = chat.timeFormat.is("h12") ? (s ? H12S : H12) : (s ? H24S : H24);
         out = Component.literal("[" + LocalTime.now().format(f) + "] ").withStyle(ChatFormatting.DARK_GRAY).append(out);
      }
      return out;
   }

   /** v1.5 Better Chat: configurable history length (vanilla keeps 100 messages / lines). */
   @org.spongepowered.asm.mixin.injection.ModifyConstant(
      method = {"addMessageToDisplayQueue", "addMessageToQueue"},
      constant = @org.spongepowered.asm.mixin.injection.Constant(intValue = 100),
      require = 0
   )
   private int astral$history(int max) {
      return Modules.CHAT.historyLimit();
   }

   @ModifyExpressionValue(
      method = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V",
      at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 1),
      require = 0
   )
   private float astral$chatBackground(float opacity) {
      return Modules.CHAT.isEnabled() && Modules.CHAT.noBackground.get() ? 0.0F : opacity;
   }
}
