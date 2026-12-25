package com.astralclient.screen;

import com.astralclient.AstralClient;
import com.astralclient.config.AstralConfig;
import com.astralclient.config.Profiles;
import com.astralclient.config.Waypoint;
import com.astralclient.cosmetics.Cosmetics;
import com.astralclient.cosmetics.Emotes;
import com.astralclient.module.HudModule;
import com.astralclient.module.Module;
import com.astralclient.module.ModuleIconTextures;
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
import com.astralclient.util.Anim;
import com.astralclient.util.Gfx;
import com.astralclient.util.Res;
import com.astralclient.util.Theme;
import com.astralclient.util.Icons;
import com.astralclient.util.Ui;
import com.google.gson.JsonPrimitive;
import com.mojang.blaze3d.platform.GLX;
import com.mojang.blaze3d.platform.GlStateManager;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;

public class AstralMenuScreen extends AstralScreen {
    @Override
    protected boolean smoothFont() {
        return true;
    }

    private static AstralMenuScreen.Tab lastTab = AstralMenuScreen.Tab.MODS;
    private static ModuleTags.Filter lastFilter = ModuleTags.Filter.ALL;
    private static String lastSearch = "";
    private static int lastCosTab = 0;
    private final Screen parent;
    private AstralMenuScreen.Tab tab = lastTab;
    private ModuleTags.Filter filter = lastFilter;
    private int renaming = -1;
    private TextFieldWidget renameField;
    private boolean searchVisible;
    private Module tipModule;
    private long tipSince;
    private boolean scrollDrag;
    private float scrollGrab;
    private int[] scrollTrack;
    private int lastMouseY;
    private int cosTab = lastCosTab;
    private Module editing;
    private TextFieldWidget search;
    private final Map<StringSetting, TextFieldWidget> fields = new IdentityHashMap<>();
    private final List<Module> visible = new ArrayList<>();
    private final Anim anim = new Anim();
    private long openedAt = System.currentTimeMillis();
    private long closeAt;
    private long switchedAt = System.currentTimeMillis();
    private boolean closing;
    private Screen closeTarget;
    private float scroll;
    private float scrollVel;
    private float scrollTarget;
    // scala propria del menu (come Lunar): con la GUI automatica il menu non diventa enorme
    private float uiK = 1.0F;
    private int uiSf = 0;
    private int contentHeight;
    private int viewH;
    private NumberSetting dragging;
    private int dragX;
    private int dragW;
    private KeySetting listening;
    private int lastMouseX;
    private boolean draggingPreview;
    private int previewLastX;
    private float previewYaw = 200.0F;
    private int px;
    private int py;
    private int pw;
    private int ph;
    private int cx;
    private int cy;
    private int cw;
    private int ch;
    private static final int GLASS_TOP = -435154922;
    private static final int GLASS_BOTTOM = -167180019;
    private static final int EDGE = 486539263;
    private static final int EDGE_HI = 1090519039;
    private static final int SURF = 218103807;
    private static final int SURF_HI = 452984831;
    private static final int INK = -855305;
    private static final int INK_MUTED = -7500644;
    private static final int ON = -14702232;
    private static final int OFF = -3589550;
    private static final int ACC1 = -7639809;
    private static final int ACC2 = -10558721;
    // Obsidian design system (work/DESIGN_SYSTEM.md): tokens live in util/Theme
    private static final int PANEL_BG = Theme.PANEL;
    private static final int SIDEBAR = Theme.SIDEBAR;
    private static final int DIVIDER = Theme.DIVIDER;
    private static final int CARD = Theme.CARD;
    private static final int CARD_HOV = Theme.HOVER;
    private static final float SPD = Theme.MOTION;
    private static final int HEADER_H = 30;
    private static final int BOTTOM_H = 22;
    private static final int CARD_H = 56;
    private static final int CARD_GAP = 6;
    private static final int CARD_MIN_W = 136;
    private static final String[] FILTER_ICONS = new String[]{"grid", "star", "bolt", "layers", "sword", "eye", "box", "chip"};
    private static final Object K_CLOSE = new Object();
    private static final Object K_TABX = new Object();
    private static final Object K_TABW = new Object();
    private static final Object K_CATY = new Object();
    private static final Object K_SAVE = new Object();
    private static final Object K_EDIT = new Object();
    private static final Object K_SBAR = new Object();
    private final float[] tabHv = new float[AstralMenuScreen.Tab.values().length];
    private final float[] catHv = new float[ModuleTags.Filter.values().length];
    private final Map<Module, AstralMenuScreen.Card> cards = new IdentityHashMap<>();
    private String[] filterLabels;
    private String[] filterCounts;
    private int[] filterCountN;
    private Runnable[] filterActions;
    private String[] tabLabels;
    private int[] tabW;
    private int[] tabX;
    private Runnable[] tabActions;
    private int tabsX;
    private int tabsW;
    private int closeX;
    private int searchX;
    private int searchW;
    private int headerY;
    private boolean showBrandSub;
    private String brandSub;
    private String txtEditHud;
    private String txtSaveProfile;
    private String txtSaveCut;
    private int txtSaveCutW;
    private String txtProfiles;
    private String txtCategories;
    private String txtOn;
    private String txtOff;
    private String txtNew;
    private String txtSearch;
    private String txtNoResults;
    private String txtVersion;
    private String txtStatus = "";
    private final String txtAbout = "Astral Client v" + AstralClient.VERSION + "  -  Minecraft 1.8.9  -  Legacy Fabric";
    private int statusEnabled = -1;
    private int statusTotal = -1;
    private int sbTop;
    private int sbH;
    private int sbBarH;
    private int sbBarY;
    private final int[] scrollTrackBuf = new int[3];
    private final List<Runnable> profSwitch = new ArrayList<>();
    private final List<Runnable> profDelete = new ArrayList<>();
    private final List<Runnable> profRename = new ArrayList<>();
    private final List<String> profNameCache = new ArrayList<>();
    private final List<String> profNameSrc = new ArrayList<>();
    private final List<Integer> profNameW = new ArrayList<>();
    private final Runnable closeAction = new Runnable() {
        @Override
        public void run() {
            AstralMenuScreen.this.requestClose(AstralMenuScreen.this.parent);
        }
    };
    private final Runnable editHudAction = new Runnable() {
        @Override
        public void run() {
            AstralMenuScreen.this.openEditor();
        }
    };
    private final Runnable saveProfileAction = new Runnable() {
        @Override
        public void run() {
            AstralMenuScreen.this.startRename(Profiles.saveAsNew(I18n.translate("astralclient.menu.newProfile")));
        }
    };
    // HUD layout share codes (Settings > HUD) + toast feedback
    private static String toastMsg;
    private static boolean toastOk;
    private static long toastAt;
    private String txtLayoutExport = "";
    private String txtLayoutImport = "";
    private String txtLayoutHint = "";
    private final Runnable exportLayoutAction = new Runnable() {
        @Override
        public void run() {
            AstralMenuScreen.this.exportLayout();
        }
    };
    private final Runnable importLayoutAction = new Runnable() {
        @Override
        public void run() {
            AstralMenuScreen.this.importLayout();
        }
    };
    private final Map<Object, Runnable> rowActs = new IdentityHashMap<>();
    private final Map<Object, Runnable[]> rowActsN = new IdentityHashMap<>();
    private final Map<Object, String> upperCache = new java.util.HashMap<>();
    // ---- per-frame text caches (cleared in init; language changes re-init the screen)
    private final Map<String, String> trCache = new java.util.HashMap<>();
    private final Map<Setting, String> settingNames = new IdentityHashMap<>();
    private final Map<Object, AstralMenuScreen.ValText> valTexts = new IdentityHashMap<>();
    private final Map<Waypoint, AstralMenuScreen.WpRow> wpRows = new IdentityHashMap<>();
    private static final int FIT_N = 512;
    private final String[] fitSrc = new String[FIT_N];
    private final int[] fitW = new int[FIT_N];
    private final String[] fitOut = new String[FIT_N];
    private String[] categoryLabels;
    private String[] cosCatLabels;
    private int cosCatTotal;
    private String txtPressKey = "";
    private String txtResults;
    private String txtVisibleCount = "0";
    private int visibleCountN = -1;
    private String txtEmptyTitle = "";
    private String txtEmptyHint = "";
    private String txtClearSearch = "";
    private String emoteHint;
    private int emoteHintCode = Integer.MIN_VALUE;
    private Module tipFor;
    private final List<String> tipLines = new ArrayList<>();
    private int tipW;
    /** Settings of the module being edited, grouped (General / Appearance / Controls / Text); built in init. */
    private Setting[][] groups = new Setting[0][];
    private String[] groupKeys = new String[0];
    private static final String[] GROUP_KEYS = new String[]{
        "astralclient.group.general", "astralclient.group.appearance", "astralclient.group.controls", "astralclient.group.text"
    };
    private static final int ROW_H = 22;
    private static final String[] EMOTE_DURATION = emoteDurations();
    private final Runnable clearSearchAction = new Runnable() {
        @Override
        public void run() {
            AstralMenuScreen.this.clearSearch();
        }
    };
    private final Runnable addWaypointAction = new Runnable() {
        @Override
        public void run() {
            if (AstralMenuScreen.this.client != null && Modules.WAYPOINTS.addHere(AstralMenuScreen.this.client) != null) {
                AstralConfig.save();
            }
        }
    };
    private final Runnable backAction = new Runnable() {
        @Override
        public void run() {
            AstralMenuScreen.this.backToList();
        }
    };
    private final Runnable toggleEditingAction = new Runnable() {
        @Override
        public void run() {
            if (AstralMenuScreen.this.editing != null) {
                AstralMenuScreen.this.editing.toggle();
            }
        }
    };
    private final Runnable resetEditingAction = new Runnable() {
        @Override
        public void run() {
            Module m = AstralMenuScreen.this.editing;
            if (m != null) {
                m.resetSettings();
                if (m instanceof HudModule) {
                    ((HudModule)m).forceRefresh();
                }

                AstralMenuScreen.this.reinit();
            }
        }
    };
    private final Runnable resetPositionsAction = new Runnable() {
        @Override
        public void run() {
            for (HudModule m : Modules.HUD) {
                m.resetPosition();
                m.forceRefresh();
            }

            AstralConfig.save();
        }
    };
    private final Runnable previewDragAction = new Runnable() {
        @Override
        public void run() {
            AstralMenuScreen.this.draggingPreview = true;
            AstralMenuScreen.this.previewLastX = AstralMenuScreen.this.lastMouseX;
        }
    };
    private final Runnable petToggleAction = new Runnable() {
        @Override
        public void run() {
            Cosmetics.pet.toggle();
            AstralConfig.save();
        }
    };
    private final Runnable auraFpToggleAction = new Runnable() {
        @Override
        public void run() {
            Cosmetics.firstPersonHide.toggle();
            AstralConfig.save();
        }
    };
    private final Runnable openWheelAction = new Runnable() {
        @Override
        public void run() {
            if (AstralMenuScreen.this.client != null) {
                AstralMenuScreen.this.client.setScreen(new EmoteWheelScreen(false));
            }
        }
    };
    private final Runnable scrollGrabAction = new Runnable() {
        @Override
        public void run() {
            AstralMenuScreen.this.grabScrollbar();
        }
    };

    public AstralMenuScreen(Screen parent) {
        this(parent, (Module)null);
    }

    public AstralMenuScreen(Screen parent, Module open) {
        this.parent = parent;
        this.editing = open;
        if (open != null) {
            this.tab = AstralMenuScreen.Tab.MODS;
        }
    }

    /** Opens the menu on a tab (used by the home screen tiles). */
    public AstralMenuScreen(Screen parent, AstralMenuScreen.Tab tab) {
        this(parent, (Module)null);
        if (tab != null) {
            this.tab = tab;
            lastTab = tab;
        }
    }

    public static void devStartTab(int t) {
        lastTab = t == 1 ? AstralMenuScreen.Tab.COSMETICS : (t == 2 ? AstralMenuScreen.Tab.SETTINGS : AstralMenuScreen.Tab.MODS);
        lastCosTab = 0;
        lastFilter = ModuleTags.Filter.ALL;
    }

    private boolean animations() {
        return Modules.CLIENT.animations.get();
    }

    @Override
    public void init() {
        this.applyMenuScale();
        super.init();
        this.pw = Math.min(this.width - 16, 760);
        this.ph = Math.min(this.height - 16, 440);
        this.px = (this.width - this.pw) / 2;
        this.py = (this.height - this.ph) / 2;
        this.cx = this.px + 10;
        this.cw = this.pw - 20;
        this.cy = this.py + 54;
        this.ch = this.py + this.ph - 8 - this.cy;
        if (this.tab == AstralMenuScreen.Tab.MODS) {
            this.cx = this.px + this.sideW() + 10;
            this.cw = this.px + this.pw - 8 - this.cx - 6;
            this.ch = this.bottomBarY() - 6 - this.cy;
        }

        this.layoutChrome();
        this.txtLayoutExport = I18n.translate("astralclient.layout.export");
        this.txtLayoutImport = I18n.translate("astralclient.layout.import");
        this.txtLayoutHint = I18n.translate("astralclient.layout.hint");
        String old = this.search != null ? this.search.getText() : lastSearch;
        this.search = new TextFieldWidget(0, this.textRenderer, 0, 0, Math.max(20, this.searchW - 34), 10);
        this.search.setHasBorder(false);
        this.search.setMaxLength(32);
        this.search.setText(old);
        this.search.setEditableColor(15921911);
        String oldName = this.renameField != null ? this.renameField.getText() : "";
        boolean renFocus = this.renameField != null && this.renameField.isFocused();
        this.renameField = new TextFieldWidget(99, this.textRenderer, 0, 0, this.sideW() - 22, 10);
        this.renameField.setHasBorder(false);
        this.renameField.setMaxLength(20);
        this.renameField.setText(oldName);
        this.renameField.setFocused(renFocus);
        this.renameField.setEditableColor(15921911);
        this.clearTextCaches();
        this.buildGroups();
        this.fields.clear();
        List<Setting> withText = new ArrayList<>();
        if (this.editing != null) {
            withText.addAll(this.editing.settings);
        }

        int id = 1;

        for (Setting s : withText) {
            if (s instanceof StringSetting && !s.hidden) {
                StringSetting ss = (StringSetting)s;
                TextFieldWidget f = new TextFieldWidget(id++, this.textRenderer, 0, 0, 122, 10);
                f.setHasBorder(false);
                f.setMaxLength(ss.maxLength);
                f.setText(ss.get());
                f.setEditableColor(15921911);
                this.fields.put(ss, f);
            }
        }

        this.refilter();
    }

    /** Splits the edited module's visible settings into labelled groups (display order only; ids and keys unchanged). */
    private void buildGroups() {
        Module m = this.editing;
        if (m == null) {
            this.groups = new Setting[0][];
            this.groupKeys = new String[0];
            return;
        }

        List<List<Setting>> g = new ArrayList<>();
        for (int i = 0; i < GROUP_KEYS.length; i++) {
            g.add(new ArrayList<Setting>());
        }

        HudModule hm = m instanceof HudModule ? (HudModule)m : null;
        for (Setting st : m.settings) {
            if (st.hidden) {
                continue;
            }

            int k;
            if (st instanceof KeySetting) {
                k = 2;
            } else if (st instanceof StringSetting) {
                k = 3;
            } else if (st instanceof ColorSetting
                || hm != null && (st == hm.scale || st == hm.color || st == hm.background || st == hm.bgOpacity || st == hm.shadow)) {
                k = 1;
            } else {
                k = 0;
            }

            g.get(k).add(st);
        }

        int n = 0;
        for (List<Setting> l : g) {
            if (!l.isEmpty()) {
                n++;
            }
        }

        this.groups = new Setting[n][];
        this.groupKeys = new String[n];
        int j = 0;
        for (int i = 0; i < g.size(); i++) {
            if (!g.get(i).isEmpty()) {
                this.groups[j] = g.get(i).toArray(new Setting[0]);
                this.groupKeys[j] = GROUP_KEYS[i];
                j++;
            }
        }
    }

    private final com.astralclient.util.MenuScale menuScale = new com.astralclient.util.MenuScale();
    private float uiScaleF;

    private void applyMenuScale() {
        if (this.client == null || this.client.width <= 0) return;
        // own scale (largest whole pixel scale that fits 820x460) times the "Menu size" setting
        this.menuScale.compute(this.client, 776, 450, 420, 260);
        this.uiSf = this.menuScale.scaleInt;
        this.uiScaleF = this.menuScale.scale;
        this.uiK = this.menuScale.uiK;
        this.width = this.menuScale.width;
        this.height = this.menuScale.height;
    }

    private void refilter() {
        this.visible.clear();
        String raw = this.search == null ? "" : this.search.getText().trim();
        String q = raw.toLowerCase(Locale.ROOT);
        // header + empty-state strings are rebuilt here (on input), never per frame
        this.txtResults = q.isEmpty() ? null : I18n.translate("astralclient.menu.resultsFor", raw);
        if (!q.isEmpty()) {
            this.txtEmptyTitle = I18n.translate("astralclient.menu.noResults");
            this.txtEmptyHint = I18n.translate("astralclient.menu.noResultsHint");
        } else if (this.filter == ModuleTags.Filter.FAVORITES) {
            this.txtEmptyTitle = I18n.translate("astralclient.menu.noFavorites");
            this.txtEmptyHint = I18n.translate("astralclient.menu.noFavoritesHint");
        } else {
            this.txtEmptyTitle = I18n.translate("astralclient.menu.noResults");
            this.txtEmptyHint = "";
        }

        for (Module m : Modules.ALL) {
            if (m.listed()
                && ModuleTags.matches(m, this.filter)
                && (q.isEmpty() || m.name().toLowerCase(Locale.ROOT).contains(q) || m.id.contains(q) || m.description().toLowerCase(Locale.ROOT).contains(q))) {
                this.visible.add(m);
            }
        }

        if (this.visible.size() != this.visibleCountN) {
            this.visibleCountN = this.visible.size();
            this.txtVisibleCount = Integer.toString(this.visibleCountN);
        }
    }

