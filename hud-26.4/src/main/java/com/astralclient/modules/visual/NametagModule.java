package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.network.AstralBadges;
import com.astralclient.network.AstralNetwork;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.KeySetting;
import com.astralclient.setting.NumberSetting;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

public class NametagModule extends Module {
   public static final KeyMapping KEY = new KeyMapping("key.astralclient.nametags", Type.KEYBOARD, com.astralclient.util.Keys.UNBOUND, com.astralclient.util.Keys.CATEGORY);
   public static final Identifier ICON_FONT = Identifier.fromNamespaceAndPath("astralclient", "icons");
   public static final Component STAR = Component.literal("\ue000").setStyle(Style.EMPTY.withFont(new net.minecraft.network.chat.FontDescription.Resource(ICON_FONT)));
   public static final Component CROWN = Component.literal("\ue001").setStyle(Style.EMPTY.withFont(new net.minecraft.network.chat.FontDescription.Resource(ICON_FONT)));
   /** v1.4 rank badge: white Astral mark tinted per rank (\ue002), founder variant with a soft halo (\ue003). */
   private static final Style BADGE_STYLE = Style.EMPTY.withFont(new net.minecraft.network.chat.FontDescription.Resource(ICON_FONT));
   /** Astral Client founder rank, bound to the Mojang account UUID (cannot be claimed by name). */
   private static final java.util.UUID FOUNDER = java.util.UUID.fromString("72856044-1678-48e8-b44f-d14baabff204");

   public static boolean isFounder(Player p) {
      return p != null && FOUNDER.equals(p.getUUID());
   }

   /** Champagne-gold shimmer: a soft highlight sweeps across the name every ~2.4 s. */
   private static int founderColor(int i, int n) {
      double t = (System.currentTimeMillis() % 2400L) / 2400.0;
      double pos = n <= 1 ? 0.5 : (double) i / (n - 1);
      double hi = Math.max(0.0, 1.0 - Math.abs(pos - (t * 1.6 - 0.3)) * 4.0);
      int r = (int) (232 + (255 - 232) * hi), g = (int) (176 + (241 - 176) * hi), b = (int) (74 + (204 - 74) * hi);
      return r << 16 | g << 8 | b;
   }

   private static Component founderName(Player player, Component name) {
      String s = name.getString();
      if (!s.equals(player.getName().getString())) return name; // server-styled names (ranks, teams) stay as the server sent them
      MutableComponent out = Component.empty();
      for (int i = 0; i < s.length(); i++) {
         out.append(Component.literal(String.valueOf(s.charAt(i))).setStyle(Style.EMPTY.withColor(founderColor(i, s.length()))));
      }
      return out;
   }

   public final BoolSetting showOwn = this.add(new BoolSetting("showOwn", false));
   public final BoolSetting textShadow = this.add(new BoolSetting("shadow", true));
   public final NumberSetting bgOpacity = this.add(new NumberSetting("bgOpacity", 25.0, 0.0, 100.0, 5.0).suffix("%"));
   public final BoolSetting astralLogo = this.add(new BoolSetting("astralLogo", true));
   public final KeySetting key = this.add(new KeySetting("hideKey", KEY));
   public boolean hidden;

   public NametagModule() {
      super("nametag", Category.VISUAL, true);
   }

   @Override
   public void onTick(Minecraft mc) {
      if (this.key.consumePress() && mc.gui.screen() == null) {
         this.hidden = !this.hidden;
      }
   }

   @Override
   public void onDisable() {
      this.hidden = false;
   }

   /** Rank badge glyph for an Astral user, tinted with the rank colour (founder: animated accent with halo). */
   public static Component badge(java.util.UUID id) {
      AstralBadges.Rank r = AstralBadges.rankOf(id);
      return Component.literal(r == AstralBadges.Rank.FOUNDER ? "\ue003" : "\ue002").setStyle(BADGE_STYLE.withColor(AstralBadges.color(r)));
   }

   /** True when this player gets a badge: setting on and a verified Astral user (or the founder account). */
   public boolean showsBadge(java.util.UUID id) {
      return this.astralLogo.get() && id != null && (AstralNetwork.isAstralUser(id) || AstralBadges.FOUNDER_UUID.equals(AstralBadges.key(id)));
   }

   /** Nametag: [badge] name; the founder keeps the champagne-gold name. */
   public Component decorate(Player player, Component name) {
      if (player == null || name == null) {
         return name;
      }
      Component n = isFounder(player) ? founderName(player, name) : name;
      if (!this.showsBadge(player.getUUID())) {
         return n;
      }
      return Component.empty().append(badge(player.getUUID())).append(" ").append(n);
   }

   /** Tab list: [badge] name. */
   public Component decorateTab(java.util.UUID id, Component name) {
      if (name == null || !this.showsBadge(id)) {
         return name;
      }
      return Component.empty().append(badge(id)).append(" ").append(name);
   }
}
