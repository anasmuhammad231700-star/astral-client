import sys; sys.path.insert(0,'polish2')
from rep import *
p='hud-1.21.11/src/main/java/com/astralclient/screen/AstralMenuScreen.java'
s=open(p).read()
s=ed(s,'''   private static final int HEADER = 34;
   private static final int FOOTER = 26;
   private static final int CARD_GAP = 6;
   private static final float PANEL_R = Ui.R_PANEL;
   private static final int ROW_H = 22;''','''   private static final int HEADER = 38;
   private static final int FOOTER = 28;
   /** 4px grid: card gap 8, card padding 8, row height 24 */
   private static final int CARD_GAP = 8;
   private static final float PANEL_R = Ui.R_PANEL;
   private static final int ROW_H = 24;
   private static final int CARD_H_DESC = 80;
   private static final int CARD_H = 56;''')
s=ed(s,'''   private final AstralTextBox search = new AstralTextBox("", 32, "⌕");''','''   private final AstralTextBox search = new AstralTextBox("", 32, null);''')
# new cached fields
s=ed(s,'''   private String countText = "";''','''   private String countText = "";
   // ---- polish pass 2: cached labels / state ----
   private Ui.Spaced sideModulesS;
   private Ui.Spaced sideClientS;
   private Ui.Spaced sideProfilesS;
   private Ui.Spaced clientWordS;
   private Ui.Spaced optionsS;
   private Ui.Spaced generalS;
   private Ui.Spaced shareS;
   private Ui.Spaced aboutS;
   private Ui.Spaced wpS;
   private String kbdSearch = "Ctrl F";
   private int kbdSearchW;
   private String noResultsHint = "";
   private String noFavorites = "";
   private String noFavoritesHint = "";
   private Component clearSearchLabel;
   private int enabledWordW;
   private int disabledWordW;
   private int equippedW;
   private float hClear;
   private int clearX;
   private int clearY;
   private boolean clearShown;
   private final Runnable clearSearchAction = () -> {
      this.search.setText("");
      this.search.focused = true;
   };''')
s=ed(s,'''      this.sideRowH = Math.max(9, Math.min(16, (this.sideB - this.sideY - 54) / (CATS.length + 2 + 1)));
      this.cX = this.sideX + this.sideW + 10;
      this.cRight = this.px + this.pw - 10;
      this.cTop = this.py + HEADER + 8;
      this.cBottom = this.py + this.ph - FOOTER - 6;
      this.closeX = this.px + this.pw - 26;
      this.closeY = this.py + 8;''','''      this.sideRowH = Math.max(10, Math.min(18, (this.sideB - this.sideY - 60) / (CATS.length + 2 + 1)));
      this.cX = this.sideX + this.sideW + 12;
      this.cRight = this.px + this.pw - 12;
      this.cTop = this.py + HEADER + 10;
      this.cBottom = this.py + this.ph - FOOTER - 8;
      this.closeX = this.px + this.pw - 30;
      this.closeY = this.py + (HEADER - 20) / 2;''')
s=ed(s,'''      this.cardH = ClientSettings.cardDescriptions.get() ? 76 : 56;
      int sw = Math.max(80, Math.min(190, Math.round(this.pw * 0.32F)));
      this.search.x = this.closeX - 8 - sw;
      this.search.y = this.py + 8;
      this.search.w = sw;
      this.search.h = 18;
      this.searchHintShown = this.trim(this.searchHint, this.search.w - 28);''','''      this.cardH = ClientSettings.cardDescriptions.get() ? CARD_H_DESC : CARD_H;
      int sw = Math.max(90, Math.min(210, Math.round(this.pw * 0.32F)));
      this.search.x = this.closeX - 8 - sw;
      this.search.y = this.py + (HEADER - 20) / 2;
      this.search.w = sw;
      this.search.h = 20;
      this.search.iconId = Ui.I_SEARCH;
      this.searchHintShown = this.trim(this.searchHint, this.search.w - 30);''')
