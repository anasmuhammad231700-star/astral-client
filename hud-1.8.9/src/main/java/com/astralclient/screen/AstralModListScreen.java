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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.api.metadata.Person;

/**
 * v1.5 installed-mods screen, same on 1.8.9 / 1.21.11 / 26.4 (1.8.9 has no Mod Menu; on 1.21.11 / 26.4 it also hands
 * off to Mod Menu when that mod is installed). Lists the top-level Fabric mods actually loaded (FabricLoader), with
 * search, a details card (version, authors, licence, description) and "Astral settings" for Astral Client itself.
 */
public class AstralModListScreen extends AstralUiScreen {
   private static final int HEADER = 38;
   private static final int FOOTER = 28;
   private static final int ROW = 30;
   private final Screen parent;
   private final MenuScale ms = new MenuScale();
   private final List<Entry> all = new ArrayList<>();
   private final List<Entry> shown = new ArrayList<>();
   private final AstralTextBox search = new AstralTextBox("", 32, null);
   private final Anim.Values anims = new Anim.Values(true);
   private Entry selected;
   private float scroll;
   private float scrollTarget;
   private int px;
   private int py;
   private int pw;
   private int ph;
   private int listW;
   private float S = 1.0F;
   private String titleText = "";
   private String countText = "";
   private String searchHint = "";
   private String byWord = "";
   private String licenseWord = "";
   private Component doneLabel;
   private Component astralLabel;
   private Component modMenuLabel;
   private final Runnable doneAction = this::startClose;
   private final Runnable astralAction = () -> MinecraftClient.getInstance().setScreen(new AstralMenuScreen(this));
   private final Runnable modMenuAction = this::openModMenu;

   public AstralModListScreen(Screen parent) {
      super(Component.translatable("astralclient.modlist.title"), true);
      this.parent = parent;
      for (ModContainer c : FabricLoader.getInstance().getAllMods()) {
         ModMetadata m = c.getMetadata();
         String id = m.getId();
         if (c.getContainingMod().isPresent() || id.equals("java") || id.startsWith("fabric-") && !id.equals("fabric-api")
            || id.startsWith("legacy-fabric-") && !id.equals("legacy-fabric-api")
            || id.equals("mixinextras")) {
            continue;
         }
         this.all.add(new Entry(m));
      }
      this.all.sort((a, b) -> a.id.equals("astralclient") ? -1 : (b.id.equals("astralclient") ? 1 : a.name.compareToIgnoreCase(b.name)));
      this.search.onChange(s -> this.refilter());
      this.refilter();
      this.selected = this.all.isEmpty() ? null : this.all.get(0);
   }

   private static boolean modMenuPresent() {
      return FabricLoader.getInstance().isModLoaded("modmenu");
   }

   private void openModMenu() {
      try {
         Class<?> c = Class.forName("com.terraformersmc.modmenu.gui.ModsScreen");
         MinecraftClient.getInstance().setScreen((Screen)c.getConstructor(Screen.class).newInstance(this));
      } catch (Throwable t) {
         AstralClient.LOGGER.warn("Astral: cannot open Mod Menu: {}", t.toString());
      }
   }

   private void refilter() {
      String q = this.search.getText().trim().toLowerCase(Locale.ROOT);
      this.shown.clear();
      for (Entry e : this.all) {
         if (q.isEmpty() || e.lower.contains(q)) {
            this.shown.add(e);
         }
      }
      this.scrollTarget = 0.0F;
      this.countText = I18n.get("astralclient.modlist.count", this.shown.size());
   }

