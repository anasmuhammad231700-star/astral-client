package com.astralclient.screen;

// Shared source (v1.5): ported from 1.21.11 onto the 1.8.9 gui/ stand-ins; layout, motion and behaviour identical.
import com.astralclient.gui.Anim;
import com.astralclient.gui.Component;
import com.astralclient.gui.GuiGraphics;
import com.astralclient.gui.I18n;
import com.astralclient.gui.Matrix3x2fStack;
import com.astralclient.gui.RenderPipelines;
import com.astralclient.gui.Ui;
import com.astralclient.gui.UiFont;
import com.astralclient.gui.MenuScale;
import com.astralclient.gui.MenuBackground;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.Identifier;

import com.astralclient.AstralClient;
import com.astralclient.config.AstralConfig;
import com.astralclient.config.ClientSettings;

/**
 * v1.5 Astral main menu (replaces the vanilla title screen when "Astral main menu" is on and the background is not
 * "Vanilla panorama"). Same layout and behaviour on 1.8.9 / 1.21.11 / 26.4: chosen background with slow drift +
 * parallax, left reading scrim, wordmark, glass buttons (Singleplayer, Multiplayer, Mods, Options, Quit), Astral menu
 * and background picker in the corners. The picker saves the choice at once (client setting menuBackground).
 */
public class AstralTitleScreen extends AstralUiScreen {
   private static final int BTN_W = 220;
   private static final int BTN_H = 26;
   private static final int GAP = 6;
   private static final int[] ICONS = {Ui.I_USER, Ui.I_SERVER, Ui.I_GRID, Ui.I_GEAR, Ui.I_CLOSE};
   private final MenuScale ms = new MenuScale();
   private final Component[] labels = new Component[5];
   private final Runnable[] actions = new Runnable[5];
   private final float[] hover = new float[5];
   private final float[] thumbHover = new float[MenuBackground.IDS.length];
   private final Runnable[] pickActions = new Runnable[MenuBackground.IDS.length];
   private final String[] bgNames = new String[MenuBackground.IDS.length];
   private final Runnable togglePicker = () -> this.pickerOpen = !this.pickerOpen;
   private final Runnable openAstral = () -> MinecraftClient.getInstance().setScreen(com.astralclient.util.MenuKeyGuard.create(this));
   private boolean pickerOpen;
   private float pickerAnim;
   private float hChip;
   private float hAstral;
   private long openedNs;
   private float S = 1.0F;
   private int colX;
   private int colY;
   private String versionText = "";
   private String mcText = "";
   private String userText = "";
   private String bgWord = "";
   private String copyright = "";
   private String subtitle = "";

   public AstralTitleScreen() {
      super(Component.literal("Astral Client"), true);
      this.actions[0] = () -> MinecraftClient.getInstance().setScreen(new net.minecraft.client.gui.screen.world.SelectWorldScreen(this));
      this.actions[1] = () -> MinecraftClient.getInstance().setScreen(new net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen(this));
      this.actions[2] = () -> MinecraftClient.getInstance().setScreen(new AstralModListScreen(this));
      this.actions[3] = () -> MinecraftClient.getInstance().setScreen(new net.minecraft.client.gui.screen.SettingsScreen(this, MinecraftClient.getInstance().options));
      this.actions[4] = () -> MinecraftClient.getInstance().scheduleStop();
      for (int i = 0; i < this.pickActions.length; i++) {
         final int idx = i;
         this.pickActions[i] = () -> this.pick(idx);
      }
   }

   private void pick(int idx) {
      ClientSettings.menuBackground.setIndex(idx);
      AstralConfig.save();
      // v1.6.2: "Vanilla panorama" is drawn behind the Astral menu (it used to open the vanilla title screen, which has
      // no background picker: the other backgrounds could not be chosen again from the main menu)
   }

   /** The title screen to show: the Astral main menu unless "Astral main menu" is off (v1.6.2: any background). */
   public static boolean wanted() {
      return ClientSettings.customMainMenu.get();
   }

