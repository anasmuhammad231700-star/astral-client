package com.astralclient.screen;

import com.astralclient.AstralClient;
import com.astralclient.config.AstralConfig;
import com.astralclient.config.ClientSettings;
import com.astralclient.config.Profiles;
import com.astralclient.module.Module;
import com.astralclient.module.Modules;
import com.astralclient.util.Anim;
import com.astralclient.util.MenuScale;
import com.astralclient.util.Notice;
import com.astralclient.util.SystemInfo;
import com.astralclient.util.Ui;
import com.astralclient.util.UiFont;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

/**
 * Right-Shift home screen (v1.1 "home" redesign): wordmark header, four glass cards (Mods, Cosmetics, Settings,
 * Profile), one primary action (Edit HUD layout), a memory pill bottom-left and a small Report-a-bug link
 * bottom-right. Text uses the smooth UI font (util/UiFont). Layout sits on an 8-unit spacing grid and is drawn
 * in its own scale space (MenuScale) so it stays crisp on every GUI scale.
 */
public class HomeScreen extends AstralScreen {
   private static final int TILE_W = 140;
   private static final int TILE_H = 116;
   private static final int GAP = 16;
   private static final int TILES = 4;
   private static final int PAD = 16;
   private static final int ICON_D = 36;
   private static final int BTN_H = 28;
   /** wordmark (12) + 8 + welcome line (9) */
   private static final int HEAD_H = 29;
   private static final int[] ICONS = new int[]{Ui.I_GRID, Ui.I_SHIRT, Ui.I_SLIDERS, Ui.I_USER};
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
   private float S = 1.0F;
   private int lx;
   private int ly;
   private int lw;
   private final float[] tileHover = new float[TILES];
   private final Component[] titles = new Component[TILES];
   private final String[] subs = new String[TILES];
   private final Runnable[] tileActions = new Runnable[TILES];
   private String welcome = "";
   private Component editHudLabel;
   private String bugLabel = "";
   private float hEdit;
   private float hBug;
   private float hClose;
   private float hMem;
   private final Runnable editAction = () -> this.go(new HudEditorScreen(this));
   private final Runnable bugAction = () -> this.go(new BugReportScreen(this));
   private final Runnable closeAction = this::closeAll;
   private final Runnable noop = () -> {
   };
   private String memLine = "";
   private String sysLine = "";
   private String versionText = "";
   private long statsAt;
   private int lastEnabled = -1;
   private int lastProfile = -2;
   private long openedNs;

   public HomeScreen(Screen parent) {
      super(Component.translatable("astralclient.home.title"), true);
      this.parent = parent;
      this.tileActions[0] = () -> this.go(new AstralMenuScreen(this, AstralMenuScreen.Tab.MODS));
      this.tileActions[1] = () -> this.go(new AstralMenuScreen(this, AstralMenuScreen.Tab.COSMETICS));
      this.tileActions[2] = () -> this.go(new AstralMenuScreen(this, AstralMenuScreen.Tab.SETTINGS));
      this.tileActions[3] = () -> this.go(new AstralMenuScreen(this, AstralMenuScreen.Tab.SETTINGS));
   }

   @Override
   protected void init() {
      Minecraft mc = Minecraft.getInstance();
      var win = mc.getWindow();
      this.ms.compute(win.getWidth(), win.getHeight(), win.getGuiScaledWidth(), win.getGuiScaledHeight(), 640, 380, 640, 330);
      this.width = this.ms.width;
      this.height = this.ms.height;
      this.lw = TILE_W * TILES + GAP * (TILES - 1);
      this.lx = (this.width - this.lw) / 2;
      int contentH = HEAD_H + 32 + TILE_H + 32 + BTN_H;
      // optically a touch above centre
      this.ly = Math.max(16, (this.height - contentH) / 2 - 12);
      this.editHudLabel = UiFont.semi(Component.translatable("astralclient.menu.editHudLayout"));
      this.bugLabel = I18n.get("astralclient.menu.reportBug");
      String name = mc.getUser() != null ? mc.getUser().getName() : "";
      this.welcome = I18n.get("astralclient.home.welcome", name);
      this.versionText = "v" + AstralClient.VERSION + "  ·  " + SharedConstants.getCurrentVersion().name();
      for (int i = 0; i < TILES; i++) {
         this.titles[i] = UiFont.semi(I18n.get(TITLE_KEYS[i]));
      }

      if (!name.isEmpty()) {
         this.titles[3] = UiFont.semi(name);
      }

      this.subs[1] = I18n.get(SUB_KEYS[1]);
      this.subs[2] = I18n.get(SUB_KEYS[2]);
      this.lastEnabled = -1;
      this.lastProfile = -2;
      this.statsAt = 0L;
      this.fitCache.clear();
      if (this.openedNs == 0L || this.isClosing()) {
         // first open, or shown again after a tile/back navigation: fresh entrance, no pending target
         this.restartOpenAnim();
         this.openedNs = System.nanoTime();
         this.pending = null;
         this.pendingSet = false;
      }
   }