   @Override
   public void init() {
      super.init();
      MinecraftClient mc = MinecraftClient.getInstance();
      net.minecraft.client.util.Window win = guiWindow();
      this.ms.compute(mc.width, mc.height, win.getWidth(), win.getHeight(), 640, 380, 480, 300);
      this.width = this.ms.width;
      this.height = this.ms.height;
      this.pw = Math.min(this.width - 16, 720);
      this.ph = Math.min(this.height - 16, 420);
      this.px = (this.width - this.pw) / 2;
      this.py = (this.height - this.ph) / 2;
      this.listW = Math.max(180, Math.min(260, this.pw * 2 / 5));
      this.titleText = I18n.get("astralclient.modlist.title");
      this.searchHint = I18n.get("astralclient.modlist.search");
      this.byWord = I18n.get("astralclient.modlist.by");
      this.licenseWord = I18n.get("astralclient.modlist.license");
      this.doneLabel = Component.translatable("gui.done");
      this.astralLabel = UiFont.semi(I18n.get("astralclient.modlist.astralSettings"));
      this.modMenuLabel = Component.translatable("astralclient.modlist.openModMenu");
      int sw = Math.min(200, this.pw / 3);
      this.search.x = this.px + this.pw - 12 - sw;
      this.search.y = this.py + (HEADER - 20) / 2;
      this.search.w = sw;
      this.search.h = 20;
      this.search.iconId = Ui.I_SEARCH;
      this.refilter();
   }

   @Override
   protected void finishClose() {
      MinecraftClient.getInstance().setScreen(this.parent);
   }

   @Override
   public void onClose() {
      this.startClose();
   }

   private float ease(Object key, boolean on) {
      return this.anims.get(key, on ? 1.0F : 0.0F, Ui.SPEED, this.dt);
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
      // header: wordmark | Mods | search
      Ui.wordmark(ctx, x1 + 16, y1 + (HEADER - 12) / 2, Ui.WORDMARK_H, 0xFFFFFFFF);
      int tx = x1 + 22 + Math.round(Ui.wordmarkWidth(Ui.WORDMARK_H));
      ctx.fill(tx, y1 + 13, tx + 1, y1 + HEADER - 13, Ui.a(Ui.DS_BORDER_STRONG));
      Ui.text(ctx, this.font, this.titleText, tx + 9, y1 + (HEADER - 8) / 2 + 1, Ui.DS_MUTED, false);
      this.search.render(ctx, this.font, mx, my, this.dt);
      if (this.search.getText().isEmpty() && !this.search.focused) {
         Ui.text(ctx, this.font, this.searchHint, this.search.x + 20, this.search.y + 7, Ui.DS_FAINT, false);
      }
      this.renderList(ctx, x1 + 10, y1 + HEADER + 8, this.listW, y2 - FOOTER - 8 - (y1 + HEADER + 8), mx, my);
      int sx = x1 + 10 + this.listW + 8;
      ctx.fill(sx, y1 + HEADER + 1, sx + 1, y2 - FOOTER, Ui.a(Ui.DS_BORDER));
      this.renderDetails(ctx, sx + 12, y1 + HEADER + 10, x2 - 12 - (sx + 12), mx, my);
      // footer
      int fy = y2 - FOOTER;
      Ui.circle(ctx, x1 + 18, fy + FOOTER / 2.0F, 2.0F, Ui.DS_SUCCESS);
      Ui.text(ctx, this.font, this.countText, x1 + 26, fy + (FOOTER - 8) / 2 + 1, Ui.DS_MUTED, false);
      int bw = this.font.width(this.doneLabel) + 28;
      this.button(ctx, x2 - 12 - bw, fy + 5, bw, 18, this.doneLabel, true, mx, my, this.doneAction);
      pose.popMatrix();
      Ui.alpha = 1.0F;
   }

