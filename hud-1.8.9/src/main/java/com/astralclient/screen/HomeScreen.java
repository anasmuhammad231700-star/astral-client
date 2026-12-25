package com.astralclient.screen;

import com.astralclient.AstralClient;
import com.astralclient.config.AstralConfig;
import com.astralclient.config.Profiles;
import com.astralclient.module.Module;
import com.astralclient.module.Modules;
import com.astralclient.util.Anim;
import com.astralclient.util.Gfx;
import com.astralclient.util.AstralFont;
import com.astralclient.util.MenuScale;
import com.astralclient.util.Res;
import com.astralclient.util.SystemInfo;
import com.astralclient.util.Theme;
import com.astralclient.util.Ui;
import com.astralclient.util.Vec;
import com.mojang.blaze3d.platform.GlStateManager;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.util.Identifier;
import org.lwjgl.input.Mouse;

/**
 * Right-Shift home screen (v1.1 "home" redesign, same layout as 1.21.11/26.4): wordmark header, four glass cards
 * (Mods, Cosmetics, Settings, Profile), one primary action (Edit HUD layout), a memory pill bottom-left and a small
 * Report-a-bug link bottom-right. Text uses the smooth UI font (util/AstralFont), shapes the float vector helpers
 * (util/Vec). Drawn in its own scale space (MenuScale) like the mod menu, on an 8-unit spacing grid.
 */
public class HomeScreen extends AstralScreen {
    @Override
    protected boolean smoothFont() {
        return true;
    }

    private static final int TILE_W = 140;
    private static final int TILE_H = 116;
    private static final int GAP = 16;
    private static final int TILES = 4;
    private static final int PAD = 16;
    private static final int ICON_D = 36;
    private static final int BTN_H = 28;
    /** wordmark (12) + 8 + welcome line (9) */
    private static final int HEAD_H = 29;
    private static final int[] ICONS = new int[]{Vec.I_GRID, Vec.I_SHIRT, Vec.I_SLIDERS, Vec.I_USER};
    private static final Identifier[] WORDMARK = new Identifier[7];
    private static final int[] WORDMARK_W = {0, 98, 196, 295, 393, 491, 589};

    static {
        for (int i = 1; i <= 6; i++) {
            WORDMARK[i] = new Identifier("astralclient", "textures/gui/home/wordmark_" + i + ".png");
        }
    }
    private static final String[] TITLE_KEYS = new String[]{
        "astralclient.home.mods", "astralclient.home.cosmetics", "astralclient.home.settings", "astralclient.home.profile"
    };
    private static final String[] SUB_KEYS = new String[]{
        "astralclient.home.modsSub", "astralclient.home.cosmeticsSub", "astralclient.home.settingsSub", "astralclient.home.profileSub"
    };

    private final Screen parent;
    private final MenuScale ms = new MenuScale();
    private Screen pending;
    private boolean pendingSet;
    private boolean closing;
    private long closeAt;
    private long openedAt = System.currentTimeMillis();
    private final Anim anim = new Anim();
    private int lx;
    private int ly;
    private int lw;
    private final String[] titles = new String[TILES];
    private final String[] subs = new String[TILES];
    private final Runnable[] tileActions = new Runnable[TILES];
    private final Object[] tileKeys = new Object[]{new Object(), new Object(), new Object(), new Object()};
    private final Object kClose = new Object();
    private final Object kMem = new Object();
    private final Object kBug = new Object();
    private final Runnable noop = new Runnable() {
        @Override
        public void run() {
        }
    };
    private String clientWord = "";
    private String welcome = "";
    private String editHud = "";
    private String bug = "";
    private String memWord = "";
    private String memLine = "";
    private String pctText = "";
    private String sysLine = "";
    private String versionText = "";
    private String hint = "";
    private long statsAt;
    private int lastEnabled = -1;
    private int lastProfile = -2;
    private final Map<String, String> fitCache = new HashMap<>();
    private final Runnable editAction = new Runnable() {
        @Override
        public void run() {
            HomeScreen.this.go(new HudEditorScreen(HomeScreen.this));
        }
    };
    private final Runnable bugAction = new Runnable() {
        @Override
        public void run() {
            HomeScreen.this.go(new BugReportScreen(HomeScreen.this));
        }
    };
    private final Runnable closeAction = new Runnable() {
        @Override
        public void run() {
            HomeScreen.this.closeAll();
        }
    };