   private void refreshStats() {
      long now = System.nanoTime();
      if (now - this.statsAt < 500_000_000L && this.lastEnabled >= 0) {
         return;
      }

      this.statsAt = now;
      int enabled = 0;
      int total = 0;
      for (Module m : Modules.ALL) {
         total++;
         if (m.isEnabled()) {
            enabled++;
         }
      }

      if (enabled != this.lastEnabled) {
         this.lastEnabled = enabled;
         this.subs[0] = I18n.get(SUB_KEYS[0], enabled, total);
      }

      int p = Profiles.active();
      if (p != this.lastProfile) {
         this.lastProfile = p;
         String pn = p >= 0 && p < Profiles.LIST.size() ? Profiles.LIST.get(p).name : "-";
         this.subs[3] = I18n.get(SUB_KEYS[3], pn);
      }

      long used = SystemInfo.usedMb();
      long alloc = SystemInfo.allocatedMb();
      this.memLine = SystemInfo.formatMb(used) + " / " + SystemInfo.formatMb(alloc);
      long sys = SystemInfo.systemTotalMb();
      this.sysLine = sys > 0L
         ? I18n.get("astralclient.home.allocatedOf", SystemInfo.formatMb(alloc), SystemInfo.formatMb(sys))
         : I18n.get("astralclient.home.allocated", SystemInfo.formatMb(alloc));
   }

   /** Fade out, then switch to the target screen (the target fades itself in). */
   private void go(Screen target) {
      if (!this.isClosing()) {
         AstralConfig.save();
         this.pending = target;
         this.pendingSet = true;
         this.startClose();
      }
   }

   private void closeAll() {
      this.pending = null;
      this.pendingSet = true;
      this.startClose();
   }

   @Override
   protected void finishClose() {
      AstralConfig.save();
      if (this.minecraft != null) {
         this.minecraft.gui.setScreen(this.pendingSet ? this.pending : this.parent);
      }
   }

   @Override
   public void onClose() {
      this.closeAll();
   }

   @Override
   protected float openScale() {
      return 0.975F + 0.025F * this.openEase;
   }

   @Override
   public void render(GuiGraphicsExtractor ctx, int rawMx, int rawMy, float delta) {
      if (!this.beginFrame()) {
         this.finishClose();
         return;
      }

      this.hits.clear();
      this.refreshStats();
      UiFont.setPixelScale((float)(this.ms.uiK * Minecraft.getInstance().getWindow().getGuiScale()));
      Ui.alpha = this.openEase;
      this.drawBackdrop(ctx, delta);
      float cx = this.width / 2.0F;
      float cy = this.height / 2.0F;
      float sc = this.openScale();
      this.S = sc * this.ms.uiK;
      int mx = (int)Math.floor(cx + (rawMx - this.ms.gcx) / this.S);
      int my = (int)Math.floor(cy + (rawMy - this.ms.gcy) / this.S);
      if (this.isClosing()) {
         mx = -10000;
         my = -10000;
      }

      Matrix3x2fStack pose = ctx.pose();
      pose.pushMatrix();
      pose.translate(this.ms.gcx, this.ms.gcy);
      pose.scale(this.S, this.S);
      pose.translate(-cx, -cy);
      this.drawHeader(ctx);
      this.drawTiles(ctx, mx, my);
      this.drawActions(ctx, mx, my);
      this.drawCorners(ctx, mx, my);
      Notice.render(ctx, this.font, this.width / 2, 10);
      pose.popMatrix();
      Ui.alpha = 1.0F;
   }

   /** 0..1 staggered entrance for element i (45 ms apart, 260 ms each, ease-out cubic); 1 when animations are off. */
   private float stagger(int i) {
      if (!animationsOn()) {
         return 1.0F;
      }

      float t = (System.nanoTime() - this.openedNs) / 1.0E6F - i * 45.0F;
      return Anim.easeOutCubic(Anim.clamp01(t / 260.0F));
   }