    private void reinit() {
        this.init(this.client, this.width, this.height);
    }

    private void resetScroll() {
        this.scroll = 0.0F;
        this.scrollTarget = 0.0F;
        this.scrollVel = 0.0F;
        this.switchedAt = System.currentTimeMillis();
    }

    private void switchTab(AstralMenuScreen.Tab t) {
        if (t != this.tab || this.editing != null) {
            this.tab = t;
            lastTab = t;
            this.editing = null;
            this.listening = null;
            this.resetScroll();
            AstralConfig.save();
            this.reinit();
        }
    }

    private void openSettings(Module m) {
        this.editing = m;
        this.listening = null;
        this.resetScroll();
        this.reinit();
    }

    private void backToList() {
        this.editing = null;
        this.listening = null;
        this.resetScroll();
        AstralConfig.save();
        this.reinit();
    }

    @Override
    public void tick() {
        // "Menu size" changed in the Settings tab: lay the menu out again at the new scale
        int si = Modules.CLIENT.menuScale.index();
        if (this.lastScaleIdx >= 0 && si != this.lastScaleIdx && this.client != null) {
            this.lastScaleIdx = si;
            this.reinit();
        }

        this.lastScaleIdx = si;
        if (this.search != null) {
            this.search.tick();
        }

        if (this.renameField != null) {
            this.renameField.tick();
        }

        for (TextFieldWidget f : this.fields.values()) {
            f.tick();
        }
    }

    @Override
    public void render(int mouseX, int mouseY, float tickDelta) {
        com.astralclient.util.AstralFont.setPixelScale(this.uiScaleF);
        if (this.uiK >= 0.999F || this.client == null) {
            this.renderInner(mouseX, mouseY, tickDelta);
            return;
        }
        int mx = org.lwjgl.input.Mouse.getX() * this.width / Math.max(1, this.client.width);
        int my = this.height - org.lwjgl.input.Mouse.getY() * this.height / Math.max(1, this.client.height) - 1;
        GlStateManager.pushMatrix();
        GlStateManager.scale(this.uiK, this.uiK, 1.0F);
        Res.override = this.uiSf;
        Res.overrideF = this.uiScaleF;
        try {
            this.renderInner(mx, my, tickDelta);
        } finally {
            Gfx.flush();
            Res.override = 0;
            Res.overrideF = 0.0F;
            GlStateManager.popMatrix();
        }
    }

    private void renderInner(int mouseX, int mouseY, float tickDelta) {
        this.beginFrame();
        this.anim.frame();
        long now = System.currentTimeMillis();
        float e;
        if (this.closing) {
            float p = 1.0F - (float)(now - this.closeAt) / Theme.EXIT_MS;
            if (!this.animations() || p <= 0.0F) {
                this.finishClose();
                return;
            }

            e = Anim.easeOut(p);
        } else {
            e = this.animations() ? Anim.easeOut((float)(now - this.openedAt) / Theme.ENTER_MS) : 1.0F;
        }

        // rilascio perso (fuori finestra / evento saltato): lo slider non deve seguire il mouse da solo
        if ((this.dragging != null || this.scrollDrag || this.draggingPreview) && !org.lwjgl.input.Mouse.isButtonDown(0)) {
            this.dragging = null;
            this.scrollDrag = false;
            this.draggingPreview = false;
        }

        if (this.dragging != null) {
            this.drag(mouseX);
        }

        this.lastMouseY = mouseY;
        this.updateScroll();
        Gfx.alpha = e;
        if (this.client != null) {
            // v1.1: same backdrop as the home screen (dim + vignette + faint accent glow)
            HomeScreen.drawBackdrop(this.client, this.width, this.height);
        }

        GlStateManager.disableDepthTest();
        GlStateManager.pushMatrix();
        float s = 0.97F + 0.03F * e;
        GlStateManager.translate(this.width / 2.0F, this.height / 2.0F, 0.0F);
        GlStateManager.scale(s, s, 1.0F);
        GlStateManager.translate(-this.width / 2.0F, -this.height / 2.0F, 0.0F);
        Gfx.beginBatch();
        this.renderPanel();
        if (this.renaming >= 0 && !this.renameField.isFocused()) {
            this.commitRename();
        }

        this.renderTopBar(mouseX, mouseY);
        switch (this.tab) {
            case SETTINGS:
                Gfx.endBatch();
                this.renderClientSettings(mouseX, mouseY);
                break;
            case COSMETICS:
                Gfx.endBatch();
                this.renderCosmetics(mouseX, mouseY);
                break;
            default:
                this.renderSidebar(mouseX, mouseY);
                this.renderBottomBar(mouseX, mouseY);
                if (this.editing == null) {
                    this.renderMods(mouseX, mouseY);
                } else {
                    Gfx.endBatch();
                    this.renderModuleSettings(mouseX, mouseY);
                }
        }

        Gfx.beginBatch();
        this.renderTooltip(mouseX, mouseY);
        Gfx.endBatch();
        this.renderToast(now);
        GlStateManager.popMatrix();
        GlStateManager.enableDepthTest();
        Gfx.alpha = 1.0F;
    }

    private int spacedW(String s, int sp) {
        int w = 0;

        for (int i = 0; i < s.length(); i++) {
            w += this.textRenderer.getStringWidth(Gfx.ch(s.charAt(i))) + sp;
        }

        return Math.max(0, w - sp);
    }

    private void spaced(String s, int x, int y, int sp, int color, boolean shadow) {
        for (int i = 0; i < s.length(); i++) {
            String c = Gfx.ch(s.charAt(i));
            Gfx.text(this.textRenderer, c, x, y, color, shadow);
            x += this.textRenderer.getStringWidth(c) + sp;
        }
    }

    private void label(String raw, int cx, int y, int maxW, int color, boolean shadow) {
        String s = raw.toUpperCase(Locale.ROOT);
        int sw = this.spacedW(s, 1);
        if (sw <= maxW) {
            this.spaced(s, cx - sw / 2, y, 1, color, shadow);
        } else {
            int tw = this.textRenderer.getStringWidth(s);
            if (tw <= maxW) {
                Gfx.text(this.textRenderer, s, cx - tw / 2, y, color, shadow);
            } else {
                float k = Math.max(0.7F, (float)maxW / tw);
                String shown = tw * k <= maxW ? s : this.trim(s, (int)(maxW / k));
                Gfx.flush();
                GlStateManager.pushMatrix();
                GlStateManager.translate((float)cx, y + (1.0F - k) * 4.0F, 0.0F);
                GlStateManager.scale(k, k, 1.0F);
                Gfx.text(this.textRenderer, shown, -this.textRenderer.getStringWidth(shown) / 2, 0, color, shadow);
                GlStateManager.popMatrix();
            }
        }
    }

    private void box(int x1, int y1, int x2, int y2, int fill, int border) {
        if (fill >>> 24 != 0) {
            Ui.round2(x1, y1, x2, y2, fill);
        }

        if (border >>> 24 != 0) {
            Ui.outline2(x1, y1, x2, y2, border);
        }
    }

    private void accentBox(int x1, int y1, int x2, int y2, int left, int right) {
        Gfx.hGradient(x1 + 2, y1, x2 - 2, y2, left, right);
        Gfx.fill(x1 + 1, y1 + 1, x1 + 2, y2 - 1, left);
        Gfx.fill(x1, y1 + 2, x1 + 1, y2 - 2, left);
        Gfx.fill(x2 - 2, y1 + 1, x2 - 1, y2 - 1, right);
        Gfx.fill(x2 - 1, y1 + 2, x2, y2 - 2, right);
    }

    private void cross(int x, int y, int n, int c) {
        for (int i = 0; i < n; i++) {
            Gfx.fill(x + i, y + i, x + i + 1, y + i + 1, c);
            Gfx.fill(x + n - 1 - i, y + i, x + n - i, y + i + 1, c);
        }
    }

    private void pencil(int x, int y, int c) {
        for (int i = 0; i < 6; i++) {
            Gfx.fill(x + 1 + i, y + 6 - i, x + 3 + i, y + 7 - i, c);
        }

        Gfx.fill(x, y + 7, x + 2, y + 8, c);
    }

    private String[] split2(String raw, int maxW) {
        String s = raw.toUpperCase(Locale.ROOT);
        if (this.textRenderer.getStringWidth(s) <= maxW) {
            return new String[]{s};
        } else {
            int best = -1;
            int bestW = Integer.MAX_VALUE;

            for (int i = s.indexOf(32); i >= 0; i = s.indexOf(32, i + 1)) {
                int wmax = Math.max(this.textRenderer.getStringWidth(s.substring(0, i)), this.textRenderer.getStringWidth(s.substring(i + 1)));
                if (wmax < bestW) {
                    bestW = wmax;
                    best = i;
                }
            }

            return best < 0 ? new String[]{s} : new String[]{s.substring(0, best), s.substring(best + 1)};
        }
    }

    private void startRename(int i) {
        if (i >= 0 && i < Profiles.LIST.size()) {
            this.renaming = i;
            this.renameField.setText(Profiles.LIST.get(i).name);
            this.renameField.setFocused(true);
            this.search.setFocused(false);
        }
    }

    private void commitRename() {
        if (this.renaming >= 0) {
            Profiles.rename(this.renaming, this.renameField.getText());
        }

        this.renaming = -1;
        this.renameField.setFocused(false);
    }

    // ---------------------------------------------------------------- layout (cached in init)

    private int sideW() {
        return Math.max(96, Math.min(124, Math.round(this.pw * 0.2F)));
    }

    private int bottomBarY() {
        return this.py + this.ph - BOTTOM_H;
    }

    /** Header geometry, tab labels and every static string of the chrome. Runs in init only, never per frame. */
    private void layoutChrome() {
        ModuleTags.Filter[] fs = ModuleTags.Filter.values();
        if (this.filterLabels == null || this.filterLabels.length != fs.length) {
            this.filterLabels = new String[fs.length];
            this.filterCounts = new String[fs.length];
            this.filterCountN = new int[fs.length];
            this.filterActions = new Runnable[fs.length];
            for (int i = 0; i < fs.length; i++) {
                final ModuleTags.Filter f = fs[i];
                this.filterActions[i] = new Runnable() {
                    @Override
                    public void run() {
                        AstralMenuScreen.this.selectFilter(f);
                    }
                };
            }
        }

        for (int i = 0; i < fs.length; i++) {
            this.filterLabels[i] = I18n.translate(fs[i].nameKey());
        }

        this.recount();
        AstralMenuScreen.Tab[] tabs = AstralMenuScreen.Tab.values();
        if (this.tabLabels == null) {
            this.tabLabels = new String[tabs.length];
            this.tabW = new int[tabs.length];
            this.tabX = new int[tabs.length];
            this.tabActions = new Runnable[tabs.length];
            for (int i = 0; i < tabs.length; i++) {
                final AstralMenuScreen.Tab t = tabs[i];
                this.tabActions[i] = new Runnable() {
                    @Override
                    public void run() {
                        AstralMenuScreen.this.switchTab(t);
                    }
                };
            }
        }

        this.brandSub = I18n.translate("astralclient.menu.brand").toUpperCase(Locale.ROOT);
        this.txtEditHud = I18n.translate("astralclient.menu.editHudLayout");
        this.txtSaveProfile = "+ " + I18n.translate("astralclient.menu.saveProfile");
        this.txtProfiles = I18n.translate("astralclient.menu.profiles").toUpperCase(Locale.ROOT);
        this.txtCategories = I18n.translate("astralclient.menu.tab4.mods").toUpperCase(Locale.ROOT);
        this.txtOn = I18n.translate("astralclient.menu.enabled");
        this.txtOff = I18n.translate("astralclient.menu.disabled");
        this.txtNew = I18n.translate("astralclient.menu.new").toUpperCase(Locale.ROOT);
        this.txtSearch = I18n.translate("astralclient.menu.search");
        this.txtNoResults = I18n.translate("astralclient.menu.noResults");
        this.txtVersion = "Astral Client v" + AstralClient.VERSION + "  \u00b7  1.8.9";
        this.txtPressKey = "> " + I18n.translate("astralclient.menu.pressKey") + " <";
        this.txtClearSearch = I18n.translate("astralclient.menu.clearSearch");
        com.astralclient.module.Category[] cats = com.astralclient.module.Category.values();
        this.categoryLabels = new String[cats.length];
        for (int i = 0; i < cats.length; i++) {
            this.categoryLabels[i] = I18n.translate(cats[i].nameKey());
        }

        this.cosCatLabels = new String[COS_CATS.length];
        this.cosCatTotal = 0;
        for (int i = 0; i < COS_CATS.length; i++) {
            this.cosCatLabels[i] = I18n.translate(COS_CATS[i]);
            this.cosCatW[i] = this.textRenderer.getStringWidth(this.cosCatLabels[i]) + 22;
            this.cosCatTotal += this.cosCatW[i] + 2;
        }
        this.statusEnabled = -1;
        int y = this.py + 7;
        this.closeX = this.px + this.pw - 23;
        int brandX = this.px + 30;
        // v1.1: the wordmark image replaces the ASTRAL + CLIENT text
        int bw = Math.round(HomeScreen.wordmarkWidth()) - 18;
        int brandEnd = brandX + bw;
        int total = 4;
        for (int i = 0; i < tabs.length; i++) {
            this.tabLabels[i] = I18n.translate(tabs[i].key).toUpperCase(Locale.ROOT);
            this.tabW[i] = this.spacedW(this.tabLabels[i], 1) + 26;
            total += this.tabW[i] + (i > 0 ? 2 : 0);
        }

        boolean wantSearch = this.tab == AstralMenuScreen.Tab.MODS;
        int right = this.closeX - 8;
        int sw = wantSearch ? Math.min(140, Math.max(0, this.pw / 4)) : 0;
        int tabsRight = right - (sw > 0 ? sw + 8 : 0);
        this.showBrandSub = true;
        int tx = Math.max(brandEnd + 14, this.px + (this.pw - total) / 2);
        if (tx + total > tabsRight) {
            this.showBrandSub = false;
            brandEnd = brandX + bw;
            tx = Math.max(brandEnd + 10, Math.min(tx, tabsRight - total));
        }

        if (tx + total > tabsRight && sw > 0) {
            sw = Math.max(0, right - 8 - (tx + total));
            tabsRight = right - (sw > 0 ? sw + 8 : 0);
        }

        this.tabsX = tx;
        this.tabsW = total;
        int x = tx + 2;
        for (int i = 0; i < tabs.length; i++) {
            this.tabX[i] = x;
            x += this.tabW[i] + 2;
        }

        this.searchVisible = sw >= 56;
        this.searchW = this.searchVisible ? sw : 0;
        this.searchX = right - this.searchW;
        this.headerY = y;
    }

    private void recount() {
        ModuleTags.Filter[] fs = ModuleTags.Filter.values();
        List<Module> all = Modules.ALL;
        for (int i = 0; i < fs.length; i++) {
            int n = 0;
            for (int j = 0; j < all.size(); j++) {
                Module m = all.get(j);
                if (m.listed() && ModuleTags.matches(m, fs[i])) {
                    n++;
                }
            }

            if (this.filterCounts[i] == null || this.filterCountN[i] != n) {
                this.filterCountN[i] = n;
                this.filterCounts[i] = Integer.toString(n);
            }
        }
    }

    private void selectFilter(ModuleTags.Filter f) {
        this.filter = f;
        lastFilter = f;
        this.resetScroll();
        if (this.editing != null) {
            this.backToList();
        } else {
            this.refilter();
        }
    }

    private AstralMenuScreen.Card card(Module m) {
        AstralMenuScreen.Card c = this.cards.get(m);
        if (c == null) {
            c = new AstralMenuScreen.Card(this, m);
            this.cards.put(m, c);
        }

        return c;
    }

    // ---------------------------------------------------------------- chrome

    private void renderPanel() {
        int x1 = this.px;
        int y1 = this.py;
        int x2 = this.px + this.pw;
        int y2 = this.py + this.ph;
        // v1.1 glass panel: soft shadow, translucent fill, faint top sheen, light hairline
        Theme.shadow(x1, y1, x2, y2, Theme.R_PANEL);
        Theme.rect(x1, y1, x2, y2, Theme.R_PANEL, PANEL_BG);
        com.astralclient.util.Vec.rrect(x1, y1, x2, y1 + 60.0F, Theme.R_PANEL, 0x0AFFFFFF, 0x00FFFFFF);
        Gfx.fill(x1 + 1, y1 + HEADER_H, x2 - 1, y1 + HEADER_H + 1, DIVIDER);
        Theme.stroke(x1, y1, x2, y2, Theme.R_PANEL, com.astralclient.util.Vec.GLASS_EDGE);
    }

