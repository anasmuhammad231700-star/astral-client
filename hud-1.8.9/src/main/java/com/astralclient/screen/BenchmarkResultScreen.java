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

import com.astralclient.bench.Benchmark;
import com.astralclient.data.GameInfo;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * v1.6 benchmark result: average FPS, 1% / 0.1% low and minimum as tiles, the frame-time graph of the run (slowest
 * frame per bucket, 60 / 30 FPS guides), the video settings and performance mods it ran with, and where the JSON
 * was saved. Same source on 1.8.9 / 1.21.11 / 26.4.
 */
public class BenchmarkResultScreen extends AstralUiScreen {
   private static final int HEADER = 38;
   private static final int FOOTER = 30;
   private final Screen parent;
   private final Benchmark.Result r;
   private final MenuScale ms = new MenuScale();
   private int px;
   private int py;
   private int pw;
   private int ph;
   private float S = 1.0F;
   private String titleText = "";
   private String dateText = "";
   private String[] tileLabels = new String[4];
   private String[] tileValues = new String[4];
   private String fpsUnit = "";
   private String graphTitle = "";
   private String graphStats = "";
   private String settingsTitle = "";
   private String modsTitle = "";
   private String noMods = "";
   private String runLine = "";
   private String savedText = "";
   private String warnText = "";
   private final List<String[]> settingRows = new ArrayList<>();
   private final List<String> modRows = new ArrayList<>();
   private Component doneLabel;
   private Component againLabel;
   private Component folderLabel;
   private final Runnable doneAction = this::startClose;
   private final Runnable againAction = this::again;
   private final Runnable folderAction = this::openFolder;

   public BenchmarkResultScreen(Screen parent, Benchmark.Result result) {
      super(Component.translatable("astralclient.bench.title"), true);
      this.parent = parent instanceof BenchmarkResultScreen ? null : parent;
      this.r = result;
   }