   private void renderList(GuiGraphics ctx, int x, int y, int w, int h, int mx, int my) {
      float max = Math.max(0, this.shown.size() * ROW - h);
      this.scrollTarget = Math.max(0.0F, Math.min(max, this.scrollTarget));
      this.scroll = animationsOn() ? Anim.approach(this.scroll, this.scrollTarget, 20.0F, this.dt) : this.scrollTarget;
      ctx.enableScissor(x - 2, y, x + w + 2, y + h);
      this.clipY1 = y;
      this.clipY2 = y + h;
      int ry = y - Math.round(this.scroll);
      for (Entry e : this.shown) {
         if (ry + ROW >= y && ry <= y + h) {
            boolean sel = e == this.selected;
            boolean hov = Ui.inside(mx, my, x, ry, w, ROW - 2) && my >= y && my < y + h;
            float hv = this.ease(e, hov);
            if (sel) {
               Ui.rrect(ctx, x, ry, x + w, ry + ROW - 2, Ui.R_SMALL, Ui.withAlpha(Ui.accent(), 0.14F));
               Ui.rrect(ctx, x, ry + 7, x + 2, ry + ROW - 9, 1.0F, Ui.accent());
            } else if (hv > 0.01F) {
               Ui.rrect(ctx, x, ry, x + w, ry + ROW - 2, Ui.R_SMALL, Ui.withAlpha(Ui.DS_HOVER, hv));
            }
            this.tile(ctx, e, x + 8, ry + 4, 20);
            Ui.text(ctx, this.font, this.fit(e.name, w - 40), x + 36, ry + 5, sel ? Ui.DS_TEXT : Ui.lerp(Ui.DS_MUTED, Ui.DS_TEXT, hv), false);
            Ui.text(ctx, this.font, this.fit(e.version, w - 40), x + 36, ry + 16, Ui.DS_FAINT, false);
            this.hit(x, ry, w, ROW - 2, e.select);
         }
         ry += ROW;
      }
      this.clipY1 = Integer.MIN_VALUE;
      this.clipY2 = Integer.MAX_VALUE;
      ctx.disableScissor();
      if (this.shown.isEmpty()) {
         Ui.centered(ctx, this.font, I18n.get("astralclient.menu.noResults"), x + w / 2, y + 20, Ui.DS_MUTED, false);
      }
   }

   /** Mod tile: the Astral logo for Astral, otherwise the initial on a deterministic tinted tile. */
   private void tile(GuiGraphics ctx, Entry e, int x, int y, int s) {
      if (e.id.equals("astralclient")) {
         Ui.rrect(ctx, x, y, x + s, y + s, Ui.R_SMALL, 0xFF20232C);
         int c = Math.round(Math.min(1.0F, Ui.alpha) * 255.0F) << 24 | 0xFFFFFF;
         ctx.blit(RenderPipelines.GUI_TEXTURED, AstralClient.LOGO, x + 2, y + 2, 0.0F, 0.0F, s - 4, s - 4, s - 4, s - 4, c);
         return;
      }
      Ui.rrect(ctx, x, y, x + s, y + s, Ui.R_SMALL, Ui.lerp(0xFF20232C, e.tint, 0.35F));
      Ui.rborder(ctx, x, y, x + s, y + s, Ui.R_SMALL, 1.0F, Ui.withAlpha(e.tint, 0.5F));
      Ui.centered(ctx, this.font, e.initial, x + s / 2 + 1, y + (s - 8) / 2 + 1, 0xFFFFFFFF, false);
   }