    public HomeScreen(Screen parent) {
        this.parent = parent;
        final HomeScreen self = this;
        this.tileActions[0] = new Runnable() {
            @Override
            public void run() {
                self.go(new AstralMenuScreen(self, AstralMenuScreen.Tab.MODS));
            }
        };
        this.tileActions[1] = new Runnable() {
            @Override
            public void run() {
                self.go(new AstralMenuScreen(self, AstralMenuScreen.Tab.COSMETICS));
            }
        };
        this.tileActions[2] = new Runnable() {
            @Override
            public void run() {
                self.go(new AstralMenuScreen(self, AstralMenuScreen.Tab.SETTINGS));
            }
        };
        // profiles live in the mod menu's sidebar (1.8.9 shows the sidebar on the Mods tab only)
        this.tileActions[3] = this.tileActions[0];
    }

    private boolean animations() {
        return Modules.CLIENT.animations.get();
    }

    @Override
    public void init() {
        if (this.client != null) {
            this.ms.compute(this.client, 640, 380, 570, 310);
            this.width = this.ms.width;
            this.height = this.ms.height;
        }

        super.init();
        this.lw = TILE_W * TILES + GAP * (TILES - 1);
        this.lx = (this.width - this.lw) / 2;
        int contentH = HEAD_H + 32 + TILE_H + 32 + BTN_H;
        // optically a touch above centre
        this.ly = Math.max(16, (this.height - contentH) / 2 - 12);
        this.clientWord = I18n.translate("astralclient.menu.brand").toUpperCase(Locale.ROOT);
        String name = this.client != null && this.client.getSession() != null ? this.client.getSession().getUsername() : "";
        this.welcome = I18n.translate("astralclient.home.welcome", name);
        this.editHud = I18n.translate("astralclient.menu.editHudLayout");
        this.bug = I18n.translate("astralclient.bug.title");
        this.memWord = I18n.translate("astralclient.home.memory").toUpperCase(Locale.ROOT);
        this.versionText = "v" + AstralClient.VERSION + "  \u00b7  1.8.9";
        this.hint = I18n.translate("astralclient.home.hint");
        for (int i = 0; i < TILES; i++) {
            this.titles[i] = "\u00a7l" + I18n.translate(TITLE_KEYS[i]);
        }

        if (name != null && !name.isEmpty()) {
            this.titles[3] = "\u00a7l" + name;
        }

        this.subs[1] = I18n.translate(SUB_KEYS[1]);
        this.subs[2] = I18n.translate(SUB_KEYS[2]);
        this.lastEnabled = -1;
        this.lastProfile = -2;
        this.statsAt = 0L;
        this.fitCache.clear();
        if (this.closing) {
            // shown again after a tile/back navigation: fresh entrance, no pending target
            this.closing = false;
            this.openedAt = System.currentTimeMillis();
            this.pending = null;
            this.pendingSet = false;
        }
    }

    private void refreshStats() {
        long now = System.currentTimeMillis();
        if (now - this.statsAt < 500L && this.lastEnabled >= 0) {
            return;
        }

        this.statsAt = now;
        int enabled = 0;
        int total = 0;
        for (Module m : Modules.ALL) {
            if (m.listed()) {
                total++;
                if (m.isEnabled()) {
                    enabled++;
                }
            }
        }

        if (enabled != this.lastEnabled) {
            this.lastEnabled = enabled;
            this.subs[0] = I18n.translate(SUB_KEYS[0], enabled, total);
        }

        int p = Profiles.active();
        if (p != this.lastProfile) {
            this.lastProfile = p;
            String pn = p >= 0 && p < Profiles.LIST.size() ? Profiles.LIST.get(p).name : "-";
            this.subs[3] = I18n.translate(SUB_KEYS[3], pn);
        }

        long alloc = SystemInfo.allocatedMb();
        this.memLine = SystemInfo.formatMb(SystemInfo.usedMb()) + " / " + SystemInfo.formatMb(alloc);
        this.pctText = SystemInfo.usedPercent() + "%";
        long sys = SystemInfo.systemTotalMb();
        this.sysLine = sys > 0L
            ? I18n.translate("astralclient.home.allocatedOf", SystemInfo.formatMb(alloc), SystemInfo.formatMb(sys))
            : I18n.translate("astralclient.home.allocated", SystemInfo.formatMb(alloc));
    }

    private void go(Screen target) {
        if (!this.closing) {
            this.pending = target;
            this.pendingSet = true;
            this.startClose();
        }
    }

