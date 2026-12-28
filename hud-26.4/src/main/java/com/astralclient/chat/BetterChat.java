package com.astralclient.chat;

import com.astralclient.module.Modules;
import com.astralclient.util.Ui;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;

/** v1.5 Better Chat platform glue (26.4): name highlight, mention ping, clipboard copy with feedback. */
public final class BetterChat {
   private BetterChat() {
   }

   public static String playerName() {
      Minecraft mc = Minecraft.getInstance();
      return mc.getUser() != null ? mc.getUser().getName() : null;
   }

   /** Rebuilds the message with every whole-word occurrence of the player's name in the accent colour, bold. Styles
    *  (click / hover events) of the other parts are kept. Display only: runs after signature checks. */
   public static Component highlight(Component msg, String name) {
      String ln = name.toLowerCase(Locale.ROOT);
      int color = Ui.accent() & 0xFFFFFF;
      MutableComponent out = Component.empty();
      msg.visitUnbounded((style, text) -> {
         String low = text.toLowerCase(Locale.ROOT);
         int i = 0;
         int k;
         while ((k = ChatLog.indexOfWord(low, ln, i)) >= 0) {
            if (k > i) {
               out.append(Component.literal(text.substring(i, k)).withStyle(style));
            }
            out.append(Component.literal(text.substring(k, k + ln.length())).withStyle(style.withColor(color).withBold(true)));
            i = k + ln.length();
         }
         if (i < text.length()) {
            out.append(Component.literal(text.substring(i)).withStyle(style));
         }
         return Optional.<Object>empty();
      }, Style.EMPTY);
      return out;
   }

   /** Called for every incoming chat line (after compacting). Returns the message to show. */
   public static Component onMessage(Component msg, boolean compacted) {
      ChatLog.setLimit(Modules.CHAT.historyLimit());
      String raw = msg.getString();
      if (compacted) {
         ChatLog.bumpLast();
      } else {
         ChatLog.add(raw);
      }
      String name = playerName();
      if (!compacted && ChatLog.mentions(raw, name) && !ChatLog.fromSelf(raw, name)) {
         if (Modules.CHAT.mentionSound.get()) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(SoundEvents.EXPERIENCE_ORB_PICKUP), 1.6F, 0.6F));
         }
         if (Modules.CHAT.highlightName.get()) {
            return highlight(msg, name);
         }
      }
      return msg;
   }

   public static void copy(String text) {
      Minecraft mc = Minecraft.getInstance();
      mc.keyboardHandler.setClipboard(text);
      mc.gui.hud.setOverlayMessage(Component.literal(I18n.get("astralclient.chat.copied")).withColor(Ui.DS_SUCCESS & 0xFFFFFF), false);
   }
}