    private void renderTopBar(int mx, int my) {
        int y = this.headerY;
        boolean chov = Ui.inside(mx, my, this.closeX, y, 16, 16);
        float ch = this.anim.approach(K_CLOSE, chov ? 1.0F : 0.0F, SPD);
        Theme.rect(this.closeX, y, this.closeX + 16, y + 16, Theme.R_SMALL, Ui.alpha(0xFFFFFF, 0.08F * ch));
        Theme.cross(this.closeX + 5, y + 5, 6, Ui.lerp(Theme.MUTED, Theme.TEXT, ch));
        this.hit(this.closeX, y, 16, 16, this.closeAction);
        // segmented control: inset track, the active segment slides (surface-3 + hairline), accent icon
        Theme.box(this.tabsX, y, this.tabsX + this.tabsW, y + 16, Theme.R_SMALL, Theme.INPUT, Theme.BORDER);
        AstralMenuScreen.Tab[] tabs = AstralMenuScreen.Tab.values();
        int sel = this.tab.ordinal();
        float ux = this.anim.approach(K_TABX, this.tabX[sel], SPD);
        float uw = this.anim.approach(K_TABW, this.tabW[sel], SPD);
        int ax = Math.round(ux);
        int aw = Math.round(uw);
        Theme.box(ax, y + 2, ax + aw, y + 14, 3, Theme.HOVER, Theme.BORDER_STRONG);

        for (int i = 0; i < tabs.length; i++) {
            boolean hov = Ui.inside(mx, my, this.tabX[i], y + 2, this.tabW[i], 12);
            float hv = this.anim.approach(tabs[i], hov ? 1.0F : 0.0F, SPD);
            this.tabHv[i] = hv;
            Icons.draw(tabs[i].icon, this.tabX[i] + 7, y + 4, 1, i == sel ? Theme.ACCENT : Ui.lerp(Theme.FAINT, Theme.MUTED, hv));
            this.hit(this.tabX[i], y + 2, this.tabW[i], 12, this.tabActions[i]);
        }

        if (this.searchVisible) {
            int sx = this.searchX;
            boolean focus = this.search.isFocused();
            float fh = this.anim.approach(this.search, focus ? 1.0F : (Ui.inside(mx, my, sx, y, this.searchW, 16) ? 0.4F : 0.0F), SPD);
            if (focus) {
                // soft focus ring outside the hairline
                Theme.stroke(sx - 1, y - 1, sx + this.searchW + 1, y + 17, Theme.R_SMALL + 1, Ui.alpha(0x7C8CFF, 0.16F * fh));
            }

            Theme.box(sx, y, sx + this.searchW, y + 16, Theme.R_SMALL, Theme.INPUT,
                focus ? Ui.lerp(Theme.BORDER_STRONG, Theme.ACCENT_LINE, fh) : Ui.lerp(Theme.BORDER, Theme.BORDER_STRONG, fh));
            Theme.searchIcon(sx + 6, y + 4, focus ? Theme.ACCENT : Ui.lerp(Theme.FAINT, Theme.MUTED, fh));
            if (!this.search.getText().isEmpty()) {
                int qx = sx + this.searchW - 15;
                boolean qh = Ui.inside(mx, my, qx, y, 15, 16);
                float qv = this.anim.approach(this.clearSearchAction, qh ? 1.0F : 0.0F, SPD);
                Theme.rect(qx + 1, y + 2, qx + 13, y + 14, Theme.R_SMALL, Ui.alpha(0xFFFFFF, 0.08F * qv));
                Theme.cross(qx + 4, y + 5, 5, Ui.lerp(Theme.FAINT, Theme.TEXT, qv));
                this.hit(qx, y, 15, 16, this.clearSearchAction);
            }
        }

        // text pass (one flush for all header quads above)
        HomeScreen.wordmark(this.px + 12, this.py + (HEADER_H - 12) / 2, this.uiScaleF);

        for (int i = 0; i < tabs.length; i++) {
            boolean s = i == sel;
            float hv = this.tabHv[i];
            this.spaced(this.tabLabels[i], this.tabX[i] + 19, y + 4, 1, s ? Theme.TEXT : Ui.lerp(Theme.MUTED, Theme.TEXT, hv), false);
        }

        if (this.searchVisible) {
            this.search.x = this.searchX + 18;
            this.search.y = y + 4;
            if (this.search.getText().isEmpty() && !this.search.isFocused()) {
                Gfx.text(this.textRenderer, this.txtSearch, this.searchX + 18, y + 4, Theme.FAINT, false);
            }

            Gfx.flush();
            this.search.render();
        }
    }

    private void renderSidebar(int mx, int my) {
        int x = this.px + 1;
        int w = this.sideW();
        int top = this.py + HEADER_H + 1;
        int bottom = this.bottomBarY();
        Gfx.fill(x, top, x + w - 1, bottom, SIDEBAR);
        Gfx.fill(x + w - 1, top, x + w, bottom, DIVIDER);
        ModuleTags.Filter[] fs = ModuleTags.Filter.values();
        int rx = x + 5;
        int rw = w - 11;
        int ry0 = top + 18;
        int rowH = 16;
        int selIdx = this.filter.ordinal();
        // active item: accent-soft background + 2px accent bar on the left (slides between rows)
        float sy = this.anim.approach(K_CATY, ry0 + selIdx * rowH, SPD);
        int syi = Math.round(sy);
        Theme.rect(rx, syi, rx + rw, syi + rowH - 2, Theme.R_SMALL, Theme.ACCENT_SOFT);
        Theme.rect(rx, syi + 3, rx + 2, syi + rowH - 5, 1, Theme.ACCENT);

        for (int i = 0; i < fs.length; i++) {
            int ry = ry0 + i * rowH;
            boolean hov = Ui.inside(mx, my, rx, ry, rw, rowH - 2);
            float hv = this.anim.approach(fs[i], hov ? 1.0F : 0.0F, SPD);
            this.catHv[i] = hv;
            if (i != selIdx && hv > 0.01F) {
                Theme.rect(rx, ry, rx + rw, ry + rowH - 2, Theme.R_SMALL, Ui.alpha(0xFFFFFF, 0.045F * hv));
            }

            int ic = i == selIdx ? Theme.ACCENT : (fs[i] == ModuleTags.Filter.NEW ? Ui.lerp(Theme.SUCCESS, Theme.TEXT, hv) : Ui.lerp(Theme.FAINT, Theme.MUTED, hv));
            Icons.draw(FILTER_ICONS[i], rx + 7, ry + 3, 1, ic);
            this.hit(rx, ry, rw, rowH - 2, this.filterActions[i]);
        }

        int profTop = ry0 + fs.length * rowH + 8;
        Gfx.fill(rx + 2, profTop - 4, rx + rw - 2, profTop - 3, DIVIDER);
        int saveY = bottom - 19;
        int prowH = 13;
        int pry = profTop + 13;
        int active = Profiles.active();
        int shown = 0;
        for (int i = 0; i < Profiles.LIST.size() && pry + prowH <= saveY - 2; i++) {
            this.ensureProfileActions(i);
            boolean sel = i == active;
            boolean hov = Ui.inside(mx, my, rx, pry, rw, prowH);
            if (sel || hov) {
                Theme.rect(rx, pry, rx + rw, pry + prowH, Theme.R_SMALL, sel ? 0x0FFFFFFF : 0x08FFFFFF);
            }

            if (sel) {
                Theme.dot(rx + 4, pry + 5, Theme.SUCCESS);
            }

            if (this.renaming == i) {
                Theme.box(rx + 2, pry, rx + rw, pry + prowH, Theme.R_SMALL, Theme.INPUT, Theme.ACCENT_LINE);
            } else {
                this.hit(rx, pry, rw, prowH, this.profSwitch.get(i));
                if (hov) {
                    int ix = rx + rw - 11;
                    if (Profiles.LIST.size() > 1) {
                        boolean dh = Ui.inside(mx, my, ix, pry, 10, prowH);
                        Theme.cross(ix + 2, pry + 3, 6, dh ? Theme.DANGER : Theme.MUTED);
                        this.hit(ix, pry, 10, prowH, this.profDelete.get(i));
                        ix -= 11;
                    }

                    boolean eh = Ui.inside(mx, my, ix, pry, 10, prowH);
                    this.pencil(ix + 1, pry + 2, eh ? Theme.ACCENT_HOVER : Theme.MUTED);
                    this.hit(ix, pry, 10, prowH, this.profRename.get(i));
                }
            }

            pry += prowH + 1;
            shown++;
        }

        boolean shov = Ui.inside(mx, my, rx, saveY, rw, 14);
        float shv = this.anim.approach(K_SAVE, shov ? 1.0F : 0.0F, SPD);
        Theme.box(rx, saveY, rx + rw, saveY + 14, Theme.R_SMALL, shov && this.mouseDown ? Theme.PRESSED : Ui.lerp(Theme.CARD, Theme.HOVER, shv),
            Ui.lerp(Theme.BORDER, Theme.BORDER_STRONG, shv));
        this.hit(rx, saveY, rw, 14, this.saveProfileAction);
        // text pass
        this.spaced(this.txtCategories, rx + 4, top + 7, 1, Theme.FAINT, false);
        for (int i = 0; i < fs.length; i++) {
            int ry = ry0 + i * rowH;
            float hv = this.catHv[i];
            boolean s = i == selIdx;
            int cw = this.textRenderer.getStringWidth(this.filterCounts[i]);
            Gfx.text(this.textRenderer, this.filterLabels[i], rx + 19, ry + 3, s ? Theme.TEXT : Ui.lerp(Theme.MUTED, Theme.TEXT, hv), false);
            Gfx.text(this.textRenderer, this.filterCounts[i], rx + rw - 5 - cw, ry + 3, s ? Theme.ACCENT_HOVER : Theme.FAINT, false);
        }

        this.spaced(this.txtProfiles, rx + 4, profTop + 1, 1, Theme.FAINT, false);
        pry = profTop + 13;
        for (int i = 0; i < shown; i++) {
            Profiles.Profile p = Profiles.LIST.get(i);
            boolean hov = Ui.inside(mx, my, rx, pry, rw, prowH);
            if (this.renaming == i) {
                Gfx.flush();
                this.renameField.x = rx + 6;
                this.renameField.y = pry + 3;
                this.renameField.render();
            } else {
                int iconsW = hov ? (Profiles.LIST.size() > 1 ? 22 : 11) : 0;
                String name = this.profileName(i, p.name, rw - 14 - iconsW);
                Gfx.text(this.textRenderer, name, rx + 10, pry + 3, i == active ? Theme.TEXT : Theme.MUTED, false);
            }

            pry += prowH + 1;
        }

        if (this.txtSaveCut == null || this.txtSaveCutW != rw) {
            this.txtSaveCutW = rw;
            this.txtSaveCut = this.trim(this.txtSaveProfile, rw - 8);
        }

        Gfx.centered(this.textRenderer, this.txtSaveCut, rx + rw / 2, saveY + 3, Ui.lerp(Theme.MUTED, Theme.TEXT, shv), false);
    }

    private String profileName(int i, String raw, int w) {
        while (this.profNameCache.size() <= i) {
            this.profNameCache.add(null);
            this.profNameSrc.add(null);
            this.profNameW.add(-1);
        }

        if (this.profNameSrc.get(i) != raw || this.profNameW.get(i) != w) {
            this.profNameSrc.set(i, raw);
            this.profNameW.set(i, w);
            this.profNameCache.set(i, this.trim(raw, w));
        }

        return this.profNameCache.get(i);
    }

    private void ensureProfileActions(int i) {
        while (this.profSwitch.size() <= i) {
            final int fi = this.profSwitch.size();
            this.profSwitch.add(new Runnable() {
                @Override
                public void run() {
                    Profiles.switchTo(fi);
                }
            });
            this.profDelete.add(new Runnable() {
                @Override
                public void run() {
                    Profiles.delete(fi);
                    AstralMenuScreen.this.renaming = -1;
                }
            });
            this.profRename.add(new Runnable() {
                @Override
                public void run() {
                    AstralMenuScreen.this.startRename(fi);
                }
            });
        }
    }

    private void renderBottomBar(int mx, int my) {
        int by = this.bottomBarY();
        Gfx.fill(this.px + 1, by, this.px + this.pw - 1, by + 1, DIVIDER);
        int bw = this.textRenderer.getStringWidth(this.txtEditHud) + 26;
        int bx = this.px + 7;
        int y = by + 4;
        boolean hov = Ui.inside(mx, my, bx, y, bw, 14);
        float hv = this.anim.approach(K_EDIT, hov ? 1.0F : 0.0F, SPD);
        Theme.rect(bx, y, bx + bw, y + 14, Theme.R_SMALL, hov && this.mouseDown ? Theme.ACCENT_PRESS : Ui.lerp(Theme.ACCENT, Theme.ACCENT_HOVER, hv));
        Gfx.fill(bx + Theme.R_SMALL, y, bx + bw - Theme.R_SMALL, y + 1, 0x24FFFFFF);
        Icons.draw("layers", bx + 7, y + 3, 1, Theme.ON_ACCENT);
        this.hit(bx, y, bw, 14, this.editHudAction);
        int total = 0;
        int on = 0;
        List<Module> all = Modules.ALL;
        for (int i = 0; i < all.size(); i++) {
            Module m = all.get(i);
            if (m.listed()) {
                total++;
                if (m.isEnabled()) {
                    on++;
                }
            }
        }

        if (on != this.statusEnabled || total != this.statusTotal) {
            this.statusEnabled = on;
            this.statusTotal = total;
            this.txtStatus = on + " / " + total;
        }

        int vw = this.textRenderer.getStringWidth(this.txtVersion);
        int stw = this.textRenderer.getStringWidth(this.txtStatus);
        int sx = this.px + (this.pw - stw) / 2 + 5;
        if (sx - 10 > bx + bw + 6 && sx + stw < this.px + this.pw - 10 - vw - 6) {
            Theme.dot(sx - 9, by + 9, Theme.SUCCESS);
            Gfx.text(this.textRenderer, this.txtStatus, sx, by + 7, Theme.MUTED, false);
        }

        Gfx.text(this.textRenderer, this.txtEditHud, bx + 19, y + 3, Theme.ON_ACCENT, false);
        Gfx.text(this.textRenderer, this.txtVersion, this.px + this.pw - 9 - vw, by + 7, Theme.FAINT, false);
    }

    private int cols(int gw) {
        return Math.max(1, Math.min(5, (gw + CARD_GAP) / (CARD_MIN_W + CARD_GAP)));
    }

    private void renderMods(int mx, int my) {
        int gx = this.px + this.sideW() + 9;
        int gright = this.px + this.pw - 8;
        int top = this.py + HEADER_H + 7;
        int bottom = this.bottomBarY() - 2;
        int fi = this.filter.ordinal();
        int gy = top + 15;
        int gw = gright - gx - 7;
        int gh = bottom - gy;
        int cols = this.cols(gw);
        int cardW = (gw - CARD_GAP * (cols - 1)) / cols;
        int rows = (this.visible.size() + cols - 1) / cols;
        this.contentHeight = rows * (CARD_H + CARD_GAP) - CARD_GAP + 6;
        this.viewH = gh;
        float appear = this.animations() ? Anim.easeOut((float)(System.currentTimeMillis() - this.switchedAt) / Theme.ENTER_MS) : 1.0F;
        float baseAlpha = Gfx.alpha;
        boolean inView = my >= gy && my < gy + gh;
        Module hovered = null;
        int n = this.visible.size();
        int scrollI = Math.round(this.scroll);
        int first = Math.max(0, (scrollI - 4) / (CARD_H + CARD_GAP) * cols);
        Gfx.scissor(gx - 3, gy, gx + gw + 3, gy + gh);
        this.clipY1 = gy;
        this.clipY2 = gy + gh;
        // pass 1: every card quad (one batched draw)
        int last = n;
        for (int i = first; i < n; i++) {
            Module m = this.visible.get(i);
            AstralMenuScreen.Card c = this.card(m);
            int col = i % cols;
            int row = i / cols;
            int x = gx + col * (cardW + CARD_GAP);
            int y0 = gy + 3 + row * (CARD_H + CARD_GAP) - scrollI;
            if (y0 > gy + gh) {
                last = i;
                break;
            }

            c.visible = y0 + CARD_H + 2 >= gy;
            if (!c.visible) {
                continue;
            }

            float st = Anim.easeOut(Anim.clamp01(appear * 1.5F - (row * 0.08F + col * 0.03F)));
            c.alpha = baseAlpha * st;
            boolean hov = inView && Ui.inside(mx, my, x, y0, cardW, CARD_H);
            boolean gearHov = inView && Ui.inside(mx, my, x + cardW - 49, y0 + CARD_H - 17, 15, 14);
            boolean favHov = inView && Ui.inside(mx, my, x + cardW - 15, y0 + 2, 13, 12);
            c.hov = this.anim.approach(c, hov ? 1.0F : 0.0F, SPD);
            c.on = this.anim.approach(m.enabled, m.isEnabled() ? 1.0F : 0.0F, SPD);
            c.g = this.anim.approach(c.kGear, gearHov ? 1.0F : 0.0F, SPD);
            c.fa = this.anim.approach(c.kFav, favHov ? 1.0F : 0.0F, SPD);
            int y = y0 + Math.round((1.0F - st) * 6.0F);
            c.pressed = hov && this.mouseDown && !gearHov && !favHov;
            c.x = x;
            c.y = y;
            c.w = cardW;
            if (hov && !gearHov && !favHov && my < y0 + CARD_H - 18) {
                hovered = m;
            }

            Gfx.alpha = c.alpha;
            this.cardQuads(c, x, y, cardW);
            Gfx.alpha = baseAlpha;
            this.hit(x, y0, cardW, CARD_H, c.toggle);
            this.hit(x, y0, cardW, CARD_H, 1, c.open);
            this.hit(x + cardW - 49, y0 + CARD_H - 17, 15, 14, c.open);
            this.hit(x + cardW - 31, y0 + CARD_H - 17, 26, 14, c.toggle);
            this.hit(x + cardW - 15, y0 + 2, 13, 12, c.fav);
        }

        // cards below the view keep old positions from another filter/scroll: never draw them
        for (int i = last; i < n; i++) {
            this.card(this.visible.get(i)).visible = false;
        }

        // pass 2: icons
        for (int i = first; i < last; i++) {
            AstralMenuScreen.Card c = this.card(this.visible.get(i));
            if (c.visible && c.y <= gy + gh) {
                Gfx.alpha = c.alpha * Math.min(1.0F, 0.55F + 0.45F * c.on + 0.15F * c.hov);
                Gfx.textureSmooth(ModuleIconTextures.of(c.m), c.x + 10, c.y + 10, 20, 20);
            }
        }

        // pass 3: text
        for (int i = first; i < last; i++) {
            AstralMenuScreen.Card c = this.card(this.visible.get(i));
            if (c.visible && c.y <= gy + gh) {
                Gfx.alpha = c.alpha;
                this.cardText(c, c.x, c.y, c.w);
            }
        }

        for (int i = 0; i < first && i < n; i++) {
            this.card(this.visible.get(i)).visible = false;
        }

        Gfx.alpha = baseAlpha;
        if (this.visible.isEmpty()) {
            this.emptyState(gx, gy, gw, gh, mx, my, appear);
        }

        this.clipY1 = Integer.MIN_VALUE;
        this.clipY2 = Integer.MAX_VALUE;
        Gfx.noScissor();
        if (hovered != this.tipModule) {
            this.tipModule = hovered;
            this.tipSince = System.currentTimeMillis();
        }

        this.gridScrollbar(gright - 3, gy, gh, mx, my);
        // title row: section title (or "Results for ...") + count chip
        String title = this.txtResults != null ? this.fit(this.txtResults, gw - 40) : this.filterLabels[fi];
        int tw = Gfx.text(this.textRenderer, title, gx + 1, top, Theme.TEXT, false);
        int cw = this.textRenderer.getStringWidth(this.txtVisibleCount) + 8;
        Theme.rect(tw + 5, top - 1, tw + 5 + cw, top + 9, 3, 0x0FFFFFFF);
        Gfx.text(this.textRenderer, this.txtVisibleCount, tw + 9, top, Theme.MUTED, false);
    }

