package com.astralclient.screen;

// Shared source: this file is the 1.21.11 AstralMenuScreen ported onto the 1.8.9 gui/ stand-ins (GuiGraphics, Font,
// Component, Ui...). Layout, motion and behaviour are kept line for line; only the platform calls differ (marked 1.8.9).
import com.astralclient.gui.Anim;
import com.astralclient.gui.ChatFormatting;
import com.astralclient.gui.Component;
import com.astralclient.gui.GuiGraphics;
import com.astralclient.gui.I18n;
import com.astralclient.gui.Matrix3x2fStack;
import com.astralclient.gui.Notice;
import com.astralclient.gui.RenderPipelines;
import com.astralclient.gui.Ui;
import com.astralclient.cosmetics.CosmeticIds;
import com.astralclient.cosmetics.Emotes;
import com.astralclient.cosmetics.Emotes.Emote;
import com.astralclient.config.LayoutCode;
import com.mojang.blaze3d.platform.GLX;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;


import com.astralclient.AstralClient;
import com.astralclient.config.AstralConfig;
import com.astralclient.config.ClientSettings;
import com.astralclient.config.Profiles;
import com.astralclient.config.Waypoint;
import com.astralclient.cosmetics.Cosmetics;
import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.module.Module;
import com.astralclient.module.ModuleTags;
import com.astralclient.module.Modules;
import com.astralclient.modules.util.WaypointsModule;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.KeySetting;
import com.astralclient.setting.ModeSetting;
import com.astralclient.setting.NumberSetting;
import com.astralclient.setting.Setting;
import com.astralclient.setting.StringSetting;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AstralMenuScreen extends AstralUiScreen {
   private static AstralMenuScreen.Tab lastTab = AstralMenuScreen.Tab.MODS;
   private static AstralMenuScreen.Cat lastCat = AstralMenuScreen.Cat.ALL;
   private static String lastSearch = "";
   private static int lastCosSection = 0;
   private static float previewYaw = 160.0F;

   // ---- layout constants ----
   private static final int HEADER = 38;
   private static final int FOOTER = 28;
   /** 4px grid: card gap 8, card padding 8, row height 24 */
   private static final int CARD_GAP = 8;
   private static final float PANEL_R = Ui.R_PANEL;
   private static final int ROW_H = 24;
   private static final int CARD_H_DESC = 84;
   private static final int CARD_H = 56;

   // ---- palette: design system v1 "Obsidian" (work/DESIGN_SYSTEM.md) ----
   private static final int EDGE = Ui.DS_BORDER_STRONG;
   private static final int SURF = Ui.DS_CARD;
   private static final int SURF_HI = Ui.DS_HOVER;
   private static final int INK = Ui.DS_TEXT;
   private static final int INK_MUTED = Ui.DS_MUTED;
   private static final int INK_DIM = Ui.DS_FAINT;
   private static final int GOOD = Ui.DS_SUCCESS;
   private static final int FAV = Ui.DS_WARNING;
   private static final float SPEED = Ui.SPEED;

   private final Screen parent;
   private AstralMenuScreen.Tab tab = lastTab;
   private AstralMenuScreen.Cat cat = lastCat;
   private int renaming = -1;
   private final AstralTextBox renameBox = new AstralTextBox("", 20, null);
   private boolean scrollDrag;
   private float scrollGrab;
   private final int[] scrollTrack = new int[3];
   private boolean scrollTrackSet;
   private int sbTop;
   private int sbH;
   private int sbBarH;
   private final Runnable scrollGrabAction = this::grabScrollbar;
   private Module editing;
   private int cosSection = lastCosSection;
   private final AstralTextBox search = new AstralTextBox("", 32, null);
   private final Map<StringSetting, AstralTextBox> fields = new IdentityHashMap<>();
   private final List<AstralTextBox> visibleFields = new ArrayList<>();
   private final Map<Module, AstralMenuScreen.Card> cards = new IdentityHashMap<>();
   private final List<AstralMenuScreen.Card> visible = new ArrayList<>();
   private final List<Setting> settingRows = new ArrayList<>();
   /** client settings without hidden ones (the favourites list is data, not a control) */
   private final List<Setting> clientRows = new ArrayList<>();
   private final Anim.Values anims = new Anim.Values();
   private float scroll;
   private float scrollTarget;
   private int contentHeight;
   private int viewHeight;
   private long listAnimStart;
   private long subOpenedAt;
   private NumberSetting dragging;
   private int dragX;
   private int dragW;
   private int numDragX;
   private int numDragW;
   private KeySetting listening;
   private boolean draggingPreview;
   private int previewX1;
   private int previewY1;
   private int previewX2;
   private int previewY2;
   private float secIndX = -1.0F;
   private float secIndW;
   private float sideIndY = -1.0F;
   private float curScale = 1.0F;
   // scala propria del menu (come Lunar): con la scala GUI automatica il menu non diventa enorme
   private float uiK = 1.0F;
   private float gcx;
   private float gcy;
   private int px;
   private int py;
   private int pw;
   private int ph;
   private int lastMx;
   private int lastMy;
   private double lastMouseXRaw;

   // ---- cached layout (recomputed in init / on resize only) ----
   private int sideX;
   private int sideY;
   private int sideW;
   private int sideB;
   private int sideRowH;
   private int cX;
   private int cRight;
   private int cTop;
   private int cBottom;
   private int closeX;
   private int closeY;
   private int cols;
   private int cardW;
   private int cardH;
   private int gridW;
   private boolean showClientWord;

   // ---- cached strings / state (no per-frame allocation) ----
   private Component brand;
   private String clientWord = "";
   private String searchHint = "";
   private String noResults = "";
   private String sideModules = "";
   private String sideClient = "";
   private String sideProfiles = "";
   private String editHudText = "";
   private String bugText = "";
   private float hBug;
   private final Runnable openBugAction = this::openBugReport;
   private final Runnable exportAction = this::exportCode;
   private final Runnable importAction = this::importCode;
   private Component shareTitle;
   private Component shareExport;
   private Component shareImport;
   private String shareDesc = "";
   private String versionText = "";
   private String enabledWord = "";
   private String disabledWord = "";
   private String newWord = "";
   private String modsSuffix = "";
   private String resultsTitle = "";
   private String resultsFor = "";
   private final String[] catNames = new String[CATS.length];
   private final String[] catCounts = new String[CATS.length];
   private final String[] tabNames = new String[2];
   private final float[] catHover = new float[CATS.length];
   private final float[] tabHover = new float[2];
   private final Runnable[] catActions = new Runnable[CATS.length];
   private final Runnable[] tabActions = new Runnable[2];
   private final Runnable newProfileAction;
   private String countText = "";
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
   };
   private String searchHintShown = "";
   private String titleFor;
   private int titleForW;
   private String titleShown = "";
   private int gearW = 8;
   private final String[] catShown = new String[CATS.length];
   private final int[] catShownW = new int[CATS.length];
   private final String[] tabShown = new String[2];
   private final int[] tabShownW = new int[2];
   private Runnable[] profSwitch = new Runnable[0];
   private Runnable[] profDelete = new Runnable[0];
   private Runnable[] profRename = new Runnable[0];
   private int countEnabled = -1;
   private long countAt;
   private String visibleCount = "";
   private float hClose;
   private float hEdit;
   private float hBack;
   private float hHdrToggle;
   private float hAdd;
   private float sbHover;
   // ---- per-frame allocation-free caches (rebuilt in refreshStrings / lazily once per key) ----
   private final Anim.Values pillAnims = new Anim.Values(true);
   private final Anim.Values knobAnims = new Anim.Values(true);
   private final Anim.Values cosHover = new Anim.Values(true);
   private final Anim.Values cosSel = new Anim.Values(true);
   private final Map<Setting, RowLabel> rowLabels = new IdentityHashMap<>();
   private final Map<NumberSetting, Object[]> numText = new IdentityHashMap<>();
   private final Map<ModeSetting, Object[]> modeLabels = new IdentityHashMap<>();
   private Component pressKeyLabel;
   private Component resetLabel;
   private Component editHudLabel;
   private Component resetHudLabel;
   private Component openFolderLabel;
   private Component wpAddLabel;
   private Component editHudFooter;
   private Component bugFooter;
   private Component generalTitle;
   private Component aboutTitle;
   private Component wpTitle;
   private Component wpEmpty;
   private final String[] cosNames = new String[COS_SECTIONS.length];
   private final int[] cosTw = new int[COS_SECTIONS.length];
   private final int[] cosW = new int[COS_SECTIONS.length];
   private final String[] cosShown = new String[COS_SECTIONS.length];
   private final int[] cosShownW = new int[COS_SECTIONS.length];
   private final Runnable[] cosSecActions = new Runnable[COS_SECTIONS.length];
   private String equippedWord = "";
   private String freeWord = "";
   private String dragWord = "";
   private String dragShown = "";
   private int dragShownW = -1;
   private String animatedBadge = "";
   private String newBadge = "";
   private final Map<String, String> cosItemNames = new java.util.HashMap<>();
   private final Map<String[], Runnable[]> pickActions = new IdentityHashMap<>();
   private Runnable[] capeActions;
   private Runnable[] emoteActions;
   private final String[] emoteNames = new String[Emote.values().length];
   private final Note[] notes = new Note[12];
   private String[] aboutTexts = new String[0];
   private final Runnable resetHudAction = () -> {
      for (HudModule m : Modules.HUD) {
         m.resetPosition();
         m.forceRefresh();
      }

      AstralConfig.save();
   };
   private final Runnable openFolderAction = () -> openConfigFolder();
   private final Runnable openEditorAction = this::openEditor;
   private final Runnable backAction = this::backToList;
   private final Runnable closeAction = this::startClose;
   private final Runnable addWaypointAction = () -> {
      if (this.client != null && Modules.WAYPOINTS.addHere(this.client) != null) {
         AstralConfig.save();
      }
   };
   private final Runnable resetModuleAction = () -> {
      Module m = this.editing;
      if (m != null) {
         m.resetSettings();
         if (m instanceof HudModule) {
            ((HudModule)m).forceRefresh();
         }

         this.fields.clear();
         this.numText.clear();
      }
   };
   private final Runnable toggleEditingAction = () -> {
      if (this.editing != null) {
         this.editing.toggle();
      }
   };

   private static final AstralMenuScreen.Cat[] CATS = AstralMenuScreen.Cat.values();
   private static final String[] TAB_GLYPHS = new String[]{"⚙", "✧"};
   private static final int[] TAB_ICONS = new int[]{Ui.I_GEAR, Ui.I_SHIRT};

   public AstralMenuScreen(Screen parent) {
      this(parent, (Module)null);
   }

   public AstralMenuScreen(Screen parent, Module open) {
      super(Component.translatable("astralclient.menu.title"), true);
      this.parent = parent;
      if (open != null) {
         this.editing = open;
         this.tab = AstralMenuScreen.Tab.MODS;
         this.subOpenedAt = System.nanoTime();
      }

      for (Module m : MODS) {
         this.cards.put(m, new AstralMenuScreen.Card(m));
      }

      for (int i = 0; i < CATS.length; i++) {
         AstralMenuScreen.Cat c = CATS[i];
         this.catActions[i] = () -> this.selectCat(c);
      }

      this.tabActions[0] = () -> this.setTab(AstralMenuScreen.Tab.SETTINGS);
      this.tabActions[1] = () -> this.setTab(AstralMenuScreen.Tab.COSMETICS);
      this.newProfileAction = () -> this.startRename(Profiles.saveAsNew(I18n.get("astralclient.menu.newProfile", new Object[0])));
      this.search.setText(lastSearch);
      this.search.onChange(s -> {
         lastSearch = s;
         this.resetScroll();
         this.refilter();
      });
   }

   /** Opens the menu on a tab (used by the home screen tiles). */
   public AstralMenuScreen(Screen parent, AstralMenuScreen.Tab tab) {
      this(parent, (Module)null);
      if (tab != null) {
         this.tab = tab;
         lastTab = tab;
      }
   }

   public void setTab(AstralMenuScreen.Tab t) {
      if (t != this.tab || this.editing != null) {
         this.tab = t;
         lastTab = t;
         this.editing = null;
         this.listening = null;
         this.resetScroll();
         this.refilter();
      }
   }

   public void setCosmeticsSection(int s) {
      lastCosSection = s;
      if (s != this.cosSection) {
         // ids like "none" exist in several sections: start their hover/selection fresh
         this.cosSel.clear();
      }

      this.cosSection = s;
      this.resetScroll();
   }

   private void selectCat(AstralMenuScreen.Cat c) {
      boolean changed = c != this.cat || this.tab != AstralMenuScreen.Tab.MODS || this.editing != null;
      this.cat = c;
      lastCat = c;
      if (this.tab != AstralMenuScreen.Tab.MODS || this.editing != null) {
         this.setTab(AstralMenuScreen.Tab.MODS);
      }

      if (changed) {
         this.resetScroll();
         this.refilter();
      }
   }

   public void init() {
      super.init();
      ClientSettings.menuScale.onChange = this.rescaleAction;
      this.applyMenuScale();
      this.pw = Math.min(this.width - 16, 760);
      this.ph = Math.min(this.height - 16, 440);
      this.px = (this.width - this.pw) / 2;
      this.py = (this.height - this.ph) / 2;
      this.sideW = Math.max(92, Math.min(128, Math.round(this.pw * 0.2F)));
      this.sideX = this.px + 10;
      this.sideY = this.py + HEADER + 10;
      this.sideB = this.py + this.ph - FOOTER - 8;
      // fit categories + client tabs (+ at least one profile row) into the sidebar height
      this.sideRowH = Math.max(10, Math.min(18, (this.sideB - this.sideY - 60) / (CATS.length + 2 + 1)));
      this.cX = this.sideX + this.sideW + 12;
      this.cRight = this.px + this.pw - 12;
      this.cTop = this.py + HEADER + 10;
      this.cBottom = this.py + this.ph - FOOTER - 8;
      this.closeX = this.px + this.pw - 32;
      this.closeY = this.py + (HEADER - 20) / 2;
      this.gridW = this.cRight - this.cX - 8;
      this.cols = this.gridW >= 640 ? 5 : this.gridW >= 470 ? 4 : (this.gridW >= 330 ? 3 : (this.gridW >= 200 ? 2 : 1));
      this.cardW = (this.gridW - CARD_GAP * (this.cols - 1)) / this.cols;
      this.refreshStrings();
      this.cardH = ClientSettings.cardDescriptions.get() ? CARD_H_DESC : CARD_H;
      int sw = Math.max(90, Math.min(210, Math.round(this.pw * 0.32F)));
      this.search.x = this.closeX - 8 - sw;
      this.search.y = this.py + (HEADER - 20) / 2;
      this.search.w = sw;
      this.search.h = 20;
      this.search.iconId = Ui.I_SEARCH;
      this.searchHintShown = this.trim(this.searchHint, this.search.w - 30);
      java.util.Arrays.fill(this.catShownW, Integer.MIN_VALUE);
      java.util.Arrays.fill(this.tabShownW, Integer.MIN_VALUE);
      this.gearW = this.font.width("\u2699");
      int brandEnd = this.px + 16 + Math.round(Ui.wordmarkWidth(Ui.WORDMARK_H));
      this.showClientWord = brandEnd + 12 < this.search.x;
      this.sideIndY = -1.0F;
      this.refilter();
      this.recount();
   }

   private void refreshStrings() {
      this.brand = Component.literal("ASTRAL").withStyle(ChatFormatting.BOLD);
      this.clientWord = I18n.get("astralclient.menu.brand", new Object[0]).toUpperCase(Locale.ROOT);
      this.searchHint = I18n.get("astralclient.menu.search", new Object[0]);
      this.noResults = I18n.get("astralclient.menu.noResults", new Object[0]);
      this.sideModules = I18n.get("astralclient.menu.side.modules", new Object[0]).toUpperCase(Locale.ROOT);
      this.sideClient = I18n.get("astralclient.menu.side.client", new Object[0]).toUpperCase(Locale.ROOT);
      this.sideProfiles = I18n.get("astralclient.menu.profiles", new Object[0]).toUpperCase(Locale.ROOT);
      this.editHudText = I18n.get("astralclient.menu.editHudLayout", new Object[0]);
      this.bugText = I18n.get("astralclient.menu.reportBug", new Object[0]);
      this.shareTitle = Component.translatable("astralclient.share.title");
      this.shareExport = Component.translatable("astralclient.share.export");
      this.shareImport = Component.translatable("astralclient.share.import");
      this.shareDesc = I18n.get("astralclient.share.desc", new Object[0]);
      this.versionText = "Astral Client v" + AstralClient.VERSION + "  ·  Minecraft " + "1.8.9";
      this.enabledWord = I18n.get("astralclient.menu.enabled", new Object[0]);
      this.disabledWord = I18n.get("astralclient.menu.disabled", new Object[0]);
      this.enabledWordW = this.font.width(this.enabledWord);
      this.disabledWordW = this.font.width(this.disabledWord);
      this.newWord = I18n.get("astralclient.menu.new", new Object[0]).toUpperCase(Locale.ROOT);
      this.modsSuffix = I18n.get("astralclient.menu.modsSuffix", new Object[0]);
      this.tabNames[0] = I18n.get("astralclient.menu.tab4.settings", new Object[0]);
      this.tabNames[1] = I18n.get("astralclient.menu.tab4.cosmetics", new Object[0]);

      for (int i = 0; i < CATS.length; i++) {
         this.catNames[i] = I18n.get(CATS[i].key, new Object[0]);
      }

      this.pressKeyLabel = Component.literal("> ").append(Component.translatable("astralclient.menu.pressKey")).append(" <");
      this.resetLabel = Component.translatable("astralclient.menu.reset");
      this.editHudLabel = Component.translatable("astralclient.menu.editHud");
      this.resetHudLabel = Component.translatable("astralclient.settings.resetHud");
      this.openFolderLabel = Component.translatable("astralclient.settings.openFolder");
      this.wpAddLabel = Component.translatable("astralclient.waypoints.add");
      this.wpTitle = Component.translatable("astralclient.waypoints.title");
      this.wpEmpty = Component.translatable("astralclient.waypoints.empty");
      this.generalTitle = Component.translatable("astralclient.settings.general");
      this.aboutTitle = Component.translatable("astralclient.settings.about");
      this.editHudFooter = Component.literal(this.editHudText);
      this.sideModulesS = new Ui.Spaced(this.font, this.sideModules, 1);
      this.sideClientS = new Ui.Spaced(this.font, this.sideClient, 1);
      this.sideProfilesS = new Ui.Spaced(this.font, this.sideProfiles, 1);
      this.clientWordS = new Ui.Spaced(this.font, this.clientWord, 1);
      this.optionsS = new Ui.Spaced(this.font, I18n.get("astralclient.menu.options4", new Object[0]).toUpperCase(Locale.ROOT), 1);
      this.generalS = new Ui.Spaced(this.font, I18n.get("astralclient.settings.general", new Object[0]).toUpperCase(Locale.ROOT), 1);
      this.shareS = new Ui.Spaced(this.font, I18n.get("astralclient.share.title", new Object[0]).toUpperCase(Locale.ROOT), 1);
      this.aboutS = new Ui.Spaced(this.font, I18n.get("astralclient.settings.about", new Object[0]).toUpperCase(Locale.ROOT), 1);
      this.wpS = new Ui.Spaced(this.font, I18n.get("astralclient.waypoints.title", new Object[0]).toUpperCase(Locale.ROOT), 1);
      this.systemS = new Ui.Spaced(this.font, I18n.get("astralclient.settings.system", new Object[0]).toUpperCase(Locale.ROOT), 1);
      this.previewS = new Ui.Spaced(this.font, I18n.get("astralclient.menu.preview", new Object[0]).toUpperCase(Locale.ROOT), 1);
      this.toolsS = new Ui.Spaced(this.font, I18n.get("astralclient.settings.tools", new Object[0]).toUpperCase(Locale.ROOT), 1);
      String[] presetKeys = {"astralclient.crosshair.presetClassic", "astralclient.crosshair.presetPro", "astralclient.crosshair.presetDot", "astralclient.crosshair.presetCircle"};
      for (int i = 0; i < 4; i++) {
         this.presetLabels[i] = Component.translatable(presetKeys[i]);
      }
      this.previewHint = I18n.get("astralclient.crosshair.previewHint", new Object[0]);
      this.previewHintDyn = I18n.get("astralclient.crosshair.previewHintDynamic", new Object[0]);
      this.benchTitle = I18n.get("astralclient.bench.title", new Object[0]);
      this.benchDesc = I18n.get("astralclient.bench.desc", new Object[]{com.astralclient.bench.Benchmark.DEFAULT_SECONDS, com.astralclient.bench.Benchmark.WARMUP_SECONDS});
      this.benchWaiting = I18n.get("astralclient.bench.waiting", new Object[0]);
      this.benchActive = I18n.get("astralclient.bench.inProgress", new Object[0]);
      this.benchStartLabel = Component.translatable("astralclient.bench.start", new Object[]{com.astralclient.bench.Benchmark.DEFAULT_SECONDS});
      this.benchLastLabel = Component.translatable("astralclient.bench.last");
      this.replayTitle = I18n.get("astralclient.replay.title", new Object[0]);
      this.replayState = com.astralclient.compat.ReplayCompat.installed()
         ? I18n.get("astralclient.replay.installed", new Object[]{com.astralclient.compat.ReplayCompat.version()})
         : (com.astralclient.compat.ReplayCompat.availableForThisVersion() ? I18n.get("astralclient.replay.notInstalled", new Object[0])
            : com.astralclient.compat.ReplayCompat.unavailableText());
      this.replayOpenLabel = Component.translatable("astralclient.replay.open");
      this.hypixelBadge = I18n.get("astralclient.hypixel.badge", new Object[0]);
      this.resetClientLabel = Component.translatable("astralclient.settings.resetClient");
      this.resetConfirmLabel = Component.translatable("astralclient.settings.resetConfirm");
      this.memTitle = I18n.get("astralclient.home.memory", new Object[0]);
      this.sysAt = 0L;
      this.kbdSearch = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac") ? "Cmd F" : "Ctrl F";
      this.kbdSearchW = this.font.width(this.kbdSearch) + 8;
      this.noResultsHint = I18n.get("astralclient.menu.noResultsHint", new Object[0]);
      this.noFavorites = I18n.get("astralclient.menu.noFavorites", new Object[0]);
      this.noFavoritesHint = I18n.get("astralclient.menu.noFavoritesHint", new Object[0]);
      this.clearSearchLabel = Component.translatable("astralclient.menu.clearSearch");
      this.bugFooter = Component.literal(this.bugText);
      this.rowLabels.clear();
      this.numText.clear();
      this.modeLabels.clear();
      this.cosItemNames.clear();
      this.fitCache.clear();
      this.equippedWord = I18n.get("astralclient.cosmetics.equipped", new Object[0]);
      this.freeWord = I18n.get("astralclient.cosmetics.free", new Object[0]);
      this.dragWord = I18n.get("astralclient.cosmetics.drag", new Object[0]);
      this.dragShownW = -1;
      this.animatedBadge = "\u25B6 " + I18n.get("astralclient.cosmetics.animated", new Object[0]);
      this.newBadge = I18n.get("astralclient.cosmetics.new", new Object[0]);
      this.equippedW = this.font.width(this.equippedWord);
      for (int i = 0; i < COS_SECTIONS.length; i++) {
         this.cosNames[i] = I18n.get(COS_SECTIONS[i], new Object[0]);
         this.cosTw[i] = this.font.width(this.cosNames[i]);
         this.cosShownW[i] = -1;
         final int fi = i;
         this.cosSecActions[i] = () -> this.setCosmeticsSection(fi);
      }

      Emote[] emotes = Emote.values();
      for (int i = 0; i < emotes.length; i++) {
         this.emoteNames[i] = I18n.get(emotes[i].nameKey(), new Object[0]);
      }

      String emoteKey = net.minecraft.client.option.GameOptions.getFormattedNameForKeyCode(com.astralclient.AstralClient.EMOTE_KEY.getCode());
      String[] noteTexts = new String[]{
         I18n.get("astralclient.cosmetics.headNote", new Object[0]),
         I18n.get("astralclient.cosmetics.bodyNote", new Object[0]),
         I18n.get("astralclient.cosmetics.petNote", new Object[0]),
         I18n.get("astralclient.cosmetics.auraNote", new Object[0]),
         I18n.get("astralclient.cosmetics.capeNote", new Object[0]),
         I18n.get(com.astralclient.network.AccountState.verified(net.minecraft.client.MinecraftClient.getInstance().getSession().getAccessToken()) ? "astralclient.cosmetics.note" : "astralclient.cosmetics.noteOffline", new Object[0]),
         I18n.get("astralclient.cosmetics.emoteHint", new Object[]{emoteKey}),
         this.shareDesc,
         I18n.get("astralclient.settings.version", new Object[]{AstralClient.VERSION, "1.8.9", MODS.size()}),
         I18n.get("astralclient.settings.language", new Object[0]),
         I18n.get("astralclient.settings.fair", new Object[0]),
         I18n.get("astralclient.cosmetics.noWorld", new Object[0])
      };
      for (int i = 0; i < this.notes.length; i++) {
         this.notes[i] = new Note(noteTexts[i]);
      }

      for (AstralMenuScreen.Card c : this.cards.values()) {
         c.name = c.m.name();
         c.desc = I18n.get(c.m.descKey(), new Object[0]);
         c.descLower = c.desc.toLowerCase(Locale.ROOT);
         c.nameLower = c.name.toLowerCase(Locale.ROOT);
         c.catLabel = I18n.get(c.m.category.nameKey(), new Object[0]);
         c.wrapW = -1;
         c.nameFitW = -1;
         c.headerDescW = Integer.MIN_VALUE;
      }

      this.countEnabled = -1;
   }

   private void recount() {
      for (int i = 0; i < CATS.length; i++) {
         int n = 0;

         for (Module m : MODS) {
            if (CATS[i].matches(m)) {
               n++;
            }
         }

         this.catCounts[i] = String.valueOf(n);
      }
   }

   private void resetScroll() {
      this.scroll = 0.0F;
      this.scrollTarget = 0.0F;
      this.listAnimStart = System.nanoTime();
      this.search.focused = this.search.focused && this.tab == AstralMenuScreen.Tab.MODS && this.editing == null;
   }

   private static int accent() {
      return ClientSettings.accentArgb();
   }

   private static int accentA(float a) {
      return Ui.withAlpha(accent(), a);
   }

   private void refilter() {
      this.visible.clear();
      String q = this.search.getText().trim().toLowerCase(Locale.ROOT);

      for (Module m : MODS) {
         AstralMenuScreen.Card c = this.cards.get(m);
         if (c == null) {
            continue;
         }

         if (c.nameLower == null) {
            c.name = m.name();
            c.desc = I18n.get(m.descKey(), new Object[0]);
            c.nameLower = c.name.toLowerCase(Locale.ROOT);
            c.descLower = c.desc.toLowerCase(Locale.ROOT);
         }

         boolean inCat = q.isEmpty() ? this.cat.matches(m) : true;
         if (inCat && (q.isEmpty() || c.nameLower.contains(q) || m.id.contains(q) || c.descLower.contains(q))) {
            this.visible.add(c);
         }
      }

      this.visible.sort((a, b) -> Boolean.compare(ClientSettings.isFavorite(b.m.id), ClientSettings.isFavorite(a.m.id)));
      this.visibleCount = this.visible.size() + " " + this.modsSuffix;
      if (!q.isEmpty()) {
         this.resultsTitle = I18n.get("astralclient.menu.searchResults", new Object[]{this.search.getText().trim()});
      }
   }

   private final com.astralclient.gui.MenuScale menuScale = new com.astralclient.gui.MenuScale();

   private void applyMenuScale() {
      net.minecraft.client.util.Window win = guiWindow();
      // own scale (largest whole pixel scale that fits 820x460) times the "Menu size" setting
      this.menuScale.compute(this.client.width, this.client.height, win.getWidth(), win.getHeight(), 776, 450, 420, 260);
      this.uiK = this.menuScale.uiK;
      this.gcx = this.menuScale.gcx;
      this.gcy = this.menuScale.gcy;
      this.width = this.menuScale.width;
      this.height = this.menuScale.height;
   }

   private void openSettings(Module m) {
      this.editing = m;
      this.listening = null;
      this.search.focused = false;
      this.subOpenedAt = System.nanoTime();
      this.resetScroll();
   }

   private void backToList() {
      this.editing = null;
      this.listening = null;
      AstralConfig.save();
      this.resetScroll();
   }

   @Override
   protected float openScale() {
      return 0.95F + 0.05F * this.openEase;
   }

   public void render(GuiGraphics ctx, int rawMx, int rawMy, float delta) {
      if (!this.beginFrame()) {
         this.finishClose();
      } else {
         this.hits.clear();
         this.visibleFields.clear();
         Ui.alpha = this.openEase;
         com.astralclient.gui.UiFont.setPixelScale((float)(this.uiK * guiWindow().getScaleFactor()));
         this.drawBackdrop(ctx, delta);
         this.curScale = this.openScale();
         float cx = this.width / 2.0F;
         float cy = this.height / 2.0F;
         float S = this.curScale * this.uiK;
         int mx = (int)Math.floor(cx + (rawMx - this.gcx) / S);
         int my = (int)Math.floor(cy + (rawMy - this.gcy) / S);
         if (this.isClosing()) {
            mx = -10000;
            my = -10000;
         }

         this.lastMx = mx;
         this.lastMy = my;
         if (this.renaming >= 0 && !this.renameBox.focused) {
            this.commitRename();
         }

         this.updateScroll();
         Matrix3x2fStack ms = ctx.pose();
         ms.pushMatrix();
         ms.translate(this.gcx, this.gcy);
         ms.scale(this.curScale * this.uiK, this.curScale * this.uiK);
         ms.translate(-cx, -cy);
         this.drawPanel(ctx);
         this.renderHeader(ctx, mx, my);
         this.renderSidebar(ctx, mx, my);
         float base = Ui.alpha;
         float fade = animationsOn() ? Anim.easeOutCubic((System.nanoTime() - this.listAnimStart) / 1.0E6F / 180.0F) : 1.0F;
         Ui.alpha = base * (0.35F + 0.65F * fade);
         switch (this.tab) {
            case MODS:
               if (this.editing != null) {
                  this.renderModuleSettings(ctx, this.editing, mx, my);
               } else {
                  this.renderMods(ctx, mx, my);
               }
               break;
            case SETTINGS:
               this.renderSettingsTab(ctx, mx, my);
               break;
            case COSMETICS:
               this.renderCosmetics(ctx, mx, my);
         }

         Ui.alpha = base;
         this.renderFooter(ctx, mx, my);
         Notice.render(ctx, this.font, this.px + this.pw / 2, this.py + this.ph - FOOTER - 26);
         ms.popMatrix();
         Ui.alpha = 1.0F;
      }
   }

   // ------------------------------------------------------------------ frame

   private void drawPanel(GuiGraphics ctx) {
      int x1 = this.px;
      int y1 = this.py;
      int x2 = this.px + this.pw;
      int y2 = this.py + this.ph;
      Ui.panel(ctx, x1, y1, x2, y2, PANEL_R);
      Ui.divider(ctx, x1 + 1, x2 - 1, y1 + HEADER);
      Ui.divider(ctx, x1 + 1, x2 - 1, y2 - FOOTER);
      // sidebar / content split: hairline instead of a boxed sidebar
      int sx = this.sideX + this.sideW + 6;
      ctx.fill(sx, y1 + HEADER + 1, sx + 1, y2 - FOOTER, Ui.a(Ui.DS_BORDER));
   }

   private void renderHeader(GuiGraphics ctx, int mx, int my) {
      int y = this.py;
      int midY = y + (HEADER - 8) / 2 + 1;
      // wordmark: logo, ASTRAL (bold), letter-spaced CLIENT in faint ink
      // v1.1: the ASTRAL CLIENT wordmark image
      Ui.wordmark(ctx, this.px + 16, y + (HEADER - 12) / 2, Ui.WORDMARK_H, 0xFFFFFFFF);

      // search: line icon, placeholder, keyboard hint when idle, clear button once there is text
      boolean hasText = !this.search.getText().isEmpty();
      this.search.padRight = hasText ? 16 : 0;
      this.search.render(ctx, this.font, mx, my, this.dt);
      int sty = this.search.y + (this.search.h - 8) / 2 + 1;
      if (!hasText && !this.search.focused) {
         Ui.text(ctx, this.font, this.searchHintShown, this.search.x + 20, sty, INK_DIM, false);
         int kx = this.search.x + this.search.w - this.kbdSearchW - 5;
         if (kx > this.search.x + 24 + this.font.width(this.searchHintShown)) {
            Ui.kbd(ctx, this.font, this.kbdSearch, kx, this.search.y + (this.search.h - 11) / 2);
         }
      }

      this.clearShown = hasText;
      if (hasText) {
         this.clearX = this.search.x + this.search.w - 17;
         this.clearY = this.search.y + (this.search.h - 14) / 2;
         boolean ch = Ui.inside(mx, my, this.clearX, this.clearY, 14, 14);
         this.hClear = this.ease(this.hClear, ch ? 1.0F : 0.0F, SPEED);
         Ui.iconButton(ctx, this.clearX, this.clearY, 14, 14, Ui.I_CLOSE, 7.0F, this.hClear, this.pressed(ch));
      } else {
         this.hClear = 0.0F;
      }

      // close: 20x20 ghost icon button
      int s = 20;
      boolean xh = Ui.inside(mx, my, this.closeX, this.closeY, s, s);
      this.hClose = this.ease(this.hClose, xh ? 1.0F : 0.0F, SPEED);
      Ui.iconButton(ctx, this.closeX, this.closeY, s, s, Ui.I_CLOSE, 9.0F, this.hClose, this.pressed(xh));
      this.hit(this.closeX, this.closeY, s, s, this.closeAction);
   }

   private void renderFooter(GuiGraphics ctx, int mx, int my) {
      int y0 = this.py + this.ph - FOOTER;
      int bh = 18;
      int by = y0 + (FOOTER - bh) / 2;
      int bx = this.px + 12;
      int bw = this.font.width(this.editHudText) + 20;
      boolean eh = Ui.inside(mx, my, bx, by, bw, bh);
      this.hEdit = this.ease(this.hEdit, eh ? 1.0F : 0.0F, SPEED);
      Ui.button(ctx, this.font, bx, by, bw, bh, this.editHudFooter, Ui.BTN_PRIMARY, this.hEdit, this.pressed(eh));
      this.hit(bx, by, bw, bh, this.openEditorAction);
      int bugX = bx + bw + 6;
      int bugW = this.font.width(this.bugText) + 18;
      boolean bh2 = Ui.inside(mx, my, bugX, by, bugW, bh);
      this.hBug = this.ease(this.hBug, bh2 ? 1.0F : 0.0F, SPEED);
      Ui.button(ctx, this.font, bugX, by, bugW, bh, this.bugFooter, Ui.BTN_GHOST, this.hBug, this.pressed(bh2));
      this.hit(bugX, by, bugW, bh, this.openBugAction);
      int leftEnd = bugX + bugW;
      long now = System.nanoTime();
      if (now - this.countAt > 200000000L || this.countEnabled < 0) {
         this.countAt = now;
         int enabled = 0;

         for (Module m : MODS) {
            if (m.isEnabled()) {
               enabled++;
            }
         }

         if (enabled != this.countEnabled) {
            this.countEnabled = enabled;
            this.countText = I18n.get("astralclient.menu.enabledCount", new Object[]{enabled, MODS.size()});
         }
      }

      int ty = y0 + (FOOTER - 8) / 2 + 1;
      int vw = this.font.width(this.versionText);
      int vx = this.px + this.pw - 12 - vw;
      if (vx > leftEnd + 8) {
         Ui.text(ctx, this.font, this.versionText, vx, ty, INK_DIM, false);
      }

      int cw = this.font.width(this.countText);
      int cx = vx - 20 - cw;
      if (cx > leftEnd + 14) {
         Ui.circle(ctx, cx - 7, ty + 3.5F, 2.0F, GOOD);
         Ui.text(ctx, this.font, this.countText, cx, ty, INK_MUTED, false);
         // hairline separator between the count and the version
         ctx.fill(vx - 10, ty - 1, vx - 9, ty + 8, Ui.a(Ui.DS_BORDER_STRONG));
      }
   }

   // ------------------------------------------------------------------ sidebar

   /** Sidebar row: eased hover fill, a touch darker while pressed; the selected row is drawn by the moving indicator. */
   private void sideRowHover(GuiGraphics ctx, int rx, int ry, int rw, int rh, float hv, boolean sel) {
      if (sel) {
         return;
      }

      float press = this.pressed(hv > 0.5F && Ui.inside(this.lastMx, this.lastMy, rx, ry, rw, rh));
      if (hv > 0.01F || press > 0.0F) {
         Ui.rrect(ctx, rx, ry, rx + rw, ry + rh - 1, Ui.R_SMALL, Ui.lerp(Ui.withAlpha(SURF_HI, hv), Ui.DS_PRESS, press));
      }
   }

   private void renderSidebar(GuiGraphics ctx, int mx, int my) {
      int x = this.sideX;
      int y = this.sideY;
      int w = this.sideW;
      int b = this.sideB;
      int rx = x;
      int rw = w;
      int rh = this.sideRowH;
      int ty = (rh - 8) / 2 + 1;
      float iy = (rh - 10) / 2.0F;
      boolean mods = this.tab == AstralMenuScreen.Tab.MODS;
      int ry = y + 2;
      this.sideModulesS.draw(ctx, this.font, rx + 8, ry, INK_DIM);
      ry += 14;
      float selY = -1.0F;
      int catTop = ry;

      for (int i = 0; i < CATS.length; i++) {
         if (mods && CATS[i] == this.cat) {
            selY = ry;
         }

         ry += rh;
      }

      ry += 12;
      this.sideClientS.draw(ctx, this.font, rx + 8, ry, INK_DIM);
      ry += 14;
      int tabTop = ry;
      if (this.tab == AstralMenuScreen.Tab.SETTINGS) {
         selY = ry;
      } else if (this.tab == AstralMenuScreen.Tab.COSMETICS) {
         selY = ry + rh;
      }

      ry += rh * 2;
      if (selY >= 0.0F) {
         if (this.sideIndY < 0.0F) {
            this.sideIndY = selY;
         }

         this.sideIndY = this.ease(this.sideIndY, selY, SPEED);
         int acc = accent();
         Ui.rrect(ctx, rx, this.sideIndY, rx + rw, this.sideIndY + rh - 1, Ui.R_SMALL, Ui.withAlpha(acc, 0.14F));
         Ui.rrect(ctx, rx, this.sideIndY + 3.0F, rx + 2, this.sideIndY + rh - 4, 1.0F, acc);
      }

      ry = catTop;

      for (int i = 0; i < CATS.length; i++) {
         boolean sel = mods && CATS[i] == this.cat;
         boolean hov = Ui.inside(mx, my, rx, ry, rw, rh);
         this.catHover[i] = this.ease(this.catHover[i], hov ? 1.0F : 0.0F, SPEED);
         float hv = this.catHover[i];
         this.sideRowHover(ctx, rx, ry, rw, rh, hv, sel);
         int ic = sel ? accent() : (CATS[i] == AstralMenuScreen.Cat.FAVORITES ? Ui.lerp(Ui.withAlpha(FAV, 0.75F), FAV, hv) : Ui.lerp(INK_DIM, INK_MUTED, hv));
         Ui.icon(ctx, CATS[i].icon, rx + 9, ry + iy, 10.0F, ic);
         String cnt = this.catCounts[i];
         int cw = this.font.width(cnt);
         if (this.catShownW[i] != rw - 36 - cw) {
            this.catShownW[i] = rw - 36 - cw;
            this.catShown[i] = this.trim(this.catNames[i], rw - 36 - cw);
         }

         Ui.text(ctx, this.font, this.catShown[i], rx + 25, ry + ty, sel ? INK : Ui.lerp(INK_MUTED, INK, hv), false);
         Ui.text(ctx, this.font, cnt, rx + rw - 8 - cw, ry + ty, sel ? INK_MUTED : INK_DIM, false);
         this.hit(rx, ry, rw, rh, this.catActions[i]);
         ry += rh;
      }

      ry = tabTop;

      for (int i = 0; i < 2; i++) {
         boolean sel = this.tab == (i == 0 ? AstralMenuScreen.Tab.SETTINGS : AstralMenuScreen.Tab.COSMETICS);
         boolean hov = Ui.inside(mx, my, rx, ry, rw, rh);
         this.tabHover[i] = this.ease(this.tabHover[i], hov ? 1.0F : 0.0F, SPEED);
         float hv = this.tabHover[i];
         this.sideRowHover(ctx, rx, ry, rw, rh, hv, sel);
         Ui.icon(ctx, TAB_ICONS[i], rx + 9, ry + iy, 10.0F, sel ? accent() : Ui.lerp(INK_DIM, INK_MUTED, hv));
         if (this.tabShownW[i] != rw - 30) {
            this.tabShownW[i] = rw - 30;
            this.tabShown[i] = this.trim(this.tabNames[i], rw - 30);
         }

         Ui.text(ctx, this.font, this.tabShown[i], rx + 25, ry + ty, sel ? INK : Ui.lerp(INK_MUTED, INK, hv), false);
         this.hit(rx, ry, rw, rh, this.tabActions[i]);
         ry += rh;
      }

      ry = tabTop + rh * 2 + 12;
      if (ry + 14 + rh <= b - 4) {
         this.renderProfiles(ctx, rx, ry, rw, rh, b - 4, mx, my);
      }
   }

   private void renderProfiles(GuiGraphics ctx, int rx, int ry, int rw, int rh, int maxY, int mx, int my) {
      this.sideProfilesS.draw(ctx, this.font, rx + 8, ry, INK_DIM);
      int ax = rx + rw - 16;
      int ay = ry - 3;
      boolean ah = Ui.inside(mx, my, ax, ay, 14, 14);
      this.hAdd = this.ease(this.hAdd, ah ? 1.0F : 0.0F, SPEED);
      Ui.iconButton(ctx, ax, ay, 14, 14, Ui.I_PLUS, 8.0F, this.hAdd, this.pressed(ah));
      this.hit(ax, ay, 14, 14, this.newProfileAction);
      ry += 14;
      int ty = (rh - 8) / 2 + 1;
      int active = Profiles.active();
      this.ensureProfileActions();

      for (int i = 0; i < Profiles.LIST.size() && ry + rh <= maxY; i++) {
         Profiles.Profile p = Profiles.LIST.get(i);
         boolean sel = i == active;
         boolean hov = Ui.inside(mx, my, rx, ry, rw, rh);
         float hv = this.anims.get(p, hov ? 1.0F : 0.0F, SPEED, this.dt);
         if (sel) {
            Ui.rrect(ctx, rx, ry, rx + rw, ry + rh - 1, Ui.R_SMALL, Ui.lerp(Ui.withAlpha(SURF_HI, 0.7F), SURF_HI, hv));
         } else if (hv > 0.01F) {
            Ui.rrect(ctx, rx, ry, rx + rw, ry + rh - 1, Ui.R_SMALL, Ui.withAlpha(SURF_HI, hv));
         }

         Ui.circle(ctx, rx + 12, ry + rh / 2.0F, 2.0F, sel ? GOOD : INK_DIM);
         if (this.renaming == i) {
            this.renameBox.x = rx + 20;
            this.renameBox.y = ry;
            this.renameBox.w = rw - 20;
            this.renameBox.h = rh;
            this.renameBox.render(ctx, this.font, mx, my, this.dt);
         } else {
            int iconsW = hov ? (Profiles.LIST.size() > 1 ? 26 : 13) : 0;
            Ui.text(ctx, this.font, this.trim(p.name, rw - 30 - iconsW), rx + 22, ry + ty, sel ? INK : Ui.lerp(INK_MUTED, INK, hv), false);
            this.hit(rx, ry, rw, rh, this.profSwitch[i]);
            if (hov) {
               float ic = (rh - 8) / 2.0F;
               int ix = rx + rw - 13;
               if (Profiles.LIST.size() > 1) {
                  boolean dh = Ui.inside(mx, my, ix - 1, ry, 12, rh);
                  Ui.icon(ctx, Ui.I_CLOSE, ix, ry + ic, 8.0F, dh ? Ui.DS_DANGER : INK_MUTED);
                  this.hit(ix - 1, ry, 12, rh, this.profDelete[i]);
                  ix -= 13;
               }

               boolean eh = Ui.inside(mx, my, ix - 1, ry, 12, rh);
               Ui.icon(ctx, Ui.I_EDIT, ix, ry + ic, 8.0F, eh ? accent() : INK_MUTED);
               this.hit(ix - 1, ry, 12, rh, this.profRename[i]);
            }
         }

         ry += rh;
      }
   }
   /** Per-index profile actions, grown when profiles are added (never rebuilt per frame). */
   private void ensureProfileActions() {
      int n = Profiles.LIST.size();
      if (this.profSwitch.length >= n) {
         return;
      }

      int m = Math.max(n, this.profSwitch.length * 2);
      this.profSwitch = new Runnable[m];
      this.profDelete = new Runnable[m];
      this.profRename = new Runnable[m];
      for (int i = 0; i < m; i++) {
         final int idx = i;
         this.profSwitch[i] = () -> Profiles.switchTo(idx);
         this.profDelete[i] = () -> {
            Profiles.delete(idx);
            this.renaming = -1;
         };
         this.profRename[i] = () -> this.startRename(idx);
      }
   }

   private void startRename(int i) {
      if (i >= 0 && i < Profiles.LIST.size()) {
         this.renaming = i;
         this.renameBox.setText(Profiles.LIST.get(i).name);
         this.renameBox.focused = true;
         this.search.focused = false;
      }
   }

   private void commitRename() {
      if (this.renaming >= 0) {
         Profiles.rename(this.renaming, this.renameBox.getText());
      }

      this.renaming = -1;
   }

   // ------------------------------------------------------------------ mods grid

   private void renderMods(GuiGraphics ctx, int mx, int my) {
      int x = this.cX;
      int top = this.cTop;
      boolean searching = !this.search.getText().trim().isEmpty();
      String title = searching ? this.resultsTitle : this.catNames[this.cat.ordinal()];
      if (title != this.titleFor || this.titleForW != this.gridW - 80) {
         this.titleFor = title;
         this.titleForW = this.gridW - 80;
         this.titleShown = this.trim(title, this.gridW - 80);
      }

      // category header: line icon, title, count chip
      Ui.icon(ctx, searching ? Ui.I_SEARCH : this.cat.icon, x + 1, top + 1, 10.0F, searching ? INK_MUTED : accent());
      int tx = Ui.text(ctx, this.font, this.titleShown, x + 17, top + 2, INK, false);
      int cw = this.font.width(this.visibleCount) + 10;
      Ui.rrect(ctx, tx + 6, top, tx + 6 + cw, top + 12, 6.0F, 0x0AFFFFFF);
      Ui.rborder(ctx, tx + 6, top, tx + 6 + cw, top + 12, 6.0F, 1.0F, Ui.DS_BORDER);
      Ui.text(ctx, this.font, this.visibleCount, tx + 11, top + 2, INK_DIM, false);
      int gy = top + 20;
      this.renderGrid(ctx, x, gy, this.gridW, this.cBottom - gy, mx, my);
   }

   private void renderGrid(GuiGraphics ctx, int cx, int cy, int cw, int ch, int mx, int my) {
      this.cardH = ClientSettings.cardDescriptions.get() ? CARD_H_DESC : CARD_H;
      int rows = (this.visible.size() + this.cols - 1) / this.cols;
      this.contentHeight = rows * (this.cardH + CARD_GAP) - CARD_GAP + 6;
      this.viewHeight = ch;
      this.scissor(ctx, cx - 4, cy, cx + cw + 4, cy + ch);
      this.clipY1 = cy;
      this.clipY2 = cy + ch;
      float baseAlpha = Ui.alpha;
      long now = System.nanoTime();
      boolean inView = my >= cy && my < cy + ch;
      int iscroll = Math.round(this.scroll);

      for (int i = 0; i < this.visible.size(); i++) {
         AstralMenuScreen.Card c = this.visible.get(i);
         int x = cx + i % this.cols * (this.cardW + CARD_GAP);
         int y = cy + 3 + i / this.cols * (this.cardH + CARD_GAP) - iscroll;
         if (y + this.cardH >= cy && y <= cy + ch) {
            float appear = animationsOn() ? Anim.easeOutCubic(((now - this.listAnimStart) / 1.0E6F - Math.min(i, 16) * 8.0F) / 160.0F) : 1.0F;
            if (appear > 0.0F) {
               Ui.alpha = baseAlpha * appear;
               boolean hov = inView && Ui.inside(mx, my, x, y, this.cardW, this.cardH);
               this.renderCard(ctx, c, x, y + (1.0F - appear) * 4.0F, this.cardW, this.cardH, mx, my, hov, inView);
               Ui.alpha = baseAlpha;
               this.hit(x, y, this.cardW, this.cardH, c.toggle);
               this.hit(x, y, this.cardW, this.cardH, 1, c.open);
               this.hit(x + this.cardW - 28, y + this.cardH - 22, 20, 16, c.open);
               this.hit(x + this.cardW - 19, y + 5, 14, 13, c.fav);
            }
         }
      }

      Ui.alpha = baseAlpha;
      if (this.visible.isEmpty()) {
         this.renderEmpty(ctx, cx, cy, cw, ch, mx, my);
      }

      this.clipY1 = Integer.MIN_VALUE;
      this.clipY2 = Integer.MAX_VALUE;
      ctx.disableScissor();
      this.gridScrollbar(ctx, cx + cw + 4, cy, ch, mx, my);
   }

   /** Empty state: icon tile, title, one muted line and (for a search) a Clear search button. */
   private void renderEmpty(GuiGraphics ctx, int cx, int cy, int cw, int ch, int mx, int my) {
      boolean searching = !this.search.getText().trim().isEmpty();
      boolean favs = !searching && this.cat == AstralMenuScreen.Cat.FAVORITES;
      int mid = cx + cw / 2;
      int y = cy + Math.max(16, ch / 2 - 52);
      int s = 32;
      Ui.rrect(ctx, mid - s / 2, y, mid + s / 2, y + s, Ui.R_CARD, SURF);
      Ui.rborder(ctx, mid - s / 2, y, mid + s / 2, y + s, Ui.R_CARD, 1.0F, EDGE);
      Ui.icon(ctx, favs ? Ui.I_STAR : (searching ? Ui.I_SEARCH : this.cat.icon), mid - 7, y + 9, 14.0F, favs ? FAV : INK_MUTED);
      y += s + 10;
      Ui.centered(ctx, this.font, favs ? this.noFavorites : this.noResults, mid, y, INK, false);
      y += 13;
      String hint = favs ? this.noFavoritesHint : (searching ? this.noResultsHint : "");
      if (!hint.isEmpty()) {
         if (this.emptyHintFor != hint || this.emptyHintW != cw - 20) {
            this.emptyHintFor = hint;
            this.emptyHintW = cw - 20;
            this.emptyHintShown = this.trim(hint, cw - 20);
         }

         Ui.centered(ctx, this.font, this.emptyHintShown, mid, y, INK_MUTED, false);
         y += 18;
      }

      if (searching) {
         int bw = this.font.width(this.clearSearchLabel) + 24;
         this.pillFixed(ctx, mid - bw / 2, y, bw, this.clearSearchLabel, false, mx, my, this.clearSearchAction, this.clearSearchLabel);
      }
   }

   private String emptyHintFor;
   private int emptyHintW;
   private String emptyHintShown = "";

   private void renderCard(GuiGraphics ctx, AstralMenuScreen.Card c, int x, float yf, int w, int ch, int mx, int my, boolean hov, boolean inView) {
      Module m = c.m;
      boolean on = m.isEnabled();
      c.hover = this.ease(c.hover, hov ? 1.0F : 0.0F, SPEED);
      c.tog = this.ease(c.tog, on ? 1.0F : 0.0F, SPEED);
      float h = c.hover;
      float t = c.tog;
      float y = yf;
      int yi = Math.round(y);
      int acc = accent();
      float press = this.pressed(hov) * 0.7F;
      // card: surface-2 + hairline; hover -> surface-3 + border-strong; pressed a touch darker; enabled -> accent hairline (no lift, no glow)
      // v1.1: glass card (translucent light over the panel) with a faint top sheen
      Ui.rrect(ctx, x, y, x + w, y + ch, Ui.R_CARD, Ui.lerp(Ui.lerp(0x0BFFFFFF, 0x16FFFFFF, h), 0x05FFFFFF, press));
      Ui.rrect(ctx, x, y, x + w, y + ch * 0.5F, Ui.R_CARD, 0x08FFFFFF, 0x00FFFFFF);
      Ui.rborder(ctx, x, y, x + w, y + ch, Ui.R_CARD, 1.0F, Ui.lerp(Ui.lerp(Ui.DS_BORDER, Ui.DS_BORDER_STRONG, h), Ui.withAlpha(acc, 0.45F), t * 0.8F));
      // header row: icon tile | name + meta (category or NEW) | favourite star
      int ix = x + 8;
      int iy = yi + 8;
      Ui.rrect(ctx, ix, iy, ix + 26, iy + 26, Ui.R_SMALL, Ui.lerp(0xFF20232C, 0xFF262A34, h));
      if (t > 0.01F) {
         Ui.rrect(ctx, ix, iy, ix + 26, iy + 26, Ui.R_SMALL, Ui.withAlpha(acc, 0.18F * t));
      }

      float oa = Ui.alpha;
      Ui.alpha = oa * (0.6F + 0.4F * Math.max(t, h));
      this.texture(ctx, moduleIcon(m), ix + 3, iy + 3, 20, 20, true);
      Ui.alpha = oa;
      int nx = x + 42;
      int nameMax = w - 42 - 22;
      if (c.nameFitW != nameMax) {
         c.nameFitW = nameMax;
         c.nameShown = this.trim(c.name, nameMax);
         c.catShown = this.trim(c.catLabel, w - 42 - 8 - (this.font.width(this.newWord) + 10));
      }

      Ui.text(ctx, this.font, c.nameShown, nx, yi + 10, Ui.lerp(0xFFC9CCD5, INK, Math.max(t, h)), false);
      int metaX = nx;
      if (ModuleTags.isNew(m)) {
         int nw = this.font.width(this.newWord) + 6;
         Ui.rrect(ctx, nx, y + 21.0F, nx + nw, y + 31.0F, 3.0F, Ui.withAlpha(GOOD, 0.16F));
         Ui.text(ctx, this.font, this.newWord, nx + 3, yi + 22, GOOD, false);
         metaX += nw + 5;
      }

      Ui.text(ctx, this.font, c.catShown, metaX, yi + 22, INK_DIM, false);
      boolean fav = ClientSettings.isFavorite(m.id);
      boolean fh = inView && Ui.inside(mx, my, x + w - 19, yi + 5, 14, 13);
      c.star = this.ease(c.star, fh ? 1.0F : 0.0F, SPEED);
      if (fav) {
         Ui.icon(ctx, Ui.I_STAR_FILL, x + w - 17, yi + 6, 10.0F, Ui.lerp(FAV, 0xFFFFD88A, c.star));
      } else if (h > 0.01F) {
         Ui.icon(ctx, Ui.I_STAR, x + w - 17, yi + 6, 10.0F, Ui.withAlpha(Ui.lerp(INK_DIM, INK_MUTED, c.star), h));
      }

      // description: two muted lines on the full card width
      if (ch > 60) {
         int dw = w - 16;
         if (c.wrapW != dw) {
            this.wrap(c, dw);
         }

         Ui.text(ctx, this.font, c.line1, x + 8, yi + 42, INK_MUTED, false);
         if (!c.line2.isEmpty()) {
            Ui.text(ctx, this.font, c.line2, x + 8, yi + 53, INK_MUTED, false);
         }
      }

      // footer row: switch + state word | settings gear
      int fy = yi + ch - 20;
      this.switchControl(ctx, x + 8, fy, t, h);
      int sw = t >= 0.5F ? this.enabledWordW : this.disabledWordW;
      if (36 + sw + 30 <= w) {
         Ui.text(ctx, this.font, t >= 0.5F ? this.enabledWord : this.disabledWord, x + 36, fy + 2, t >= 0.5F ? Ui.lerp(INK_MUTED, acc, 0.75F) : INK_DIM, false);
      }

      int gx = x + w - 28;
      int gy = yi + ch - 22;
      boolean gh = inView && Ui.inside(mx, my, gx, gy, 20, 16);
      c.gear = this.ease(c.gear, gh ? 1.0F : 0.0F, SPEED);
      float gp = this.pressed(gh);
      if (c.gear > 0.01F || gp > 0.0F) {
         Ui.rrect(ctx, gx, gy, gx + 20, gy + 16, Ui.R_SMALL, Ui.lerp(Ui.withAlpha(0xFF2A2E39, c.gear), Ui.DS_PRESS, gp));
      }

      Matrix3x2fStack ms = ctx.pose();
      ms.pushMatrix();
      ms.translate(gx + 10.0F, gy + 8.0F);
      ms.rotate(c.gear * (float)(Math.PI / 4.0));
      Ui.icon(ctx, Ui.I_GEAR, -5.0F, -5.0F, 10.0F, Ui.lerp(Ui.lerp(INK_DIM, INK_MUTED, h), INK, c.gear));
      ms.popMatrix();
   }
   private void wrap(AstralMenuScreen.Card c, int w) {
      c.wrapW = w;
      String d = c.desc == null ? "" : c.desc;
      if (this.font.width(d) <= w) {
         c.line1 = d;
         c.line2 = "";
      } else {
         String first = this.font.plainSubstrByWidth(d, w);
         int sp = first.lastIndexOf(' ');
         if (sp > first.length() / 3) {
            first = first.substring(0, sp);
         }

         c.line1 = first;
         c.line2 = this.trim(d.substring(first.length()).trim(), w);
      }
   }

   /** Design-system switch, 22x12, eased knob (shared with Ui.toggle so every toggle looks the same). */
   private void switchControl(GuiGraphics ctx, float x, float y, float t, float hover) {
      Ui.toggle(ctx, x, y, t, hover);
   }

   private void gridScrollbar(GuiGraphics ctx, int x, int top, int h, int mx, int my) {
      if (this.contentHeight > h) {
         int barH = Math.max(18, h * h / this.contentHeight);
         float max = this.contentHeight - h;
         float barY = top + (h - barH) * Math.max(0.0F, Math.min(1.0F, this.scroll / max));
         boolean hv = this.scrollDrag || Ui.inside(mx, my, x - 3, top, 9, h);
         this.sbHover = this.ease(this.sbHover, hv ? 1.0F : 0.0F, SPEED);
         float bw = 2.0F + this.sbHover * 1.0F;
         Ui.rrect(ctx, x, top, x + bw, top + h, bw / 2.0F, Ui.withAlpha(Ui.DS_BORDER, 0.6F + 0.4F * this.sbHover));
         Ui.rrect(ctx, x, barY, x + bw, barY + barH, bw / 2.0F, Ui.lerp(0x40FFFFFF, accent(), this.sbHover));
         this.sbTop = top;
         this.sbH = h;
         this.sbBarH = barH;
         this.hit(x - 3, top, 9, h, this.scrollGrabAction);
      }
   }

   /** Scrollbar press: grab the thumb (or centre it on the click). Values come from the last drawn bar. */
   private void grabScrollbar() {
      float max = Math.max(1, this.contentHeight - this.sbH);
      this.scrollDrag = true;
      float cur = this.sbTop + (this.sbH - this.sbBarH) * Math.max(0.0F, Math.min(1.0F, this.scroll / max));
      this.scrollGrab = this.lastMy >= cur && this.lastMy <= cur + this.sbBarH ? this.lastMy - cur : this.sbBarH / 2.0F;
      this.scrollTrack[0] = this.sbTop;
      this.scrollTrack[1] = this.sbH;
      this.scrollTrack[2] = this.sbBarH;
      this.scrollTrackSet = true;
      this.dragScrollTo(this.lastMy);
   }

   private void dragScrollTo(double my) {
      if (this.scrollTrackSet) {
         float max = Math.max(1, this.contentHeight - this.viewHeight);
         float f = (float)((my - this.scrollGrab - this.scrollTrack[0]) / Math.max(1, this.scrollTrack[1] - this.scrollTrack[2]));
         this.scroll = Math.max(0.0F, Math.min(1.0F, f)) * max;
         this.scrollTarget = this.scroll;
      }
   }

   private float ease(float cur, float target, float speed) {
      return animationsOn() ? Anim.approach(cur, target, speed, this.dt) : target;
   }

   // ------------------------------------------------------------------ module settings sub-panel

   private void renderModuleSettings(GuiGraphics ctx, Module m, int mx, int my) {
      int x1 = this.cX;
      int y1 = this.cTop;
      int x2 = this.cRight;
      int y2 = this.cBottom;
      float open = animationsOn() ? Anim.easeOutCubic((System.nanoTime() - this.subOpenedAt) / 1.0E6F / 170.0F) : 1.0F;
      float oa = Ui.alpha;
      Ui.alpha = oa * open;
      Matrix3x2fStack ms = ctx.pose();
      ms.pushMatrix();
      ms.translate((1.0F - open) * 8.0F, 0.0F);
      int cx = x1;
      int cy = y1;
      int cw = x2 - x1 - 8;
      // header card: back, icon, name + description, master switch
      int hh = 40;
      Ui.card(ctx, cx, cy, cx + cw, cy + hh, Ui.R_CARD, 0.0F);
      int bkx = cx + 10;
      int bky = cy + 10;
      boolean bh = Ui.inside(mx, my, bkx, bky, 20, 20);
      this.hBack = this.ease(this.hBack, bh ? 1.0F : 0.0F, SPEED);
      Ui.rrect(ctx, bkx, bky, bkx + 20, bky + 20, Ui.R_SMALL, Ui.lerp(Ui.lerp(0xFF20232C, 0xFF2A2E39, this.hBack), Ui.DS_PRESS, this.pressed(bh)));
      Ui.rborder(ctx, bkx, bky, bkx + 20, bky + 20, Ui.R_SMALL, 1.0F, Ui.lerp(Ui.DS_BORDER, Ui.DS_BORDER_STRONG, this.hBack));
      Ui.icon(ctx, Ui.I_BACK, bkx + 5, bky + 5, 10.0F, Ui.lerp(INK_MUTED, INK, this.hBack));
      this.hit(bkx, bky, 20, 20, this.backAction);
      boolean on = m.isEnabled();
      AstralMenuScreen.Card card = this.cards.get(m);
      float t = card != null ? (card.tog = this.ease(card.tog, on ? 1.0F : 0.0F, SPEED)) : (on ? 1.0F : 0.0F);
      int ix = bkx + 30;
      int iy = cy + 8;
      Ui.rrect(ctx, ix, iy, ix + 24, iy + 24, Ui.R_SMALL, 0xFF20232C);
      if (t > 0.01F) {
         Ui.rrect(ctx, ix, iy, ix + 24, iy + 24, Ui.R_SMALL, accentA(0.18F * t));
      }

      this.texture(ctx, moduleIcon(m), ix + 2, iy + 2, 20, 20, true);
      String name = card != null ? card.name : m.name();
      String desc = card != null ? card.desc : I18n.get(m.descKey(), new Object[0]);
      int textW = cw - (ix + 34 - cx) - 46;
      if (card != null && card.headerDescW != textW) {
         card.headerDescW = textW;
         card.headerDesc = this.trim(desc, textW);
      }

      Ui.text(ctx, this.font, name, ix + 34, iy + 3, INK, false);
      Ui.text(ctx, this.font, card != null ? card.headerDesc : desc, ix + 34, iy + 14, INK_MUTED, false);
      int sx = cx + cw - 12 - 22;
      boolean th = Ui.inside(mx, my, sx - 4, cy + 12, 30, 16);
      this.hHdrToggle = this.ease(this.hHdrToggle, th ? 1.0F : 0.0F, SPEED);
      this.switchControl(ctx, sx, cy + 14, t, this.hHdrToggle);
      this.hit(sx - 4, cy + 12, 30, 16, this.toggleEditingAction);
      int top = cy + hh + 10;
      int bottom = y2 - 4;
      this.settingRows.clear();

      for (Setting s : m.settings) {
         if (!s.hidden) {
            this.settingRows.add(s);
         }
      }

      this.viewHeight = bottom - top;
      this.scissor(ctx, cx - 4, top, cx + cw + 4, bottom);
      this.clipY1 = top;
      this.clipY2 = bottom;
      int y0 = top - Math.round(this.scroll);
      int y = y0;
      if (m == Modules.CROSSHAIR) {
         y = this.renderCrosshairEditor(ctx, cx, cw, y, mx, my);
      } else if (m == Modules.KEYSTROKES || m == Modules.CPS) {
         y = this.renderHudPreview(ctx, (HudModule)m, cx, cw, y);
      }
      if (!this.settingRows.isEmpty()) {
         y = this.sectionLabel(ctx, this.optionsS, cx, y);
         y = this.renderRows(ctx, this.settingRows, cx, cw, y, top, bottom, mx, my);
         y += 10;
      }

      int bx = cx;
      bx += this.pill(ctx, bx, y, this.resetLabel, false, mx, my, this.resetModuleAction) + 6;
      if (m instanceof HudModule) {
         this.pill(ctx, bx, y, this.editHudLabel, true, mx, my, this.openEditorAction);
      }

      y += 30;
      if (m == Modules.WAYPOINTS) {
         y = this.renderWaypoints(ctx, cx, cw, y, mx, my);
      }

      this.contentHeight = y - y0 + 4;
      this.clipY1 = Integer.MIN_VALUE;
      this.clipY2 = Integer.MAX_VALUE;
      ctx.disableScissor();
      this.gridScrollbar(ctx, cx + cw + 4, top, bottom - top, mx, my);
      ms.popMatrix();
      Ui.alpha = oa;
   }

   /** Uppercase, letter-spaced micro-label in faint ink (design system section header). Returns the y below it. */
   private int sectionLabel(GuiGraphics ctx, Ui.Spaced label, int x, int y) {
      label.draw(ctx, this.font, x + 2, y + 1, INK_DIM);
      return y + 14;
   }

   // ------------------------------------------------------------------ types

   private static final int N_HEAD = 0;
   private static final int N_BODY = 1;
   private static final int N_PET = 2;
   private static final int N_AURA = 3;
   private static final int N_CAPE = 4;
   private static final int N_COS = 5;
   private static final int N_EMOTE = 6;
   private static final int N_SHARE = 7;
   private static final int N_VERSION = 8;
   private static final int N_LANG = 9;
   private static final int N_FAIR = 10;
   private static final int N_NOWORLD = 11;

   /** Wrapped muted paragraph, split once per width instead of every frame. */
   private static final class Note {
      final String text;
      int w = -1;
      List<String> lines = java.util.Collections.<String>emptyList();

      Note(String text) {
         this.text = text == null ? "" : text;
      }
   }

   private List<String> noteLines(int idx, int w) {
      Note n = this.notes[idx];
      if (n == null) {
         return java.util.Collections.<String>emptyList();
      }

      if (n.w != w) {
         n.w = w;
         n.lines = this.font.split(Component.literal(n.text), Math.max(10, w));
      }

      return n.lines;
   }

   private int note(GuiGraphics ctx, int x, int w, int y, int idx) {
      int c = Ui.a(INK_MUTED);
      List<String> lines = this.noteLines(idx, w - 12);
      for (int i = 0; i < lines.size(); i++) {
         if (c >>> 24 >= 6) {
            ctx.drawString(this.font, lines.get(i), x + 6, y, c, false);
         }

         y += 10;
      }

      return y;
   }

   /** Setting label, translated once and trimmed once per width. */
   private static final class RowLabel {
      String full = "";
      String shown = "";
      int w = -1;
   }

   private String rowLabel(Setting s, int maxW) {
      RowLabel l = this.rowLabels.get(s);
      if (l == null) {
         l = new RowLabel();
         l.full = I18n.get(s.nameKey(), new Object[0]);
         this.rowLabels.put(s, l);
      }

      if (l.w != maxW) {
         l.w = maxW;
         l.shown = this.trim(l.full, maxW);
      }

      return l.shown;
   }

   /** NumberSetting value text, formatted only when the value changes. */
   private String numDisplay(NumberSetting n) {
      Object[] c = this.numText.get(n);
      double v = n.get();
      if (c == null || (Double)c[0] != v) {
         c = new Object[]{v, n.display()};
         this.numText.put(n, c);
      }

      return (String)c[1];
   }

   /** "‹  Mode  ›" label, rebuilt only when the mode changes. */
   private Component modeLabel(ModeSetting md) {
      Object[] c = this.modeLabels.get(md);
      int idx = md.index();
      if (c == null || (Integer)c[0] != idx) {
         c = new Object[]{idx, Component.literal("\u2039  ").append(Component.translatable(md.modeKey())).append("  \u203A")};
         this.modeLabels.put(md, c);
      }

      return (Component)c[1];
   }

   private final class Card {
      final Module m;
      final Runnable toggle;
      final Runnable open;
      final Runnable fav;
      String name = "";
      String desc = "";
      String nameLower;
      String descLower;
      String nameShown = "";
      int nameFitW = -1;
      String line1 = "";
      String line2 = "";
      int wrapW = -1;
      String headerDesc = "";
      String catLabel = "";
      String catShown = "";
      int headerDescW = Integer.MIN_VALUE;
      float hover;
      float gear;
      float star;
      float tog;

      Card(Module m) {
         this.m = m;
         this.toggle = m::toggle;
         this.open = () -> AstralMenuScreen.this.openSettings(m);
         this.fav = () -> {
            ClientSettings.toggleFavorite(m.id);
            AstralConfig.save();
            AstralMenuScreen.this.refilter();
            AstralMenuScreen.this.recount();
         };
         this.tog = m.isEnabled() ? 1.0F : 0.0F;
      }
   }

   private static enum Cat {
      ALL("astralclient.filter.all", "▦", Ui.I_GRID),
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
      }

      boolean matches(Module m) {
         switch (this) {
            case FAVORITES:
               return ClientSettings.isFavorite(m.id);
            case NEW:
               return ModuleTags.isNew(m);
            case HUD:
               return ModuleTags.matches(m, ModuleTags.Filter.HUD);
            case PVP:
               return m.category == Category.PVP;
            case VISUAL:
               return m.category == Category.VISUAL;
            case UTILITY:
               return m.category == Category.UTILITY;
            case PERFORMANCE:
               return ModuleTags.matches(m, ModuleTags.Filter.FPS);
            case SERVER:
               return ModuleTags.matches(m, ModuleTags.Filter.SERVER);
            default:
               return true;
         }
      }
   }

   /** A group of setting rows: one card, hairline dividers between rows, an inset highlight on hover. */
   private int renderRows(GuiGraphics ctx, List<Setting> rows, int x, int w, int y, int top, int bottom, int mx, int my) {
      int n = rows.size();
      if (n == 0) {
         return y;
      }

      int gh = n * ROW_H;
      if (y + gh > top && y < bottom) {
         Ui.card(ctx, x, y, x + w, y + gh, Ui.R_CARD, 0.0F);
      }

      for (int i = 0; i < n; i++) {
         Setting s = rows.get(i);
         boolean show = y + ROW_H > top && y < bottom;
         if (show) {
            boolean hov = Ui.inside(mx, my, x, y, w, ROW_H) && my >= top && my < bottom;
            float h = this.anims.get(s, hov ? 1.0F : 0.0F, SPEED, this.dt);
            if (i > 0) {
               ctx.fill(x + 10, y, x + w - 10, y + 1, Ui.a(Ui.DS_BORDER));
            }

            if (h > 0.01F) {
               Ui.rrect(ctx, x + 2, y + 2, x + w - 2, y + ROW_H - 2, Ui.R_SMALL, Ui.withAlpha(SURF_HI, h));
            }

            int ctrlW = this.controlWidth(s, w);
            Ui.text(ctx, this.font, this.rowLabel(s, w - ctrlW - 26), x + 10, y + 8, Ui.lerp(0xFFD5D7DE, INK, h), false);
            this.control(ctx, s, x, w, y, mx, my, h, top, bottom);
         } else if (s instanceof StringSetting) {
            StringSetting ss = (StringSetting)s;
            AstralTextBox f = this.fields.get(ss);
            if (f != null && f.focused) {
               f.focused = false;
            }
         }

         y += ROW_H;
      }

      return y;
   }
   private int controlWidth(Setting s, int w) {
      if (s instanceof BoolSetting) {
         return 26;
      } else if (s instanceof NumberSetting) {
         return Math.min(110, w / 3) + 40;
      } else if (s instanceof ColorSetting) {
         return ColorSetting.PRESETS.length * 12 + 4;
      } else if (s instanceof ModeSetting) {
         return 104;
      } else if (s instanceof KeySetting) {
         return 94;
      } else {
         return s instanceof StringSetting ? Math.min(150, w / 2) : 60;
      }
   }

   private void control(GuiGraphics ctx, Setting s, int x, int w, int y, int mx, int my, float hover, int top, int bottom) {
      int right = x + w - 6;
      if (s instanceof BoolSetting) {
         BoolSetting b = (BoolSetting)s;
         float t = this.knobAnims.get(b, b.get() ? 1.0F : 0.0F, SPEED, this.dt, b.get() ? 1.0F : 0.0F);
         Ui.toggle(ctx, right - 22, y + 6, t, hover);
         this.hit(x, y, w, ROW_H, this.boolToggle(b));
      } else if (s instanceof NumberSetting) {
         NumberSetting n = (NumberSetting)s;
         int tw = Math.min(110, w / 3);
         int tx = right - 36 - tw;
         int ty = y + 11;
         float f = this.knobAnims.get(n, (float)n.fraction(), 24.0F, this.dt, (float)n.fraction());
         int acc = accent();
         Ui.rrect(ctx, tx, ty, tx + tw, ty + 3, 1.5F, Ui.DS_TRACK);
         Ui.rrect(ctx, tx, ty, tx + Math.max(3.0F, tw * f), ty + 3, 1.5F, acc);
         boolean kh = this.dragging == n || Ui.inside(mx, my, tx - 4, y + 4, tw + 8, 16);
         float k = this.pillAnims.get(n, kh ? 1.0F : 0.0F, SPEED, this.dt);
         float kx = tx + tw * f;
         if (k > 0.01F) {
            Ui.circle(ctx, kx, ty + 1.5F, 6.0F, Ui.withAlpha(acc, 0.22F * k));
         }

         Ui.circle(ctx, kx, ty + 1.5F, 3.5F + k * 0.8F, 0xFFFFFFFF);
         String v = this.numDisplay(n);
         Ui.text(ctx, this.font, v, right - this.font.width(v), y + 8, Ui.lerp(INK_MUTED, INK, Math.max(k, hover)), false);
         this.numDragX = tx;
         this.numDragW = tw;
         this.hit(tx - 4, y + 4, tw + 8, 16, this.numberGrab(n, tx, tw));
      } else if (s instanceof ColorSetting) {
         ColorSetting c = (ColorSetting)s;
         int n = ColorSetting.PRESETS.length;
         int sx = right - n * 12 + 6;
         Runnable[] picks = this.colorPicks(c);

         for (int i = 0; i < n; i++) {
            int col = ColorSetting.PRESETS[i];
            float cxp = sx + i * 12;
            float cyp = y + 12;
            boolean sel = (c.get() | 0xFF000000) == col;
            boolean h = Ui.inside(mx, my, (int)cxp - 6, y + 5, 12, 14);
            if (sel) {
               Ui.ring(ctx, cxp, cyp, 5.0F, 6.2F, 0.0F, 360.0F, INK);
            }

            Ui.circle(ctx, cxp, cyp, h ? 4.6F : 4.0F, col);
            Ui.ring(ctx, cxp, cyp, (h ? 4.6F : 4.0F) - 0.8F, h ? 4.6F : 4.0F, 0.0F, 360.0F, 0x22FFFFFF);
            this.hit((int)cxp - 6, y + 5, 12, 14, picks[i]);
         }
      } else if (s instanceof ModeSetting) {
         ModeSetting md = (ModeSetting)s;
         int bw = 100;
         int bx = right - bw;
         Runnable[] cyc = this.modeCycle(md);
         this.pillFixed(ctx, bx, y + 4, bw, this.modeLabel(md), false, mx, my, cyc[0], md);
         this.hit(bx, y + 4, bw, 16, 1, cyc[1]);
      } else if (s instanceof KeySetting) {
         KeySetting k = (KeySetting)s;
         int bw = 90;
         int bx = right - bw;
         Component label = this.listening == k ? this.pressKeyLabel : Component.literal(k.displayName());
         this.pillFixed(ctx, bx, y + 4, bw, label, this.listening == k, mx, my, this.listenAction(k), k);
      } else if (s instanceof StringSetting) {
         StringSetting ss = (StringSetting)s;
         AstralTextBox f = this.fields.get(ss);
         if (f == null) {
            f = new AstralTextBox("", ss.maxLength, null);
            f.masked = ss.secret;
            f.setText(ss.get());
            f.onChange(ss::set);
            this.fields.put(ss, f);
         }

         int fw = Math.min(150, w / 2);
         f.x = right - fw;
         f.y = y + 4;
         f.w = fw;
         f.h = 16;
         if (y + 4 >= top && y + 20 <= bottom) {
            f.render(ctx, this.font, mx, my, this.dt);
            this.visibleFields.add(f);
         }
      }
   }

   // ---- cached per-setting actions: hit regions are rebuilt every frame, the Runnables are not ----
   private final Map<Object, Runnable[]> settingActions = new IdentityHashMap<>();

   private Runnable boolToggle(BoolSetting b) {
      Runnable[] r = this.settingActions.get(b);
      if (r == null) {
         r = new Runnable[]{b::toggle};
         this.settingActions.put(b, r);
      }

      return r[0];
   }

   private Runnable numberGrab(NumberSetting n, int tx, int tw) {
      Runnable[] r = this.settingActions.get(n);
      if (r == null) {
         r = new Runnable[]{() -> {
            this.dragging = n;
            this.dragX = this.numX(n);
            this.dragW = this.numW(n);
            this.drag(this.lastMxRaw());
         }};
         this.settingActions.put(n, r);
      }

      this.numPos.put(n, this.numPosArr(n, tx, tw));
      return r[0];
   }

   private final Map<NumberSetting, int[]> numPos = new IdentityHashMap<>();

   private int[] numPosArr(NumberSetting n, int tx, int tw) {
      int[] p = this.numPos.get(n);
      if (p == null) {
         p = new int[2];
      }

      p[0] = tx;
      p[1] = tw;
      return p;
   }

   private int numX(NumberSetting n) {
      int[] p = this.numPos.get(n);
      return p == null ? this.numDragX : p[0];
   }

   private int numW(NumberSetting n) {
      int[] p = this.numPos.get(n);
      return p == null ? this.numDragW : p[1];
   }

   private Runnable[] colorPicks(ColorSetting c) {
      Runnable[] r = this.settingActions.get(c);
      if (r == null) {
         r = new Runnable[ColorSetting.PRESETS.length];
         for (int i = 0; i < r.length; i++) {
            int col = ColorSetting.PRESETS[i];
            r[i] = () -> c.set(col);
         }

         this.settingActions.put(c, r);
      }

      return r;
   }

   private Runnable[] modeCycle(ModeSetting md) {
      Runnable[] r = this.settingActions.get(md);
      if (r == null) {
         r = new Runnable[]{() -> md.cycle(1), () -> md.cycle(-1)};
         this.settingActions.put(md, r);
      }

      return r;
   }

   private Runnable listenAction(KeySetting k) {
      Runnable[] r = this.settingActions.get(k);
      if (r == null) {
         r = new Runnable[]{() -> this.listening = k};
         this.settingActions.put(k, r);
      }

      return r[0];
   }

   private int renderWaypoints(GuiGraphics ctx, int cx, int cw, int y, int mx, int my) {
      int aw = this.font.width(this.wpAddLabel) + 20;
      this.sectionLabel(ctx, this.wpS, cx, y + 4);
      this.pill(ctx, cx + cw - aw, y, this.wpAddLabel, true, mx, my, this.addWaypointAction);
      y += 22;
      if (WaypointsModule.WAYPOINTS.isEmpty()) {
         Ui.card(ctx, cx, y, cx + cw, y + ROW_H, Ui.R_CARD, 0.0F);
         Ui.text(ctx, this.font, this.wpEmpty, cx + 10, y + 8, INK_MUTED, false);
         return y + ROW_H + 4;
      } else {
         long now = System.nanoTime();
         if (now - this.wpKeyAt > 500_000_000L) {
            // world key is a string build: refresh it twice a second, not every frame
            this.wpKeyAt = now;
            this.wpKey = this.client != null ? WaypointsModule.worldKey(this.client) : "";
         }

         this.ensureWaypointActions(WaypointsModule.WAYPOINTS.size());
         int n = WaypointsModule.WAYPOINTS.size();
         Ui.card(ctx, cx, y, cx + cw, y + n * ROW_H, Ui.R_CARD, 0.0F);

         for (int i = 0; i < n; i++) {
            Waypoint wp = WaypointsModule.WAYPOINTS.get(i);
            boolean rh = Ui.inside(mx, my, cx, y, cw, ROW_H) && my >= this.clipY1 && my < this.clipY2;
            float hv = this.anims.get(wp, rh ? 1.0F : 0.0F, SPEED, this.dt);
            if (i > 0) {
               ctx.fill(cx + 10, y, cx + cw - 10, y + 1, Ui.a(Ui.DS_BORDER));
            }

            if (hv > 0.01F) {
               Ui.rrect(ctx, cx + 2, y + 2, cx + cw - 2, y + ROW_H - 2, Ui.R_SMALL, Ui.withAlpha(SURF_HI, hv));
            }

            boolean ch = Ui.inside(mx, my, cx + 6, y + 5, 14, 14);
            Ui.circle(ctx, cx + 13, y + 12, ch ? 4.8F : 4.0F, wp.color | 0xFF000000);
            Ui.ring(ctx, cx + 13, y + 12, (ch ? 4.8F : 4.0F) - 0.8F, ch ? 4.8F : 4.0F, 0.0F, 360.0F, 0x22FFFFFF);
            this.hit(cx + 6, y + 5, 14, 14, this.wpColor[i]);
            Ui.text(ctx, this.font, this.wpLine(wp, cw - 86), cx + 26, y + 8, this.wpKey.equals(wp.world) ? INK : INK_MUTED, false);
            float t = this.knobAnims.get(wp, wp.visible ? 1.0F : 0.0F, SPEED, this.dt, wp.visible ? 1.0F : 0.0F);
            Ui.toggle(ctx, cx + cw - 52, y + 6, t, hv);
            this.hit(cx + cw - 56, y + 3, 30, 18, this.wpVisible[i]);
            boolean dh = Ui.inside(mx, my, cx + cw - 22, y + 3, 18, 18);
            float dp = this.pressed(dh);
            if (dh) {
               Ui.rrect(ctx, cx + cw - 22, y + 3, cx + cw - 4, y + 21, Ui.R_SMALL, Ui.lerp(Ui.withAlpha(Ui.DS_DANGER, 0.14F), Ui.withAlpha(Ui.DS_DANGER, 0.24F), dp));
            }

            Ui.icon(ctx, Ui.I_CLOSE, cx + cw - 17, y + 8, 8.0F, dh ? Ui.DS_DANGER : INK_DIM);
            this.hit(cx + cw - 22, y + 3, 18, 18, this.wpDelete[i]);
            y += ROW_H;
         }

         return y + 4;
      }
   }
   private long wpKeyAt;
   private String wpKey = "";
   private Runnable[] wpColor = new Runnable[0];
   private Runnable[] wpVisible = new Runnable[0];
   private Runnable[] wpDelete = new Runnable[0];
   private final Map<Waypoint, Object[]> wpLines = new IdentityHashMap<>();

   private void ensureWaypointActions(int n) {
      if (this.wpColor.length >= n) {
         return;
      }

      int m = Math.max(n, this.wpColor.length * 2);
      this.wpColor = new Runnable[m];
      this.wpVisible = new Runnable[m];
      this.wpDelete = new Runnable[m];
      for (int i = 0; i < m; i++) {
         final int idx = i;
         this.wpColor[i] = () -> {
            if (idx < WaypointsModule.WAYPOINTS.size()) {
               Waypoint w = WaypointsModule.WAYPOINTS.get(idx);
               w.color = nextColor(w.color);
            }
         };
         this.wpVisible[i] = () -> {
            if (idx < WaypointsModule.WAYPOINTS.size()) {
               Waypoint w = WaypointsModule.WAYPOINTS.get(idx);
               w.visible = !w.visible;
            }
         };
         this.wpDelete[i] = () -> {
            if (idx < WaypointsModule.WAYPOINTS.size()) {
               WaypointsModule.WAYPOINTS.remove(idx);
               AstralConfig.save();
            }
         };
      }
   }

   /** "Name  x, y, z  Dimension", rebuilt only when the waypoint or the width changes. */
   private String wpLine(Waypoint wp, int maxW) {
      Object[] c = this.wpLines.get(wp);
      if (c == null || c[0] != wp.name || (Integer)c[1] != wp.x || (Integer)c[2] != wp.y || (Integer)c[3] != wp.z || c[4] != wp.dimension || (Integer)c[5] != maxW) {
         String dim = wp.dimension.contains("nether") ? "Nether" : (wp.dimension.contains("end") ? "End" : "Overworld");
         String line = this.trim(wp.name + "  " + wp.x + ", " + wp.y + ", " + wp.z + "  " + dim, maxW);
         c = new Object[]{wp.name, wp.x, wp.y, wp.z, wp.dimension, maxW, line};
         this.wpLines.put(wp, c);
      }

      return (String)c[6];
   }

   private static int nextColor(int c) {
      int[] p = ColorSetting.PRESETS;

      for (int i = 0; i < p.length; i++) {
         if (p[i] == (c | 0xFF000000)) {
            return p[(i + 1) % p.length];
         }
      }

      return p[0];
   }

   // ---- Cosmetics tab: Capes / Head / Body / Pet / Aura / Emotes ----
   private static final String[] COS_SECTIONS = new String[]{
      "astralclient.cosmetics.capes", "astralclient.cosmetics.head", "astralclient.cosmetics.body",
      "astralclient.cosmetics.pet", "astralclient.cosmetics.aura", "astralclient.cosmetics.emotes"
   };
   private static final int CARD_WEAR = 0;
   private static final int CARD_PET = 1;
   private static final int CARD_AURA = 2;
   private static final String[] PET_IDS = new String[]{"none", "mini_me"};
   private static final Map<String, Identifier> COS_ICONS = new java.util.HashMap<>();

   static {
      for (String id : CosmeticIds.HATS) {
         if (!id.equals("none")) {
            COS_ICONS.put(id, new Identifier("astralclient", "textures/gui/cosmetics/" + id + ".png"));
         }
      }

      for (String id : CosmeticIds.BODIES) {
         if (!id.equals("none")) {
            COS_ICONS.put(id, new Identifier("astralclient", "textures/gui/cosmetics/" + id + ".png"));
         }
      }
   }

   private void renderCosmetics(GuiGraphics ctx, int mx, int my) {
      int top = this.cTop;
      int lw = Math.max(80, Math.min(120, (int)((this.cRight - this.cX) * 0.3F)));
      int lx = this.cX;
      int lh = this.cBottom - top;
      this.renderPreview(ctx, lx, top, lw, lh, mx, my);
      int rx = lx + lw + 8;
      int rw = this.cRight - 8 - rx;
      if (this.cosSection < 0 || this.cosSection >= COS_SECTIONS.length) {
         this.cosSection = 0;
      }

      // segmented control: one rounded track, a raised neutral pill slides to the active section
      int n = COS_SECTIONS.length;
      int h = 20;
      int gapX = 2;
      int sumText = 0;
      for (int i = 0; i < n; i++) {
         sumText += this.cosTw[i];
      }

      // chip padding shrinks so the six categories always fit the row (same widths for drawing and clicks)
      int pad = Math.max(4, Math.min(14, (rw - 4 - sumText - gapX * (n - 1)) / n));
      int x = rx + 2;
      int selX = x;
      int selW = 0;
      for (int i = 0; i < n; i++) {
         this.cosW[i] = this.cosTw[i] + pad;
         if (i == this.cosSection) {
            selX = x;
            selW = this.cosW[i];
         }

         x += this.cosW[i] + gapX;
      }

      int trackR = Math.min(rx + rw, x - gapX + 2);
      Ui.rrect(ctx, rx, top, trackR, top + h, Ui.R_SMALL + 1.0F, Ui.DS_CARD);
      Ui.rborder(ctx, rx, top, trackR, top + h, Ui.R_SMALL + 1.0F, 1.0F, Ui.DS_BORDER);
      if (this.secIndX < 0.0F) {
         this.secIndX = selX;
         this.secIndW = selW;
      }

      this.secIndX = this.animTo(this.secIndX, selX, SPEED);
      this.secIndW = this.animTo(this.secIndW, selW, SPEED);
      Ui.rrect(ctx, this.secIndX, top + 2, this.secIndX + this.secIndW, top + h - 2, Ui.R_SMALL, 0xFF2A2E39);
      Ui.rborder(ctx, this.secIndX, top + 2, this.secIndX + this.secIndW, top + h - 2, Ui.R_SMALL, 1.0F, Ui.DS_BORDER_STRONG);
      x = rx + 2;

      for (int i = 0; i < n; i++) {
         boolean sh = Ui.inside(mx, my, x, top, this.cosW[i], h);
         float hv = this.cosHover.get(this.cosSecActions[i], sh ? 1.0F : 0.0F, SPEED, this.dt);
         if (i != this.cosSection && (hv > 0.01F || this.mouseDown && sh)) {
            Ui.rrect(ctx, x, top + 2, x + this.cosW[i], top + h - 2, Ui.R_SMALL, Ui.lerp(Ui.withAlpha(SURF_HI, hv), Ui.DS_PRESS, this.pressed(sh)));
         }

         if (this.cosShownW[i] != this.cosW[i] - 2) {
            this.cosShownW[i] = this.cosW[i] - 2;
            this.cosShown[i] = this.trim(this.cosNames[i], this.cosW[i] - 2);
         }

         String label = this.cosShown[i];
         Ui.text(ctx, this.font, label, x + (this.cosW[i] - this.font.width(label)) / 2, top + 7, i == this.cosSection ? INK : Ui.lerp(INK_MUTED, INK, hv), false);
         this.hit(x, top, this.cosW[i], h, this.cosSecActions[i]);
         x += this.cosW[i] + gapX;
      }

      int cy = top + h + 10;
      int ch = this.cBottom - cy;
      this.viewHeight = ch;
      this.scissor(ctx, rx - 2, cy, rx + rw + 2, cy + ch);
      this.clipY1 = cy;
      this.clipY2 = cy + ch;
      int y = cy + 2 - Math.round(this.scroll);
      int bottom = cy + ch;

      int endY;
      switch (this.cosSection) {
         case 0:
            endY = this.renderCapes(ctx, rx, rw, y, cy, bottom, mx, my);
            break;
         case 1: {
            int yy = this.renderItemCards(ctx, CosmeticIds.HATS, Cosmetics.hat.index(), CARD_WEAR, PICK_HAT, rx, rw, y, cy, bottom, mx, my);
            yy = this.renderRows(ctx, HEAD_EXTRAS, rx, rw, yy, cy, bottom, mx, my);
            endY = this.note(ctx, rx, rw, yy + 4, N_HEAD);
            break;
         }
         case 2: {
            int yy = this.renderItemCards(ctx, CosmeticIds.BODIES, Cosmetics.body.index(), CARD_WEAR, PICK_BODY, rx, rw, y, cy, bottom, mx, my);
            yy = this.renderRows(ctx, BODY_EXTRAS, rx, rw, yy, cy, bottom, mx, my);
            endY = this.note(ctx, rx, rw, yy + 4, N_BODY);
            break;
         }
         case 3: {
            int yy = this.renderItemCards(ctx, PET_IDS, Cosmetics.pet.get() ? 1 : 0, CARD_PET, PICK_PET, rx, rw, y, cy, bottom, mx, my);
            endY = this.note(ctx, rx, rw, yy + 4, N_PET);
            break;
         }
         case 4: {
            int yy = this.renderItemCards(ctx, CosmeticIds.AURAS, Cosmetics.aura.index(), CARD_AURA, PICK_AURA, rx, rw, y, cy, bottom, mx, my);
            yy = this.renderRows(ctx, AURA_SETTINGS, rx, rw, yy, cy, bottom, mx, my);
            endY = this.note(ctx, rx, rw, yy + 4, N_AURA);
            break;
         }
         default:
            endY = this.renderEmotes(ctx, rx, rw, y, cy, bottom, mx, my);
      }
      this.contentHeight = endY - y + 4;

      this.clipY1 = Integer.MIN_VALUE;
      this.clipY2 = Integer.MAX_VALUE;
      ctx.disableScissor();
      this.scrollbar(ctx, rx + rw + 4, cy, ch);
   }

   // non-capturing pickers: one instance each for the lifetime of the class
   private static final java.util.function.IntConsumer PICK_HAT = i -> Cosmetics.hat.setIndex(i);
   private static final java.util.function.IntConsumer PICK_BODY = i -> Cosmetics.body.setIndex(i);
   private static final java.util.function.IntConsumer PICK_PET = i -> Cosmetics.pet.set(i == 1);
   private static final java.util.function.IntConsumer PICK_AURA = i -> Cosmetics.aura.setIndex(i);

   /** One "equip item idx and save" action per item, built once per id array. */
   private Runnable[] pickActions(String[] ids, java.util.function.IntConsumer pick) {
      Runnable[] r = this.pickActions.get(ids);
      if (r == null || r.length != ids.length) {
         r = new Runnable[ids.length];
         for (int i = 0; i < ids.length; i++) {
            final int idx = i;
            r[i] = () -> {
               pick.accept(idx);
               AstralConfig.save();
            };
         }

         this.pickActions.put(ids, r);
      }

      return r;
   }

   /** Translated item name, looked up once per id and kind. */
   private String itemName(String id, int kind) {
      String key = id.equals("none") ? (kind == CARD_PET ? "astralclient.cosmetics.petOff" : "astralclient.mode.none") : id;
      String n = this.cosItemNames.get(key);
      if (n == null) {
         n = id.equals("none") ? I18n.get(key, new Object[0]) : I18n.get("astralclient.mode." + id, new Object[0]);
         this.cosItemNames.put(key, n);
      }

      return n;
   }

   /** Item cards (same look as the cape cards): icon, IT/EN name, Equipped / Free; a click equips (and saves). */
   private int renderItemCards(
      GuiGraphics ctx, String[] ids, int selected, int kind, java.util.function.IntConsumer pick, int x0, int w, int y, int top, int bottom, int mx, int my
   ) {
      int gap = 6;
      int cellW = 64;
      int cellH = 84;
      int cols = Math.max(1, (w + gap) / (cellW + gap));
      cellW = (w - gap * (cols - 1)) / cols;
      long now = System.nanoTime();
      float baseAlpha = Ui.alpha;
      Runnable[] actions = this.pickActions(ids, pick);

      for (int i = 0; i < ids.length; i++) {
         String id = ids[i];
         int x = x0 + i % cols * (cellW + gap);
         int cy = y + i / cols * (cellH + gap);
         if (cy + cellH < top || cy > bottom) {
            continue;
         }

         float appear = this.appear(now, i);
         if (appear <= 0.0F) {
            continue;
         }

         Ui.alpha = baseAlpha * appear;
         boolean hov = Ui.inside(mx, my, x, cy, cellW, cellH) && my >= top && my < bottom;
         boolean chosen = i == selected;
         float yy = cy + (1.0F - appear) * 4.0F;
         float c = this.cosCard(ctx, id, x, yy, cellW, cellH, hov, chosen);
         int iy = Math.round(yy);
         int box = 44;
         int bx = x + (cellW - box) / 2;
         int by = iy + 7;
         this.well(ctx, bx - 2, by - 2, bx + box + 2, by + box + 2);
         this.cardIcon(ctx, id, kind, bx, by, box, now);
         this.fitText(ctx, this.itemName(id, kind), x + cellW / 2.0F, yy + cellH - 27.0F, cellW - 8, chosen ? INK : Ui.lerp(INK_MUTED, INK, c));
         this.stateChip(ctx, chosen, x + cellW / 2, iy + cellH - 14, cellW - 8);
         this.checkBadge(ctx, x, yy, cellW, c);
         Ui.alpha = baseAlpha;
         this.hit(x, cy, cellW, cellH, actions[i]);
      }

      Ui.alpha = baseAlpha;
      int rows = (ids.length + cols - 1) / cols;
      return y + rows * (cellH + gap) + 2;
   }

   /** Staggered list entry: 160 ms ease-out, 8 ms apart (capped), no overshoot. */
   private float appear(long now, int i) {
      return animationsOn() ? Anim.easeOutCubic(((float)(now - this.listAnimStart) / 1000000.0F - Math.min(i, 16) * 8.0F) / 160.0F) : 1.0F;
   }

   /** Cosmetic card body: surface-2 + hairline, hover surface-3, equipped = accent hairline. Returns the eased selection. */
   private float cosCard(GuiGraphics ctx, String id, int x, float y, int w, int h, boolean hov, boolean chosen) {
      float hv = this.cosHover.get(id, hov ? 1.0F : 0.0F, SPEED, this.dt);
      float c = this.cosSel.get(id, chosen ? 1.0F : 0.0F, SPEED, this.dt, chosen ? 1.0F : 0.0F);
      Ui.rrect(ctx, x, y, x + w, y + h, Ui.R_CARD, Ui.lerp(Ui.DS_CARD, Ui.DS_HOVER, hv));
      if (c > 0.01F) {
         Ui.rrect(ctx, x, y, x + w, y + h, Ui.R_CARD, accentA(0.08F * c));
      }

      Ui.rborder(ctx, x, y, x + w, y + h, Ui.R_CARD, 1.0F, Ui.lerp(Ui.lerp(Ui.DS_BORDER, Ui.DS_BORDER_STRONG, hv), accentA(0.8F), c));
      return c;
   }

   /** Small accent check in the top-right corner of an equipped card. */
   private void checkBadge(GuiGraphics ctx, int x, float y, int w, float c) {
      if (c > 0.01F) {
         float oa = Ui.alpha;
         Ui.alpha = oa * c;
         int acc = accent();
         Ui.circle(ctx, x + w - 9, y + 9.0F, 5.5F, acc);
         Ui.icon(ctx, Ui.I_CHECK, x + w - 13, y + 5.0F, 8.0F, Ui.onColor(acc));
         Ui.alpha = oa;
      }
   }

   /** Recessed well behind a cosmetic icon: darker than the card, hairline edge. */
   private void well(GuiGraphics ctx, int x1, int y1, int x2, int y2) {
      Ui.rrect(ctx, x1, y1, x2, y2, Ui.R_SMALL, 0xFF111217);
      Ui.rborder(ctx, x1, y1, x2, y2, Ui.R_SMALL, 1.0F, 0x0DFFFFFF);
   }

   /** "Equipped" as an accent-soft chip, "Free" as faint text; centred on cx with its top at y. */
   private void stateChip(GuiGraphics ctx, boolean chosen, int cx, int y, int maxW) {
      if (chosen && this.equippedW + 10 <= maxW) {
         int w = this.equippedW + 10;
         Ui.rrect(ctx, cx - w / 2, y - 2, cx - w / 2 + w, y + 9, 5.5F, accentA(0.16F));
         Ui.text(ctx, this.font, this.equippedWord, cx - w / 2 + 5, y, accent(), false);
      } else {
         Ui.centered(ctx, this.font, chosen ? this.equippedWord : this.freeWord, cx, y, chosen ? accent() : INK_DIM, false);
      }
   }

   private void cardIcon(GuiGraphics ctx, String id, int kind, int x, int y, int box, long now) {
      if (id.equals("none")) {
         Ui.centered(ctx, this.font, "\u2205", x + box / 2, y + box / 2 - 4, INK_DIM, false);
         return;
      }

      if (kind == CARD_AURA) {
         int t = auraType(id);
         if (t >= 0) {
            // the sprite strip animated through its 4 frames, 8 px frames drawn at 4x
            int frame = (int)((now / 140_000_000L) % 4L);
            int s = 32;
            Ui.circle(ctx, x + box / 2.0F, y + box / 2.0F, box * 0.42F, t == 0 ? 0x403A2C7A : 0x40802A10);
            this.texture(ctx, AURA_TEX189[t], x + (box - s) / 2, y + (box - s) / 2, s, s, frame * 8.0F, 0.0F, 8, 8, 32, 8);
         }
      } else if (kind == CARD_PET) {
         // Mini-Me wears your own skin: show your face (base + hat layer)
         Identifier skin = null;
         try {
            if (this.client != null && this.client.player != null) {
               skin = this.client.player.getCapeId(); // 1.8.9 yarn 604: getCapeId() returns the skin texture
            }
         } catch (Throwable ignored) {
         }

         if (skin != null) {
            int s = 28;
            int fx = x + (box - s) / 2;
            int fy = y + (box - s) / 2;
            this.texture(ctx, skin, fx, fy, s, s, 8.0F, 8.0F, 8, 8, 64, 64);
            this.texture(ctx, skin, fx, fy, s, s, 40.0F, 8.0F, 8, 8, 64, 64);
         } else {
            this.texture(ctx, AstralClient.LOGO, x + (box - 28) / 2, y + (box - 28) / 2, 28, 28);
         }
      } else {
         Identifier icon = COS_ICONS.get(id);
         if (icon != null) {
            this.texture(ctx, icon, x, y, box, box, 0.0F, 0.0F, 96, 96, 96, 96);
         }
      }
   }

   private int renderCapes(GuiGraphics ctx, int x0, int w, int y, int top, int bottom, int mx, int my) {
      int gap = 6;
      int cellW = 58;
      int cellH = 80;
      int cols = Math.max(1, (w + gap) / (cellW + gap));
      cellW = (w - gap * (cols - 1)) / cols;
      String sel = Cosmetics.cape.get();
      long now = System.nanoTime();
      float baseAlpha = Ui.alpha;
      if (this.capeActions == null || this.capeActions.length != Cosmetics.CAPES.length) {
         this.capeActions = new Runnable[Cosmetics.CAPES.length];
         for (int i = 0; i < this.capeActions.length; i++) {
            final int idx = i;
            this.capeActions[i] = () -> {
               Cosmetics.cape.setIndex(idx);
               AstralConfig.save();
            };
         }
      }

      for (int i = 0; i < Cosmetics.CAPES.length; i++) {
         String id = Cosmetics.CAPES[i];
         int x = x0 + i % cols * (cellW + gap);
         int cy = y + i / cols * (cellH + gap);
         if (cy + cellH >= top && cy <= bottom) {
            float appear = this.appear(now, i);
            if (!(appear <= 0.0F)) {
               Ui.alpha = baseAlpha * appear;
               boolean hov = Ui.inside(mx, my, x, cy, cellW, cellH) && my >= top && my < bottom;
               boolean chosen = sel.equals(id);
               float yy = cy + (1.0F - appear) * 4.0F;
               float c = this.cosCard(ctx, id, x, yy, cellW, cellH, hov, chosen);
               int pwid = 26;
               int phei = 42;
               int pxx = x + (cellW - pwid) / 2;
               int pyy = Math.round(yy) + 8;
               Identifier tex = Cosmetics.capeTexture(id);
               this.well(ctx, pxx - 2, pyy - 2, pxx + pwid + 2, pyy + phei + 2);
               if (tex != null) {
                  this.texture(ctx, tex, pxx, pyy, pwid, phei, 4.0F, 4.0F, 40, 64, 256, 128);
               } else {
                  Ui.centered(ctx, this.font, "\u2205", pxx + pwid / 2, pyy + phei / 2 - 4, INK_DIM, false);
               }

               this.fitText(ctx, this.itemName(id, CARD_WEAR), x + cellW / 2.0F, yy + cellH - 25.0F, cellW - 8, chosen ? INK : Ui.lerp(INK_MUTED, INK, c));
               if (i >= FIRST_COLLECTION_CAPE) {
                  boolean anim = Cosmetics.isAnimatedCape(id);
                  this.badge(ctx, anim ? this.animatedBadge : this.newBadge, x + 3, Math.round(yy) + 3, cellW - 18, anim);
               }
               this.stateChip(ctx, chosen, x + cellW / 2, Math.round(yy) + cellH - 13, cellW - 8);
               this.checkBadge(ctx, x, yy, cellW, c);
               Ui.alpha = baseAlpha;
               this.hit(x, cy, cellW, cellH, this.capeActions[i]);
            }
         }
      }

      Ui.alpha = baseAlpha;
      int rows = (Cosmetics.CAPES.length + cols - 1) / cols;
      y += rows * (cellH + gap);
      y = this.note(ctx, x0, w, y + 2, N_CAPE);
      return this.note(ctx, x0, w, y + 2, N_COS);
   }

   /** Small corner badge (60 % text) on a card: accent-soft for NEW, warm for animated. */
   private void badge(GuiGraphics ctx, String text, int x, int y, int maxW, boolean hot) {
      float k = 0.6F;
      int tw = this.font.width(text);
      String t = tw * k <= maxW - 5 ? text : this.trim(text, (int)(maxW / k) - 4);
      int bw = Math.round(this.font.width(t) * k) + 5;
      Ui.rrect(ctx, x, y, x + bw, y + 8, 2.5F, hot ? 0xE6F5B740 : accentA(0.9F));
      Matrix3x2fStack ms = ctx.pose();
      ms.pushMatrix();
      ms.translate(x + 2.5F, y + 1.6F);
      ms.scale(k, k);
      Ui.text(ctx, this.font, t, 0, 0, hot ? 0xFF0B0C10 : Ui.onColor(accent()), false);
      ms.popMatrix();
   }

   private int renderEmotes(GuiGraphics ctx, int x0, int w, int y, int top, int bottom, int mx, int my) {
      Emote[] all = EMOTES;
      int gap = 6;
      int cellW = 70;
      int cellH = 44;
      int cols = Math.max(1, (w + gap) / (cellW + gap));
      cellW = (w - gap * (cols - 1)) / cols;
      if (this.emoteActions == null) {
         this.emoteActions = new Runnable[all.length];
         for (int i = 0; i < all.length; i++) {
            Emote e = all[i];
            this.emoteActions[i] = () -> {
               if (this.client != null && this.client.player != null) {
                  Emotes.play(e);
                  this.startClose();
               }
            };
         }
      }

      int acc = accent();
      for (int i = 0; i < all.length; i++) {
         Emote e = all[i];
         int x = x0 + i % cols * (cellW + gap);
         int cy = y + i / cols * (cellH + gap);
         if (cy + cellH >= top && cy <= bottom) {
            boolean hov = Ui.inside(mx, my, x, cy, cellW, cellH) && my >= top && my < bottom;
            float h = this.anims.get(e, hov ? 1.0F : 0.0F, SPEED, this.dt);
            boolean playing = Emotes.current() == e;
            float yy = cy;
            Ui.rrect(ctx, x, yy, x + cellW, yy + cellH, Ui.R_CARD, Ui.lerp(Ui.DS_CARD, Ui.DS_HOVER, h));
            Ui.rborder(ctx, x, yy, x + cellW, yy + cellH, Ui.R_CARD, 1.0F, playing ? accentA(0.8F) : Ui.lerp(Ui.DS_BORDER, Ui.DS_BORDER_STRONG, h));
            Ui.circle(ctx, x + cellW / 2.0F, yy + 15.0F, 10.0F, playing ? accentA(0.22F) : Ui.lerp(0xFF20232C, 0xFF2A2E39, h));
            this.glyph(ctx, emoteGlyph(e), x + cellW / 2.0F, yy + 15.0F, 1.5F, playing ? acc : Ui.lerp(INK_MUTED, INK, h));
            if (this.emoteShownW[i] != cellW - 6) {
               this.emoteShownW[i] = cellW - 6;
               this.emoteShown[i] = this.trim(this.emoteNames[i], cellW - 6);
            }

            Ui.centered(ctx, this.font, this.emoteShown[i], x + cellW / 2, Math.round(yy) + 30, Ui.lerp(INK_MUTED, INK, Math.max(h, playing ? 1.0F : 0.0F)), false);
            this.hit(x, cy, cellW, cellH, this.emoteActions[i]);
         }
      }

      int rows = (all.length + cols - 1) / cols;
      y += rows * (cellH + gap) + 2;
      y = this.renderRows(ctx, EMOTE_SETTINGS, x0, w, y, top, bottom, mx, my);
      return this.note(ctx, x0, w, y + 4, N_EMOTE);
   }

   private static final Emote[] EMOTES = Emote.values();
   private final String[] emoteShown = new String[EMOTES.length];
   private final int[] emoteShownW = new int[EMOTES.length];

   private void renderPreview(GuiGraphics ctx, int x, int y, int w, int h, int mx, int my) {
      this.previewX1 = x;
      this.previewY1 = y;
      this.previewX2 = x + w;
      this.previewY2 = y + h;
      Ui.rrect(ctx, x, y, x + w, y + h, Ui.R_CARD, 0xFF16181F, 0xFF0F1015);
      Ui.rborder(ctx, x, y, x + w, y + h, Ui.R_CARD, 1.0F, Ui.DS_BORDER_STRONG);
      // soft accent floor glow under the player (single, low alpha)
      Ui.ring(ctx, x + w / 2.0F, y + h - 30, 0.0F, w * 0.36F, 0.0F, 360.0F, accentA(0.16F), accent() & 0xFFFFFF);
      LivingEntity e = this.client != null ? this.client.player : null;
      if (e != null) {
         if (!this.draggingPreview && animationsOn()) {
            previewYaw = previewYaw + this.dt * 18.0F;
         }

         int auraType = auraType(Cosmetics.aura.get());
         int py1 = y + 4;
         int py2 = y + h - 18;
         int psize = (int)Math.min((py2 - py1) * 0.36F, w * 0.55F);
         float pfx = x + w / 2.0F;
         float pfy = (py1 + py2) / 2.0F + psize * 0.05F + psize * 0.9F;
         this.tickPreviewAura(auraType);
         if (auraType >= 0) {
            this.drawPreviewAura(ctx, auraType, pfx, pfy, psize, false);
         }

         if (this.openEase > 0.85F) {
            this.drawPlayer(ctx, x, py1, x + w, py2, e);
         }

         if (auraType >= 0) {
            this.drawPreviewAura(ctx, auraType, pfx, pfy, psize, true);
         }

         if (this.dragShownW != w - 8) {
            this.dragShownW = w - 8;
            this.dragShown = this.trim(this.dragWord, w - 8);
         }

         Ui.centered(ctx, this.font, this.dragShown, x + w / 2, y + h - 13, INK_DIM, false);
      } else {
         this.texture(ctx, AstralClient.LOGO, x + w / 2 - 16, y + h / 2 - 30, 32, 32);
         int ty = y + h / 2 + 8;
         int c = Ui.a(INK_MUTED);
         List<String> lines = this.noteLines(N_NOWORLD, w - 12);
         for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            int lw = this.font.width(line);
            if (c >>> 24 >= 6) {
               ctx.drawString(this.font, line, x + (w - lw) / 2, ty, c, false);
            }

            ty += 10;
         }
      }
   }

   // ---- live aura preview (2D copy of the in-game emitter: same sprites, rates, lifetimes and frame table) ----
   private static final int PV_MAX = 40;
   private final float[] pvAng = new float[PV_MAX];
   private final float[] pvDang = new float[PV_MAX];
   private final float[] pvR = new float[PV_MAX];
   private final float[] pvH = new float[PV_MAX];
   private final float[] pvVy = new float[PV_MAX];
   private final float[] pvDx = new float[PV_MAX];
   private final float[] pvAge = new float[PV_MAX];
   private final float[] pvLife = new float[PV_MAX];
   private final float[] pvSize = new float[PV_MAX];
   private final float[] pvPh = new float[PV_MAX];
   private int pvN;
   private int pvType = -1;
   private float pvAcc;
   private float pvTick;
   private final java.util.Random pvRnd = new java.util.Random(7L);

   private float pvRand(float a, float b) {
      return a + (b - a) * this.pvRnd.nextFloat();
   }

   private void tickPreviewAura(int type) {
      if (type != this.pvType) {
         this.pvType = type;
         this.pvN = 0;
         this.pvAcc = 0.0F;
      }

      if (type < 0) {
         return;
      }

      this.pvTick += Math.min(0.25F, this.dt) * 20.0F;
      while (this.pvTick >= 1.0F) {
         this.pvTick -= 1.0F;
         this.pvAcc += (type == 0 ? 6.0F : 8.0F) / 20.0F;
         while (this.pvAcc >= 1.0F && this.pvN < PV_MAX) {
            this.pvAcc -= 1.0F;
            int i = this.pvN++;
            this.pvAng[i] = this.pvRand(0.0F, 6.2831855F);
            this.pvAge[i] = 0.0F;
            this.pvPh[i] = this.pvRand(0.0F, 6.2831855F);
            this.pvDx[i] = 0.0F;
            if (type == 0) {
               this.pvR[i] = this.pvRand(0.55F, 0.75F);
               this.pvH[i] = this.pvRand(0.0F, 1.9F);
               this.pvVy[i] = this.pvRand(0.010F, 0.020F);
               this.pvDang[i] = 0.034906585F;
               this.pvLife[i] = this.pvRand(30.0F, 45.0F);
               this.pvSize[i] = this.pvRand(0.10F, 0.16F);
            } else {
               this.pvR[i] = this.pvRand(0.30F, 0.60F);
               this.pvH[i] = this.pvRand(0.0F, 0.6F);
               this.pvVy[i] = this.pvRand(0.030F, 0.050F);
               this.pvDang[i] = 0.0F;
               this.pvLife[i] = this.pvRand(20.0F, 32.0F);
               this.pvSize[i] = this.pvRand(0.08F, 0.12F);
            }
         }

         if (this.pvAcc > 1.0F) {
            this.pvAcc = 1.0F;
         }

         int i = 0;
         while (i < this.pvN) {
            this.pvAge[i] += 1.0F;
            if (this.pvAge[i] >= this.pvLife[i]) {
               int l = --this.pvN;
               this.pvAng[i] = this.pvAng[l];
               this.pvDang[i] = this.pvDang[l];
               this.pvR[i] = this.pvR[l];
               this.pvH[i] = this.pvH[l];
               this.pvVy[i] = this.pvVy[l];
               this.pvDx[i] = this.pvDx[l];
               this.pvAge[i] = this.pvAge[l];
               this.pvLife[i] = this.pvLife[l];
               this.pvSize[i] = this.pvSize[l];
               this.pvPh[i] = this.pvPh[l];
               continue;
            }

            this.pvH[i] += this.pvVy[i];
            if (type == 0) {
               this.pvAng[i] += this.pvDang[i];
               this.pvDang[i] *= 0.99F;
               this.pvVy[i] *= 0.99F;
            } else {
               this.pvVy[i] *= 0.96F;
               this.pvDx[i] += 0.01F * (float)Math.sin(this.pvAge[i] * 0.6F + this.pvPh[i]);
            }

            i++;
         }
      }
   }

   private void drawPreviewAura(GuiGraphics ctx, int type, float fx, float fy, int size, boolean front) {
      float base = Ui.alpha;
      float yaw = (float)Math.toRadians(previewYaw);
      for (int i = 0; i < this.pvN; i++) {
         float a = this.pvAng[i] + yaw;
         float depth = (float)Math.sin(a);
         if (front != depth >= 0.0F) {
            continue;
         }

         float f = this.pvAge[i] / this.pvLife[i];
         float alpha = f < 0.85F ? 1.0F : Math.max(0.0F, (1.0F - f) / 0.15F);
         int frame = auraFrame(type, f);
         float sx = fx + ((float)Math.cos(a) * this.pvR[i] + this.pvDx[i]) * size;
         float sy = fy - this.pvH[i] * size + depth * this.pvR[i] * size * 0.25F;
         int px = Math.max(3, Math.round(this.pvSize[i] * size * 1.6F));
         Ui.alpha = base * alpha;
         this.texture(ctx, AURA_TEX189[type], Math.round(sx - px / 2.0F), Math.round(sy - px / 2.0F), px, px, frame * 8.0F, 0.0F, 8, 8, 32, 8);
      }

      Ui.alpha = base;
   }

   /** 1.8.9: the player drawn with the fixed-function entity renderer, centred in (x1..x2, y1..y2) like 1.21.11. */
   private void drawPlayer(GuiGraphics ctx, int x1, int y1, int x2, int y2, LivingEntity e) {
      int size = (int)Math.min((y2 - y1) * 0.36F, (x2 - x1) * 0.55F);
      float cx = (x1 + x2) / 2.0F;
      float cy = (y1 + y2) / 2.0F + size * 0.05F;
      GlStateManager.enableDepthTest();
      GlStateManager.enableColorMaterial();
      GlStateManager.pushMatrix();
      GlStateManager.translate(cx, cy + size * 0.95F, 50.0F);
      GlStateManager.scale((float)(-size), (float)size, (float)size);
      GlStateManager.rotate(180.0F, 0.0F, 0.0F, 1.0F);
      float by = e.bodyYaw;
      float pby = e.prevBodyYaw;
      float yw = e.yaw;
      float pt = e.pitch;
      float phy = e.prevHeadYaw;
      float hy = e.headYaw;
      GlStateManager.rotate(135.0F, 0.0F, 1.0F, 0.0F);
      DiffuseLighting.enableNormally();
      GlStateManager.rotate(-135.0F, 0.0F, 1.0F, 0.0F);
      GlStateManager.rotate(-6.0F, 1.0F, 0.0F, 0.0F);
      GlStateManager.rotate(previewYaw, 0.0F, 1.0F, 0.0F);
      e.bodyYaw = 0.0F;
      e.prevBodyYaw = 0.0F;
      e.yaw = 0.0F;
      e.pitch = 0.0F;
      e.headYaw = 0.0F;
      e.prevHeadYaw = 0.0F;
      EntityRenderDispatcher erd = this.client.getEntityRenderManager();
      erd.setYaw(180.0F);
      erd.setRenderShadows(false);
      Cosmetics.previewRendering = true;
      try {
         erd.render(e, 0.0, 0.0, 0.0, 0.0F, 1.0F);
      } finally {
         Cosmetics.previewRendering = false;
         erd.setRenderShadows(true);
         e.bodyYaw = by;
         e.prevBodyYaw = pby;
         e.yaw = yw;
         e.pitch = pt;
         e.prevHeadYaw = phy;
         e.headYaw = hy;
         GlStateManager.popMatrix();
         DiffuseLighting.disable();
         GlStateManager.disableRescaleNormal();
         GlStateManager.activeTexture(GLX.lightmapTextureUnit);
         GlStateManager.disableTexture();
         GlStateManager.activeTexture(GLX.textureUnit);
         GlStateManager.enableTexture();
         GlStateManager.disableDepthTest();
         GlStateManager.enableBlend();
         GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
      }
   }

   // ------------------------------------------------------------------ 1.8.9 platform glue (same names as 1.21.11)

   /** listed modules only (the hidden "client" settings module is shown as the Settings tab) */
   private static final List<Module> MODS = listedModules();
   private static final List<Setting> HEAD_EXTRAS = java.util.Arrays.<Setting>asList(Cosmetics.halo, Cosmetics.haloColor);
   private static final List<Setting> BODY_EXTRAS = java.util.Arrays.<Setting>asList(Cosmetics.wings, Cosmetics.wingsColor);
   private static final List<Setting> AURA_SETTINGS = java.util.Arrays.<Setting>asList(Cosmetics.firstPersonHide);
   private static final List<Setting> EMOTE_SETTINGS = java.util.Arrays.<Setting>asList(Modules.CLIENT.emoteKey, Modules.CLIENT.emoteCamera);
   private static final int FIRST_COLLECTION_CAPE = Math.max(1, java.util.Arrays.asList(Cosmetics.CAPES).indexOf("eclipse"));
   private static final Identifier[] AURA_TEX189 = new Identifier[]{
      new Identifier("astralclient", "textures/cosmetic/aura/aura_stardust.png"),
      new Identifier("astralclient", "textures/cosmetic/aura/aura_ember.png")
   };
   private static final Map<String, Identifier> MOD_ICONS = new java.util.HashMap<String, Identifier>();

   private static List<Module> listedModules() {
      List<Module> l = new ArrayList<Module>();
      for (Module m : Modules.ALL) {
         if (m.listed()) {
            l.add(m);
         }
      }
      return java.util.Collections.unmodifiableList(l);
   }

   private static Identifier moduleIcon(Module m) {
      Identifier id = MOD_ICONS.get(m.id);
      if (id == null) {
         id = new Identifier("astralclient", "textures/gui/modicons/" + m.id + ".png");
         MOD_ICONS.put(m.id, id);
      }
      return id;
   }

   private static int auraType(String aura) {
      return "aura_stardust".equals(aura) ? 0 : ("aura_ember".equals(aura) ? 1 : -1);
   }

   private static int auraFrame(int type, float f) {
      if (type == 0) {
         return f < 0.25F ? 0 : f < 0.55F ? 1 : f < 0.85F ? 2 : 3;
      }
      return f < 0.3F ? 0 : f < 0.6F ? 1 : f < 0.85F ? 2 : 3;
   }

   /** emote glyphs, same as the 1.21.11 Emote enum */
   private static String emoteGlyph(Emote e) {
      switch (e) {
         case WAVE: return "\u270b";
         case DAB: return "\u2726";
         case CLAP: return "\u273a";
         case TPOSE: return "T";
         case DANCE: return "\u266b";
         case SALUTE: return "\u2691";
         case FACEPALM: return "\u2639";
         case VICTORY: return "\u270c";
         case SHRUG: return "\u00af";
         case THINK: return "?";
         case CHEER: return "\u2605";
         default: return "\u2726";
      }
   }

   private static void openConfigFolder() {
      try {
         org.lwjgl.Sys.openURL(AstralConfig.FILE.getParent().toUri().toString());
      } catch (Throwable ignored) {
      }
   }

   private void renderSettingsTab(GuiGraphics ctx, int mx, int my) {
      int cx = this.cX;
      int cy = this.cTop;
      int cw = this.cRight - this.cX - 8;
      int ch = this.cBottom - cy;
      this.viewHeight = ch;
      this.scissor(ctx, cx - 4, cy, cx + cw + 4, cy + ch);
      this.clipY1 = cy;
      this.clipY2 = cy + ch;
      int y = cy - Math.round(this.scroll);
      // GENERAL: grouped rows + the two maintenance actions
      int yy = this.sectionLabel(ctx, this.generalS, cx, y);
      if (this.clientRows.isEmpty()) {
         for (Setting s : ClientSettings.SETTINGS) {
            if (!s.hidden) {
               this.clientRows.add(s);
            }
         }
      }

      yy = this.renderRows(ctx, this.clientRows, cx, cw, yy, cy, cy + ch, mx, my);
      yy += 8;
      int bx = cx;
      bx += this.pill(ctx, bx, yy, this.resetHudLabel, false, mx, my, this.resetHudAction) + 6;
      bx += this.pill(ctx, bx, yy, this.openFolderLabel, false, mx, my, this.openFolderAction) + 6;
      boolean confirm = System.currentTimeMillis() < this.resetArmedUntil;
      this.pill(ctx, bx, yy, confirm ? this.resetConfirmLabel : this.resetClientLabel, confirm, mx, my, this.resetClientAction);
      // SYSTEM: Java heap in use / allocated, and allocated vs the machine's RAM
      int toolsY = this.sectionLabel(ctx, this.toolsS, cx, yy + 30);
      int toolsH = this.renderToolsCard(ctx, cx, toolsY, cw, mx, my);
      int sysY = this.sectionLabel(ctx, this.systemS, cx, toolsY + toolsH + 16);
      int sysH = 44;
      Ui.card(ctx, cx, sysY, cx + cw, sysY + sysH, Ui.R_CARD, 0.0F);
      this.renderSystemCard(ctx, cx, sysY, cw);
      // SHARE: description card with export / import
      int shareY = this.sectionLabel(ctx, this.shareS, cx, sysY + sysH + 16);
      int shareH = this.noteLines(N_SHARE, cw - 20).size() * 10 + 40;
      Ui.card(ctx, cx, shareY, cx + cw, shareY + shareH, Ui.R_CARD, 0.0F);
      int ny = this.note(ctx, cx + 4, cw - 8, shareY + 10, N_SHARE);
      int sbx = cx + 10;
      sbx += this.pill(ctx, sbx, ny + 4, this.shareExport, true, mx, my, this.exportAction) + 6;
      this.pill(ctx, sbx, ny + 4, this.shareImport, false, mx, my, this.importAction);
      // ABOUT: version, language and fair-play notes in one card
      int about = this.sectionLabel(ctx, this.aboutS, cx, shareY + shareH + 16);
      int aboutH = (this.noteLines(N_VERSION, cw - 20).size() + this.noteLines(N_LANG, cw - 20).size() + this.noteLines(N_FAIR, cw - 20).size()) * 10 + 8 + 18;
      Ui.card(ctx, cx, about, cx + cw, about + aboutH, Ui.R_CARD, 0.0F);
      ny = this.note(ctx, cx + 4, cw - 8, about + 10, N_VERSION);
      ny = this.note(ctx, cx + 4, cw - 8, ny + 4, N_LANG);
      ny = this.note(ctx, cx + 4, cw - 8, ny + 4, N_FAIR);
      this.contentHeight = about + aboutH - y + 6;
      this.clipY1 = Integer.MIN_VALUE;
      this.clipY2 = Integer.MAX_VALUE;
      ctx.disableScissor();
      this.scrollbar(ctx, cx + cw + 4, cy, ch);
   }

   private Ui.Spaced systemS;
   // v1.6: crosshair editor / HUD preview / tools
   private Ui.Spaced previewS;
   private Ui.Spaced toolsS;
   private final Component[] presetLabels = new Component[4];
   private final Runnable[] presetActions = new Runnable[]{() -> this.crosshairPreset(0), () -> this.crosshairPreset(1), () -> this.crosshairPreset(2), () -> this.crosshairPreset(3)};
   private String previewHint = "";
   private String previewHintDyn = "";
   private String benchTitle = "";
   private String benchDesc = "";
   private String benchWaiting = "";
   private String benchActive = "";
   private String replayTitle = "";
   private String replayState = "";
   private String hypixelBadge = "";
   private Component benchStartLabel;
   private Component benchLastLabel;
   private Component replayOpenLabel;
   private final Runnable benchStartAction = this::startBenchmark;
   private final Runnable benchLastAction = () -> {
      com.astralclient.bench.Benchmark.Result r = com.astralclient.bench.Benchmark.last();
      if (r != null) {
         net.minecraft.client.MinecraftClient.getInstance().setScreen(new BenchmarkResultScreen(this, r));
      }
   };
   private final Runnable replayOpenAction = () -> {
      if (!com.astralclient.compat.ReplayCompat.openViewer()) {
         Notice.show(I18n.get("astralclient.replay.openFailed"), false);
      }
   };

   private void startBenchmark() {
      net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
      com.astralclient.bench.Benchmark.request(com.astralclient.bench.Benchmark.DEFAULT_SECONDS);
      if (mc.world != null) {
         // the run starts as soon as the menu is closed
         this.startClose();
      } else {
         Notice.show(I18n.get("astralclient.bench.whenInWorld"), true);
      }
   }

   private void crosshairPreset(int i) {
      com.astralclient.modules.pvp.CrosshairModule c = Modules.CROSSHAIR;
      c.outline.set(true);
      c.dynamic.set(false);
      switch (i) {
         case 1:
            c.style.setIndex(0); c.size.set(4.0); c.gap.set(1.0); c.thickness.set(1.0); c.dot.set(true); c.outlineOpacity.set(90.0);
            break;
         case 2:
            c.style.setIndex(2); c.thickness.set(2.0); c.dot.set(false);
            break;
         case 3:
            c.style.setIndex(1); c.size.set(3.0); c.gap.set(2.0); c.thickness.set(1.0); c.dot.set(true);
            break;
         default:
            c.style.setIndex(0); c.size.set(5.0); c.gap.set(2.0); c.thickness.set(1.0); c.dot.set(false); c.outlineOpacity.set(75.0);
      }
      AstralConfig.save();
   }

   /** Live crosshair preview on a dark and a light stage (exact HUD drawing, scaled), plus four presets. */
   private int renderCrosshairEditor(GuiGraphics ctx, int x, int w, int y, int mx, int my) {
      com.astralclient.modules.pvp.CrosshairModule c = Modules.CROSSHAIR;
      y = this.sectionLabel(ctx, this.previewS, x, y);
      int h = 104;
      Ui.card(ctx, x, y, x + w, y + h, Ui.R_CARD, 0.0F);
      int stageW = Math.max(80, Math.min(150, (w - 40) * 3 / 10));
      int sy1 = y + 10;
      int sy2 = y + h - 10;
      int s1 = x + 10;
      int s2 = s1 + stageW + 8;
      Ui.rrect(ctx, s1, sy1, s1 + stageW, sy2, Ui.R_SMALL, 0xFF0B0D12, 0xFF171A22);
      Ui.rrect(ctx, s2, sy1, s2 + stageW, sy2, Ui.R_SMALL, 0xFFA9C4E6, 0xFF7393BE);
      Ui.rborder(ctx, s1, sy1, s1 + stageW, sy2, Ui.R_SMALL, 1.0F, Ui.DS_BORDER);
      Ui.rborder(ctx, s2, sy1, s2 + stageW, sy2, Ui.R_SMALL, 1.0F, Ui.DS_BORDER);
      float spread = c.dynamic.get() ? c.dynamicAmount.getF() * (0.5F + 0.5F * (float)Math.sin(System.nanoTime() / 4.0E8)) : 0.0F;
      float extent = c.size.getF() + c.gap.getF() + spread + (c.outline.get() ? c.outlineWidth.getF() : 0.0F) + 3.0F;
      float k = Math.max(1.0F, Math.min(3.0F, ((sy2 - sy1) / 2.0F - 4.0F) / extent));
      for (int i = 0; i < 2; i++) {
         float pcx = (i == 0 ? s1 : s2) + stageW / 2.0F;
         float pcy = (sy1 + sy2) / 2.0F;
         Matrix3x2fStack ps = ctx.pose();
         ps.pushMatrix();
         ps.translate(pcx, pcy);
         ps.scale(k, k);
         c.draw(ctx, 0, 0, spread);
         ps.popMatrix();
      }
      int rx = s2 + stageW + 14;
      int rw = x + w - 10 - rx;
      Ui.text(ctx, this.font, this.trim(c.dynamic.get() ? this.previewHintDyn : this.previewHint, rw), rx, y + 12, INK_MUTED, false);
      int pwid = Math.max(40, (rw - 6) / 2);
      for (int i = 0; i < 4; i++) {
         int bx = rx + (i % 2) * (pwid + 6);
         int by = y + 32 + (i / 2) * 22;
         this.pillFixed(ctx, bx, by, pwid, this.presetLabels[i], false, mx, my, this.presetActions[i], this.presetLabels[i]);
      }
      return y + h + 12;
   }

   /** Live preview of a HUD module (Keystrokes, CPS) exactly as the HUD draws it, at its own scale. */
   private int renderHudPreview(GuiGraphics ctx, HudModule hm, int x, int w, int y) {
      net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
      y = this.sectionLabel(ctx, this.previewS, x, y);
      hm.update(System.currentTimeMillis(), mc);
      float sc = hm.getScale();
      int pw = Math.round(hm.getWidth() * sc);
      int ph = Math.round(hm.getHeight() * sc);
      int h = Math.max(52, ph + 28);
      Ui.card(ctx, x, y, x + w, y + h, Ui.R_CARD, 0.0F);
      Ui.rrect(ctx, x + 10, y + 10, x + w - 10, y + h - 10, Ui.R_SMALL, 0xFF0B0D12, 0xFF171A22);
      int ox = x + (w - pw) / 2;
      int oy = y + (h - ph) / 2;
      Matrix3x2fStack ps = ctx.pose();
      ps.pushMatrix();
      ps.translate(ox, oy);
      if (sc != 1.0F) {
         ps.scale(sc, sc);
      }
      if (hm.background.get() && !hm.drawsOwnBackground()) {
         ctx.fill(0, 0, hm.getWidth(), hm.getHeight(), hm.bgColor());
      }
      hm.render(mc.textRenderer, mc);
      ps.popMatrix();
      return y + h + 12;
   }

   /** Tools card: built-in benchmark and the Replay Viewer shortcut. Returns its height. */
   private int renderToolsCard(GuiGraphics ctx, int x, int y, int w, int mx, int my) {
      int h = 104;
      Ui.card(ctx, x, y, x + w, y + h, Ui.R_CARD, 0.0F);
      // benchmark
      Ui.icon(ctx, Ui.I_BOLT, x + 10, y + 13, 16.0F, INK_MUTED);
      Ui.text(ctx, this.font, this.benchTitle, x + 34, y + 10, INK, false);
      com.astralclient.bench.Benchmark.Phase ph = com.astralclient.bench.Benchmark.phase();
      String bs = ph == com.astralclient.bench.Benchmark.Phase.WAITING ? this.benchWaiting
         : (com.astralclient.bench.Benchmark.active() ? this.benchActive : this.benchDesc);
      int btnW = this.font.width(this.benchStartLabel) + 20;
      int lastW = this.font.width(this.benchLastLabel) + 20;
      boolean hasLast = com.astralclient.bench.Benchmark.last() != null;
      int textW = w - 54 - btnW - (hasLast ? lastW + 6 : 0);
      Ui.text(ctx, this.font, this.trim(bs, textW), x + 34, y + 24, INK_DIM, false);
      int bx = x + w - 10 - btnW;
      this.pill(ctx, bx, y + 13, this.benchStartLabel, true, mx, my, this.benchStartAction);
      if (hasLast) {
         this.pill(ctx, bx - 6 - lastW, y + 13, this.benchLastLabel, false, mx, my, this.benchLastAction);
      }
      ctx.fill(x + 10, y + 50, x + w - 10, y + 51, Ui.a(Ui.DS_BORDER));
      // replay
      boolean installed = com.astralclient.compat.ReplayCompat.installed();
      Ui.icon(ctx, Ui.I_EYE, x + 10, y + 65, 16.0F, INK_MUTED);
      Ui.text(ctx, this.font, this.replayTitle, x + 34, y + 62, INK, false);
      int ow = this.font.width(this.replayOpenLabel) + 20;
      Ui.text(ctx, this.font, this.trim(this.replayState, w - 54 - (installed ? ow : 0)), x + 34, y + 76, installed ? Ui.DS_SUCCESS : INK_DIM, false);
      if (installed) {
         this.pill(ctx, x + w - 10 - ow, y + 65, this.replayOpenLabel, false, mx, my, this.replayOpenAction);
      }
      return h;
   }
   private Component resetClientLabel;
   private Component resetConfirmLabel;
   private String memTitle = "";
   private String memText = "";
   private String allocText = "";
   private long sysAt;
   private long resetArmedUntil;
   /** first click arms the reset for 3 s ("Click again to reset"), the second one resets the client settings */
   private final Runnable resetClientAction = () -> {
      long now = System.currentTimeMillis();
      if (now < this.resetArmedUntil) {
         this.resetArmedUntil = 0L;
         ClientSettings.resetToDefaults();
         AstralConfig.save();
         this.clientRows.clear();
         this.init();
         Notice.show(I18n.get("astralclient.settings.resetDone", new Object[0]), true);
      } else {
         this.resetArmedUntil = now + 3000L;
      }
   };
   private final Runnable rescaleAction = () -> {
      if (this.client != null) {
         this.init();
      }
   };

   private void renderSystemCard(GuiGraphics ctx, int x, int y, int w) {
      long now = System.nanoTime();
      if (now - this.sysAt > 500_000_000L || this.memText.isEmpty()) {
         this.sysAt = now;
         long alloc = com.astralclient.util.SystemInfo.allocatedMb();
         this.memText = com.astralclient.util.SystemInfo.formatMb(com.astralclient.util.SystemInfo.usedMb()) + " / "
            + com.astralclient.util.SystemInfo.formatMb(alloc) + "  (" + com.astralclient.util.SystemInfo.usedPercent() + "%)";
         long sys = com.astralclient.util.SystemInfo.systemTotalMb();
         this.allocText = sys > 0L
            ? I18n.get("astralclient.home.allocatedOf", new Object[]{com.astralclient.util.SystemInfo.formatMb(alloc), com.astralclient.util.SystemInfo.formatMb(sys)})
            : I18n.get("astralclient.home.allocated", new Object[]{com.astralclient.util.SystemInfo.formatMb(alloc)});
      }

      Ui.icon(ctx, Ui.I_CHIP, x + 10, y + 14, 16.0F, INK_MUTED);
      Ui.text(ctx, this.font, this.memTitle, x + 34, y + 10, INK, false);
      Ui.text(ctx, this.font, this.memText, x + w - 10 - this.font.width(this.memText), y + 10, INK_MUTED, false);
      Ui.text(ctx, this.font, this.trim(this.allocText, w - 54), x + 34, y + 26, INK_DIM, false);
      int pct = com.astralclient.util.SystemInfo.usedPercent();
      int bw = Math.min(140, w / 3);
      int bx = x + w - 10 - bw;
      int col = pct >= 92 ? Ui.DS_DANGER : (pct >= 80 ? Ui.DS_WARNING : accent());
      Ui.rrect(ctx, bx, y + 29, bx + bw, y + 32, 1.5F, Ui.DS_TRACK);
      Ui.rrect(ctx, bx, y + 29, bx + Math.max(3, bw * pct / 100), y + 32, 1.5F, col);
   }

   private void glyph(GuiGraphics ctx, String g, float cx, float cy, float scale, int color) {
      Matrix3x2fStack ms = ctx.pose();
      ms.pushMatrix();
      ms.translate(cx, cy);
      ms.scale(scale, scale);
      Ui.text(ctx, this.font, g, -this.font.width(g) / 2, -4, color, false);
      ms.popMatrix();
   }

   private void fitText(GuiGraphics ctx, String s, float cx, float y, int maxW, int color) {
      Object[] f = this.fitCache.get(s);
      if (f == null || (Integer)f[0] != maxW) {
         int tw = this.font.width(s);
         float k = tw <= maxW ? 1.0F : Math.max(0.7F, (float)maxW / tw);
         String shown = tw * k <= maxW ? s : this.trim(s, (int)(maxW / k));
         f = new Object[]{maxW, k, shown, this.font.width(shown)};
         this.fitCache.put(s, f);
      }

      float k = (Float)f[1];
      Matrix3x2fStack ms = ctx.pose();
      ms.pushMatrix();
      ms.translate(cx, y + (1.0F - k) * 4.0F);
      ms.scale(k, k);
      Ui.text(ctx, this.font, (String)f[2], -(Integer)f[3] / 2, 0, color, false);
      ms.popMatrix();
   }

   private final Map<String, Object[]> fitCache = new IdentityHashMap<>();

   private int pill(GuiGraphics ctx, int x, int y, Component label, boolean accent, int mx, int my, Runnable action) {
      int w = this.font.width(label) + 20;
      this.pillFixed(ctx, x, y, w, label, accent, mx, my, action, label);
      return w;
   }

   /** Button-style control (primary when accent, else secondary). animKey identifies its hover state across frames. */
   private void pillFixed(GuiGraphics ctx, int x, int y, int w, Component label, boolean accent, int mx, int my, Runnable action, Object animKey) {
      int h = 16;
      boolean hov = Ui.inside(mx, my, x, y, w, h) && my >= this.clipY1 && my < this.clipY2;
      float t = this.pillAnims.get(animKey, hov ? 1.0F : 0.0F, SPEED, this.dt);
      if (this.font.width(label) <= w - 10) {
         Ui.button(ctx, this.font, x, y, w, h, label, accent ? Ui.BTN_PRIMARY : Ui.BTN_SECONDARY, t);
      } else {
         // rare: label wider than the control (long translations) -> trimmed copy
         Ui.button(ctx, this.font, x, y, w, h, Component.literal(this.trim(label.getString(), w - 10)), accent ? Ui.BTN_PRIMARY : Ui.BTN_SECONDARY, t);
      }

      this.hit(x, y, w, h, action);
   }

   private void scrollbar(GuiGraphics ctx, int x, int top, int h) {
      this.gridScrollbar(ctx, x, top, h, this.lastMx, this.lastMy);
   }

   private void scissor(GuiGraphics ctx, int x1, int y1, int x2, int y2) {
      float s = this.curScale * this.uiK;
      float cx = this.width / 2.0F;
      float cy = this.height / 2.0F;
      // v1.1 fix: enableScissor already maps the rectangle through the current pose (own scale + open animation).
      // Mapping it here as well clipped the content area away whenever the menu ran below the GUI scale (uiK < 1),
      // so only the header and sidebar were visible ("the menu shows only 2 things").
      ctx.enableScissor(x1, y1, x2, y2);
   }

   private void texture(GuiGraphics ctx, Identifier id, int x, int y, int w, int h) {
      this.texture(ctx, id, x, y, w, h, 0.0F, 0.0F, w, h, w, h);
   }

   private void texture(GuiGraphics ctx, Identifier id, int x, int y, int w, int h, boolean linear) {
      if (linear && this.client != null) {
         // linear filtering is configured per sampler in 1.21.11; nearest is kept
      }

      this.texture(ctx, id, x, y, w, h);
   }

   private void texture(GuiGraphics ctx, Identifier id, int x, int y, int w, int h, float u, float v, int rw, int rh, int tw, int th) {
      if (!(Ui.alpha < 0.02F)) {
         int color = Math.round(Math.min(1.0F, Ui.alpha) * 255.0F) << 24 | 16777215;
         ctx.blit(RenderPipelines.GUI_TEXTURED, id, x, y, u, v, w, h, rw, rh, tw, th, color);
      }
   }

   private float animTo(float cur, float target, float speed) {
      return animationsOn() ? Anim.approach(cur, target, speed, this.dt) : target;
   }

   private void updateScroll() {
      float max = Math.max(0, this.contentHeight - this.viewHeight);
      this.scrollTarget = Math.max(0.0F, Math.min(max, this.scrollTarget));
      if (this.scrollDrag) {
         this.scrollTarget = this.scroll;
      } else {
         this.scroll = animationsOn() ? this.scroll + (this.scrollTarget - this.scroll) * (1.0F - (float)Math.exp(-Math.min(0.1F, this.dt) * 20.0F)) : this.scrollTarget;
         if (Math.abs(this.scrollTarget - this.scroll) < 0.25F) {
            this.scroll = this.scrollTarget;
         }
      }

      this.scroll = Math.max(0.0F, Math.min(max, this.scroll));
   }

   private String trim(String s, int w) {
      if (w <= 0) {
         return "";
      } else {
         return this.font.width(s) <= w ? s : this.font.plainSubstrByWidth(s, Math.max(0, w - this.font.width("…"))) + "…";
      }
   }

   private void openBugReport() {
      AstralConfig.save();
      if (this.client != null) {
         this.client.setScreen(new BugReportScreen(this));
      }
   }

   private void exportCode() {
      String code = null;
      try {
         code = LayoutCode.export();
      } catch (Throwable ignored) {
      }

      if (code == null || this.client == null) {
         Notice.show(I18n.get("astralclient.share.err.export", new Object[0]), false);
         return;
      }

      Screen.setClipboard(code);
      Notice.show(I18n.get("astralclient.share.copied", new Object[0]), true);
   }

   private void importCode() {
      String clip = Screen.getClipboard();
      LayoutCode.Result r;
      try {
         r = LayoutCode.importCode(clip);
      } catch (Throwable t) {
         r = null;
      }

      if (r != null && r.ok) {
         this.fields.clear();
         this.dragging = null;
         this.refilter();
         this.recount();
         this.countEnabled = -1;
         Notice.show(I18n.get("astralclient.share.imported", new Object[]{r.modules}), true);
      } else {
         Notice.show(I18n.get(r != null && r.errorKey != null ? r.errorKey : "astralclient.share.err.corrupt", new Object[0]), false);
      }
   }

   private void openEditor() {
      AstralConfig.save();
      if (this.client != null) {
         this.client.setScreen(new HudEditorScreen(this));
      }
   }

   private double lastMxRaw() {
      return this.lastMouseXRaw;
   }

   private double toPanelX(double mx) {
      return this.width / 2.0 + (mx - this.gcx) / (this.curScale * this.uiK);
   }

   private double toPanelY(double my) {
      return this.height / 2.0 + (my - this.gcy) / (this.curScale * this.uiK);
   }

   public boolean mouseClicked(double rmx, double rmy, int button) {
      if (this.isClosing()) {
         return true;
      } else {
         double mx = this.toPanelX(rmx);
         double my = this.toPanelY(rmy);
         this.lastMouseXRaw = mx;
         if (this.listening != null) {
            this.listening.bind(button - 100); // 1.8.9: mouse buttons are codes -100..
            this.listening = null;
            return true;
         } else {
            boolean onField = false;
            if (this.renaming >= 0) {
               this.renameBox.focused = this.renameBox.contains(mx, my) && button == 0;
               if (this.renameBox.focused) {
                  return true;
               }

               this.commitRename();
            }

            if (this.search.w > 0) {
               boolean inSearch = this.search.contains(mx, my) && button == 0;
               if (inSearch && (this.tab != AstralMenuScreen.Tab.MODS || this.editing != null)) {
                  this.setTab(AstralMenuScreen.Tab.MODS);
               }

               if (inSearch && this.clearShown && Ui.inside(mx, my, this.clearX, this.clearY, 14, 14)) {
                  this.clearSearchAction.run();
                  return true;
               }

               this.search.focused = inSearch;
               onField = inSearch;
            }

            for (AstralTextBox f : this.fields.values()) {
               boolean in = this.visibleFields.contains(f) && f.contains(mx, my) && button == 0;
               f.focused = in;
               onField |= in;
            }

            if (onField) {
               return true;
            } else if (this.tab == AstralMenuScreen.Tab.COSMETICS
               && this.client != null
               && this.client.player != null
               && button == 0
               && Ui.inside(mx, my, this.previewX1, this.previewY1, this.previewX2 - this.previewX1, this.previewY2 - this.previewY1)) {
               this.draggingPreview = true;
               return true;
            } else if (this.clickHits(mx, my, button)) {
               return true;
            } else if (!Ui.inside(mx, my, this.px, this.py, this.pw, this.ph) && button == 0) {
               this.startClose();
               return true;
            } else {
               return super.mouseClicked(rmx, rmy, button);
            }
         }
      }
   }

   private void drag(double mx) {
      if (this.dragging != null) {
         double f = (mx - this.dragX) / this.dragW;
         this.dragging.set(this.dragging.min + Math.max(0.0, Math.min(1.0, f)) * (this.dragging.max - this.dragging.min));
      }
   }

   public boolean mouseDragged(double rmx, double rmy, int button, double dx, double dy) {
      double mx = this.toPanelX(rmx);
      this.lastMouseXRaw = mx;
      if (this.dragging != null) {
         this.drag(mx);
         return true;
      } else if (this.scrollDrag) {
         this.dragScrollTo(this.toPanelY(rmy));
         return true;
      } else if (this.draggingPreview) {
         previewYaw += (float)dx * 2.2F;
         return true;
      } else {
         return super.mouseDragged(rmx, rmy, button, dx, dy);
      }
   }

   public boolean mouseReleased(double mx, double my, int button) {
      if (this.dragging != null) {
         AstralConfig.save();
      }

      this.dragging = null;
      this.scrollDrag = false;
      this.draggingPreview = false;
      return super.mouseReleased(mx, my, button);
   }

   public boolean mouseScrolled(double mx, double my, double h, double v) {
      this.scrollTarget -= (float)v * (this.tab == AstralMenuScreen.Tab.MODS && this.editing == null ? (this.cardH + CARD_GAP) : 40.0F);

      return true;
   }

   private AstralTextBox focusedBox() {
      if (this.renameBox.focused) {
         return this.renameBox;
      } else if (this.search.focused) {
         return this.search;
      } else {
         for (AstralTextBox f : this.fields.values()) {
            if (f.focused) {
               return f;
            }
         }

         return null;
      }
   }

   public boolean charTyped(char chr, int modifiers) {
      AstralTextBox f = this.focusedBox();
      if (f != null) {
         return f.charTyped(chr);
      } else if (this.tab == AstralMenuScreen.Tab.MODS && this.editing == null && this.search.w > 0 && this.listening == null && this.renaming < 0 && chr > ' '
         )
       {
         this.search.focused = true;
         return this.search.charTyped(chr);
      } else {
         return super.charTyped(chr, modifiers);
      }
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (this.isClosing()) {
         return true;
      } else if (this.listening == null) {
         AstralTextBox f = this.focusedBox();
         if (f == this.renameBox && keyCode == 256) {
            this.renaming = -1;
            this.renameBox.focused = false;
            return true;
         } else if (f != null && f.keyPressed(keyCode)) {
            if (f == this.renameBox && !this.renameBox.focused) {
               this.commitRename();
            }

            return true;
         } else if (keyCode == 70 && hasControlDown()) {
            this.setTab(AstralMenuScreen.Tab.MODS);
            this.editing = null;
            this.search.focused = true;
            return true;
         } else if (keyCode == 256) {
            if (this.editing != null) {
               this.backToList();
            } else {
               this.startClose();
            }

            return true;
         } else if ((scanCode != 0 && scanCode == ClientSettings.MENU_KEY.getCode())) {
            // the menu key closes everything (also when opened from the home screen)
            this.closeToGame = true;
            this.startClose();
            return true;
         } else {
            return super.keyPressed(keyCode, scanCode, modifiers);
         }
      } else {
         if (keyCode == 256) {
            this.listening = null;
         } else if (keyCode != 259 && keyCode != 261) {
            this.listening.bind(scanCode); // 1.8.9: scanCode carries the LWJGL key code
            this.listening = null;
         } else {
            this.listening.bind(0);
            this.listening = null;
         }

         return true;
      }
   }

   public void onClose() {
      this.startClose();
   }

   @Override
   protected void finishClose() {
      AstralConfig.save();
      if (this.client != null) {
         this.client.setScreen(this.closeToGame ? null : this.parent);
      }
   }

   private boolean closeToGame;

   public void removed() {
      if (ClientSettings.menuScale.onChange == this.rescaleAction) {
         ClientSettings.menuScale.onChange = null;
      }

      AstralConfig.save();
   }

   /** dev smoke test: 0 mods, 1 cosmetics, 2 settings */
   public static void devStartTab(int t) {
      lastTab = t == 1 ? AstralMenuScreen.Tab.COSMETICS : (t == 2 ? AstralMenuScreen.Tab.SETTINGS : AstralMenuScreen.Tab.MODS);
      lastCosSection = 0;
      lastCat = AstralMenuScreen.Cat.ALL;
   }

   public static enum Tab {
      MODS,
      SETTINGS,
      COSMETICS;
   }
}