   @Override
   public void init() {
      super.init();
      MinecraftClient mc = MinecraftClient.getInstance();
      net.minecraft.client.util.Window win = guiWindow();
      this.ms.compute(mc.width, mc.height, win.getWidth(), win.getHeight(), 600, 360, 460, 300);
      this.width = this.ms.width;
      this.height = this.ms.height;
      this.pw = Math.min(this.width - 16, 620);
      this.ph = Math.min(this.height - 16, 372);
      this.px = (this.width - this.pw) / 2;
      this.py = (this.height - this.ph) / 2;
      this.titleText = I18n.get("astralclient.bench.title");
      this.dateText = this.r.at == null ? "" : new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.ROOT).format(this.r.at);
      this.tileLabels[0] = I18n.get("astralclient.bench.avg");
      this.tileLabels[1] = I18n.get("astralclient.bench.low1");
      this.tileLabels[2] = I18n.get("astralclient.bench.low01");
      this.tileLabels[3] = I18n.get("astralclient.bench.min");
      this.tileValues[0] = fmt(this.r.avgFps);
      this.tileValues[1] = fmt(this.r.low1);
      this.tileValues[2] = fmt(this.r.low01);
      this.tileValues[3] = fmt(this.r.min);
      this.fpsUnit = I18n.get("astralclient.bench.fps");
      this.graphTitle = I18n.get("astralclient.bench.frameTime");
      this.graphStats = I18n.get("astralclient.bench.frameStats", fmt2(this.r.frameTimeAvg), fmt2(this.r.frameTimeP99), fmt2(this.r.frameTimeMax));
      this.settingsTitle = I18n.get("astralclient.bench.settings");
      this.modsTitle = I18n.get("astralclient.bench.perfMods");
      this.noMods = I18n.get("astralclient.bench.noPerfMods");
      this.runLine = I18n.get("astralclient.bench.runLine", this.r.mcVersion, this.r.modVersion, this.r.frames, fmt(this.r.measuredSeconds));
      String fileName = this.r.file == null ? "" : this.r.file.getFileName().toString();
      this.savedText = this.r.saved ? I18n.get("astralclient.bench.saved", "astral/benchmarks/" + fileName) : I18n.get("astralclient.bench.notSaved");
      this.warnText = this.r.screenOpened ? I18n.get("astralclient.bench.screenWarning") : "";
      this.settingRows.clear();
      JsonObject s = this.r.settings;
      this.row(s, "renderDistance", "astralclient.bench.s.renderDistance", "");
      this.row(s, "graphics", "astralclient.bench.s.graphics", "");
      this.row(s, "maxFps", "astralclient.bench.s.maxFps", "");
      this.row(s, "vsync", "astralclient.bench.s.vsync", "");
      this.row(s, "resolution", "astralclient.bench.s.resolution", "");
      this.row(s, "astralFpsBoost", "astralclient.bench.s.fpsBoost", "");
      this.modRows.clear();
      for (JsonElement e : this.r.perfMods) {
         if (e.isJsonObject()) {
            JsonObject m = e.getAsJsonObject();
            this.modRows.add(str(m, "name") + "  " + str(m, "version"));
         }
      }
      this.doneLabel = UiFont.semi(I18n.get("gui.done"));
      this.againLabel = Component.translatable("astralclient.bench.again");
      this.folderLabel = Component.translatable("astralclient.bench.openFolder");
   }

   private void again() {
      Benchmark.request(this.r.seconds);
      this.startClose();
   }

   private void openFolder() {
      if (this.r.file != null) {
         GameInfo.openFolder(this.r.file.getParent());
      }
   }

   private void row(JsonObject s, String key, String labelKey, String suffix) {
      if (s == null || !s.has(key)) {
         return;
      }
      JsonElement v = s.get(key);
      String text;
      if (v.isJsonPrimitive() && v.getAsJsonPrimitive().isBoolean()) {
         text = I18n.get(v.getAsBoolean() ? "astralclient.bench.on" : "astralclient.bench.off");
      } else {
         String raw = v.getAsString();
         text = I18n.get("astralclient.bench.v." + raw);
         if (text.equals("astralclient.bench.v." + raw)) {
            text = raw;
         }
      }
      this.settingRows.add(new String[]{I18n.get(labelKey), text + suffix});
   }

   private static String str(JsonObject o, String k) {
      return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
   }

   private static String fmt(double v) {
      return v >= 100.0 ? String.valueOf(Math.round(v)) : String.format(Locale.ROOT, "%.1f", v);
   }

   private static String fmt2(double v) {
      return String.format(Locale.ROOT, "%.2f", v);
   }

   @Override
   protected void finishClose() {
      MinecraftClient.getInstance().setScreen(this.parent);
   }

   @Override
   public void onClose() {
      this.startClose();
   }

   @Override
   public void render(GuiGraphics ctx, int rawMx, int rawMy, float delta) {
      if (!this.beginFrame()) {
         this.finishClose();
         return;
      }
      this.hits.clear();
      MinecraftClient mc = MinecraftClient.getInstance();
      UiFont.setPixelScale((float)(this.ms.uiK * guiWindow().getScaleFactor()));
      Ui.alpha = this.openEase;
      this.drawBackdrop(ctx, delta);
      float cx = this.width / 2.0F;
      float cy = this.height / 2.0F;
      this.S = (0.95F + 0.05F * this.openEase) * this.ms.uiK;
      int mx = (int)Math.floor(cx + (rawMx - this.ms.gcx) / this.S);
      int my = (int)Math.floor(cy + (rawMy - this.ms.gcy) / this.S);
      Matrix3x2fStack pose = ctx.pose();
      pose.pushMatrix();
      pose.translate(this.ms.gcx, this.ms.gcy);
      pose.scale(this.S, this.S);
      pose.translate(-cx, -cy);
      int x1 = this.px;
      int y1 = this.py;
      int x2 = this.px + this.pw;
      int y2 = this.py + this.ph;
      Ui.panel(ctx, x1, y1, x2, y2, Ui.R_PANEL);
      Ui.divider(ctx, x1 + 1, x2 - 1, y1 + HEADER);
      Ui.divider(ctx, x1 + 1, x2 - 1, y2 - FOOTER);
      // header: wordmark | Benchmark ............ date
      Ui.wordmark(ctx, x1 + 16, y1 + (HEADER - 12) / 2, Ui.WORDMARK_H, 0xFFFFFFFF);
      int tx = x1 + 22 + Math.round(Ui.wordmarkWidth(Ui.WORDMARK_H));
      ctx.fill(tx, y1 + 13, tx + 1, y1 + HEADER - 13, Ui.a(Ui.DS_BORDER_STRONG));
      Ui.text(ctx, this.font, this.titleText, tx + 9, y1 + (HEADER - 8) / 2 + 1, Ui.DS_MUTED, false);
      Ui.text(ctx, this.font, this.dateText, x2 - 16 - this.font.width(this.dateText), y1 + (HEADER - 8) / 2 + 1, Ui.DS_FAINT, false);
      int bx = x1 + 14;
      int bw = this.pw - 28;
      int y = y1 + HEADER + 12;
      // stat tiles
      int gap = 8;
      int tw = (bw - gap * 3) / 4;
      int th = 52;
      for (int i = 0; i < 4; i++) {
         int tx1 = bx + i * (tw + gap);
         this.tile(ctx, tx1, y, tw, th, this.tileLabels[i], this.tileValues[i], i == 0);
      }
      y += th + 10;
      // frame-time graph
      int gh = Math.max(64, Math.min(150, (y2 - FOOTER - 12) - y - 84));
      Ui.card(ctx, bx, y, bx + bw, y + gh, Ui.R_CARD, 0.0F);
      Ui.text(ctx, this.font, this.graphTitle, bx + 10, y + 8, Ui.DS_TEXT, false);
      Ui.text(ctx, this.font, this.graphStats, bx + bw - 10 - this.font.width(this.graphStats), y + 8, Ui.DS_MUTED, false);
      this.graph(ctx, bx + 10, y + 22, bw - 20, gh - 30);
      y += gh + 10;
      // details: settings | perf mods
      int colW = (bw - gap) / 2;
      int dh = (y2 - FOOTER - 10) - y;
      Ui.card(ctx, bx, y, bx + colW, y + dh, Ui.R_CARD, 0.0F);
      Ui.card(ctx, bx + colW + gap, y, bx + bw, y + dh, Ui.R_CARD, 0.0F);
      Ui.text(ctx, this.font, this.settingsTitle, bx + 10, y + 8, Ui.DS_TEXT, false);
      int ry = y + 22;
      int half = (colW - 20) / 2;
      for (int i = 0; i < this.settingRows.size() && ry + 9 <= y + dh - 4; i++) {
         String[] row = this.settingRows.get(i);
         int cxr = bx + 10 + (i % 2) * half;
         Ui.text(ctx, this.font, this.fit(row[0], half - 50), cxr, ry, Ui.DS_FAINT, false);
         String v = this.fit(row[1], 46);
         Ui.text(ctx, this.font, v, cxr + half - 6 - this.font.width(v), ry, Ui.DS_MUTED, false);
         if (i % 2 == 1) {
            ry += 11;
         }
      }
      int mxc = bx + colW + gap + 10;
      Ui.text(ctx, this.font, this.modsTitle, mxc, y + 8, Ui.DS_TEXT, false);
      int my2 = y + 22;
      if (this.modRows.isEmpty()) {
         Ui.text(ctx, this.font, this.fit(this.noMods, colW - 20), mxc, my2, Ui.DS_FAINT, false);
      } else {
         for (int i = 0; i < this.modRows.size() && my2 + 9 <= y + dh - 4; i++) {
            Ui.circle(ctx, mxc + 2, my2 + 4, 1.5F, Ui.DS_SUCCESS);
            Ui.text(ctx, this.font, this.fit(this.modRows.get(i), colW - 30), mxc + 9, my2, Ui.DS_MUTED, false);
            my2 += 11;
         }
      }
      // footer: saved path / warning + run line, buttons
      int fy = y2 - FOOTER;
      Ui.circle(ctx, x1 + 18, fy + 10, 2.0F, this.r.saved ? Ui.DS_SUCCESS : Ui.DS_DANGER);
      int textMax = this.pw - 300;
      Ui.text(ctx, this.font, this.fit(this.savedText, textMax), x1 + 26, fy + 6, Ui.DS_MUTED, false);
      Ui.text(ctx, this.font, this.fit(this.warnText.isEmpty() ? this.runLine : this.warnText, textMax), x1 + 26, fy + 17,
         this.warnText.isEmpty() ? Ui.DS_FAINT : Ui.DS_WARNING, false);
      int dw = this.font.width(this.doneLabel) + 28;
      int aw = this.font.width(this.againLabel) + 24;
      int ow = this.font.width(this.folderLabel) + 24;
      int bxr = x2 - 12 - dw;
      this.button(ctx, bxr, fy + 6, dw, 18, this.doneLabel, true, mx, my, this.doneAction);
      bxr -= aw + 6;
      this.button(ctx, bxr, fy + 6, aw, 18, this.againLabel, false, mx, my, this.againAction);
      if (this.r.saved) {
         bxr -= ow + 6;
         this.button(ctx, bxr, fy + 6, ow, 18, this.folderLabel, false, mx, my, this.folderAction);
      }
      pose.popMatrix();
      Ui.alpha = 1.0F;
   }

   private void tile(GuiGraphics ctx, int x, int y, int w, int h, String label, String value, boolean primary) {
      Ui.card(ctx, x, y, x + w, y + h, Ui.R_CARD, 0.0F);
      if (primary) {
         Ui.rrect(ctx, x, y, x + w, y + h, Ui.R_CARD, Ui.withAlpha(Ui.accent(), 0.10F));
         Ui.rrect(ctx, x + 10, y + h - 3, x + w - 10, y + h - 1, 1.0F, Ui.accent());
      }
      Ui.text(ctx, this.font, this.fit(label, w - 20), x + 10, y + 8, Ui.DS_FAINT, false);
      Matrix3x2fStack pose = ctx.pose();
      pose.pushMatrix();
      pose.translate(x + 10, y + 22);
      pose.scale(2.0F, 2.0F);
      Ui.text(ctx, this.font, UiFont.semi(value), 0, 0, primary ? Ui.accent() : Ui.DS_TEXT, false);
      pose.popMatrix();
      int vw = this.font.width(UiFont.semi(value)) * 2;
      Ui.text(ctx, this.font, this.fpsUnit, x + 14 + vw, y + 30, Ui.DS_MUTED, false);
   }

   private void graph(GuiGraphics ctx, int x, int y, int w, int h) {
      float[] g = this.r.graph;
      float scale = (float)Math.max(20.0, Math.ceil(Math.max(this.r.frameTimeP99 * 1.6, 16.7) / 10.0) * 10.0);
      // 60 FPS / 30 FPS guides
      float[] guides = {1000.0F / 60.0F, 1000.0F / 30.0F};
      String[] names = {"60", "30"};
      for (int i = 0; i < guides.length; i++) {
         if (guides[i] < scale) {
            int gy = y + h - Math.round(h * guides[i] / scale);
            ctx.fill(x, gy, x + w, gy + 1, Ui.a(0x14FFFFFF));
            if (gy - 9 > y && y + h - gy > 10) {
               Ui.text(ctx, this.font, names[i] + " FPS", x + 2, gy - 9, Ui.DS_FAINT, false);
            }
         }
      }
      ctx.fill(x, y + h, x + w, y + h + 1, Ui.a(Ui.DS_BORDER_STRONG));
      if (g.length == 0) {
         return;
      }
      float bw = (float)w / g.length;
      for (int i = 0; i < g.length; i++) {
         int bh = Math.max(1, Math.min(h, Math.round(h * g[i] / scale)));
         int c = g[i] <= 1000.0F / 60.0F ? Ui.accent() : (g[i] <= 1000.0F / 30.0F ? Ui.DS_WARNING : Ui.DS_DANGER);
         int bx1 = x + Math.round(i * bw);
         int bx2 = Math.max(bx1 + 1, x + Math.round((i + 1) * bw) - (bw >= 3.0F ? 1 : 0));
         ctx.fill(bx1, y + h - bh, bx2, y + h, Ui.a(Ui.withAlpha(c, 0.85F)));
      }
   }

   private String fit(String s, int w) {
      return this.font.width(s) <= w ? s : this.font.plainSubstrByWidth(s, Math.max(0, w - this.font.width("\u2026"))) + "\u2026";
   }

   private double toX(double raw) {
      return this.width / 2.0F + (raw - this.ms.gcx) / this.S;
   }

   private double toY(double raw) {
      return this.height / 2.0F + (raw - this.ms.gcy) / this.S;
   }

   @Override
   public boolean mouseClicked(double rmx, double rmy, int button) {
      if (this.isClosing()) {
         return true;
      }
      return this.clickHits(this.toX(rmx), this.toY(rmy), button) || super.mouseClicked(rmx, rmy, button);
   }

   @Override
   public boolean keyPressed(int key, int scanCode, int modifiers) {
      if (key == 256) {
         this.startClose();
         return true;
      }
      return super.keyPressed(key, scanCode, modifiers);
   }

   @Override
   public boolean shouldPauseGame() {
      return false;
   }
}