    /** Empty grid (no search hit / no favorites yet): icon tile, title, hint and a way out. */
    private void emptyState(int gx, int gy, int gw, int gh, int mx, int my, float appear) {
        float base = Gfx.alpha;
        Gfx.alpha = base * appear;
        int ecx = gx + gw / 2;
        int ey = gy + Math.max(10, gh / 2 - 52) + Math.round((1.0F - appear) * 6.0F);
        boolean query = this.search != null && !this.search.getText().isEmpty();
        Theme.box(ecx - 16, ey, ecx + 16, ey + 32, Theme.R_CARD, Theme.TILE, Theme.BORDER);
        Gfx.push();
        if (!query && this.filter == ModuleTags.Filter.FAVORITES) {
            Gfx.translate(ecx - 7, ey + 8);
            Gfx.scale(2.0F);
            Theme.star(0, 0, Theme.MUTED);
        } else {
            Gfx.translate(ecx - 7, ey + 9);
            Gfx.scale(2.0F);
            Theme.searchIcon(0, 0, Theme.MUTED);
        }

        Gfx.pop();
        Gfx.centered(this.textRenderer, this.fit(this.txtEmptyTitle, gw - 20), ecx, ey + 42, Theme.TEXT, false);
        if (!this.txtEmptyHint.isEmpty()) {
            Gfx.centered(this.textRenderer, this.fit(this.txtEmptyHint, gw - 20), ecx, ey + 54, Theme.MUTED, false);
        }

        if (query) {
            int bw = Math.min(gw - 20, this.textRenderer.getStringWidth(this.txtClearSearch) + 24);
            this.button(ecx - bw / 2, ey + 70, bw, 16, this.txtClearSearch, false, mx, my, this.clearSearchAction);
        }

        Gfx.alpha = base;
    }

    private void cardQuads(AstralMenuScreen.Card c, int x, int y, int w) {
        float h = c.hov;
        float t = c.on;
        // card: surface-2 -> surface-3 on hover, one step darker while pressed; hairline border (accent tint when on)
        // v1.1: glass card (translucent light over the panel) with a faint top sheen
        Theme.rect(x, y, x + w, y + CARD_H, Theme.R_CARD, c.pressed ? 0x05FFFFFF : Ui.lerp(0x0BFFFFFF, 0x16FFFFFF, h));
        com.astralclient.util.Vec.rrect(x, y, x + w, y + CARD_H * 0.5F, Theme.R_CARD, 0x08FFFFFF, 0x00FFFFFF);
        Theme.stroke(x, y, x + w, y + CARD_H, Theme.R_CARD, Ui.lerp(Ui.lerp(Theme.BORDER, 0x407C8CFF, t), Ui.lerp(Theme.BORDER_STRONG, Theme.ACCENT_LINE, t), h));
        // icon tile (28x28 on the 6px card inset), accent-tinted with an accent hairline when on
        Theme.rect(x + 6, y + 6, x + 34, y + 34, Theme.R_SMALL, Ui.lerp(Theme.TILE, Theme.ACCENT_TILE, t));
        if (t > 0.01F) {
            Theme.stroke(x + 6, y + 6, x + 34, y + 34, Theme.R_SMALL, Ui.alpha(0x7C8CFF, 0.30F * t));
        }

        // favorite star: quiet until hovered, gold when set
        boolean fav = ModuleTags.isFavorite(c.m);
        int sc = fav ? Ui.lerp(Theme.WARNING, 0xFFFFD27A, c.fa) : Ui.lerp(Ui.alpha(0xFFFFFF, 0.08F + 0.12F * h), Theme.MUTED, c.fa);
        Theme.star(x + w - 12, y + 5, sc);
        int by = y + CARD_H - 17;
        if (ModuleTags.isNew(c.m)) {
            int nw = this.textRenderer.getStringWidth(this.txtNew) + 6;
            if (x + 6 + nw < x + w - 52) {
                Theme.rect(x + 6, by + 2, x + 6 + nw, by + 12, 3, Theme.ACCENT_SOFT);
            }
        }

        // settings gear (ghost button) + toggle, right aligned on the same baseline
        int gx = x + w - 49;
        Theme.rect(gx, by, gx + 15, by + 14, Theme.R_SMALL, Ui.alpha(0xFFFFFF, 0.08F * c.g));
        Theme.gear(gx + 4, by + 3, Ui.lerp(Ui.lerp(Theme.FAINT, Theme.MUTED, h), Theme.TEXT, c.g));
        this.switchQuads(x + w - 29, by + 1, t, h);
    }

    /** Toggle pill (Theme.toggle); t is the animated on-state (0..1). */
    private void switchQuads(int x, int y, float t, float hover) {
        Theme.toggle(x, y, t, hover);
    }

    private void cardText(AstralMenuScreen.Card c, int x, int y, int w) {
        c.layout(this, w);
        float t = c.on;
        float h = c.hov;
        Gfx.text(this.textRenderer, c.name, x + 40, y + 8, Ui.lerp(0xFFC9CCD5, Theme.TEXT, Math.max(t, h)), false);
        if (c.d1 != null) {
            Gfx.text(this.textRenderer, c.d1, x + 40, y + 19, 0xFF7E8392, false);
        }

        if (c.d2 != null) {
            Gfx.text(this.textRenderer, c.d2, x + 40, y + 28, 0xFF7E8392, false);
        }

        // meta row: NEW pill, then the category in faint text
        int by = y + CARD_H - 17;
        int mx = x + 6;
        int limit = x + w - 52;
        if (ModuleTags.isNew(c.m)) {
            int nw = this.textRenderer.getStringWidth(this.txtNew) + 6;
            if (mx + nw < limit) {
                Gfx.text(this.textRenderer, this.txtNew, mx + 3, by + 3, Theme.ACCENT_HOVER, false);
                mx += nw + 5;
            }
        } else {
            mx += 1;
        }

        int ci = c.m.category.ordinal();
        if (this.categoryLabels != null && ci < this.categoryLabels.length && limit - mx > 12) {
            Gfx.text(this.textRenderer, this.fit(this.categoryLabels[ci], limit - mx), mx, by + 3, Theme.FAINT, false);
        }
    }

    private void gridScrollbar(int x, int top, int h, int mx, int my) {
        if (this.contentHeight > h) {
            int barH = Math.max(18, h * h / this.contentHeight);
            float max = this.contentHeight - h;
            int barY = top + Math.round((h - barH) * (this.scroll / max));
            boolean hv = this.scrollDrag || Ui.inside(mx, my, x - 3, top, 9, h);
            float k = this.anim.approach(K_SBAR, hv ? 1.0F : 0.0F, SPD);
            Theme.rect(x, top, x + 3, top + h, 1, Ui.lerp(0x08FFFFFF, 0x12FFFFFF, k));
            Theme.rect(x, barY, x + 3, barY + barH, 1, this.scrollDrag ? Theme.ACCENT : Ui.lerp(0x33FFFFFF, 0x66FFFFFF, k));
            this.sbTop = top;
            this.sbH = h;
            this.sbBarH = barH;
            this.sbBarY = barY;
            this.hit(x - 3, top, 9, h, this.scrollGrabAction);
        }
    }

    private void grabScrollbar() {
        this.scrollDrag = true;
        this.scrollGrab = this.lastMouseY >= this.sbBarY && this.lastMouseY <= this.sbBarY + this.sbBarH ? this.lastMouseY - this.sbBarY : this.sbBarH / 2.0F;
        this.scrollTrackBuf[0] = this.sbTop;
        this.scrollTrackBuf[1] = this.sbH;
        this.scrollTrackBuf[2] = this.sbBarH;
        this.scrollTrack = this.scrollTrackBuf;
        this.dragScrollTo(this.lastMouseY);
    }

    private void dragScrollTo(int my) {
        if (this.scrollTrack != null) {
            float max = Math.max(1, this.contentHeight - this.viewH);
            float f = (my - this.scrollGrab - this.scrollTrack[0]) / Math.max(1, this.scrollTrack[1] - this.scrollTrack[2]);
            this.scroll = Math.max(0.0F, Math.min(1.0F, f)) * max;
            this.scrollTarget = this.scroll;
            this.scrollVel = 0.0F;
        }
    }

    private void renderTooltip(int mx, int my) {
        if (this.tab == AstralMenuScreen.Tab.MODS && this.editing == null && this.tipModule != null && System.currentTimeMillis() - this.tipSince >= 550L) {
            if (this.tipFor != this.tipModule) {
                // wrapped once per hovered module, not per frame
                this.tipFor = this.tipModule;
                this.tipLines.clear();
                this.tipLines.addAll(this.textRenderer.wrapLines(this.tipModule.description(), 150));
                this.tipW = 0;
                for (int i = 0; i < this.tipLines.size(); i++) {
                    this.tipW = Math.max(this.tipW, this.textRenderer.getStringWidth(this.tipLines.get(i)));
                }
            }

            int n = this.tipLines.size();
            if (n == 0) {
                return;
            }

            float a = Anim.easeOut((System.currentTimeMillis() - this.tipSince - 550L) / 140.0F);
            float base = Gfx.alpha;
            Gfx.alpha = base * a;
            int w = this.tipW;
            int th = n * 10 + 7;
            int tx = Math.min(mx + 10, this.px + this.pw - w - 14);
            int ty = Math.min(my + 12, this.py + this.ph - th - 4) + Math.round((1.0F - a) * 3.0F);
            Theme.shadow(tx, ty, tx + w + 12, ty + th, Theme.R_SMALL);
            Theme.box(tx, ty, tx + w + 12, ty + th, Theme.R_SMALL, 0xF7181A21, Theme.BORDER_STRONG);
            int yy = ty + 4;
            for (int i = 0; i < n; i++) {
                Gfx.text(this.textRenderer, this.tipLines.get(i), tx + 6, yy, 0xFFD4D6DD, false);
                yy += 10;
            }

            Gfx.alpha = base;
        }
    }

    private void renderModuleSettings(int mx, int my) {
        final Module m = this.editing;
        float slide = this.animations() ? Anim.easeOut((float)(System.currentTimeMillis() - this.switchedAt) / Theme.ENTER_MS) : 1.0F;
        float base = Gfx.alpha;
        Gfx.alpha = base * slide;
        int off = Math.round((1.0F - slide) * 12.0F);
        int hx = this.cx + off;
        int hy = this.py + 33;
        // header: back (ghost), icon tile, title + description, master toggle
        boolean bh = Ui.inside(mx, my, hx, hy, 18, 16);
        float bhv = this.anim.approach(this.backAction, bh ? 1.0F : 0.0F, SPD);
        Theme.box(hx, hy, hx + 18, hy + 16, Theme.R_SMALL, bh && this.mouseDown ? Theme.PRESSED : Ui.lerp(Theme.CARD, Theme.HOVER, bhv),
            Ui.lerp(Theme.BORDER, Theme.BORDER_STRONG, bhv));
        Theme.chevronLeft(hx + 7, hy + 4, Ui.lerp(Theme.MUTED, Theme.TEXT, bhv));
        this.hit(hx, hy, 18, 16, this.backAction);
        float on = this.anim.approach(m.enabled, m.isEnabled() ? 1.0F : 0.0F, SPD);
        Theme.rect(hx + 24, hy - 1, hx + 42, hy + 17, Theme.R_SMALL, Ui.lerp(Theme.TILE, Theme.ACCENT_TILE, on));
        if (on > 0.01F) {
            Theme.stroke(hx + 24, hy - 1, hx + 42, hy + 17, Theme.R_SMALL, Ui.alpha(0x7C8CFF, 0.30F * on));
        }

        Icons.draw(m.icon(), hx + 25, hy, 2, Ui.lerp(Theme.MUTED, Theme.ACCENT_HOVER, on));
        Gfx.text(this.textRenderer, m.name(), hx + 48, hy + 1, Theme.TEXT, false);
        Gfx.text(this.textRenderer, this.fit(m.description(), this.cw - 110), hx + 48, hy + 11, Theme.MUTED, false);
        boolean th = Ui.inside(mx, my, this.cx + this.cw - 30, hy, 30, 17);
        float thv = this.anim.approach(this.toggleEditingAction, th ? 1.0F : 0.0F, SPD);
        Theme.toggle(this.cx + this.cw - 26, hy + 3, on, thv);
        this.hit(this.cx + this.cw - 30, hy, 30, 17, this.toggleEditingAction);
        this.viewH = this.ch;
        int top = this.cy;
        int bottom = this.cy + this.ch;
        Gfx.fill(this.cx, top - 3, this.cx + this.cw, top - 2, DIVIDER);
        Gfx.scissor(this.cx - 2, top, this.cx + this.cw + 2, bottom);
        this.clipY1 = top;
        this.clipY2 = bottom;
        int x = this.cx + off;
        int w = this.cw;
        int y0 = top - Math.round(this.scroll);
        int y = y0 + 4;
        if (this.groups.length == 0) {
            Theme.group(x, y, x + w, y + ROW_H + 6);
            Gfx.text(this.textRenderer, this.fit(this.tr("astralclient.menu.noSettings"), w - 20), x + 10, y + 10, Theme.MUTED, false);
            y += ROW_H + 16;
        }

        for (int g = 0; g < this.groups.length; g++) {
            Setting[] rows = this.groups[g];
            y = this.groupHeader(x, y, this.groupKeys[g]);
            Theme.group(x, y, x + w, y + rows.length * ROW_H);
            for (int i = 0; i < rows.length; i++) {
                this.renderRow(rows[i], x, y, w, mx, my, top, bottom, i == 0);
                y += ROW_H;
            }

            y += 10;
        }

        String reset = this.tr("astralclient.menu.reset");
        int rbw = Math.max(80, this.textRenderer.getStringWidth(reset) + 24);
        this.button(x, y, rbw, 16, reset, false, mx, my, this.resetEditingAction);
        if (m instanceof HudModule) {
            String eh = this.tr("astralclient.menu.editHud");
            this.button(x + rbw + 6, y, Math.max(80, this.textRenderer.getStringWidth(eh) + 24), 16, eh, false, mx, my, this.editHudAction);
        }

        y += 28;
        if (m == Modules.WAYPOINTS) {
            y = this.renderWaypoints(x, y, w, mx, my);
        }

        this.contentHeight = y - y0 + 4;
        this.clipY1 = Integer.MIN_VALUE;
        this.clipY2 = Integer.MAX_VALUE;
        Gfx.noScissor();
        this.scrollbar(top, bottom);
        Gfx.alpha = base;
    }

    /** Group label (uppercase micro-label) above a settings card; returns the card's top. */
    private int groupHeader(int x, int y, String key) {
        Theme.microLabel(this.textRenderer, this.upper(key), x + 2, y + 2, Theme.FAINT);
        return y + 13;
    }

    private final Map<Setting, Object> hoverKeys = new IdentityHashMap<>();

    /** Animation key for a row's hover (the setting itself keys its value animation). */
    private Object hoverKey(Setting s) {
        Object k = this.hoverKeys.get(s);
        if (k == null) {
            k = new Object();
            this.hoverKeys.put(s, k);
        }

        return k;
    }

    /** One setting row inside a group card (ROW_H tall): label left, control right, hairline between rows. */
    private void renderRow(Setting s, int x, int y, int w, int mx, int my, int top, int bottom, boolean first) {
        boolean show = y + ROW_H > top && y < bottom;
        boolean hov = Ui.inside(mx, my, x, y, w, ROW_H) && my >= top && my < bottom;
        float h = this.anim.approach(this.hoverKey(s), hov ? 1.0F : 0.0F, SPD);
        if (h > 0.01F) {
            Theme.rect(x + 1, y + 1, x + w - 1, y + ROW_H - 1, Theme.R_SMALL, Ui.alpha(0xFFFFFF, 0.03F * h));
        }

        if (!first) {
            Gfx.fill(x + 10, y, x + w - 10, y + 1, DIVIDER);
        }

        Gfx.text(this.textRenderer, this.fit(this.settingName(s), w / 2 - 12), x + 10, y + 7, Ui.lerp(0xFFD4D6DD, Theme.TEXT, h), false);
        this.control(s, x + 4, y + 2, w - 8, mx, my, show, top, bottom, h);
    }