    private void closeAll() {
        if (!this.closing) {
            this.pending = null;
            this.pendingSet = true;
            this.startClose();
        }
    }

    private void startClose() {
        AstralConfig.save();
        this.closing = true;
        this.closeAt = System.currentTimeMillis();
        if (!this.animations()) {
            this.finishClose();
        }
    }

    private void finishClose() {
        if (this.client != null) {
            this.client.setScreen(this.pendingSet ? this.pending : this.parent);
        }
    }

    @Override
    public void render(int mouseX, int mouseY, float tickDelta) {
        if (this.client == null) {
            return;
        }

        int mx = Mouse.getX() * this.width / Math.max(1, this.client.width);
        int my = this.height - Mouse.getY() * this.height / Math.max(1, this.client.height) - 1;
        boolean scaled = this.ms.uiK < 0.999F || this.ms.uiK > 1.001F;
        if (scaled) {
            GlStateManager.pushMatrix();
            GlStateManager.scale(this.ms.uiK, this.ms.uiK, 1.0F);
            Res.override = this.ms.scaleInt;
            Res.overrideF = this.ms.scale;
        }

        try {
            this.renderInner(mx, my);
        } finally {
            Gfx.flush();
            if (scaled) {
                Res.override = 0;
                Res.overrideF = 0.0F;
                GlStateManager.popMatrix();
            }
        }
    }

    private void renderInner(int mx, int my) {
        this.beginFrame();
        this.anim.frame();
        this.refreshStats();
        long now = System.currentTimeMillis();
        float e;
        if (this.closing) {
            float p = 1.0F - (float)(now - this.closeAt) / Theme.EXIT_MS;
            if (!this.animations() || p <= 0.0F) {
                this.finishClose();
                return;
            }

            e = Anim.easeOut(p);
            mx = -10000;
            my = -10000;
        } else {
            e = this.animations() ? Anim.easeOut((float)(now - this.openedAt) / Theme.ENTER_MS) : 1.0F;
        }

        Gfx.alpha = e;
        AstralFont.setPixelScale(this.ms.scale);
        drawBackdrop(this.client, this.width, this.height);

        GlStateManager.disableDepthTest();
        GlStateManager.pushMatrix();
        float s = 0.975F + 0.025F * e;
        GlStateManager.translate(this.width / 2.0F, this.height / 2.0F, 0.0F);
        GlStateManager.scale(s, s, 1.0F);
        GlStateManager.translate(-this.width / 2.0F, -this.height / 2.0F, 0.0F);
        // map the mouse through the open scale too
        mx = Math.round(this.width / 2.0F + (mx - this.width / 2.0F) / s);
        my = Math.round(this.height / 2.0F + (my - this.height / 2.0F) / s);
        this.drawHeader();
        this.drawTiles(mx, my);
        this.drawActions(mx, my);
        this.drawCorners(mx, my);
        Gfx.flush();
        GlStateManager.popMatrix();
        GlStateManager.enableDepthTest();
        Gfx.alpha = 1.0F;
    }

    private float stagger(int i) {
        if (!this.animations()) {
            return 1.0F;
        }

        float t = (System.currentTimeMillis() - this.openedAt - i * 45.0F) / 260.0F;
        return Anim.easeOut(Math.max(0.0F, Math.min(1.0F, t)));
    }

    private String fit(String s, int w) {
        if (this.textRenderer.getStringWidth(s) <= w) {
            return s;
        }

        String c = this.fitCache.get(s);
        if (c == null) {
            c = this.textRenderer.trimToWidth(s, w - this.textRenderer.getStringWidth("\u2026")) + "\u2026";
            this.fitCache.put(s, c);
        }

        return c;
    }

    /** v1.1 backdrop shared by the home screen and the mod menu: deeper dim, soft vignette, faint accent glow from the top. */
    public static void drawBackdrop(net.minecraft.client.MinecraftClient mc, int w, int h) {
        float dim = Modules.MENU_BLUR.isEnabled() ? (float)(Modules.MENU_BLUR.dim.get() / 100.0) : 0.6F;
        if (mc.world == null) {
            Gfx.vGradient(0, 0, w, h, 0xFF0D0E13, 0xFF08090C);
        } else {
            Gfx.vGradient(0, 0, w, h, Ui.alpha(0x0A0B0F, Math.min(1.0F, dim * 0.95F + 0.05F)), Ui.alpha(0x0A0B0F, Math.min(1.0F, dim * 1.2F + 0.1F)));
        }

        float cx = w / 2.0F;
        float cy = h / 2.0F;
        float diag = (float)Math.sqrt(cx * cx + cy * cy);
        Vec.ring(cx, cy, diag * 0.45F, diag * 1.05F, 0.0F, 360.0F, 0x00000000, 0x8C000000);
        Vec.ring(cx, -cy * 0.35F, 0.0F, diag * 0.85F, 0.0F, 360.0F, Vec.withAlpha(Theme.ACCENT, 0.10F), 0x00000000);
    }