   private void drawHeader(GuiGraphicsExtractor ctx) {
      float st = this.stagger(0);
      float base = Ui.alpha;
      Ui.alpha = base * st;
      int y = this.ly + Math.round((1.0F - st) * 6.0F);
      float ww = Ui.wordmarkWidth(Ui.WORDMARK_H);
      Ui.wordmark(ctx, Math.round((this.width - ww) / 2.0F), y, Ui.WORDMARK_H, 0xFFFFFFFF);
      Ui.centered(ctx, this.font, this.welcome, this.width / 2, y + 20, Ui.DS_MUTED, false);
      Ui.alpha = base;
   }

   private void drawTiles(GuiGraphicsExtractor ctx, int mx, int my) {
      int y0 = this.ly + HEAD_H + 32;
      int acc = Ui.accent();
      float base = Ui.alpha;
      for (int i = 0; i < TILES; i++) {
         float st = this.stagger(1 + i);
         int x = this.lx + i * (TILE_W + GAP);
         boolean hov = Ui.inside(mx, my, x, y0, TILE_W, TILE_H);
         this.tileHover[i] = animationsOn() ? Anim.approach(this.tileHover[i], hov ? 1.0F : 0.0F, 14.0F, this.dt) : (hov ? 1.0F : 0.0F);
         float h = this.tileHover[i];
         float press = this.pressed(hov);
         // entrance rise + hover lift (pressed settles back down)
         float y = y0 + (1.0F - st) * 10.0F - 3.0F * h + 1.0F * press;
         Ui.alpha = base * st;
         Ui.softShadow(ctx, x, y, x + TILE_W, y + TILE_H, Ui.R_GLASS, 10.0F + 4.0F * h, 4.0F + 2.0F * h, 0x66000000);
         if (h > 0.01F) {
            // accent glow behind the card
            Ui.softShadow(ctx, x, y, x + TILE_W, y + TILE_H, Ui.R_GLASS, 9.0F, 2.0F, Ui.withAlpha(acc, 0.22F * h));
         }

         Ui.glass(ctx, x, y, x + TILE_W, y + TILE_H, Ui.R_GLASS, h, Ui.withAlpha(acc, 0.55F));
         if (press > 0.0F) {
            Ui.rrect(ctx, x, y, x + TILE_W, y + TILE_H, Ui.R_GLASS, 0x22000000);
         }

         // icon in an accent-tinted circle
         float icx = x + PAD + ICON_D / 2.0F;
         float icy = y + PAD + ICON_D / 2.0F;
         Ui.circle(ctx, icx, icy, ICON_D / 2.0F, Ui.withAlpha(acc, 0.14F + 0.10F * h));
         Ui.ring(ctx, icx, icy, ICON_D / 2.0F - 1.0F, ICON_D / 2.0F, 0.0F, 360.0F, Ui.withAlpha(acc, 0.30F + 0.25F * h));
         if (!(i == 3 && this.drawFace(ctx, Math.round(icx) - 8, Math.round(icy) - 8, 16))) {
            Ui.icon(ctx, ICONS[i], icx - 9.0F, icy - 9.0F, 18.0F, Ui.lerp(Ui.lerp(acc, 0xFFFFFFFF, 0.35F), 0xFFFFFFFF, h * 0.5F));
         }

         // arrow fades in top-right on hover and slides a touch
         if (h > 0.02F) {
            float off = 3.0F * (1.0F - h);
            Ui.icon(ctx, Ui.I_NEXT, x + TILE_W - PAD - 10 - off, y + PAD + 3.0F, 10.0F, Ui.withAlpha(Ui.lerp(Ui.DS_MUTED, 0xFFFFFFFF, h), h));
         }

         int ty = Math.round(y) + TILE_H - PAD - 9 - 6 - 9;
         Ui.text(ctx, this.font, this.fitC(this.titles[i], TILE_W - PAD * 2), x + PAD, ty, Ui.DS_TEXT, false);
         String sub = this.subs[i] == null ? "" : this.subs[i];
         Ui.text(ctx, this.font, this.fit(sub, TILE_W - PAD * 2), x + PAD, ty + 15, Ui.lerp(Ui.DS_MUTED, 0xFFB4B9C6, h), false);
         this.hit(x, y0, TILE_W, TILE_H, this.tileActions[i]);
      }

      Ui.alpha = base;
   }