    private Runnable[] acts(Object key, int n) {
        Runnable[] a = this.rowActsN.get(key);
        if (a == null || a.length != n) {
            a = new Runnable[n];
            this.rowActsN.put(key, a);
        }

        return a;
    }

    /** Slider grab action; x / w are refreshed every frame, so the cached instance always matches the drawn track. */
    private final class DragAct implements Runnable {
        final NumberSetting n;
        int x;
        int w;

        DragAct(NumberSetting n) {
            this.n = n;
        }

        @Override
        public void run() {
            AstralMenuScreen.this.dragging = this.n;
            AstralMenuScreen.this.dragX = this.x;
            AstralMenuScreen.this.dragW = this.w;
            AstralMenuScreen.this.drag(AstralMenuScreen.this.lastMouseX);
        }
    }

    private void control(Setting s, int rx, int y, int rw, int mx, int my, boolean show, int top, int bottom) {
        this.control(s, rx, y, rw, mx, my, show, top, bottom, Ui.inside(mx, my, rx, y, rw, 18) ? 1.0F : 0.0F);
    }

    /** Control of a 20px row band starting at y (centre y + 9), right aligned to rx + rw - 6; rh = eased row hover. */
    private void control(Setting s, int rx, int y, int rw, int mx, int my, boolean show, int top, int bottom, float rh) {
        if (s instanceof BoolSetting) {
            final BoolSetting b = (BoolSetting)s;
            float t = this.anim.approach(b, b.get() ? 1.0F : 0.0F, SPD);
            Theme.toggle(rx + rw - 28, y + 3, t, rh);
            Runnable a = this.rowActs.get(b);
            if (a == null) {
                a = new Runnable() {
                    @Override
                    public void run() {
                        b.toggle();
                    }
                };
                this.rowActs.put(b, a);
            }
            this.hit(rx, y - 2, rw, 22, a);
        } else if (s instanceof NumberSetting) {
            final NumberSetting n = (NumberSetting)s;
            final int tw = Math.min(104, rw / 3);
            final int x = rx + rw - tw - 46;
            int ty = y + 8;
            float f = this.dragging == n ? this.anim.approach(n, (float)n.fraction(), 60.0F) : this.anim.approach(n, (float)n.fraction(), SPD);
            Theme.rect(x, ty, x + tw, ty + 3, 1, Theme.TRACK);
            int fx = x + Math.round(f * tw);
            Theme.rect(x, ty, fx, ty + 3, 1, Theme.ACCENT);
            boolean hk = this.dragging == n || Ui.inside(mx, my, x - 3, y + 1, tw + 6, 16);
            Runnable a = this.rowActs.get(n);
            if (!(a instanceof DragAct)) {
                a = new DragAct(n);
                this.rowActs.put(n, a);
            }
            // knob grows smoothly on hover / drag (keyed by the cached grab action)
            float kh = this.anim.approach(a, hk ? 1.0F : 0.0F, SPD);
            int k = 3 + Math.round(kh);
            Theme.rect(fx - k, ty + 1 - k, fx + k + 1, ty + 2 + k, 4, Theme.TEXT);
            if (kh > 0.05F) {
                Theme.stroke(fx - k - 1, ty - k, fx + k + 2, ty + 3 + k, 4, Ui.alpha(0x7C8CFF, 0.40F * kh));
            }
            // value in a fixed right column, so every slider in a group lines up
            String v = this.numText(n);
            Gfx.text(this.textRenderer, v, rx + rw - 6 - this.textRenderer.getStringWidth(v), y + 5, Ui.lerp(Theme.MUTED, Theme.ACCENT_HOVER, kh), false);
            ((DragAct)a).x = x;
            ((DragAct)a).w = tw;
            this.hit(x - 3, y + 1, tw + 6, 16, a);
        } else if (s instanceof ColorSetting) {
            final ColorSetting c = (ColorSetting)s;
            int count = ColorSetting.PRESETS.length;
            int sx = rx + rw - 6 - count * 12 + 2;
            Runnable[] picks = this.acts(c, count);
            int cur = c.get() | 0xFF000000;

            for (int i = 0; i < count; i++) {
                final int col = ColorSetting.PRESETS[i];
                int bx = sx + i * 12;
                boolean sh = Ui.inside(mx, my, bx - 1, y + 3, 12, 12);
                if (cur == col) {
                    Theme.stroke(bx - 2, y + 2, bx + 12, y + 16, 3, 0xD9FFFFFF);
                } else if (sh) {
                    Theme.stroke(bx - 2, y + 2, bx + 12, y + 16, 3, Theme.BORDER_STRONG);
                }

                Theme.rect(bx, y + 4, bx + 10, y + 14, 2, col);
                Theme.stroke(bx, y + 4, bx + 10, y + 14, 2, Theme.BORDER);
                if (picks[i] == null) {
                    picks[i] = new Runnable() {
                        @Override
                        public void run() {
                            c.set(col);
                        }
                    };
                }
                this.hit(bx - 1, y + 3, 12, 12, picks[i]);
            }
        } else if (s instanceof ModeSetting) {
            final ModeSetting md = (ModeSetting)s;
            int bw = 106;
            int bx = rx + rw - bw - 6;
            Runnable[] a = this.acts(md, 2);
            if (a[0] == null) {
                a[0] = new Runnable() {
                    @Override
                    public void run() {
                        md.cycle(1);
                    }
                };
                a[1] = new Runnable() {
                    @Override
                    public void run() {
                        md.cycle(-1);
                    }
                };
            }
            boolean hov = Ui.inside(mx, my, bx, y + 1, bw, 16);
            float hv = this.anim.approach(a[0], hov ? 1.0F : 0.0F, SPD);
            Theme.box(bx, y + 1, bx + bw, y + 17, Theme.R_SMALL, hov && this.mouseDown ? Theme.PRESSED : Ui.lerp(Theme.INPUT, Theme.HOVER, hv),
                Ui.lerp(Theme.BORDER, Theme.BORDER_STRONG, hv));
            int cc = Ui.lerp(Theme.FAINT, Theme.TEXT, hv);
            Theme.chevronLeft(bx + 6, y + 6, cc);
            Theme.chevronRight(bx + bw - 10, y + 6, cc);
            Gfx.centered(this.textRenderer, this.modeText(md, bw - 28), bx + bw / 2, y + 5, Theme.TEXT, false);
            this.hit(bx, y + 1, bw, 16, a[0]);
            this.hit(bx, y + 1, bw, 16, 1, a[1]);
        } else if (s instanceof KeySetting) {
            final KeySetting k = (KeySetting)s;
            int bw = 90;
            int bx = rx + rw - bw - 6;
            String label = this.listening == k ? this.txtPressKey : k.displayName();
            Runnable a = this.rowActs.get(k);
            if (a == null) {
                a = new Runnable() {
                    @Override
                    public void run() {
                        AstralMenuScreen.this.listening = k;
                    }
                };
                this.rowActs.put(k, a);
            }
            this.button(bx, y + 1, bw, 16, this.fit(label, bw - 8), this.listening == k, mx, my, a);
        } else if (s instanceof StringSetting) {
            TextFieldWidget f = this.fields.get(s);
            if (f != null) {
                int fx = rx + rw - 136;
                int fy = y + 1;
                f.x = fx + 4;
                f.y = fy + 4;
                f.setVisible(show && fy >= top && fy + 16 <= bottom);
                if (f.isVisible()) {
                    if (f.isFocused()) {
                        Theme.stroke(fx - 1, fy - 1, fx + 131, fy + 17, Theme.R_SMALL + 1, 0x297C8CFF);
                    }
                    Theme.box(fx, fy, fx + 130, fy + 16, Theme.R_SMALL, Theme.INPUT, f.isFocused() ? Theme.ACCENT_LINE : Ui.lerp(Theme.BORDER, Theme.BORDER_STRONG, rh));
                    Gfx.flush();
                    f.render();
                }
            }
        }
    }

    private int renderWaypoints(int x, int y, int w, int mx, int my) {
        Theme.microLabel(this.textRenderer, this.upper("astralclient.waypoints.title"), x + 2, y + 6, Theme.FAINT);
        String add = this.tr("astralclient.waypoints.add");
        int abw = Math.min(160, Math.max(110, this.textRenderer.getStringWidth(add) + 24));
        this.button(x + w - abw, y, abw, 16, add, true, mx, my, this.addWaypointAction);
        y += 21;
        List<Waypoint> list = WaypointsModule.WAYPOINTS;
        if (list.isEmpty()) {
            Theme.group(x, y, x + w, y + ROW_H);
            Gfx.text(this.textRenderer, this.fit(this.tr("astralclient.waypoints.empty"), w - 20), x + 10, y + 7, Theme.MUTED, false);
            return y + ROW_H + 6;
        }

        String key = this.client != null ? WaypointsModule.worldKey(this.client) : "";
        Theme.group(x, y, x + w, y + list.size() * ROW_H);
        for (int i = 0; i < list.size(); i++) {
            final Waypoint wp = list.get(i);
            AstralMenuScreen.WpRow r = this.wpRow(wp);
            if (i > 0) {
                Gfx.fill(x + 10, y, x + w - 10, y + 1, DIVIDER);
            }

            boolean ch = Ui.inside(mx, my, x + 8, y + 4, 14, 14);
            if (ch) {
                Theme.stroke(x + 8, y + 4, x + 22, y + 18, 3, Theme.BORDER_STRONG);
            }

            Theme.rect(x + 10, y + 6, x + 20, y + 16, 2, wp.color | 0xFF000000);
            Theme.stroke(x + 10, y + 6, x + 20, y + 16, 2, Theme.BORDER);
            this.hit(x + 8, y + 4, 14, 14, r.color);
            int lw = w - 96;
            if (r.line == null || r.name != wp.name || r.dim != wp.dimension || r.x != wp.x || r.y != wp.y || r.z != wp.z || r.w != lw) {
                // rebuilt only when the waypoint changes
                r.name = wp.name;
                r.dim = wp.dimension;
                r.x = wp.x;
                r.y = wp.y;
                r.z = wp.z;
                r.w = lw;
                String dim = wp.dimension.contains("nether") ? "Nether" : (wp.dimension.contains("end") ? "End" : "Overworld");
                r.line = this.trim(wp.name + "  " + wp.x + ", " + wp.y + ", " + wp.z + "  " + dim, lw);
            }

            Gfx.text(this.textRenderer, r.line, x + 28, y + 7, key.equals(wp.world) ? Theme.TEXT : Theme.MUTED, false);
            boolean vh = Ui.inside(mx, my, x + w - 56, y + 3, 28, 16);
            Theme.toggle(x + w - 52, y + 5, this.anim.approach(wp, wp.visible ? 1.0F : 0.0F, SPD), this.anim.approach(r.visible, vh ? 1.0F : 0.0F, SPD));
            this.hit(x + w - 56, y + 3, 28, 16, r.visible);
            boolean dh = Ui.inside(mx, my, x + w - 24, y + 2, 20, 18);
            float dv = this.anim.approach(r.delete, dh ? 1.0F : 0.0F, SPD);
            Theme.rect(x + w - 23, y + 4, x + w - 7, y + 18, Theme.R_SMALL, Ui.alpha(0xF06272, 0.12F * dv));
            Theme.cross(x + w - 18, y + 8, 6, Ui.lerp(Theme.MUTED, Theme.DANGER, dv));
            this.hit(x + w - 24, y + 2, 20, 18, r.delete);
            y += ROW_H;
        }

        return y + 6;
    }

    private AstralMenuScreen.WpRow wpRow(final Waypoint wp) {
        AstralMenuScreen.WpRow r = this.wpRows.get(wp);
        if (r == null) {
            r = new AstralMenuScreen.WpRow();
            r.color = new Runnable() {
                @Override
                public void run() {
                    wp.color = AstralMenuScreen.nextColor(wp.color);
                }
            };
            r.visible = new Runnable() {
                @Override
                public void run() {
                    wp.visible = !wp.visible;
                }
            };
            r.delete = new Runnable() {
                @Override
                public void run() {
                    WaypointsModule.WAYPOINTS.remove(wp);
                    AstralMenuScreen.this.wpRows.remove(wp);
                    AstralConfig.save();
                }
            };
            this.wpRows.put(wp, r);
        }

        return r;
    }

    // ------------------------------------------------------------------ Cosmetics tab (Astral Collection)
    private static final String[] COS_CATS = new String[]{
        "astralclient.cosmetics.cat.capes", "astralclient.cosmetics.cat.head", "astralclient.cosmetics.cat.body",
        "astralclient.cosmetics.cat.pet", "astralclient.cosmetics.cat.aura", "astralclient.cosmetics.cat.emotes"
    };
    private static final String[] COS_CAT_ICONS = new String[]{"cape", "cap", "pack", "pet", "sparkle", "smile"};
    private static final String[] COS_CAT_KEYS = new String[]{"cos0", "cos1", "cos2", "cos3", "cos4", "cos5"};
    private static final int KIND_HAT = 1;
    private static final int KIND_BODY = 2;
    private static final int KIND_AURA = 3;
    private static final String[] CAPE_HOV = keys("capeH:", Cosmetics.CAPES);
    private static final String[] CAPE_SEL = keys("capeS:", Cosmetics.CAPES);
    private static final String[] CAPE_NAME = keys("astralclient.cape.", Cosmetics.CAPES);
    private static final String[] HAT_HOV = keys("hatH:", com.astralclient.cosmetics.CosmeticIds.HATS);
    private static final String[] HAT_SEL = keys("hatS:", com.astralclient.cosmetics.CosmeticIds.HATS);
    private static final String[] HAT_NAME = keys("astralclient.hat.", com.astralclient.cosmetics.CosmeticIds.HATS);
    private static final String[] BODY_HOV = keys("bodyH:", com.astralclient.cosmetics.CosmeticIds.BODIES);
    private static final String[] BODY_SEL = keys("bodyS:", com.astralclient.cosmetics.CosmeticIds.BODIES);
    private static final String[] BODY_NAME = keys("astralclient.body.", com.astralclient.cosmetics.CosmeticIds.BODIES);
    private static final String[] AURA_HOV = keys("auraH:", com.astralclient.cosmetics.CosmeticIds.AURAS);
    private static final String[] AURA_SEL = keys("auraS:", com.astralclient.cosmetics.CosmeticIds.AURAS);
    private static final String[] AURA_NAME = keys("astralclient.aura.", com.astralclient.cosmetics.CosmeticIds.AURAS);
    /** First Astral Collection cape (index into Cosmetics.CAPES): those get the NEW pill. */
    private static final int FIRST_NEW_CAPE = 8;
    private static final Emotes.Emote[] ALL_EMOTES = Emotes.Emote.values();
    private final Runnable[] capePick = new Runnable[Cosmetics.CAPES.length];
    private final Runnable[] hatPick = new Runnable[com.astralclient.cosmetics.CosmeticIds.HATS.length];
    private final Runnable[] bodyPick = new Runnable[com.astralclient.cosmetics.CosmeticIds.BODIES.length];
    private final Runnable[] auraPick = new Runnable[com.astralclient.cosmetics.CosmeticIds.AURAS.length];
    private final Runnable[] cosCatPick = new Runnable[COS_CATS.length];
    private final int[] cosCatW = new int[COS_CATS.length];
    private final float[] cosCatHv = new float[COS_CATS.length];
    private final Runnable[] emotePlay = new Runnable[ALL_EMOTES.length];

    private static String[] keys(String prefix, String[] ids) {
        String[] out = new String[ids.length];
        for (int i = 0; i < ids.length; i++) {
            out[i] = (prefix + ids[i]).intern();
        }
        return out;
    }

    private static Runnable picker(final ModeSetting s, final String id) {
        return new Runnable() {
            @Override
            public void run() {
                s.load(new JsonPrimitive(id));
                AstralConfig.save();
            }
        };
    }

