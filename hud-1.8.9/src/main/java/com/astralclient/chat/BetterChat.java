package com.astralclient.chat;

import com.astralclient.gui.I18n;
import com.astralclient.module.Modules;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

/**
 * v1.5 Better Chat platform glue (1.8.9): name highlight, mention ping, clipboard copy with feedback. 1.8.9 chat has
 * only the 16 legacy colours, so the highlight uses BLUE + bold (the closest to the #7C8CFF accent).
 */
public final class BetterChat {
   private BetterChat() {
   }

   public static String playerName() {
      MinecraftClient mc = MinecraftClient.getInstance();
      return mc.getSession() != null ? mc.getSession().getUsername() : null;
   }

   /** Rebuilds the message with every whole-word occurrence of the player's name highlighted; other parts keep their
    *  resolved style (click / hover events included). Display only. */
   public static Text highlight(Text msg, String name) {
      String ln = name.toLowerCase(Locale.ROOT);
      LiteralText out = new LiteralText("");
      for (Text part : msg) {
         String text = part.computeValue();
         if (text == null || text.isEmpty()) {
            continue;
         }
         Style style = part.getStyle().deepCopy();
         String low = text.toLowerCase(Locale.ROOT);
         int i = 0;
         int k;
         while ((k = ChatLog.indexOfWord(low, ln, i)) >= 0) {
            if (k > i) {
               out.append(new LiteralText(text.substring(i, k)).setStyle(style.deepCopy()));
            }
            Style hs = style.deepCopy();
            hs.setFormatting(Formatting.BLUE);
            hs.setBold(true);
            out.append(new LiteralText(text.substring(k, k + ln.length())).setStyle(hs));
            i = k + ln.length();
         }
         if (i < text.length()) {
            out.append(new LiteralText(text.substring(i)).setStyle(style.deepCopy()));
         }
      }
      return out;
   }

   /** Called for every incoming chat line (after compacting). Returns the message to show. */
   public static Text onMessage(Text msg, boolean compacted) {
      ChatLog.setLimit(Modules.CHAT.historyLimit());
      String raw = msg.asUnformattedString();
      if (compacted) {
         ChatLog.bumpLast();
      } else {
         ChatLog.add(raw);
      }
      String name = playerName();
      if (!compacted && ChatLog.mentions(ChatLog.strip(raw), name) && !ChatLog.fromSelf(ChatLog.strip(raw), name)) {
         if (Modules.CHAT.mentionSound.get()) {
            MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(new Identifier("random.orb"), 1.6F));
         }
         if (Modules.CHAT.highlightName.get()) {
            return highlight(msg, name);
         }
      }
      return msg;
   }

   public static void copy(String text) {
      MinecraftClient mc = MinecraftClient.getInstance();
      Screen.setClipboard(text);
      if (mc.inGameHud != null) {
         mc.inGameHud.setOverlayMessage(Formatting.GREEN + I18n.get("astralclient.chat.copied"), false);
      }
   }
}
