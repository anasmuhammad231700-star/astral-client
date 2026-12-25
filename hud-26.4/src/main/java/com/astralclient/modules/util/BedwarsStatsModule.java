package com.astralclient.modules.util;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.network.HypixelStats;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.StringSetting;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Bedwars / Hypixel stats in the tab list: star level and FKDR next to each name, from the public
 * Hypixel API with the user's own key. Information only (same data as /stats or plancke).
 */
public class BedwarsStatsModule extends Module {
   public final StringSetting apiKey = this.add(new StringSetting("hypixelApiKey", "", 64).secret());
   public final BoolSetting showStar = this.add(new BoolSetting("showStar", true));
   public final BoolSetting showFkdr = this.add(new BoolSetting("showFkdr", true));
   private final Map<UUID, Cached> tab = new HashMap<>();
   private boolean wasHypixel;
   private int settingsStamp;

   private static final class Cached {
      Component base;
      MutableComponent result;
      long statsAt = -1L;
      int stamp = -1;
   }

   public BedwarsStatsModule() {
      super("bwstats", Category.UTILITY, false);
      HypixelStats.setKeySource(this.apiKey::get);
      Runnable bump = () -> this.settingsStamp++;
      this.showStar.onChange = bump;
      this.showFkdr.onChange = bump;
      this.apiKey.onChange = () -> {
         this.settingsStamp++;
         HypixelStats.clearAll();
      };
   }

   public static boolean onHypixel(Minecraft mc) {
      if (mc == null || mc.player == null || mc.isLocalServer()) {
         return false;
      }

      ServerData s = mc.getCurrentServer();
      if (s == null || s.ip == null) {
         return false;
      }

      String ip = s.ip.toLowerCase(Locale.ROOT);
      return ip.contains("hypixel.net") || ip.contains("hypixel.io");
   }

   @Override
   public boolean tickAlways() {
      return true;
   }

   @Override
   public void onTick(Minecraft mc) {
      boolean hy = this.isEnabled() && onHypixel(mc);
      if (this.wasHypixel && !hy) {
         HypixelStats.clearQueue();
         this.tab.clear();
      }

      this.wasHypixel = hy;
   }

   @Override
   public void onDisable() {
      HypixelStats.clearQueue();
      this.tab.clear();
   }

   /** Called from the tab list (render thread). Returns the decorated name or the original. */
   public Component decorate(PlayerInfo info, Component name) {
      if (!this.isEnabled() || name == null || info == null || !this.wasHypixel || !this.showStar.get() && !this.showFkdr.get()) {
         return name;
      }

      UUID id = info.getProfile().id();
      HypixelStats.Entry e = HypixelStats.get(id);
      if (e == null || e.pending && e.at == 0L || !e.found) {
         return name;
      }

      Cached c = this.tab.get(id);
      if (c == null) {
         if (this.tab.size() > 400) {
            this.tab.clear();
         }

         c = new Cached();
         this.tab.put(id, c);
      }

      long at = e.at;
      if (c.result != null && c.statsAt == at && c.stamp == this.settingsStamp && name.equals(c.base)) {
         return c.result;
      }

      MutableComponent out = Component.empty().append(name);
      if (this.showStar.get()) {
         out.append(Component.literal(" [").withStyle(ChatFormatting.DARK_GRAY))
            .append(Component.literal(e.star + "✫").withStyle(starColor(e.star)))
            .append(Component.literal("]").withStyle(ChatFormatting.DARK_GRAY));
      }

      if (this.showFkdr.get()) {
         double f = e.fkdr;
         out.append(Component.literal(" " + String.format(Locale.ROOT, f >= 100.0 ? "%.0f" : "%.2f", f)).withStyle(fkdrColor(f)));
      }

      c.base = name;
      c.result = out;
      c.statsAt = at;
      c.stamp = this.settingsStamp;
      return out;
   }

   private static ChatFormatting starColor(int star) {
      int p = star / 100;
      return switch (p) {
         case 0 -> ChatFormatting.GRAY;
         case 1 -> ChatFormatting.WHITE;
         case 2 -> ChatFormatting.GOLD;
         case 3 -> ChatFormatting.AQUA;
         case 4 -> ChatFormatting.DARK_GREEN;
         case 5 -> ChatFormatting.DARK_AQUA;
         case 6 -> ChatFormatting.DARK_RED;
         case 7 -> ChatFormatting.LIGHT_PURPLE;
         case 8 -> ChatFormatting.BLUE;
         case 9 -> ChatFormatting.DARK_PURPLE;
         default -> ChatFormatting.YELLOW;
      };
   }

   private static ChatFormatting fkdrColor(double f) {
      if (f < 1.0) {
         return ChatFormatting.GRAY;
      } else if (f < 2.0) {
         return ChatFormatting.WHITE;
      } else if (f < 4.0) {
         return ChatFormatting.YELLOW;
      } else if (f < 7.0) {
         return ChatFormatting.GOLD;
      } else {
         return f < 10.0 ? ChatFormatting.RED : ChatFormatting.DARK_PURPLE;
      }
   }
}