   @Override
   public void init() {
      super.init();
      MinecraftClient mc = MinecraftClient.getInstance();
      net.minecraft.client.util.Window win = guiWindow();
      this.ms.compute(mc.width, mc.height, win.getWidth(), win.getHeight(), 640, 360, 560, 320);
      this.width = this.ms.width;
      this.height = this.ms.height;
      this.labels[0] = UiFont.semi(I18n.get("menu.singleplayer"));
      this.labels[1] = UiFont.semi(I18n.get("menu.multiplayer"));
      this.labels[2] = UiFont.semi(I18n.get("astralclient.title.mods"));
      this.labels[3] = UiFont.semi(I18n.get("menu.options"));
      this.labels[4] = UiFont.semi(I18n.get("menu.quit"));
      for (int i = 0; i < this.bgNames.length; i++) {
         this.bgNames[i] = I18n.get("astralclient.mode." + MenuBackground.IDS[i]);
      }
      this.bgWord = I18n.get("astralclient.title.background");
      this.versionText = "Astral Client v" + AstralClient.VERSION;
      this.mcText = "Minecraft " + "1.8.9" + "  \u00b7  Fabric";
      this.subtitle = I18n.get("astralclient.title.subtitle");
      this.userText = mc.getSession() != null ? mc.getSession().getUsername() : "";
      this.copyright = "Copyright Mojang AB. Do not distribute!";
      int stackH = 5 * BTN_H + 4 * GAP;
      this.colX = Math.max(28, Math.round(this.width * 0.09F));
      this.colY = Math.max(64, (this.height - stackH) / 2 + 22);
      if (this.openedNs == 0L) {
         this.openedNs = System.nanoTime();
      }
   }

   @Override
   protected void finishClose() {
   }

   @Override
   public void tick() {
      super.tick();
      MenuBackground.tickPanorama();
   }

   @Override
   public void onClose() {
      // the main menu never closes on Escape
   }

   private float stagger(int i) {
      if (!animationsOn()) {
         return 1.0F;
      }
      float t = (System.nanoTime() - this.openedNs) / 1.0E6F - 120.0F - i * 45.0F;
      return Anim.easeOutCubic(Anim.clamp01(t / 300.0F));
   }

   private float ease(float cur, boolean on) {
      float t = on ? 1.0F : 0.0F;
      return animationsOn() ? Anim.approach(cur, t, Ui.SPEED, this.dt) : t;
   }

   @Override
   public void render(GuiGraphics ctx, int rawMx, int rawMy, float delta) {
      this.beginFrame();
      this.hits.clear();
      MinecraftClient mc = MinecraftClient.getInstance();
      UiFont.setPixelScale((float)(this.ms.uiK * guiWindow().getScaleFactor()));
      float fade = animationsOn() ? Anim.easeOutCubic(Anim.clamp01((System.nanoTime() - this.openedNs) / 1.0E6F / 450.0F)) : 1.0F;
      int gw = guiWindow().getWidth();
      int gh = guiWindow().getHeight();
      ctx.fill(0, 0, gw, gh, 0xFF050608);
      Ui.alpha = fade;
      MenuBackground.partialTick = delta;
      MenuBackground.render(ctx, gw, gh, MenuBackground.current(), rawMx, rawMy, this.dt);
      // reading scrim on the left + soft vignette at the bottom
      Ui.hGradient2(ctx, 0, 0, gw * 0.62F, gh, 0xD0050608, 0x00050608);
      Ui.rrect(ctx, 0, gh * 0.72F, gw, gh, 0.0F, 0x00050608, 0xA0050608);
      this.S = this.ms.uiK;
      float cx = this.width / 2.0F;
      float cy = this.height / 2.0F;
      int mx = (int)Math.floor(cx + (rawMx - this.ms.gcx) / this.S);
      int my = (int)Math.floor(cy + (rawMy - this.ms.gcy) / this.S);
      Matrix3x2fStack pose = ctx.pose();
      pose.pushMatrix();
      pose.translate(this.ms.gcx, this.ms.gcy);
      pose.scale(this.S, this.S);
      pose.translate(-cx, -cy);
      this.drawBrand(ctx);
      this.drawButtons(ctx, mx, my);
      this.drawCorners(ctx, mx, my);
      pose.popMatrix();
      Ui.alpha = 1.0F;
   }

   private void drawBrand(GuiGraphics ctx) {
      float st = this.stagger(0);
      float base = Ui.alpha;
      Ui.alpha = base * st;
      float h = 20.0F;
      int y = this.colY - 58 + Math.round((1.0F - st) * 8.0F);
      Ui.wordmark(ctx, this.colX, y, h, 0xFFFFFFFF);
      Ui.text(ctx, this.font, this.subtitle, this.colX + 1, y + 28, Ui.DS_MUTED, false);
      Ui.alpha = base;
   }