   private void renderDetails(GuiGraphics ctx, int x, int y, int w, int mx, int my) {
      Entry e = this.selected;
      if (e == null) {
         return;
      }
      this.tile(ctx, e, x, y, 36);
      Ui.text(ctx, this.font, UiFont.semi(this.fit(e.name, w - 48)), x + 46, y + 6, Ui.DS_TEXT, false);
      int vw = this.font.width(e.version) + 10;
      Ui.rrect(ctx, x + 46, y + 19, x + 46 + vw, y + 30, 5.5F, 0x0AFFFFFF);
      Ui.rborder(ctx, x + 46, y + 19, x + 46 + vw, y + 30, 5.5F, 1.0F, Ui.DS_BORDER);
      Ui.text(ctx, this.font, e.version, x + 51, y + 21, Ui.DS_MUTED, false);
      int yy = y + 48;
      if (!e.authors.isEmpty()) {
         Ui.text(ctx, this.font, this.fit(this.byWord + " " + e.authors, w), x, yy, Ui.DS_MUTED, false);
         yy += 12;
      }
      Ui.text(ctx, this.font, this.fit(e.id + (e.license.isEmpty() ? "" : "  \u00b7  " + this.licenseWord + " " + e.license), w), x, yy, Ui.DS_FAINT, false);
      yy += 18;
      if (e.linesW != w) {
         e.linesW = w;
         e.lines = this.font.split(Component.literal(e.description), w - 12);
      }
      int shownLines = Math.min(e.lines.size(), 12);
      Ui.card(ctx, x - 2, yy - 6, x + w, yy + shownLines * 10 + 6, Ui.R_CARD, 0.0F);
      for (int i = 0; i < shownLines; i++) {
         ctx.drawString(this.font, e.lines.get(i), x + 6, yy, Ui.a(Ui.DS_MUTED), false);
         yy += 10;
      }
      yy += 16;
      int bx = x;
      if (e.id.equals("astralclient")) {
         int bw = this.font.width(this.astralLabel) + 24;
         this.button(ctx, bx, yy, bw, 20, this.astralLabel, true, mx, my, this.astralAction);
         bx += bw + 6;
      }
      if (modMenuPresent()) {
         int bw = this.font.width(this.modMenuLabel) + 24;
         this.button(ctx, bx, yy, bw, 20, this.modMenuLabel, false, mx, my, this.modMenuAction);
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
      double mx = this.toX(rmx);
      double my = this.toY(rmy);
      this.search.focused = this.search.contains(mx, my) && button == 0;
      if (this.search.focused) {
         return true;
      }
      return this.clickHits(mx, my, button) || super.mouseClicked(rmx, rmy, button);
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double h, double v) {
      this.scrollTarget -= (float)v * ROW * 2;
      return true;
   }

   @Override
   public boolean charTyped(char chr, int modifiers) {
      if (!this.search.focused && chr > ' ') {
         this.search.focused = true;
      }
      return this.search.charTyped(chr) || super.charTyped(chr, modifiers);
   }

   @Override
   public boolean keyPressed(int key, int scanCode, int modifiers) {
      if (this.search.focused && key != 256 && this.search.keyPressed(key)) {
         return true;
      }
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

   private final class Entry {
      final String id;
      final String name;
      final String version;
      final String description;
      final String authors;
      final String license;
      final String lower;
      final String initial;
      final int tint;
      final Runnable select;
      List<String> lines = new ArrayList<>();
      int linesW = -1;

      Entry(ModMetadata m) {
         this.id = m.getId();
         this.name = m.getName() == null || m.getName().isEmpty() ? this.id : m.getName();
         this.version = m.getVersion().getFriendlyString();
         // Astral's own description follows the game language (fabric.mod.json holds the English one)
         this.description = this.id.equals("astralclient") ? I18n.get("astralclient.modlist.astralDesc")
            : (m.getDescription() == null ? "" : m.getDescription());
         StringBuilder a = new StringBuilder();
         for (Person p : m.getAuthors()) {
            if (a.length() > 0) {
               a.append(", ");
            }
            a.append(p.getName());
         }
         this.authors = a.toString();
         this.license = String.join(", ", m.getLicense());
         this.lower = (this.name + " " + this.id + " " + this.description).toLowerCase(Locale.ROOT);
         this.initial = this.name.substring(0, 1).toUpperCase(Locale.ROOT);
         float hue = (this.id.hashCode() & 0xFFFF) / 65535.0F;
         this.tint = java.awt.Color.HSBtoRGB(hue, 0.45F, 0.85F) | 0xFF000000;
         this.select = () -> AstralModListScreen.this.selected = this;
      }
   }
}