   /** Player face from the skin (in a world), false when no player is loaded. */
   private boolean drawFace(GuiGraphicsExtractor ctx, int x, int y, int size) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || Ui.alpha < 0.05F) {
         return false;
      }

      try {
         net.minecraft.client.gui.components.PlayerFaceExtractor.extractRenderState(ctx, mc.player.getSkin(), x, y, size);
         return true;
      } catch (Throwable t) {
         return false;
      }
   }

   private final java.util.Map<Object, Object> fitCache = new java.util.HashMap<>();

   private String fit(String s, int w) {
      if (this.font.width(s) <= w) {
         return s;
      }

      Object c = this.fitCache.get(s);
      if (c == null) {
         c = this.font.plainSubstrByWidth(s, w - this.font.width("…")) + "…";
         this.fitCache.put(s, c);
      }

      return (String)c;
   }

   private Component fitC(Component s, int w) {
      if (this.font.width(s) <= w) {
         return s;
      }

      Object c = this.fitCache.get(s);
      if (c == null) {
         c = UiFont.semi(this.font.plainSubstrByWidth(s.getString(), w - this.font.width("…") - 2) + "…");
         this.fitCache.put(s, c);
      }

      return (Component)c;
   }

   private void drawActions(GuiGraphicsExtractor ctx, int mx, int my) {
      float st = this.stagger(5);
      float base = Ui.alpha;
      Ui.alpha = base * st;
      int y = this.ly + HEAD_H + 32 + TILE_H + 32 + Math.round((1.0F - st) * 6.0F);
      int lab = this.font.width(this.editHudLabel);
      int ew = 20 + 12 + 6 + lab + 22;
      int x = (this.width - ew) / 2;
      boolean eh = Ui.inside(mx, my, x, y, ew, BTN_H);
      this.hEdit = this.ease(this.hEdit, eh);
      float pr = this.pressed(eh);
      int acc = Ui.accent();
      float r = BTN_H / 2.0F;
      Ui.softShadow(ctx, x, y, x + ew, y + BTN_H, r, 8.0F, 3.0F, Ui.withAlpha(acc, 0.20F + 0.25F * this.hEdit));
      int fill = Ui.lerp(Ui.lerp(acc, Ui.lerp(acc, 0xFFFFFFFF, 0.14F), this.hEdit), Ui.lerp(acc, 0xFF000000, 0.15F), pr);
      Ui.rrect(ctx, x, y, x + ew, y + BTN_H, r, fill);
      Ui.rrect(ctx, x, y, x + ew, y + BTN_H / 2.0F + 2.0F, r, 0x22FFFFFF, 0x00FFFFFF);
      int onAcc = Ui.onColor(acc);
      Ui.icon(ctx, Ui.I_HUD, x + 20, y + (BTN_H - 12) / 2.0F, 12.0F, onAcc);
      Ui.text(ctx, this.font, this.editHudLabel, x + 20 + 12 + 6, y + (BTN_H - 9) / 2 + 1, onAcc, false);
      this.hit(x, y, ew, BTN_H, this.editAction);
      Ui.alpha = base;
   }

   private void drawCorners(GuiGraphicsExtractor ctx, int mx, int my) {
      float st = this.stagger(6);
      float base = Ui.alpha;
      Ui.alpha = base * st;
      int m = 16;
      // memory pill, bottom-left: chip icon, used / allocated, a slim usage bar; hover shows system RAM above it
      int ph = 20;
      int py = this.height - m - ph;
      int px = m;
      int tw = this.font.width(this.memLine);
      int barW = 28;
      int pw = 27 + tw + 9 + barW + 10;
      boolean mh = Ui.inside(mx, my, px, py, pw, ph);
      this.hMem = this.ease(this.hMem, mh);
      Ui.rrect(ctx, px, py, px + pw, py + ph, ph / 2.0F, Ui.lerp(0x8C12141B, 0xB31A1D26, this.hMem));
      Ui.rborder(ctx, px, py, px + pw, py + ph, ph / 2.0F, 1.0F, Ui.GLASS_EDGE);
      Ui.icon(ctx, Ui.I_CHIP, px + 9, py + 4, 12.0F, Ui.DS_MUTED);
      Ui.text(ctx, this.font, this.memLine, px + 27, py + 6, Ui.lerp(Ui.DS_MUTED, Ui.DS_TEXT, this.hMem), false);
      int pct = SystemInfo.usedPercent();
      int col = pct >= 92 ? Ui.DS_DANGER : (pct >= 80 ? Ui.DS_WARNING : Ui.accent());
      int bx = px + 27 + tw + 9;
      int by = py + ph / 2 - 1;
      Ui.rrect(ctx, bx, by, bx + barW, by + 3, 1.5F, 0x24FFFFFF);
      Ui.rrect(ctx, bx, by, bx + Math.max(3, barW * Math.min(100, pct) / 100), by + 3, 1.5F, col);
      this.hit(px, py, pw, ph, this.noop);
      if (this.hMem > 0.02F) {
         float a2 = Ui.alpha;
         Ui.alpha = a2 * this.hMem;
         Ui.text(ctx, this.font, this.sysLine + "  ·  " + pct + "%", px + 4, py - 14, Ui.DS_MUTED, false);
         Ui.alpha = a2;
      }

      // bottom-right: version (faint) and a small Report a bug link
      int lw2 = 12 + 5 + this.font.width(this.bugLabel);
      int lx2 = this.width - m - 8 - lw2;
      int ly2 = py;
      boolean bh = Ui.inside(mx, my, lx2 - 8, ly2, lw2 + 16, ph);
      this.hBug = this.ease(this.hBug, bh);
      if (this.hBug > 0.01F) {
         Ui.rrect(ctx, lx2 - 8, ly2, lx2 + lw2 + 8, ly2 + ph, ph / 2.0F, Ui.withAlpha(0x14FFFFFF, this.hBug));
      }

      int bc = Ui.lerp(Ui.DS_FAINT, Ui.DS_TEXT, this.hBug);
      Ui.icon(ctx, Ui.I_BUG, lx2, ly2 + 4, 12.0F, bc);
      Ui.text(ctx, this.font, this.bugLabel, lx2 + 17, ly2 + 6, bc, false);
      this.hit(lx2 - 8, ly2, lw2 + 16, ph, this.bugAction);
      int vw = this.font.width(this.versionText);
      Ui.text(ctx, this.font, this.versionText, lx2 - 8 - 12 - vw, ly2 + 6, 0xFF4A4F5C, false);
      // close, top-right
      int s = 22;
      int cx = this.width - s - m + 4;
      int cy = m - 4;
      boolean ch = Ui.inside(mx, my, cx, cy, s, s);
      this.hClose = this.ease(this.hClose, ch);
      if (this.hClose > 0.01F) {
         Ui.circle(ctx, cx + s / 2.0F, cy + s / 2.0F, s / 2.0F, Ui.withAlpha(0x1AFFFFFF, this.hClose));
      }

      Ui.icon(ctx, Ui.I_CLOSE, cx + (s - 10) / 2.0F, cy + (s - 10) / 2.0F, 10.0F, Ui.lerp(Ui.DS_FAINT, Ui.DS_TEXT, this.hClose));
      this.hit(cx, cy, s, s, this.closeAction);
      Ui.alpha = base;
   }

   /** Dev screenshots only: GUI-space centre of card i (HomeShots moves the cursor there for the hover shot). */
   public double[] tileCenterGui(int i) {
      double x = this.lx + i * (TILE_W + GAP) + TILE_W / 2.0;
      double y = this.ly + HEAD_H + 32 + TILE_H / 2.0;
      return new double[]{this.ms.gcx + (x - this.width / 2.0) * this.ms.uiK, this.ms.gcy + (y - this.height / 2.0) * this.ms.uiK};
   }

   private float ease(float cur, boolean hover) {
      float t = hover ? 1.0F : 0.0F;
      return animationsOn() ? Anim.approach(cur, t, Ui.SPEED, this.dt) : t;
   }

   private double toX(double raw) {
      return this.width / 2.0F + (raw - this.ms.gcx) / this.S;
   }

   private double toY(double raw) {
      return this.height / 2.0F + (raw - this.ms.gcy) / this.S;
   }

   @Override
   public boolean mouseClicked(double mx, double my, int button) {
      if (this.isClosing()) {
         return true;
      }

      return this.clickHits(this.toX(mx), this.toY(my), button) || super.mouseClicked(mx, my, button);
   }

   @Override
   public boolean keyPressed(int key, int scanCode, int modifiers) {
      if (this.isClosing()) {
         return true;
      }

      if (key == 256 || this.currentKeyEvent() != null && ClientSettings.MENU_KEY.matches(this.currentKeyEvent())) {
         this.closeAll();
         return true;
      }

      if (key >= 49 && key <= 52) {
         // 1-4 still open the cards (no longer advertised on screen)
         this.tileActions[key - 49].run();
         return true;
      }

      if (key == 69) {
         // E: edit HUD layout
         this.editAction.run();
         return true;
      }

      return super.keyPressed(key, scanCode, modifiers);
   }
}