   private void drawButtons(GuiGraphics ctx, int mx, int my) {
      int y = this.colY;
      for (int i = 0; i < 5; i++) {
         float st = this.stagger(i + 1);
         float base = Ui.alpha;
         Ui.alpha = base * st;
         int x = this.colX - Math.round((1.0F - st) * 10.0F);
         boolean quit = i == 4;
         int w = quit ? 104 : BTN_W;
         boolean hov = !this.pickerOpen && Ui.inside(mx, my, x, y, w, BTN_H);
         this.hover[i] = this.ease(this.hover[i], hov);
         float hv = this.hover[i];
         float press = this.pressed(hov);
         int acc = Ui.accent();
         Ui.glass(ctx, x, y, x + w, y + BTN_H, Ui.R_SMALL + 1.0F, hv, Ui.withAlpha(acc, 0.55F));
         if (press > 0.0F) {
            Ui.rrect(ctx, x, y, x + w, y + BTN_H, Ui.R_SMALL + 1.0F, 0x30000000);
         }
         // accent bar slides in on hover
         if (hv > 0.01F) {
            Ui.rrect(ctx, x, y + 6, x + 2, y + BTN_H - 6, 1.0F, Ui.withAlpha(acc, hv));
         }
         int ic = Ui.lerp(Ui.DS_MUTED, quit ? Ui.DS_DANGER : acc, hv);
         Ui.icon(ctx, ICONS[i], x + 10, y + (BTN_H - 11) / 2.0F, 11.0F, ic);
         Ui.text(ctx, this.font, this.labels[i], x + 30 + Math.round(hv * 2.0F), y + (BTN_H - 8) / 2 + 1, Ui.lerp(0xFFD5D7DE, 0xFFFFFFFF, hv), false);
         if (!quit) {
            Ui.icon(ctx, Ui.I_NEXT, x + w - 18 + hv * 3.0F, y + (BTN_H - 8) / 2.0F, 8.0F, Ui.withAlpha(Ui.DS_MUTED, 0.35F + 0.65F * hv));
         }
         Ui.alpha = base;
         if (!this.pickerOpen) {
            this.hit(x, y, w, BTN_H, this.actions[i]);
         }
         y += BTN_H + GAP;
         if (i == 1) {
            y += 6;
         }
      }
   }

   private void drawCorners(GuiGraphics ctx, int mx, int my) {
      float st = this.stagger(7);
      float base = Ui.alpha;
      Ui.alpha = base * st;
      int pad = 14;
      // bottom-left: version lines
      Ui.text(ctx, this.font, this.versionText, pad, this.height - pad - 20, Ui.DS_MUTED, false);
      Ui.text(ctx, this.font, this.mcText, pad, this.height - pad - 9, Ui.DS_FAINT, false);
      // bottom-centre: legal line
      Ui.centered(ctx, this.font, this.copyright, this.width / 2, this.height - pad - 9, 0x66FFFFFF, false);
      // top-right: player chip + Astral menu button
      int ax = this.width - pad - 24;
      boolean ah = !this.pickerOpen && Ui.inside(mx, my, ax, pad, 24, 24);
      this.hAstral = this.ease(this.hAstral, ah);
      Ui.glass(ctx, ax, pad, ax + 24, pad + 24, Ui.R_SMALL + 1.0F, this.hAstral, Ui.withAlpha(Ui.accent(), 0.55F));
      Ui.icon(ctx, Ui.I_SPARK, ax + 6, pad + 6, 12.0F, Ui.lerp(Ui.DS_TEXT, Ui.accent(), this.hAstral));
      this.hit(ax, pad, 24, 24, this.openAstral);
      if (!this.userText.isEmpty()) {
         int uw = this.font.width(this.userText) + 30;
         int ux = ax - 6 - uw;
         Ui.glass(ctx, ux, pad, ux + uw, pad + 24, Ui.R_SMALL + 1.0F, 0.0F, 0);
         Ui.circle(ctx, ux + 12, pad + 12, 2.5F, Ui.DS_SUCCESS);
         Ui.text(ctx, this.font, this.userText, ux + 20, pad + 9, Ui.DS_TEXT, false);
      }
      // bottom-right: background chip + picker
      int cur = MenuBackground.current();
      String chip = this.bgWord + "  \u00b7  " + this.bgNames[cur];
      int cw = this.font.width(chip) + 34;
      int chx = this.width - pad - cw;
      int chy = this.height - pad - 24;
      boolean chh = Ui.inside(mx, my, chx, chy, cw, 24);
      this.hChip = this.ease(this.hChip, chh || this.pickerOpen);
      Ui.glass(ctx, chx, chy, chx + cw, chy + 24, Ui.R_SMALL + 1.0F, this.hChip, Ui.withAlpha(Ui.accent(), 0.55F));
      Ui.icon(ctx, Ui.I_GRID, chx + 9, chy + 7, 10.0F, Ui.lerp(Ui.DS_MUTED, Ui.accent(), this.hChip));
      Ui.text(ctx, this.font, chip, chx + 25, chy + 9, Ui.DS_TEXT, false);
      this.hit(chx, chy, cw, 24, this.togglePicker);
      Ui.alpha = base;
      this.pickerAnim = this.ease(this.pickerAnim, this.pickerOpen);
      if (this.pickerAnim > 0.01F) {
         this.drawPicker(ctx, chx + cw, chy - 8, mx, my);
      }
   }

