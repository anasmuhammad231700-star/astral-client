package com.astralclient.chat;

import com.astralclient.module.Modules;
import com.astralclient.util.Anim;
import com.astralclient.util.Ui;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.language.I18n;

/**
 * v1.5 Better Chat overlay for the chat screen (same layout on 1.8.9 / 1.21.11 / 26.4): rounded input bar with a search
 * button, and the search panel above it. While searching, the chat input holds the query (it is never sent); the panel
 * lists matching messages newest first; click a row or press Enter to copy it, Up/Down to move, Esc to leave.
 */
public final class ChatSearch {
   public static final int ROWS = 10;
   public static final int ROW_H = 12;
   private static final int HEADER = 16;
   private static final int FOOTER = 13;
   private static final SimpleDateFormat H24 = new SimpleDateFormat("HH:mm", Locale.ROOT);
   private static final SimpleDateFormat H12 = new SimpleDateFormat("h:mm a", Locale.ENGLISH);
   public boolean active;
   public String savedDraft = "";
   public int sel;
   private long copiedAt;
   private long openNs;
   private float panelAnim;
   private float iconHover;
   private long lastFrame;
   private String lastQuery;
   private List<ChatLog.Entry> results = Collections.emptyList();
   private int total;
   private int px1;
   private int py1;
   private int px2;
   private int py2;
   private int ix1;
   private int iy1;
   private int ix2;
   private int iy2;

   public static boolean enabled() {
      return Modules.CHAT.isEnabled();
   }

   public static boolean searchOn() {
      return enabled() && Modules.CHAT.search.get();
   }

   public static boolean copyOn() {
      return enabled() && Modules.CHAT.copy.get();
   }

   private static boolean motion() {
      return enabled() && Modules.CHAT.openAnimation.get() && com.astralclient.config.ClientSettings.animations.get();
   }

   /** vertical offset of the whole chat screen while it opens (GUI units) */
   public float openOffset() {
      if (this.openNs == 0L) {
         this.openNs = System.nanoTime();
      }
      if (!motion()) {
         return 0.0F;
      }
      float t = (System.nanoTime() - this.openNs) / 1.0E6F / 170.0F;
      return (1.0F - Anim.easeOutCubic(Anim.clamp01(t))) * 10.0F;
   }

   public float openAlpha() {
      if (!motion()) {
         return 1.0F;
      }
      return 0.35F + 0.65F * Anim.easeOutCubic(Anim.clamp01((System.nanoTime() - this.openNs) / 1.0E6F / 170.0F));
   }

   public void toggle(String currentText) {
      this.active = !this.active;
      this.sel = 0;
      this.lastQuery = null;
      if (this.active) {
         this.savedDraft = currentText == null ? "" : currentText;
      }
   }

   public void markCopied() {
      this.copiedAt = System.currentTimeMillis();
   }

   public void move(int d) {
      if (!this.results.isEmpty()) {
         this.sel = Math.max(0, Math.min(this.results.size() - 1, this.sel + d));
      }
   }

   /** text of the selected row, or null */
   public String selected() {
      return this.sel >= 0 && this.sel < this.results.size() ? this.results.get(this.sel).text : null;
   }

   /** row under the mouse, or -1 */
   public int rowAt(double mx, double my) {
      if (!this.active || mx < this.px1 || mx >= this.px2 || my < this.py1 + HEADER || my >= this.py2 - 4 - FOOTER) {
         return -1;
      }
      int r = (int)((my - (this.py1 + HEADER)) / ROW_H);
      return r >= 0 && r < this.results.size() ? r : -1;
   }

   public String rowText(int r) {
      return r >= 0 && r < this.results.size() ? this.results.get(r).text : null;
   }

   public boolean iconAt(double mx, double my) {
      return searchOn() && mx >= this.ix1 && mx < this.ix2 && my >= this.iy1 && my < this.iy2;
   }

   private static String time(long t) {
      SimpleDateFormat f = Modules.CHAT.timeFormat.is("h12") ? H12 : H24;
      synchronized (f) {
         return f.format(new Date(t));
      }
   }

   /** Rounded input bar in place of the vanilla fill (x1..x2, y1..y2 as vanilla passes them). */
   public void drawInputBar(GuiGraphicsExtractor ctx, int x1, int y1, int x2, int y2, int mx, int my) {
      float a = this.openAlpha();
      float base = Ui.alpha;
      Ui.alpha = a;
      int acc = Ui.accent();
      Ui.rrect(ctx, x1, y1 - 1, x2, y2 + 1, 4.0F, 0xD0101117);
      Ui.rborder(ctx, x1, y1 - 1, x2, y2 + 1, 4.0F, 1.0F, this.active ? Ui.withAlpha(acc, 0.85F) : 0x1FFFFFFF);
      if (searchOn()) {
         this.ix1 = x2 - 15;
         this.iy1 = y1 - 1;
         this.ix2 = x2;
         this.iy2 = y2 + 1;
         float dt = this.frameDt();
         boolean hov = mx >= this.ix1 && mx < this.ix2 && my >= this.iy1 && my < this.iy2;
         this.iconHover = Anim.approach(this.iconHover, hov ? 1.0F : 0.0F, Ui.SPEED, dt);
         int c = this.active ? acc : Ui.lerp(Ui.DS_FAINT, Ui.DS_TEXT, this.iconHover);
         Ui.icon(ctx, Ui.I_SEARCH, this.ix1 + 3, y1 + (y2 - y1 - 8) / 2.0F, 8.0F, c);
      } else {
         this.ix2 = this.ix1;
      }
      Ui.alpha = base;
   }