    private void renderCosmetics(int mx, int my) {
        float appear = this.animations() ? Anim.easeOut((float)(System.currentTimeMillis() - this.switchedAt) / Theme.ENTER_MS) : 1.0F;
        int top = this.py + 33;
        boolean preview = this.pw >= 360;
        int lw = preview ? Math.min(130, this.cw / 3) : 0;
        int rx = this.cx + (preview ? lw + 8 : 0);
        int rw = this.cw - (preview ? lw + 8 : 0);
        if (this.cosTab < 0 || this.cosTab >= COS_CATS.length) {
            this.cosTab = 0;
        }
        if (preview) {
            int lx = this.cx;
            int lh = this.py + this.ph - 8 - top;
            Theme.rect(lx, top, lx + lw, top + lh, Theme.R_CARD, 0xFF14161C);
            Gfx.vGradient(lx + 1, top + lh / 2, lx + lw - 1, top + lh - 6, 0x007C8CFF, 0x1A7C8CFF);
            Gfx.fill(lx + 1, top + lh - 6, lx + lw - 1, top + lh - 5, 0x1A7C8CFF);
            Theme.stroke(lx, top, lx + lw, top + lh, Theme.R_CARD, Theme.BORDER);
            String pvLabel = this.upper("astralclient.cosmetics.preview");
            Theme.microLabel(this.textRenderer, pvLabel, lx + (lw - this.spacedW(pvLabel, 1)) / 2, top + 6, Theme.FAINT);
            if (!this.draggingPreview && this.animations()) {
                this.previewYaw = this.previewYaw + this.anim.dt * 28.0F;
            }

            if (this.client != null && this.client.player != null) {
                int size = Math.min(48, (lh - 30) / 2 - 4);
                int auraIdx = Cosmetics.aura.index();
                if (auraIdx > 0) {
                    this.previewAura(auraIdx, lx + lw / 2, top + lh - 14, size, false);
                }
                this.drawPlayer(lx + lw / 2, top + lh - 14, size, this.previewYaw);
                if (auraIdx > 0) {
                    this.previewAura(auraIdx, lx + lw / 2, top + lh - 14, size, true);
                }
                this.hit(lx, top, lw, lh, this.previewDragAction);
            } else {
                Identifier tex = Cosmetics.capeTexture(Cosmetics.cape.get());
                if (tex != null) {
                    Gfx.textureUV(tex, lx + lw / 2.0F - 20.0F, top + 24, 40.0F, 64.0F, 0.015625F, 0.03125F, 0.171875F, 0.53125F);
                }

                Gfx.centered(
                    this.textRenderer, this.fit(this.tr("astralclient.cosmetics.noWorld"), lw - 8), lx + lw / 2, top + lh - 22, Theme.MUTED, false
                );
            }

            Gfx.centered(this.textRenderer, this.fit(this.tr("astralclient.cosmetics.local"), lw - 6), lx + lw / 2, top + lh - 11, Theme.FAINT, false);
        }

        // category bar (segmented control): icon + name; compact (no icon, tighter) when the row would not fit
        // widths measured in init (cosCatW = label + icon); the compact variant drops the 12px icon slot
        int total = this.cosCatTotal;
        boolean compact = total + 2 > rw;
        int shrink = compact ? 12 : 0;
        if (compact) {
            total -= 12 * COS_CATS.length;
        }
        int x = rx + 2;
        int selX = x;
        int selW = 0;
        Theme.box(rx, top, Math.min(rx + rw, rx + total + 2), top + 16, Theme.R_SMALL, Theme.INPUT, Theme.BORDER);

        for (int i = 0; i < COS_CATS.length; i++) {
            final int fi = i;
            int w = this.cosCatW[i] - shrink;
            boolean sel = this.cosTab == i;
            boolean hov = Ui.inside(mx, my, x, top, w, 16);
            float h = this.anim.approach(COS_CAT_KEYS[i], sel ? 1.0F : (hov ? 1.0F : 0.0F), SPD);
            this.cosCatHv[i] = sel ? 1.0F : h;
            if (sel) {
                selX = x;
                selW = w;
            }

            if (this.cosCatPick[i] == null) {
                this.cosCatPick[i] = new Runnable() {
                    @Override
                    public void run() {
                        AstralMenuScreen.this.cosTab = fi;
                        AstralMenuScreen.lastCosTab = fi;
                        AstralMenuScreen.this.resetScroll();
                    }
                };
            }
            this.hit(x, top, w, 16, this.cosCatPick[i]);
            x += w + 2;
        }

        float ix = this.anim.approach("cosX", selX, SPD);
        float iw = this.anim.approach("cosW", selW, SPD);
        Theme.box(Math.round(ix), top + 2, Math.round(ix + iw), top + 14, 3, Theme.HOVER, Theme.BORDER_STRONG);
        x = rx + 2;

        for (int i = 0; i < COS_CATS.length; i++) {
            String l = this.cosCatLabels[i];
            boolean sel = this.cosTab == i;
            int c = sel ? Theme.TEXT : Ui.lerp(Theme.MUTED, Theme.TEXT, this.cosCatHv[i]);
            if (compact) {
                Gfx.text(this.textRenderer, l, x + 5, top + 4, c, false);
            } else {
                Icons.draw(COS_CAT_ICONS[i], x + 5, top + 4, 1, sel ? Theme.ACCENT : Ui.lerp(Theme.FAINT, Theme.MUTED, this.cosCatHv[i]));
                Gfx.text(this.textRenderer, l, x + 17, top + 4, c, false);
            }
            x += this.cosCatW[i] - shrink + 2;
        }

        int vy = this.cy;
        int vh = this.py + this.ph - 8 - this.cy;
        this.viewH = vh;
        Gfx.scissor(rx - 2, vy, rx + rw + 2, vy + vh);
        this.clipY1 = vy;
        this.clipY2 = vy + vh;
        float base = Gfx.alpha;
        Gfx.alpha = base * appear;
        int sy = vy - Math.round(this.scroll) + Math.round((1.0F - appear) * 6.0F);
        switch (this.cosTab) {
            case 0:
                this.renderCapes(rx, sy, rw, mx, my, vy, vy + vh);
                break;
            case 1:
                this.renderHeadTab(rx, sy, rw, mx, my, vy, vy + vh);
                break;
            case 2:
                this.renderBodyTab(rx, sy, rw, mx, my, vy, vy + vh);
                break;
            case 3:
                this.renderPetTab(rx, sy, rw, mx, my, vy, vy + vh);
                break;
            case 4:
                this.renderAuraTab(rx, sy, rw, mx, my, vy, vy + vh);
                break;
            default:
                this.renderEmotes(rx, sy, rw, mx, my, vy, vy + vh);
        }

        Gfx.alpha = base;
        this.clipY1 = Integer.MIN_VALUE;
        this.clipY2 = Integer.MAX_VALUE;
        Gfx.noScissor();
        this.scrollbar(vy, vy + vh);
    }

    private void renderCapes(int x0, int y0, int w, int mx, int my, int top, int bottom) {
        int cardW = 50;
        int cardH = 74;
        int gap = 6;
        int cols = Math.max(1, (w + gap) / (cardW + gap));
        cardW = (w - gap * (cols - 1)) / cols;
        String[] capes = Cosmetics.CAPES;
        this.contentHeight = (capes.length + cols - 1) / cols * (cardH + gap);

        for (int i = 0; i < capes.length; i++) {
            final String id = capes[i];
            int x = x0 + i % cols * (cardW + gap);
            int y = y0 + i / cols * (cardH + gap);
            if (y + cardH >= top && y <= bottom) {
                boolean sel = Cosmetics.cape.get().equals(id);
                boolean hov = Ui.inside(mx, my, x, y, cardW, cardH) && my >= top && my < bottom;
                float h = this.anim.approach(CAPE_HOV[i], hov ? 1.0F : 0.0F, SPD);
                float s = this.anim.approach(CAPE_SEL[i], sel ? 1.0F : 0.0F, SPD);
                int yy = y;
                this.itemCard(x, yy, cardW, cardH, h, s);
                Identifier tex = Cosmetics.capeTexture(id);
                int iw = 30;
                int ih = 48;
                int ix = x + (cardW - iw) / 2;
                int iy = yy + 6;
                if (tex != null) {
                    Gfx.fill(ix - 1, iy - 1, ix + iw + 1, iy + ih + 1, 0x60000000);
                    Gfx.textureUV(tex, ix, iy, iw, ih, 0.015625F, 0.03125F, 0.171875F, 0.53125F);
                } else {
                    Theme.stroke(ix, iy, ix + iw, iy + ih, 2, Theme.FAINT);

                    for (int k = 0; k < 24; k++) {
                        Gfx.fill(ix + 3 + k, iy + 12 + k, ix + 5 + k, iy + 14 + k, Theme.FAINT);
                    }
                }

                if (i >= FIRST_NEW_CAPE) {
                    this.pill(x + 3, yy + 3, Cosmetics.isAnimatedCape(id) ? "astralclient.cosmetics.animated" : "astralclient.cosmetics.new");
                }

                String name = this.tr(CAPE_NAME[i]);
                Gfx.centered(this.textRenderer, this.fit(name, cardW - 4), x + cardW / 2, yy + cardH - 13, sel ? Theme.ACCENT_HOVER : Ui.lerp(0xFFC9CCD5, Theme.TEXT, h), false);
                if (sel) {
                    this.selBadge(x + cardW - 11, yy + 3);
                }

                if (this.capePick[i] == null) {
                    this.capePick[i] = picker(Cosmetics.cape, id);
                }
                this.hit(x, y, cardW, cardH, this.capePick[i]);
            }
        }
    }

    /** Small accent label in a card corner (NEW / ANIM). */
    private void pill(int x, int y, String key) {
        String t = this.tr(key);
        int tw = this.textRenderer.getStringWidth(t);
        Gfx.push();
        Gfx.translate(x, y);
        Gfx.scale(0.5F);
        Theme.rect(0, 0, tw + 8, 12, 4, 0xE67C8CFF);
        Gfx.text(this.textRenderer, t, 4, 2, Theme.ON_ACCENT, false);
        Gfx.pop();
    }

    /** Shared cosmetics item card: surface-2 -> surface-3 on hover, hairline border, accent border when selected. */
    private void itemCard(int x, int y, int w, int h, float hov, float sel) {
        // selected: faint indigo wash + accent hairline; pressed: one step darker (no scale bounce)
        int fill = hov > 0.9F && this.mouseDown ? Theme.PRESSED : Ui.lerp(Ui.lerp(Theme.CARD, Theme.HOVER, hov), 0xFF1C2034, sel * 0.7F);
        Theme.rect(x, y, x + w, y + h, Theme.R_CARD, fill);
        Theme.stroke(x, y, x + w, y + h, Theme.R_CARD, Ui.lerp(Ui.lerp(Theme.BORDER, Theme.BORDER_STRONG, hov), Theme.ACCENT, sel));
    }

    /** Selected marker: accent disc (8x8) with a white check. */
    private void selBadge(int x, int y) {
        Theme.rect(x, y, x + 9, y + 9, 4, Theme.ACCENT);
        Gfx.fill(x + 2, y + 4, x + 3, y + 5, Theme.ON_ACCENT);
        Gfx.fill(x + 3, y + 5, x + 4, y + 6, Theme.ON_ACCENT);
        Gfx.fill(x + 4, y + 4, x + 5, y + 5, Theme.ON_ACCENT);
        Gfx.fill(x + 5, y + 3, x + 6, y + 4, Theme.ON_ACCENT);
        Gfx.fill(x + 6, y + 2, x + 7, y + 3, Theme.ON_ACCENT);
    }

    /** Upper-cased translation, cached until the next init (language changes re-init the screen). */
    private String upper(String key) {
        String u = this.upperCache.get(key);
        if (u == null) {
            u = this.tr(key).toUpperCase(Locale.ROOT);
            this.upperCache.put(key, u);
        }

        return u;
    }

    private int sectionTitle(int x, int y, String key) {
        Theme.microLabel(this.textRenderer, this.upper(key), x + 2, y + 3, Theme.FAINT);
        return y + 15;
    }

    private void renderHeadTab(int x0, int y0, int w, int mx, int my, int top, int bottom) {
        int y = this.sectionTitle(x0, y0, "astralclient.cosmetics.headwear");
        y = this.itemGrid(KIND_HAT, com.astralclient.cosmetics.CosmeticIds.HATS, Cosmetics.hat, HAT_HOV, HAT_SEL, HAT_NAME, this.hatPick,
            x0, y, w, mx, my, top, bottom);
        Gfx.text(this.textRenderer, this.fit(this.tr("astralclient.cosmetics.hatHint"), w - 4), x0 + 2, y, Theme.FAINT, false);
        y += 14;
        y = this.cosmeticCard(
            x0, y, w, "halo", "astralclient.cosmetics.haloTitle", "astralclient.cosmetics.haloDesc", Cosmetics.halo, Cosmetics.haloColor, mx, my, top, bottom
        );
        this.contentHeight = y - y0 + 4;
    }

    private void renderBodyTab(int x0, int y0, int w, int mx, int my, int top, int bottom) {
        int y = this.sectionTitle(x0, y0, "astralclient.cosmetics.bodywear");
        y = this.itemGrid(KIND_BODY, com.astralclient.cosmetics.CosmeticIds.BODIES, Cosmetics.body, BODY_HOV, BODY_SEL, BODY_NAME, this.bodyPick,
            x0, y, w, mx, my, top, bottom);
        Gfx.text(this.textRenderer, this.fit(this.tr("astralclient.cosmetics.bodyHint"), w - 4), x0 + 2, y, Theme.FAINT, false);
        y += 14;
        y = this.cosmeticCard(
            x0, y, w, "wing", "astralclient.cosmetics.wingsTitle", "astralclient.cosmetics.wingsDesc", Cosmetics.wings, Cosmetics.wingsColor,
            mx, my, top, bottom
        );
        this.contentHeight = y - y0 + 4;
    }

    private void renderPetTab(int x0, int y0, int w, int mx, int my, int top, int bottom) {
        int h = 96;
        int y = y0;
        boolean on = Cosmetics.pet.get();
        boolean hov = Ui.inside(mx, my, x0, y, w, h) && my >= top && my < bottom;
        float hv = this.anim.approach("petH", hov ? 1.0F : 0.0F, SPD);
        float t = this.anim.approach("petOn", on ? 1.0F : 0.0F, SPD);
        this.itemCard(x0, y, w, h, hv, t * 0.6F);
        int pv = 84;
        Theme.rect(x0 + 6, y + 6, x0 + 6 + pv, y + 6 + pv, Theme.R_SMALL, 0xFF111217);
        Gfx.vGradient(x0 + 7, y + 6 + pv / 2, x0 + 5 + pv, y + 5 + pv, 0x007C8CFF, 0x1F7C8CFF);
        float age = this.uiAge();
        if (y + h >= top && y <= bottom) {
            Identifier skin = null;
            boolean thin = false;
            if (this.client != null && this.client.player != null) {
                skin = this.client.player.getCapeId(); // yarn 1.8.9: getCapeId() returns the skin
                thin = "slim".equals(this.client.player.getModel());
            }
            if (skin == null) {
                skin = net.minecraft.client.util.DefaultSkinHelper.getTexture();
            }
            this.model3d(x0 + 6 + pv / 2, y + 6 + pv - 12, 3.0F, 0, 0, skin, thin, age);
        }
        int tx = x0 + pv + 14;
        Gfx.text(this.textRenderer, this.tr("astralclient.pet.mini_me"), tx, y + 10, Theme.TEXT, false);
        Gfx.text(this.textRenderer, this.fit(this.tr("astralclient.cosmetics.petDesc"), w - pv - 56), tx, y + 23, Theme.MUTED, false);
        Gfx.text(this.textRenderer, this.fit(this.tr("astralclient.cosmetics.petDesc2"), w - pv - 20), tx, y + 35, Theme.FAINT, false);
        Theme.toggle(x0 + w - 30, y + 8, t, hv);
        this.hit(x0, y, w, h, this.petToggleAction);
        this.contentHeight = h + 4;
    }

    private void renderAuraTab(int x0, int y0, int w, int mx, int my, int top, int bottom) {
        int y = this.sectionTitle(x0, y0, "astralclient.cosmetics.auras");
        y = this.itemGrid(KIND_AURA, com.astralclient.cosmetics.CosmeticIds.AURAS, Cosmetics.aura, AURA_HOV, AURA_SEL, AURA_NAME, this.auraPick,
            x0, y, w, mx, my, top, bottom);
        y += 2;
        // own aura in first person (off by default: it would only be particles in front of your own camera)
        int h = 28;
        BoolSetting fp = Cosmetics.firstPersonHide;
        boolean show = !fp.get();
        boolean hov = Ui.inside(mx, my, x0, y, w, h) && my >= top && my < bottom;
        float hv = this.anim.approach("auraFpH", hov ? 1.0F : 0.0F, SPD);
        float t = this.anim.approach("auraFp", show ? 1.0F : 0.0F, SPD);
        this.itemCard(x0, y, w, h, hv, 0.0F);
        Gfx.text(this.textRenderer, this.fit(this.tr("astralclient.cosmetics.auraFirstPerson"), w - 50), x0 + 8, y + 5, Theme.TEXT, false);
        Gfx.text(this.textRenderer, this.fit(this.tr("astralclient.cosmetics.auraFirstPersonDesc"), w - 50), x0 + 8, y + 16, Theme.MUTED, false);
        Theme.toggle(x0 + w - 30, y + 8, t, hv);
        this.hit(x0, y, w, h, this.auraFpToggleAction);
        y += h;
        this.contentHeight = y - y0 + 4;
    }

    /** Item cards with a live preview (3D model for hats / bodywear, animated sprites for auras). Returns the y below the grid. */
    private int itemGrid(int kind, String[] ids, ModeSetting setting, String[] hovKeys, String[] selKeys, String[] nameKeys, Runnable[] picks,
                         int x0, int y0, int w, int mx, int my, int top, int bottom) {
        int gap = 6;
        int cardH = 82;
        int cols = Math.max(1, (w + gap) / (84 + gap));
        int cardW = (w - gap * (cols - 1)) / cols;
        float age = this.uiAge();
        for (int i = 0; i < ids.length; i++) {
            int x = x0 + i % cols * (cardW + gap);
            int y = y0 + i / cols * (cardH + gap);
            if (y + cardH < top || y > bottom) {
                continue;
            }
            boolean sel = setting.index() == i;
            boolean hov = Ui.inside(mx, my, x, y, cardW, cardH) && my >= top && my < bottom;
            float h = this.anim.approach(hovKeys[i], hov ? 1.0F : 0.0F, SPD);
            float s = this.anim.approach(selKeys[i], sel ? 1.0F : 0.0F, SPD);
            int yy = y;
            this.itemCard(x, yy, cardW, cardH, h, s);
            int pvx = x + 4;
            int pvy = yy + 4;
            int pvw = cardW - 8;
            int pvh = cardH - 22;
            Theme.rect(pvx, pvy, pvx + pvw, pvy + pvh, Theme.R_SMALL, 0xFF111217);
            Gfx.vGradient(pvx + 1, pvy + pvh / 2, pvx + pvw - 1, pvy + pvh - 1, 0x007C8CFF, Ui.alpha(0x7C8CFF, 0.08F + 0.10F * h));
            if (i == 0) {
                // "none": a struck-through circle
                int ccx = pvx + pvw / 2;
                int ccy = pvy + pvh / 2;
                Gfx.ringSegment(ccx, ccy, 9.0F, 10.5F, 0.0, Math.PI * 2, Theme.FAINT, Theme.FAINT);
                for (int k = -7; k <= 7; k++) {
                    Gfx.fill(ccx + k, ccy - k - 1, ccx + k + 1, ccy - k, Theme.FAINT);
                }
            } else if (kind == KIND_AURA) {
                this.auraSwatch(i, pvx, pvy, pvw, pvh, age);
            } else {
                float spin = age * (1.2F + 2.0F * h);
                if (kind == KIND_HAT) {
                    this.model3d(pvx + pvw / 2, pvy + pvh / 2 + 20, 3.4F, KIND_HAT, i, null, false, spin);
                } else {
                    this.model3d(pvx + pvw / 2, pvy + pvh / 2 - 12, 3.4F, KIND_BODY, i, null, false, spin);
                }
            }
            String name = this.tr(nameKeys[i]);
            Gfx.centered(this.textRenderer, this.fit(name, cardW - 6), x + cardW / 2, yy + cardH - 14, sel ? Theme.ACCENT_HOVER : Ui.lerp(0xFFC9CCD5, Theme.TEXT, h), false);
            if (sel) {
                this.selBadge(x + cardW - 13, yy + 7);
            } else if (i > 0) {
                this.pill(x + 6, yy + 6, "astralclient.cosmetics.new");
            }
            if (picks[i] == null) {
                picks[i] = picker(setting, ids[i]);
            }
            this.hit(x, y, cardW, cardH, picks[i]);
        }
        int rows = (ids.length + cols - 1) / cols;
        return y0 + rows * (cardH + gap) + 2;
    }