    /** The white ASTRAL CLIENT wordmark, 12 units tall, drawn 1:1 from the texture made for the current pixel scale. */
    public static void wordmark(float x, float y, float pixelScale) {
        int k = Math.max(1, Math.min(6, Math.round(pixelScale)));
        int tw = WORDMARK_W[k];
        int th = 12 * k;
        Gfx.flush();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0.0F);
        GlStateManager.scale(1.0F / k, 1.0F / k, 1.0F);
        Gfx.texture(WORDMARK[k], 0, 0, tw, th);
        GlStateManager.popMatrix();
    }

    public static float wordmarkWidth() {
        return 12.0F * 589.0F / 72.0F;
    }

    private void drawHeader() {
        float st = this.stagger(0);
        float base = Gfx.alpha;
        Gfx.alpha = base * st;
        int y = this.ly + Math.round((1.0F - st) * 6.0F);
        wordmark(Math.round((this.width - wordmarkWidth()) / 2.0F), y, this.ms.scale);
        Gfx.centered(this.textRenderer, this.welcome, this.width / 2, y + 20, Theme.MUTED, false);
        Gfx.alpha = base;
    }

    private void drawTiles(int mx, int my) {
        int y0 = this.ly + HEAD_H + 32;
        int acc = Theme.ACCENT;
        float base = Gfx.alpha;
        for (int i = 0; i < TILES; i++) {
            float st = this.stagger(1 + i);
            int x = this.lx + i * (TILE_W + GAP);
            boolean hov = Ui.inside(mx, my, x, y0, TILE_W, TILE_H);
            float h = this.animations() ? this.anim.approach(this.tileKeys[i], hov ? 1.0F : 0.0F, 14.0F) : (hov ? 1.0F : 0.0F);
            float press = hov && this.mouseDown ? 1.0F : 0.0F;
            float y = y0 + (1.0F - st) * 10.0F - 3.0F * h + press;
            Gfx.alpha = base * st;
            Vec.softShadow(x, y, x + TILE_W, y + TILE_H, Vec.R_GLASS, 10.0F + 4.0F * h, 4.0F + 2.0F * h, 0x66000000);
            if (h > 0.01F) {
                Vec.softShadow(x, y, x + TILE_W, y + TILE_H, Vec.R_GLASS, 9.0F, 2.0F, Vec.withAlpha(acc, 0.22F * h));
            }

            Vec.glass(x, y, x + TILE_W, y + TILE_H, Vec.R_GLASS, h, Vec.withAlpha(acc, 0.55F));
            if (press > 0.0F) {
                Vec.rrect(x, y, x + TILE_W, y + TILE_H, Vec.R_GLASS, 0x22000000);
            }

            float icx = x + PAD + ICON_D / 2.0F;
            float icy = y + PAD + ICON_D / 2.0F;
            Vec.circle(icx, icy, ICON_D / 2.0F, Vec.withAlpha(acc, 0.14F + 0.10F * h));
            Vec.ring(icx, icy, ICON_D / 2.0F - 1.0F, ICON_D / 2.0F, 0.0F, 360.0F, Vec.withAlpha(acc, 0.30F + 0.25F * h));
            if (i != 3 || !this.drawFace(Math.round(icx) - 8, Math.round(icy) - 8, 16)) {
                Vec.icon(ICONS[i], icx - 9.0F, icy - 9.0F, 18.0F, Ui.lerp(Ui.lerp(acc, 0xFFFFFFFF, 0.35F), 0xFFFFFFFF, h * 0.5F));
            }

            if (h > 0.02F) {
                float off = 3.0F * (1.0F - h);
                Vec.icon(Vec.I_NEXT, x + TILE_W - PAD - 10 - off, y + PAD + 3.0F, 10.0F, Vec.withAlpha(Ui.lerp(Theme.MUTED, 0xFFFFFFFF, h), h));
            }

            int ty = Math.round(y) + TILE_H - PAD - 9 - 6 - 9;
            Gfx.text(this.textRenderer, this.fit(this.titles[i], TILE_W - PAD * 2), x + PAD, ty, Theme.TEXT, false);
            String sub = this.subs[i] == null ? "" : this.subs[i];
            Gfx.text(this.textRenderer, this.fit(sub, TILE_W - PAD * 2), x + PAD, ty + 15, Ui.lerp(Theme.MUTED, 0xFFB4B9C6, h), false);
            this.hit(x, y0, TILE_W, TILE_H, this.tileActions[i]);
        }

        Gfx.alpha = base;
    }

    /** Player face from the loaded skin (in a world); false when there is no player. */
    private boolean drawFace(int x, int y, int size) {
        if (this.client == null || this.client.player == null || Gfx.alpha < 0.05F) {
            return false;
        }

        try {
            // yarn 1.8.9 build 604: getCapeId() is the skin getter (see MiniMe)
            Identifier skin = this.client.player.getCapeId();
            if (skin == null) {
                return false;
            }

            Gfx.flush();
            this.client.getTextureManager().bindTexture(skin);
            GlStateManager.enableBlend();
            GlStateManager.color(1.0F, 1.0F, 1.0F, Gfx.alpha);
            DrawableHelper.drawTexture(x, y, 8.0F, 8.0F, 8, 8, size, size, 64.0F, 64.0F);
            DrawableHelper.drawTexture(x, y, 40.0F, 8.0F, 8, 8, size, size, 64.0F, 64.0F);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private void drawActions(int mx, int my) {
        float st = this.stagger(5);
        float base = Gfx.alpha;
        Gfx.alpha = base * st;
        int y = this.ly + HEAD_H + 32 + TILE_H + 32 + Math.round((1.0F - st) * 6.0F);
        String label = "\u00a7l" + this.editHud;
        int lab = this.textRenderer.getStringWidth(label);
        int ew = 20 + 12 + 6 + lab + 22;
        int x = (this.width - ew) / 2;
        boolean eh = Ui.inside(mx, my, x, y, ew, BTN_H);
        float hv = this.animations() ? this.anim.approach(this.editAction, eh ? 1.0F : 0.0F, Theme.MOTION) : (eh ? 1.0F : 0.0F);
        float pr = eh && this.mouseDown ? 1.0F : 0.0F;
        int acc = Theme.ACCENT;
        float r = BTN_H / 2.0F;
        Vec.softShadow(x, y, x + ew, y + BTN_H, r, 8.0F, 3.0F, Vec.withAlpha(acc, 0.20F + 0.25F * hv));
        int fill = Ui.lerp(Ui.lerp(acc, Ui.lerp(acc, 0xFFFFFFFF, 0.14F), hv), Ui.lerp(acc, 0xFF000000, 0.15F), pr);
        Vec.rrect(x, y, x + ew, y + BTN_H, r, fill);
        Vec.rrect(x, y, x + ew, y + BTN_H / 2.0F + 2.0F, r, 0x22FFFFFF, 0x00FFFFFF);
        Vec.icon(Vec.I_HUD, x + 20, y + (BTN_H - 12) / 2.0F, 12.0F, Theme.ON_ACCENT);
        Gfx.text(this.textRenderer, label, x + 20 + 12 + 6, y + (BTN_H - 9) / 2 + 1, Theme.ON_ACCENT, false);
        this.hit(x, y, ew, BTN_H, this.editAction);
        Gfx.alpha = base;
    }

    private void drawCorners(int mx, int my) {
        float st = this.stagger(6);
        float base = Gfx.alpha;
        Gfx.alpha = base * st;
        int m = 16;
        // memory pill, bottom-left: chip icon, used / allocated, a slim usage bar; hover shows system RAM above it
        int ph = 20;
        int py = this.height - m - ph;
        int px = m;
        int tw = this.textRenderer.getStringWidth(this.memLine);
        int barW = 28;
        int pw = 27 + tw + 9 + barW + 10;
        boolean mh = Ui.inside(mx, my, px, py, pw, ph);
        float hm = this.animations() ? this.anim.approach(this.kMem, mh ? 1.0F : 0.0F, Theme.MOTION) : (mh ? 1.0F : 0.0F);
        Vec.rrect(px, py, px + pw, py + ph, ph / 2.0F, Ui.lerp(0x8C12141B, 0xB31A1D26, hm));
        Vec.rborder(px, py, px + pw, py + ph, ph / 2.0F, 1.0F, Vec.GLASS_EDGE);
        Vec.icon(Vec.I_CHIP, px + 9, py + 4, 12.0F, Theme.MUTED);
        Gfx.text(this.textRenderer, this.memLine, px + 27, py + 6, Ui.lerp(Theme.MUTED, Theme.TEXT, hm), false);
        int pct = SystemInfo.usedPercent();
        int col = pct >= 92 ? Theme.DANGER : (pct >= 80 ? Theme.WARNING : Theme.ACCENT);
        int bx = px + 27 + tw + 9;
        int by = py + ph / 2 - 1;
        Vec.rrect(bx, by, bx + barW, by + 3, 1.5F, 0x24FFFFFF);
        Vec.rrect(bx, by, bx + Math.max(3, barW * Math.min(100, pct) / 100), by + 3, 1.5F, col);
        this.hit(px, py, pw, ph, this.noop);
        if (hm > 0.02F) {
            float a2 = Gfx.alpha;
            Gfx.alpha = a2 * hm;
            Gfx.text(this.textRenderer, this.sysLine + "  \u00b7  " + pct + "%", px + 4, py - 14, Theme.MUTED, false);
            Gfx.alpha = a2;
        }

        // bottom-right: version (faint) and a small Report a bug link
        int lw2 = 12 + 5 + this.textRenderer.getStringWidth(this.bug);
        int lx2 = this.width - m - 8 - lw2;
        boolean bh = Ui.inside(mx, my, lx2 - 8, py, lw2 + 16, ph);
        float hb = this.animations() ? this.anim.approach(this.kBug, bh ? 1.0F : 0.0F, Theme.MOTION) : (bh ? 1.0F : 0.0F);
        if (hb > 0.01F) {
            Vec.rrect(lx2 - 8, py, lx2 + lw2 + 8, py + ph, ph / 2.0F, Vec.withAlpha(0x14FFFFFF, hb));
        }

        int bc = Ui.lerp(Theme.FAINT, Theme.TEXT, hb);
        Vec.icon(Vec.I_BUG, lx2, py + 4, 12.0F, bc);
        Gfx.text(this.textRenderer, this.bug, lx2 + 17, py + 6, bc, false);
        this.hit(lx2 - 8, py, lw2 + 16, ph, this.bugAction);
        int vw = this.textRenderer.getStringWidth(this.versionText);
        Gfx.text(this.textRenderer, this.versionText, lx2 - 8 - 12 - vw, py + 6, 0xFF4A4F5C, false);
        // close, top-right
        int s = 22;
        int cx = this.width - s - m + 4;
        int cy = m - 4;
        boolean ch = Ui.inside(mx, my, cx, cy, s, s);
        float hc = this.animations() ? this.anim.approach(this.kClose, ch ? 1.0F : 0.0F, Theme.MOTION) : (ch ? 1.0F : 0.0F);
        if (hc > 0.01F) {
            Vec.circle(cx + s / 2.0F, cy + s / 2.0F, s / 2.0F, Vec.withAlpha(0x1AFFFFFF, hc));
        }

        Vec.icon(Vec.I_CLOSE, cx + (s - 10) / 2.0F, cy + (s - 10) / 2.0F, 10.0F, Ui.lerp(Theme.FAINT, Theme.TEXT, hc));
        this.hit(cx, cy, s, s, this.closeAction);
        Gfx.alpha = base;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (this.closing || this.client == null) {
            return;
        }

        // the hit regions live in the scaled + open-animated space: map the raw mouse the same way as render()
        int mx = Mouse.getX() * this.width / Math.max(1, this.client.width);
        int my = this.height - Mouse.getY() * this.height / Math.max(1, this.client.height) - 1;
        this.clickHits(mx, my, button);
    }

    @Override
    protected void keyPressed(char id, int code) {
        if (this.closing) {
            return;
        }

        if (code == 1 || code != 0 && code == AstralClient.MENU_KEY.getCode()) {
            this.closeAll();
        } else if (code >= 2 && code <= 5) {
            // number row 1..4 (still works, no longer advertised on screen)
            this.tileActions[code - 2].run();
        } else if (code == 18) {
            // E: edit HUD layout
            this.editAction.run();
        }
    }

    @Override
    public void removed() {
        super.removed();
        Res.override = 0;
        Res.overrideF = 0.0F;
    }
}