s=ed(s,'''      int brandEnd = this.px + 32 + this.font.width(this.brand) + 5 + this.spacedW(this.clientWord, 1);''','''      int brandEnd = this.px + 36 + this.font.width(this.brand) + 6 + this.clientWordS.width;''')
s=ed(s,'''      this.editHudFooter = Component.literal(this.editHudText);''','''      this.editHudFooter = Component.literal(this.editHudText);
      this.sideModulesS = new Ui.Spaced(this.font, this.sideModules, 1);
      this.sideClientS = new Ui.Spaced(this.font, this.sideClient, 1);
      this.sideProfilesS = new Ui.Spaced(this.font, this.sideProfiles, 1);
      this.clientWordS = new Ui.Spaced(this.font, this.clientWord, 1);
      this.optionsS = new Ui.Spaced(this.font, I18n.get("astralclient.menu.options4", new Object[0]).toUpperCase(Locale.ROOT), 1);
      this.generalS = new Ui.Spaced(this.font, I18n.get("astralclient.settings.general", new Object[0]).toUpperCase(Locale.ROOT), 1);
      this.shareS = new Ui.Spaced(this.font, I18n.get("astralclient.share.title", new Object[0]).toUpperCase(Locale.ROOT), 1);
      this.aboutS = new Ui.Spaced(this.font, I18n.get("astralclient.settings.about", new Object[0]).toUpperCase(Locale.ROOT), 1);
      this.wpS = new Ui.Spaced(this.font, I18n.get("astralclient.waypoints.title", new Object[0]).toUpperCase(Locale.ROOT), 1);
      this.kbdSearch = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac") ? "Cmd F" : "Ctrl F";
      this.kbdSearchW = this.font.width(this.kbdSearch) + 8;
      this.noResultsHint = I18n.get("astralclient.menu.noResultsHint", new Object[0]);
      this.noFavorites = I18n.get("astralclient.menu.noFavorites", new Object[0]);
      this.noFavoritesHint = I18n.get("astralclient.menu.noFavoritesHint", new Object[0]);
      this.clearSearchLabel = Component.translatable("astralclient.menu.clearSearch");''')
s=ed(s,'''      this.newBadge = I18n.get("astralclient.cosmetics.new", new Object[0]);''','''      this.newBadge = I18n.get("astralclient.cosmetics.new", new Object[0]);
      this.equippedW = this.font.width(this.equippedWord);''')
s=ed(s,'''      this.disabledWord = I18n.get("astralclient.menu.disabled", new Object[0]);''','''      this.disabledWord = I18n.get("astralclient.menu.disabled", new Object[0]);
      this.enabledWordW = this.font.width(this.enabledWord);
      this.disabledWordW = this.font.width(this.disabledWord);''')
# card category label
s=ed(s,'''         c.nameLower = c.name.toLowerCase(Locale.ROOT);
         c.wrapW = -1;''','''         c.nameLower = c.name.toLowerCase(Locale.ROOT);
         c.catLabel = I18n.get(c.m.category.nameKey(), new Object[0]);
         c.wrapW = -1;''')
s=ed(s,'''      String headerDesc = "";''','''      String headerDesc = "";
      String catLabel = "";''')
# Cat enum icons
s=ed(s,'''      ALL("astralclient.filter.all", "▦"),
      FAVORITES("astralclient.filter.favorites", "★"),
      NEW("astralclient.filter.new", "✦"),
      HUD("astralclient.category.hud", "▣"),
      PVP("astralclient.category.pvp", "⚔"),
      VISUAL("astralclient.category.visual", "◉"),
      UTILITY("astralclient.category.utility", "⚒"),
      PERFORMANCE("astralclient.category.performance", "⚡"),
      SERVER("astralclient.filter.server", "☰");

      final String key;
      final String glyph;

      private Cat(String key, String glyph) {
         this.key = key;
         this.glyph = glyph;
      }''','''      ALL("astralclient.filter.all", "▦", Ui.I_GRID),
      FAVORITES("astralclient.filter.favorites", "★", Ui.I_STAR),
      NEW("astralclient.filter.new", "✦", Ui.I_SPARK),
      HUD("astralclient.category.hud", "▣", Ui.I_HUD),
      PVP("astralclient.category.pvp", "⚔", Ui.I_SWORD),
      VISUAL("astralclient.category.visual", "◉", Ui.I_EYE),
      UTILITY("astralclient.category.utility", "⚒", Ui.I_SLIDERS),
      PERFORMANCE("astralclient.category.performance", "⚡", Ui.I_BOLT),
      SERVER("astralclient.filter.server", "☰", Ui.I_SERVER);

      final String key;
      final String glyph;
      /** line icon (Ui.I_*): one consistent set for the sidebar */
      final int icon;

      private Cat(String key, String glyph, int icon) {
         this.key = key;
         this.glyph = glyph;
         this.icon = icon;
      }''')
s=ed(s,'''   private static final String[] TAB_GLYPHS = new String[]{"⚙", "✧"};''','''   private static final String[] TAB_GLYPHS = new String[]{"⚙", "✧"};
   private static final int[] TAB_ICONS = new int[]{Ui.I_GEAR, Ui.I_SHIRT};''')
open(p,'w').write(s)