    /** Ticks-like UI clock for previews (20 per second), independent of the world. */
    private float uiAge() {
        return (System.currentTimeMillis() % 3_600_000L) / 50.0F;
    }

    /**
     * Draws a cosmetic model in the GUI at (x, y) = model origin (head: neck, body: collar), s = GUI px per model px.
     * kind 0 = Mini-Me with the given skin. Model space +y is down like the GUI, so only z is mirrored (front faces the viewer).
     */
    private void model3d(int x, int y, float s, int kind, int idx, Identifier skin, boolean thin, float age) {
        if (this.client == null) {
            return;
        }
        Gfx.flush();
        GlStateManager.pushMatrix();
        try {
            GlStateManager.enableDepthTest();
            GlStateManager.depthMask(true);
            GlStateManager.enableTexture();
            GlStateManager.enableAlphaTest();
            GlStateManager.alphaFunc(516, 0.1F);
            GlStateManager.disableCull();
            GlStateManager.enableRescaleNormal();
            GlStateManager.color(1.0F, 1.0F, 1.0F, Gfx.alpha);
            GlStateManager.translate((float) x, (float) y, 150.0F);
            DiffuseLighting.enable(); // GUI item lighting, set before the model transform like vanilla item rendering
            GlStateManager.scale(s * 16.0F, s * 16.0F, -s * 16.0F);
            GlStateManager.rotate(18.0F, 1.0F, 0.0F, 0.0F);
            GlStateManager.rotate(kind == 0 ? 25.0F + (float) Math.sin(age * 0.02F) * 20.0F : -30.0F + age * 2.0F, 0.0F, 1.0F, 0.0F);
            if (kind == 0) {
                com.astralclient.cosmetics.MiniMe.renderPreview(skin, thin, age);
            } else if (kind == KIND_HAT) {
                Identifier tex = Cosmetics.HAT_TEX[idx];
                if (tex != null) {
                    this.client.getTextureManager().bindTexture(tex);
                    if (com.astralclient.cosmetics.CosmeticIds.isBandana(idx)) {
                        com.astralclient.cosmetics.CosmeticModels.renderBandana(age, 0.0F, false);
                    } else {
                        com.astralclient.cosmetics.CosmeticModels.renderSnapback();
                    }
                }
            } else if (kind == KIND_BODY) {
                Identifier tex = Cosmetics.BODY_TEX[idx];
                if (tex != null) {
                    this.client.getTextureManager().bindTexture(tex);
                    if (com.astralclient.cosmetics.CosmeticIds.isBackpack(idx)) {
                        com.astralclient.cosmetics.CosmeticModels.renderBackpack(false);
                    } else {
                        com.astralclient.cosmetics.CosmeticModels.renderNecklace(0.0F);
                    }
                }
            }
        } catch (Throwable ignored) {
        } finally {
            DiffuseLighting.disable();
            GlStateManager.disableRescaleNormal();
            GlStateManager.enableCull();
            GlStateManager.disableDepthTest();
            GlStateManager.enableBlend();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.popMatrix();
        }
    }

    /** Aura card preview: sprites rising (ember) / orbiting (stardust), deterministic, no allocation. */
    private void auraSwatch(int aura, int x, int y, int w, int h, float age) {
        Identifier tex = Cosmetics.AURA_TEX[aura];
        if (tex == null) {
            return;
        }
        boolean stardust = aura == com.astralclient.cosmetics.CosmeticIds.AURA_STARDUST;
        float cx = x + w / 2.0F;
        float floor = y + h - 6;
        int n = 12;
        for (int k = 0; k < n; k++) {
            float life = stardust ? 38.0F : 26.0F;
            float ph = (age + k * life / n) % life;
            float f = ph / life;
            float px;
            float py;
            if (stardust) {
                double a = k * 2.399 + ph * 0.035;
                px = cx + (float) Math.cos(a) * (w * 0.30F);
                py = floor - (k % 5) * (h * 0.15F) - f * h * 0.25F;
            } else {
                px = cx + (float) Math.sin(k * 1.7) * w * 0.22F + 2.0F * (float) Math.sin(ph * 0.6F + k);
                py = floor - f * (h - 12);
            }
            int fr = stardust ? (f < 0.25F ? 0 : f < 0.55F ? 1 : f < 0.85F ? 2 : 3) : (f < 0.30F ? 0 : f < 0.60F ? 1 : f < 0.85F ? 2 : 3);
            float a = Math.min(1.0F, (1.0F - f) / 0.15F);
            float sz = stardust ? 7.0F + (k % 3) : 6.0F + (k % 2) * 2.0F;
            float old = Gfx.alpha;
            Gfx.alpha = old * a;
            Gfx.textureUV(tex, px - sz / 2.0F, py - sz / 2.0F, sz, sz, fr * 0.25F, 0.0F, fr * 0.25F + 0.25F, 1.0F);
            Gfx.alpha = old;
        }
    }

    /** Live preview: aura sprites around the player (behind = back half, front = front half). */
    private void previewAura(int aura, int x, int feetY, int size, boolean front) {
        Identifier tex = Cosmetics.AURA_TEX[aura];
        if (tex == null) {
            return;
        }
        boolean stardust = aura == com.astralclient.cosmetics.CosmeticIds.AURA_STARDUST;
        float age = this.uiAge();
        int n = stardust ? 16 : 14;
        float rad = size * (stardust ? 0.62F : 0.42F);
        float height = stardust ? size * 1.9F : size * 0.9F;
        for (int k = 0; k < n; k++) {
            float life = stardust ? 38.0F : 26.0F;
            float ph = (age + k * life / n) % life;
            float f = ph / life;
            double a = k * 2.399 + (stardust ? ph * 0.035 : 0.0) + this.previewYaw * 0.017453292;
            float depth = (float) Math.sin(a);
            if ((depth > 0.0F) != front) {
                continue;
            }
            float px = x + (float) Math.cos(a) * rad;
            float py = stardust ? feetY - ((k * 7) % 19) / 19.0F * height - f * size * 0.3F : feetY - f * height;
            int fr = stardust ? (f < 0.25F ? 0 : f < 0.55F ? 1 : f < 0.85F ? 2 : 3) : (f < 0.30F ? 0 : f < 0.60F ? 1 : f < 0.85F ? 2 : 3);
            float al = Math.min(1.0F, (1.0F - f) / 0.15F);
            float sz = (stardust ? 0.13F : 0.10F) * size * 1.6F;
            float old = Gfx.alpha;
            Gfx.alpha = old * al;
            Gfx.textureUV(tex, px - sz / 2.0F, py - sz / 2.0F, sz, sz, fr * 0.25F, 0.0F, fr * 0.25F + 0.25F, 1.0F);
            Gfx.alpha = old;
        }
    }

    private int cosmeticCard(
        int x, int y, int w, String icon, String title, String desc, BoolSetting on, ColorSetting color, int mx, int my, int top, int bottom
    ) {
        int h = 52;
        boolean hov = Ui.inside(mx, my, x, y, w, h) && my >= top && my < bottom;
        float hv = this.anim.approach(title, hov ? 1.0F : 0.0F, SPD);
        float t = this.anim.approach(on, on.get() ? 1.0F : 0.0F, SPD);
        this.itemCard(x, y, w, h, hv, t * 0.6F);
        Theme.rect(x + 6, y + 6, x + 26, y + 26, Theme.R_SMALL, Ui.lerp(0xFF1F2129, 0xFF262B45, t));
        Icons.draw(icon, x + 8, y + 8, 2, Ui.lerp(Theme.MUTED, Theme.ACCENT_HOVER, t));
        Gfx.text(this.textRenderer, this.tr(title), x + 32, y + 7, Theme.TEXT, false);
        Gfx.text(this.textRenderer, this.fit(this.tr(desc), w - 70), x + 32, y + 18, Theme.MUTED, false);
        Theme.toggle(x + w - 30, y + 8, t, hov && my < y + 28 ? 1.0F : 0.0F);
        Runnable[] a = this.acts(on, 1);
        if (a[0] == null) {
            a[0] = new Runnable() {
                @Override
                public void run() {
                    on.toggle();
                    AstralConfig.save();
                }
            };
        }
        this.hit(x, y, w, 28, a[0]);
        Gfx.fill(x + 6, y + 29, x + w - 6, y + 30, DIVIDER);
        this.control(color, x, y + 30, w, mx, my, true, top, bottom);
        Gfx.text(this.textRenderer, this.tr(color.nameKey()), x + 8, y + 35, Theme.MUTED, false);
        return y + h;
    }

    private void renderEmotes(int x0, int y0, int w, int mx, int my, int top, int bottom) {
        Emotes.Emote[] all = ALL_EMOTES;
        int gap = 6;
        int cardH = 40;
        int cols = Math.max(1, (w + gap) / (96 + gap));
        int cardW = (w - gap * (cols - 1)) / cols;
        int code = AstralClient.EMOTE_KEY.getCode();
        if (this.emoteHint == null || this.emoteHintCode != code) {
            // rebuilt only when the emote key changes
            this.emoteHintCode = code;
            this.emoteHint = I18n.translate("astralclient.cosmetics.emoteHint").replace("%s", code > 0 ? GameOptions.getFormattedNameForKeyCode(code) : "-");
        }
        Gfx.text(this.textRenderer, this.fit(this.emoteHint, w - 4), x0 + 2, y0 + 2, Theme.MUTED, false);
        int gy = y0 + 14;
        boolean inWorld = this.client != null && this.client.player != null;

        for (int i = 0; i < all.length; i++) {
            final Emotes.Emote em = all[i];
            int x = x0 + i % cols * (cardW + gap);
            int y = gy + i / cols * (cardH + gap);
            boolean hov = Ui.inside(mx, my, x, y, cardW, cardH) && my >= top && my < bottom;
            float h = this.anim.approach(em, hov ? 1.0F : 0.0F, SPD);
            int yy = y;
            this.itemCard(x, yy, cardW, cardH, h, 0.0F);
            Theme.rect(x + 6, yy + 6, x + 26, yy + 26, Theme.R_SMALL, Ui.lerp(0xFF1F2129, 0xFF262B45, h));
            Icons.draw(em.icon, x + 8, yy + 8, 2, Ui.lerp(Theme.MUTED, Theme.ACCENT_HOVER, h));
            Gfx.text(this.textRenderer, this.fit(this.tr(em.nameKey()), cardW - 36), x + 32, yy + 8, Theme.TEXT, false);
            Gfx.text(this.textRenderer, EMOTE_DURATION[i], x + 32, yy + 20, Theme.FAINT, false);
            if (inWorld) {
                if (this.emotePlay[i] == null) {
                    this.emotePlay[i] = new Runnable() {
                        @Override
                        public void run() {
                            AstralMenuScreen.this.requestClose(null);
                            Emotes.play(em);
                        }
                    };
                }
                this.hit(x, y, cardW, cardH, this.emotePlay[i]);
            }
        }

        int rows = (all.length + cols - 1) / cols;
        int by = gy + rows * (cardH + gap) + 2;
        if (inWorld) {
            this.button(x0, by, 140, 16, this.tr("astralclient.cosmetics.openWheel"), true, mx, my, this.openWheelAction);
        } else {
            Gfx.text(this.textRenderer, this.tr("astralclient.cosmetics.noWorld"), x0 + 2, by + 4, Theme.MUTED, false);
        }

        this.contentHeight = by + 20 - y0;
    }