   private float dt = 0.016F;

   /** once per chat-screen frame, before anything is drawn */
   public void beginFrame() {
      long now = System.nanoTime();
      this.dt = this.lastFrame == 0L ? 0.016F : Math.min(0.1F, (now - this.lastFrame) / 1.0E9F);
      this.lastFrame = now;
   }

   private float frameDt() {
      return this.dt;
   }

   /** The search panel above the input bar (bottom = top of the input bar). */
   public void drawPanel(GuiGraphicsExtractor ctx, Font font, int screenW, int bottom, String query, int mx, int my) {
      float dt = this.frameDt();
      this.panelAnim = motion() ? Anim.approach(this.panelAnim, this.active ? 1.0F : 0.0F, Ui.SPEED, dt) : (this.active ? 1.0F : 0.0F);
      if (this.panelAnim < 0.01F) {
         return;
      }
      String q = query == null ? "" : query;
      if (!q.equals(this.lastQuery)) {
         this.lastQuery = q;
         this.results = ChatLog.search(q, ROWS);
         this.total = ChatLog.count(q);
         this.sel = Math.min(this.sel, Math.max(0, this.results.size() - 1));
      }
      int w = Math.min(screenW - 4, Math.max(280, Math.min(420, screenW / 2)));
      int rows = Math.max(1, this.results.size());
      int h = HEADER + rows * ROW_H + 6 + FOOTER;
      this.px1 = 2;
      this.px2 = 2 + w;
      this.py2 = bottom - 4 + Math.round((1.0F - this.panelAnim) * 6.0F);
      this.py1 = this.py2 - h;
      float base = Ui.alpha;
      Ui.alpha = this.panelAnim;
      int acc = Ui.accent();
      Ui.rrect(ctx, this.px1, this.py1, this.px2, this.py2, 6.0F, 0xE6121318);
      Ui.rborder(ctx, this.px1, this.py1, this.px2, this.py2, 6.0F, 1.0F, 0x1FFFFFFF);
      Ui.icon(ctx, Ui.I_SEARCH, this.px1 + 7, this.py1 + 4, 8.0F, acc);
      String title = I18n.get("astralclient.chat.search");
      Ui.text(ctx, font, title, this.px1 + 19, this.py1 + 5, Ui.DS_TEXT, false);
      boolean copied = System.currentTimeMillis() - this.copiedAt < 1500L;
      String right = copied ? I18n.get("astralclient.chat.copied") : I18n.get("astralclient.chat.results", this.total);
      Ui.text(ctx, font, right, this.px2 - 7 - font.width(right), this.py1 + 5, copied ? Ui.DS_SUCCESS : Ui.DS_MUTED, false);
      ctx.fill(this.px1 + 1, this.py1 + HEADER - 2, this.px2 - 1, this.py1 + HEADER - 1, Ui.a(0x12FFFFFF));
      int y = this.py1 + HEADER;
      if (this.results.isEmpty()) {
         String s = I18n.get(q.trim().isEmpty() ? "astralclient.chat.typeToSearch" : "astralclient.chat.none");
         Ui.text(ctx, font, s, this.px1 + 8, y + 2, Ui.DS_MUTED, false);
      }
      int hovRow = this.rowAt(mx, my);
      for (int i = 0; i < this.results.size(); i++) {
         ChatLog.Entry e = this.results.get(i);
         boolean sel = i == this.sel;
         if (sel || i == hovRow) {
            Ui.rrect(ctx, this.px1 + 3, y, this.px2 - 3, y + ROW_H, 3.0F, sel ? Ui.withAlpha(acc, 0.16F) : 0x14FFFFFF);
         }
         if (sel) {
            Ui.rrect(ctx, this.px1 + 3, y + 2, this.px1 + 5, y + ROW_H - 2, 1.0F, acc);
         }
         String ts = time(e.time);
         Ui.text(ctx, font, ts, this.px1 + 8, y + 2, Ui.DS_FAINT, false);
         int tx = this.px1 + 12 + font.width(ts);
         String text = e.count > 1 ? e.text + " (x" + e.count + ")" : e.text;
         int avail = this.px2 - 8 - tx;
         if (font.width(text) > avail) {
            text = font.plainSubstrByWidth(text, Math.max(0, avail - font.width("\u2026"))) + "\u2026";
         }
         Ui.text(ctx, font, text, tx, y + 2, sel ? Ui.DS_TEXT : 0xFFC9CCD4, false);
         y += ROW_H;
      }
      ctx.fill(this.px1 + 1, this.py2 - FOOTER - 2, this.px2 - 1, this.py2 - FOOTER - 1, Ui.a(0x12FFFFFF));
      String hint = I18n.get("astralclient.chat.hint");
      if (font.width(hint) > this.px2 - this.px1 - 14) {
         hint = font.plainSubstrByWidth(hint, this.px2 - this.px1 - 14 - font.width("\u2026")) + "\u2026";
      }
      Ui.text(ctx, font, hint, this.px1 + 7, this.py2 - FOOTER + 1, Ui.DS_FAINT, false);
      Ui.alpha = base;
   }
}