   private void drawPicker(GuiGraphics ctx, int right, int bottom, int mx, int my) {
      int n = MenuBackground.IDS.length;
      int tw = 96;
      int th = 54;
      int gap = 8;
      int w = n * tw + (n - 1) * gap + 20;
      int h = th + 42;
      int x = right - w;
      int y = bottom - h + Math.round((1.0F - this.pickerAnim) * 6.0F);
      float base = Ui.alpha;
      Ui.alpha = base * this.pickerAnim;
      Ui.panel(ctx, x, y, x + w, y + h, Ui.R_PANEL);
      int cur = MenuBackground.current();
      for (int i = 0; i < n; i++) {
         int tx = x + 10 + i * (tw + gap);
         int ty = y + 10;
         boolean hov = Ui.inside(mx, my, tx, ty, tw, th + 18);
         this.thumbHover[i] = this.ease(this.thumbHover[i], hov);
         float hv = this.thumbHover[i];
         ctx.enableScissor(tx, ty, tx + tw, ty + th);
         MenuBackground.thumb(ctx, i, tx, ty, tw, th);
         ctx.disableScissor();
         boolean sel = i == cur;
         Ui.rborder(ctx, tx - 1, ty - 1, tx + tw + 1, ty + th + 1, Ui.R_SMALL, sel ? 2.0F : 1.0F,
            sel ? Ui.accent() : Ui.lerp(Ui.DS_BORDER_STRONG, 0x66FFFFFF, hv));
         if (sel) {
            Ui.circle(ctx, tx + tw - 9, ty + 9, 5.5F, Ui.accent());
            Ui.icon(ctx, Ui.I_CHECK, tx + tw - 13, ty + 5, 8.0F, Ui.onColor(Ui.accent()));
         }
         String name = this.bgNames[i];
         if (this.font.width(name) > tw) {
            name = this.font.plainSubstrByWidth(name, tw - 6) + "\u2026";
         }
         Ui.centered(ctx, this.font, name, tx + tw / 2, ty + th + 7, sel ? Ui.DS_TEXT : Ui.lerp(Ui.DS_MUTED, Ui.DS_TEXT, hv), false);
         if (this.pickerOpen) {
            this.hit(tx, ty, tw, th + 18, this.pickActions[i]);
         }
      }
      Ui.alpha = base;
      if (this.pickerOpen) {
         // a click anywhere else closes the picker
         this.hits.add(0, this.closeHit(x, y, w, h));
      }
   }

   private AstralUiScreen.Hit closeHit(int x, int y, int w, int h) {
      // full-screen hit under everything else: closes the picker
      this.hit(-10000, -10000, 30000, 30000, this.togglePicker);
      return this.hits.remove(this.hits.size() - 1);
   }

   private double toX(double raw) {
      return this.width / 2.0F + (raw - this.ms.gcx) / this.S;
   }

   private double toY(double raw) {
      return this.height / 2.0F + (raw - this.ms.gcy) / this.S;
   }

   @Override
   public boolean mouseClicked(double mx, double my, int button) {
      return this.clickHits(this.toX(mx), this.toY(my), button) || super.mouseClicked(mx, my, button);
   }

   @Override
   public boolean keyPressed(int key, int scanCode, int modifiers) {
      // 1.8.9: the menu key is not seen by KeyBindingMixin while a screen is open; open the Astral menu here
      if (scanCode != 0 && scanCode == com.astralclient.config.ClientSettings.MENU_KEY.getCode()) {
         MinecraftClient.getInstance().setScreen(com.astralclient.util.MenuKeyGuard.create(this));
         return true;
      }
      if (key == 256 && this.pickerOpen) {
         this.pickerOpen = false;
         return true;
      }
      return super.keyPressed(key, scanCode, modifiers);
   }

   /** dev screenshots only */
   public void openPickerForShot() {
      this.pickerOpen = true;
   }

   @Override
   public boolean shouldPauseGame() {
      return false;
   }
}