    private void drawPlayer(int x, int y, int size, float yaw) {
        LivingEntity e = this.client.player;
        GlStateManager.enableDepthTest();
        GlStateManager.enableColorMaterial();
        GlStateManager.pushMatrix();
        GlStateManager.translate((float)x, (float)y, 50.0F);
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
        GlStateManager.rotate(-10.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(yaw, 0.0F, 1.0F, 0.0F);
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
            GlStateManager.disableDepthTest();
            GlStateManager.enableBlend();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private void renderClientSettings(int mx, int my) {
        int top = this.py + 33;
        int bottom = this.py + this.ph - 8;
        this.viewH = bottom - top;
        float appear = this.animations() ? Anim.easeOut((float)(System.currentTimeMillis() - this.switchedAt) / Theme.ENTER_MS) : 1.0F;
        float base = Gfx.alpha;
        Gfx.alpha = base * appear;
        Gfx.scissor(this.cx - 2, top, this.cx + this.cw + 2, bottom);
        this.clipY1 = top;
        this.clipY2 = bottom;
        int x = this.cx;
        int w = this.cw;
        int y = top - Math.round(this.scroll) + Math.round((1.0F - appear) * 6.0F);
        int y0 = y;
        y += 2;
        // General
        List<Setting> cs = Modules.CLIENT.settings;
        int n = 0;
        for (int i = 0; i < cs.size(); i++) {
            Setting s = cs.get(i);
            if (!s.hidden && s != Modules.CLIENT.enabled) {
                n++;
            }
        }

        y = this.groupHeader(x, y, "astralclient.settings.general");
        Theme.group(x, y, x + w, y + n * ROW_H);
        boolean first = true;
        for (int i = 0; i < cs.size(); i++) {
            Setting s = cs.get(i);
            if (!s.hidden && s != Modules.CLIENT.enabled) {
                this.renderRow(s, x, y, w, mx, my, top, bottom, first);
                first = false;
                y += ROW_H;
            }
        }

        // Menu blur
        List<Setting> bs = Modules.MENU_BLUR.settings;
        n = 1;
        for (int i = 0; i < bs.size(); i++) {
            if (!bs.get(i).hidden) {
                n++;
            }
        }

        y = this.groupHeader(x, y + 10, "astralclient.settings.blur");
        Theme.group(x, y, x + w, y + n * ROW_H);
        this.renderRow(Modules.MENU_BLUR.enabled, x, y, w, mx, my, top, bottom, true);
        y += ROW_H;
        for (int i = 0; i < bs.size(); i++) {
            Setting s = bs.get(i);
            if (!s.hidden) {
                this.renderRow(s, x, y, w, mx, my, top, bottom, false);
                y += ROW_H;
            }
        }

        // HUD: layout editor + share codes
        y = this.groupHeader(x, y + 10, "astralclient.settings.hud");
        Theme.group(x, y, x + w, y + 46);
        this.button(x + 8, y + 6, 120, 16, this.tr("astralclient.menu.editHud"), true, mx, my, this.editHudAction);
        this.button(x + 134, y + 6, 120, 16, this.tr("astralclient.editor.reset"), false, mx, my, this.resetPositionsAction);
        Gfx.fill(x + 10, y + 27, x + w - 10, y + 28, DIVIDER);
        int lw = Math.min(120, Math.max(80, (w - 20) / 4));
        this.button(x + 8, y + 26 + 3, lw, 14, this.txtLayoutExport, false, mx, my, this.exportLayoutAction);
        this.button(x + 14 + lw, y + 26 + 3, lw, 14, this.txtLayoutImport, false, mx, my, this.importLayoutAction);
        int hx = x + 22 + lw * 2;
        Gfx.text(this.textRenderer, this.fit(this.txtLayoutHint, x + w - 10 - hx), hx, y + 32, Theme.FAINT, false);
        y += 46;
        // System: Java heap in use / allocated, allocated vs the machine's RAM, reset client settings
        y = this.groupHeader(x, y + 10, "astralclient.settings.system");
        Theme.group(x, y, x + w, y + 46);
        this.renderSystemGroup(x, y, w, mx, my);
        y += 46;
        // About
        y = this.groupHeader(x, y + 10, "astralclient.settings.about");
        Theme.group(x, y, x + w, y + 46);
        Gfx.text(this.textRenderer, this.fit(this.txtAbout, w - 20), x + 10, y + 7, Theme.TEXT, false);
        Gfx.text(this.textRenderer, this.fit(this.tr("astralclient.settings.aboutText"), w - 20), x + 10, y + 19, Theme.MUTED, false);
        Gfx.text(this.textRenderer, this.fit(this.tr("astralclient.settings.config"), w - 20), x + 10, y + 31, Theme.FAINT, false);
        y += 46 + 8;
        this.contentHeight = y - y0;
        this.clipY1 = Integer.MIN_VALUE;
        this.clipY2 = Integer.MAX_VALUE;
        Gfx.noScissor();
        this.scrollbar(top, bottom);
        Gfx.alpha = base;
    }

    private String memText = "";
    private String allocText = "";
    private long sysAt;
    private long resetArmedUntil;
    private int lastScaleIdx = -1;
    private final Runnable resetClientAction = new Runnable() {
        @Override
        public void run() {
            long now = System.currentTimeMillis();
            if (now < AstralMenuScreen.this.resetArmedUntil) {
                AstralMenuScreen.this.resetArmedUntil = 0L;
                Modules.CLIENT.resetToDefaults();
                AstralConfig.save();
                AstralMenuScreen.this.reinit();
            } else {
                AstralMenuScreen.this.resetArmedUntil = now + 3000L;
            }
        }
    };

    private void renderSystemGroup(int x, int y, int w, int mx, int my) {
        long now = System.currentTimeMillis();
        if (now - this.sysAt > 500L || this.memText.isEmpty()) {
            this.sysAt = now;
            long alloc = com.astralclient.util.SystemInfo.allocatedMb();
            this.memText = com.astralclient.util.SystemInfo.formatMb(com.astralclient.util.SystemInfo.usedMb()) + " / "
                + com.astralclient.util.SystemInfo.formatMb(alloc) + "  (" + com.astralclient.util.SystemInfo.usedPercent() + "%)";
            long sys = com.astralclient.util.SystemInfo.systemTotalMb();
            this.allocText = sys > 0L
                ? I18n.translate("astralclient.home.allocatedOf", com.astralclient.util.SystemInfo.formatMb(alloc), com.astralclient.util.SystemInfo.formatMb(sys))
                : I18n.translate("astralclient.home.allocated", com.astralclient.util.SystemInfo.formatMb(alloc));
        }

        Icons.draw("chip", x + 10, y + 7, 1, Theme.MUTED);
        Gfx.text(this.textRenderer, this.tr("astralclient.home.memory"), x + 24, y + 7, Theme.TEXT, false);
        int tw = this.textRenderer.getStringWidth(this.memText);
        Gfx.text(this.textRenderer, this.memText, x + w - 10 - tw, y + 7, Theme.MUTED, false);
        int pct = com.astralclient.util.SystemInfo.usedPercent();
        int bw = Math.min(140, w / 3);
        int bx = x + w - 10 - bw;
        int col = pct >= 92 ? Theme.DANGER : (pct >= 80 ? Theme.WARNING : Theme.ACCENT);
        Theme.rect(bx, y + 18, bx + bw, y + 21, 1, Theme.TRACK);
        Theme.rect(bx, y + 18, bx + Math.max(3, bw * pct / 100), y + 21, 1, col);
        Gfx.text(this.textRenderer, this.fit(this.allocText, w - 30 - bw), x + 24, y + 17, Theme.FAINT, false);
        Gfx.fill(x + 10, y + 27, x + w - 10, y + 28, DIVIDER);
        boolean confirm = now < this.resetArmedUntil;
        String label = this.tr(confirm ? "astralclient.settings.resetConfirm" : "astralclient.settings.resetClient");
        int lw = Math.max(110, this.textRenderer.getStringWidth(label) + 20);
        this.button(x + 8, y + 29, lw, 14, label, confirm, mx, my, this.resetClientAction);
    }

    private void updateScroll() {
        float max = Math.max(0, this.contentHeight - this.viewH);
        this.scrollTarget = Math.max(0.0F, Math.min(max, this.scrollTarget));
        if (this.scrollDrag) {
            this.scrollTarget = this.scroll;
        } else if (Modules.CLIENT.smoothScroll.get() && this.animations()) {
            // inseguimento esponenziale indipendente dagli FPS: fluido a 30 come a 300 FPS
            float d = this.scrollTarget - this.scroll;
            this.scroll += d * (1.0F - (float)Math.exp(-Math.min(0.1F, this.anim.dt) * 20.0F));
            if (Math.abs(this.scrollTarget - this.scroll) < 0.25F) this.scroll = this.scrollTarget;
        } else {
            this.scroll = this.scrollTarget;
        }
        this.scrollVel = 0.0F;
        this.scroll = Math.max(0.0F, Math.min(max, this.scroll));
    }

    private void scrollbar(int top, int bottom) {
        int vh = bottom - top;
        if (this.contentHeight > vh) {
            int barH = Math.max(16, vh * vh / this.contentHeight);
            int barY = top + (int)((vh - barH) * (this.scroll / (this.contentHeight - vh)));
            int x = this.px + this.pw - 6;
            Theme.rect(x, top, x + 3, bottom, 1, 0x08FFFFFF);
            Theme.rect(x, barY, x + 3, barY + barH, 1, 0x40FFFFFF);
        }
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

    private String trim(String s, int w) {
        if (w <= 0) {
            return "";
        } else {
            return this.textRenderer.getStringWidth(s) <= w
                ? s
                : this.textRenderer.trimToWidth(s, Math.max(0, w - this.textRenderer.getStringWidth("..."))) + "...";
        }
    }

    // ---------------------------------------------------------------- allocation-free text helpers

    /** Translation, cached until the next init. */
    private String tr(String key) {
        String v = this.trCache.get(key);
        if (v == null) {
            v = I18n.translate(key);
            this.trCache.put(key, v);
        }

        return v;
    }

    /**
     * trim() with a direct-mapped cache keyed by the source string's identity and the width: the sources are cached
     * strings (tr(), module names, settings), so a warm frame does no text measuring-and-concatenating at all.
     */
    private String fit(String s, int w) {
        if (s == null) {
            return "";
        }

        int h = System.identityHashCode(s) ^ w * 0x9E3779B9;
        h = (h ^ h >>> 15) & FIT_N - 1;
        if (this.fitSrc[h] == s && this.fitW[h] == w) {
            return this.fitOut[h];
        }

        String o = this.trim(s, w);
        this.fitSrc[h] = s;
        this.fitW[h] = w;
        this.fitOut[h] = o;
        return o;
    }

    private void clearTextCaches() {
        this.trCache.clear();
        this.settingNames.clear();
        this.valTexts.clear();
        this.upperCache.clear();
        java.util.Arrays.fill(this.fitSrc, null);
        this.tipFor = null;
        this.emoteHint = null;
        this.emoteHintCode = Integer.MIN_VALUE;
    }

    private String settingName(Setting s) {
        String n = this.settingNames.get(s);
        if (n == null) {
            n = I18n.translate(s.nameKey());
            this.settingNames.put(s, n);
        }

        return n;
    }

    private AstralMenuScreen.ValText valText(Object k) {
        AstralMenuScreen.ValText v = this.valTexts.get(k);
        if (v == null) {
            v = new AstralMenuScreen.ValText();
            this.valTexts.put(k, v);
        }

        return v;
    }

    /** Slider value label, rebuilt only when the value changes. */
    private String numText(NumberSetting n) {
        AstralMenuScreen.ValText v = this.valText(n);
        double d = n.get();
        if (v.s == null || v.d != d) {
            v.d = d;
            v.s = n.display();
        }

        return v.s;
    }

    /** Mode selector label (translated + trimmed), rebuilt only when the mode or the width changes. */
    private String modeText(ModeSetting md, int w) {
        AstralMenuScreen.ValText v = this.valText(md);
        int idx = md.index();
        if (v.s == null || v.i != idx || v.w != w) {
            v.i = idx;
            v.w = w;
            v.s = this.trim(I18n.translate(md.modeKey()), w);
        }

        return v.s;
    }

    private static String[] emoteDurations() {
        Emotes.Emote[] all = Emotes.Emote.values();
        String[] out = new String[all.length];
        for (int i = 0; i < all.length; i++) {
            out[i] = all[i].duration / 1000.0F + "s";
        }

        return out;
    }

    private void clearSearch() {
        if (this.search != null) {
            this.search.setText("");
            this.search.setFocused(false);
        }

        lastSearch = "";
        this.resetScroll();
        this.refilter();
    }

    private static void toast(String msg, boolean ok) {
        toastMsg = msg;
        toastOk = ok;
        toastAt = System.currentTimeMillis();
    }

    private void exportLayout() {
        String code = com.astralclient.config.LayoutCode.export();
        if (code == null || code.isEmpty()) {
            toast(I18n.translate("astralclient.layout.exportFail"), false);
            return;
        }
        try {
            Screen.setClipboard(code);
            toast(I18n.translate("astralclient.layout.copied"), true);
        } catch (Throwable t) {
            AstralClient.LOGGER.warn("Astral: clipboard write failed", t);
            toast(I18n.translate("astralclient.layout.clipboardFail"), false);
        }
    }

    private void importLayout() {
        String raw;
        try {
            raw = Screen.getClipboard();
        } catch (Throwable t) {
            raw = null;
        }
        com.astralclient.config.LayoutCode.Result r;
        try {
            r = com.astralclient.config.LayoutCode.importCode(raw);
        } catch (Throwable t) {
            AstralClient.LOGGER.warn("Astral: layout import failed", t);
            toast(I18n.translate("astralclient.layout.invalid"), false);
            return;
        }
        if (r.ok) {
            toast(I18n.translate("astralclient.layout.imported", r.modules), true);
            this.recount();
        } else {
            toast(I18n.translate(r.errorKey), false);
        }
    }

    /** Small pill at the bottom of the panel; 3.5 s with fade. Allocation free (message cached in toast()). */
    private void renderToast(long now) {
        String msg = toastMsg;
        if (msg == null) return;
        long age = now - toastAt;
        if (age < 0L || age > 3500L) return;
        float a = Math.min(1.0F, Math.min(age / 150.0F, (3500L - age) / 400.0F));
        if (a <= 0.02F) return;
        float base = Gfx.alpha;
        Gfx.alpha = base * a;
        int tw = this.textRenderer.getStringWidth(msg);
        int w = tw + 24;
        int x = this.px + (this.pw - w) / 2;
        int y = this.py + this.ph - 30 + Math.round((1.0F - a) * 6.0F);
        int dot = toastOk ? Theme.SUCCESS : Theme.DANGER;
        Theme.shadow(x, y, x + w, y + 18, Theme.R_SMALL);
        Theme.box(x, y, x + w, y + 18, Theme.R_SMALL, 0xFA181A21, Theme.BORDER_STRONG);
        Theme.dot(x + 7, y + 7, dot);
        Gfx.text(this.textRenderer, msg, x + 16, y + 5, Theme.TEXT, false);
        Gfx.alpha = base;
    }

    private void openEditor() {
        AstralConfig.save();
        if (this.client != null) {
            this.client.setScreen(new HudEditorScreen(this));
        }
    }

    private void requestClose(Screen target) {
        if (!this.closing) {
            AstralConfig.save();
            this.closeTarget = target;
            this.closing = true;
            this.closeAt = System.currentTimeMillis();
            if (!this.animations()) {
                this.finishClose();
            }
        }
    }

    private void finishClose() {
        if (this.client != null) {
            this.client.setScreen(this.closeTarget);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        this.lastMouseX = mouseX;
        this.previewLastX = mouseX;
        if (!this.closing) {
            if (this.listening != null) {
                this.listening.bind(button - 100);
                this.listening = null;
            } else {
                this.lastMouseY = mouseY;
                if (this.renaming >= 0) {
                    this.renameField.mouseClicked(mouseX, mouseY, button);
                    if (Ui.inside(mouseX, mouseY, this.renameField.x - 4, this.renameField.y - 3, this.renameField.getInnerWidth() + 8, 14) && button == 0) {
                        this.renameField.setFocused(true);
                        return;
                    }

                    this.commitRename();
                }

                if (this.tab == AstralMenuScreen.Tab.MODS && this.editing == null && this.searchVisible) {
                    this.search.mouseClicked(mouseX, mouseY, button);
                }

                for (TextFieldWidget f : this.fields.values()) {
                    if (f.isVisible()) {
                        f.mouseClicked(mouseX, mouseY, button);
                    } else {
                        f.setFocused(false);
                    }
                }

                this.clickHits(mouseX, mouseY, button);
            }
        }
    }

    private void drag(int mx) {
        if (this.dragging != null) {
            double f = (double)(mx - this.dragX) / this.dragW;
            this.dragging.set(this.dragging.min + Math.max(0.0, Math.min(1.0, f)) * (this.dragging.max - this.dragging.min));
        }
    }

    @Override
    protected void mouseDragged(int mouseX, int mouseY, int button, long mouseLastClicked) {
        if (this.draggingPreview) {
            this.previewYaw = this.previewYaw + (mouseX - this.previewLastX) * 2.5F;
            this.previewLastX = mouseX;
        }

        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
        if (this.dragging != null) {
            this.drag(mouseX);
        }

        if (this.scrollDrag) {
            this.dragScrollTo(mouseY);
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int button) {
        this.dragging = null;
        this.scrollDrag = false;
        this.draggingPreview = false;
    }

    @Override
    protected void onScroll(int mx, int my, int dir) {
        this.scrollTarget -= dir * (this.tab == AstralMenuScreen.Tab.MODS && this.editing == null ? (CARD_H + CARD_GAP) : 36);
    }

    @Override
    protected void keyPressed(char id, int code) {
        if (!this.closing) {
            if (this.listening == null) {
                if (this.renaming >= 0 && this.renameField.isFocused()) {
                    if (code == 1) {
                        this.renaming = -1;
                        this.renameField.setFocused(false);
                    } else if (code != 28 && code != 156) {
                        this.renameField.keyPressed(id, code);
                    } else {
                        this.commitRename();
                    }
                } else if (this.tab == AstralMenuScreen.Tab.MODS && this.editing == null && this.search.isFocused()) {
                    if (code == 1) {
                        this.search.setFocused(false);
                    } else {
                        String before = this.search.getText();
                        this.search.keyPressed(id, code);
                        if (!before.equals(this.search.getText())) {
                            lastSearch = this.search.getText();
                            this.resetScroll();
                            this.refilter();
                        }
                    }
                } else {
                    for (Entry<StringSetting, TextFieldWidget> e : this.fields.entrySet()) {
                        TextFieldWidget f = e.getValue();
                        if (f.isFocused()) {
                            if (code != 1 && code != 28) {
                                f.keyPressed(id, code);
                                e.getKey().set(f.getText());
                                return;
                            }

                            f.setFocused(false);
                            return;
                        }
                    }

                    if (code == 1) {
                        if (this.editing != null) {
                            this.backToList();
                        } else {
                            this.requestClose(this.parent);
                        }
                    } else if (code != 0 && code == AstralClient.MENU_KEY.getCode() && this.editing == null) {
                        // the menu key closes everything (also when opened from the home screen)
                        this.requestClose(this.parent instanceof HomeScreen ? null : this.parent);
                    } else {
                        if (this.tab == AstralMenuScreen.Tab.MODS && this.editing == null && id >= ' ' && id != 127 && !this.search.isFocused()) {
                            this.search.setFocused(true);
                            this.search.keyPressed(id, code);
                            lastSearch = this.search.getText();
                            this.resetScroll();
                            this.refilter();
                        }
                    }
                }
            } else {
                if (code == 1) {
                    this.listening = null;
                } else if (code != 14 && code != 211) {
                    this.listening.bind(code == 0 ? id + 256 : code);
                    this.listening = null;
                } else {
                    this.listening.bind(0);
                    this.listening = null;
                }
            }
        }
    }

    @Override
    public void removed() {
        super.removed();
        AstralConfig.save();
    }

    /** Per-module card state: animation keys, cached click actions and cached trimmed text (rebuilt only on width/lang change). */
    private static final class Card {
        final Module m;
        final Object kFav = new Object();
        final Object kGear = new Object();
        final Runnable toggle;
        final Runnable open;
        final Runnable fav;
        float hov;
        float on;
        float g;
        float fa;
        float alpha;
        boolean visible;
        boolean pressed;
        int x;
        int y;
        int w;
        int laidW = -1;
        String nameSrc;
        String descSrc;
        String name;
        String d1;
        String d2;

        Card(final AstralMenuScreen s, final Module m) {
            this.m = m;
            this.toggle = new Runnable() {
                @Override
                public void run() {
                    m.toggle();
                }
            };
            this.open = new Runnable() {
                @Override
                public void run() {
                    s.openSettings(m);
                }
            };
            this.fav = new Runnable() {
                @Override
                public void run() {
                    ModuleTags.toggleFavorite(m);
                    s.recount();
                    if (s.filter == ModuleTags.Filter.FAVORITES) {
                        s.refilter();
                    }
                }
            };
        }

        void layout(AstralMenuScreen s, int w) {
            String n = this.m.name();
            String d = this.m.description();
            if (w == this.laidW && n == this.nameSrc && d == this.descSrc) {
                return;
            }

            this.laidW = w;
            this.nameSrc = n;
            this.descSrc = d;
            this.name = s.trim(n, w - 40 - 16);
            int dw = w - 40 - 7;
            this.d1 = null;
            this.d2 = null;
            if (d != null && !d.isEmpty() && dw > 20) {
                List<String> lines = s.textRenderer.wrapLines(d, dw);
                if (!lines.isEmpty()) {
                    this.d1 = lines.get(0);
                }

                if (lines.size() == 2) {
                    this.d2 = lines.get(1);
                } else if (lines.size() > 2) {
                    this.d2 = s.trim(lines.get(1) + " " + lines.get(2), dw);
                }
            }
        }
    }

    /** Cached display text for a value that changes rarely (slider value, mode label). */
    private static final class ValText {
        String s;
        double d;
        int i;
        int w;
    }

    /** Cached actions and text of one waypoint row (the list is drawn every frame). */
    private static final class WpRow {
        Runnable color;
        Runnable visible;
        Runnable delete;
        String line;
        String name;
        String dim;
        int x;
        int y;
        int z;
        int w = -1;
    }

    public static enum Tab {
        MODS("astralclient.menu.tab4.mods", "grid"),
        SETTINGS("astralclient.menu.tab4.settings", "gear"),
        COSMETICS("astralclient.menu.tab4.cosmetics", "cape");

        final String key;
        final String icon;

        private Tab(String key, String icon) {
            this.key = key;
            this.icon = icon;
        }
    }
}
