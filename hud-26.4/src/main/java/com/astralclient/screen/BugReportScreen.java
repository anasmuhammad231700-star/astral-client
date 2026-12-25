package com.astralclient.screen;

import com.astralclient.network.BugReport;
import com.astralclient.util.Notice;
import com.astralclient.util.Ui;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringUtil;

/** "Report a bug": a short wrapped text area sent to the Astral worker together with version and active mods. */
public class BugReportScreen extends AstralScreen {
   private static final int LINES = 6;
   private static String draft = "";
   private final Screen parent;
   private String text = draft;
   private final List<String> wrapped = new ArrayList<>();
   private int wrapW = -1;
   private String counter = "";
   /** 0 typing, 1 sending, 2 sent, 3 failed */
   private volatile int state;
   private volatile long doneAt;
   private Component title2;
   private Component cancelLabel;
   private Component sendLabel;
   private String hint = "";
   private String placeholder = "";
   private String sendingText = "";
   private String failText = "";
   private String tooShortText = "";
   private String waitText = "";
   private String sentText = "";
   private String localError = "";
   private long localErrorAt;
   private float focusAnim = 1.0F;
   private final Runnable backAction = this::back;
   private final Runnable sendAction = this::send;
   private float hCloseX;
   private int cancelW;
   private int sendW;
   private boolean longEnough;

   public BugReportScreen(Screen parent) {
      super(Component.translatable("astralclient.bug.title"), true);
      this.parent = parent;
   }

   @Override
   protected void init() {
      this.title2 = Component.translatable("astralclient.bug.title");
      this.cancelLabel = Component.translatable("gui.cancel");
      this.sendLabel = Component.translatable("astralclient.bug.send");
      this.hint = I18n.get("astralclient.bug.hint");
      this.placeholder = I18n.get("astralclient.bug.placeholder");
      this.sendingText = I18n.get("astralclient.bug.sending");
      this.failText = I18n.get("astralclient.bug.fail");
      this.tooShortText = I18n.get("astralclient.bug.tooShort");
      this.waitText = I18n.get("astralclient.bug.wait");
      this.sentText = I18n.get("astralclient.bug.sent");
      int w = this.panelW();
      this.hint = this.fit(this.hint, w);
      this.placeholder = this.fit(this.placeholder, w - 12);
      this.sendingText = this.fit(this.sendingText, w - 50);
      this.failText = this.fit(this.failText, w - 50);
      this.sentText = this.fit(this.sentText, w - 50);
      this.tooShortText = this.fit(this.tooShortText, w - 50);
      this.cancelW = Math.max(72, this.font.width(this.cancelLabel) + 28);
      this.sendW = Math.max(72, this.font.width(this.sendLabel) + 28);
      this.wrapW = -1;
      this.changed();
   }

   private String fit(String s, int w) {
      return this.font.width(s) <= w ? s : this.font.plainSubstrByWidth(s, Math.max(0, w - this.font.width("…"))) + "…";
   }

   private int panelW() {
      return Math.max(160, Math.min(340, this.width - 40));
   }

   private void changed() {
      draft = this.text;
      this.counter = this.text.length() + "/" + BugReport.MAX_CHARS;
      this.longEnough = BugReport.sanitize(this.text).length() >= BugReport.MIN_CHARS;
      this.wrapW = -1;
      if (this.state == 3) {
         this.state = 0;
      }
   }

   private void rewrap(int w) {
      this.wrapW = w;
      this.wrapped.clear();
      String rest = this.text;
      while (!rest.isEmpty()) {
         String part = this.font.plainSubstrByWidth(rest, w);
         if (part.isEmpty()) {
            part = rest.substring(0, 1);
         } else if (part.length() < rest.length()) {
            int sp = part.lastIndexOf(' ');
            if (sp > 0) {
               part = part.substring(0, sp + 1);
            }
         }

         this.wrapped.add(part);
         rest = rest.substring(part.length());
      }
   }

   @Override
   public void tick() {
      if (this.state == 2 && System.currentTimeMillis() - this.doneAt > 900L) {
         this.state = 4;
         this.back();
      }
   }

   private void back() {
      if (this.minecraft != null) {
         this.minecraft.gui.setScreen(this.parent);
      }
   }

   @Override
   protected void finishClose() {
      this.back();
   }

   @Override
   public void onClose() {
      this.back();
   }

   @Override
   public void render(GuiGraphicsExtractor ctx, int mx, int my, float delta) {
      com.astralclient.util.UiFont.setPixelScale(net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale());
      this.beginFrame();
      this.hits.clear();
      this.drawDim(ctx, 0xA0000000);
      int w = this.panelW();
      int px = (this.width - w) / 2;
      int boxH = LINES * 10 + 12;
      int ph = 40 + boxH + 49;
      int py = (this.height - ph) / 2;
      Ui.panel(ctx, px - 14, py - 12, px + w + 14, py + ph + 4, Ui.R_PANEL);
      // header: title + hint, close button
      Ui.text(ctx, this.font, this.title2, px, py, Ui.DS_TEXT, false);
      Ui.text(ctx, this.font, this.hint, px, py + 13, Ui.DS_MUTED, false);
      int cxb = px + w - 18;
      int cyb = py - 4;
      boolean xh = Ui.inside(mx, my, cxb, cyb, 18, 18);
      this.hCloseX = animationsOn() ? com.astralclient.util.Anim.approach(this.hCloseX, xh ? 1.0F : 0.0F, Ui.SPEED, this.dt) : (xh ? 1.0F : 0.0F);
      Ui.iconButton(ctx, cxb, cyb, 18, 18, Ui.I_CLOSE, 8.0F, this.hCloseX, this.pressed(xh));
      this.hit(cxb, cyb, 18, 18, this.backAction);
      int bx = px;
      int by = py + 32;
      boolean typing = this.state == 0 || this.state == 3;
      this.focusAnim = animationsOn() ? com.astralclient.util.Anim.approach(this.focusAnim, typing ? 1.0F : 0.0F, Ui.SPEED, this.dt) : (typing ? 1.0F : 0.0F);
      Ui.field(ctx, bx, by, w, boxH, 0.0F, this.focusAnim);
      int caret = Ui.a(Ui.accent());
      int innerW = w - 16;
      if (this.wrapW != innerW) {
         this.rewrap(innerW);
      }

      if (this.text.isEmpty()) {
         Ui.text(ctx, this.font, this.placeholder, bx + 8, by + 7, Ui.DS_FAINT, false);
         if (typing && System.currentTimeMillis() / 500L % 2L == 0L) {
            ctx.fill(bx + 8, by + 6, bx + 9, by + 16, caret);
         }
      } else {
         int first = Math.max(0, this.wrapped.size() - LINES);
         int ly = by + 7;
         int end = bx + 8;
         for (int i = first; i < this.wrapped.size(); i++) {
            end = Ui.text(ctx, this.font, this.wrapped.get(i), bx + 8, ly, Ui.DS_TEXT, false);
            ly += 10;
         }

         if (typing && System.currentTimeMillis() / 500L % 2L == 0L) {
            int cy = ly - 10;
            ctx.fill(end + 1, cy - 1, end + 2, cy + 9, caret);
         }
      }

      int cw = this.font.width(this.counter);
      boolean full = this.text.length() >= BugReport.MAX_CHARS;
      Ui.text(ctx, this.font, this.counter, bx + w - cw, by + boxH + 6, full ? Ui.DS_WARNING : Ui.DS_FAINT, false);
      String status = "";
      int statusColor = Ui.DS_MUTED;
      if (this.state == 1) {
         status = this.sendingText;
      } else if (this.state == 2) {
         status = this.sentText;
         statusColor = Ui.DS_SUCCESS;
      } else if (this.state == 3) {
         status = this.failText;
         statusColor = Ui.DS_DANGER;
      } else if (!this.localError.isEmpty() && System.currentTimeMillis() - this.localErrorAt < 2500L) {
         status = this.localError;
         statusColor = Ui.DS_WARNING;
      }

      if (!status.isEmpty()) {
         Ui.circle(ctx, bx + 3, by + boxH + 9.5F, 2.0F, statusColor);
         Ui.text(ctx, this.font, status, bx + 9, by + boxH + 6, statusColor, false);
      }

      // footer: hairline, then Cancel + Send right-aligned (Send dimmed until the report is long enough)
      int fy = by + boxH + 22;
      Ui.divider(ctx, px - 13, px + w + 13, fy);
      int btnY = fy + 9;
      int sx = px + w - this.sendW;
      int cx = sx - 6 - this.cancelW;
      if (cx < px) {
         int half = (w - 6) / 2;
         cx = px;
         sx = px + half + 6;
         this.button(ctx, cx, btnY, half, 18, this.cancelLabel, false, mx, my, this.backAction);
      } else {
         this.button(ctx, cx, btnY, this.cancelW, 18, this.cancelLabel, false, mx, my, this.backAction);
      }

      boolean ready = typing && this.longEnough;
      float oa = Ui.alpha;
      Ui.alpha = oa * (ready ? 1.0F : 0.55F);
      this.button(ctx, sx, btnY, px + w - sx, 18, this.sendLabel, true, mx, my, this.sendAction);
      Ui.alpha = oa;
      Notice.render(ctx, this.font, this.width / 2, 8);
   }

   private void send() {
      if (this.state == 1 || this.state == 2 || this.state == 4) {
         return;
      }

      String t = BugReport.sanitize(this.text);
      if (t.length() < BugReport.MIN_CHARS) {
         this.localError = this.tooShortText;
         this.localErrorAt = System.currentTimeMillis();
         return;
      }

      int wait = BugReport.cooldownSeconds();
      if (wait > 0) {
         this.localError = this.fit(String.format(this.waitText, wait), this.panelW() - 50);
         this.localErrorAt = System.currentTimeMillis();
         return;
      }

      this.state = 1;
      boolean started = BugReport.send(t, code -> {
         boolean ok = code >= 200 && code < 300;
         this.doneAt = System.currentTimeMillis();
         if (ok) {
            draft = "";
            Notice.show(this.sentText, true);
            this.state = 2;
         } else {
            Notice.show(this.failText, false);
            this.state = 3;
         }
      });
      if (!started) {
         this.state = 0;
         this.localError = this.sendingText;
         this.localErrorAt = System.currentTimeMillis();
      }
   }

   private void setText(String s) {
      if (s.length() > BugReport.MAX_CHARS) {
         s = s.substring(0, BugReport.MAX_CHARS);
      }

      if (!s.equals(this.text)) {
         this.text = s;
         this.changed();
      }
   }

   private boolean editable() {
      return this.state == 0 || this.state == 3;
   }

   @Override
   public boolean mouseClicked(double mx, double my, int button) {
      this.clickHits(mx, my, button);
      return true;
   }

   @Override
   public boolean charTyped(char chr, int modifiers) {
      if (this.editable() && StringUtil.isAllowedChatCharacter(chr)) {
         this.setText(this.text + chr);
      }

      return true;
   }

   @Override
   public boolean keyPressed(int key, int scanCode, int modifiers) {
      if (key == 256) {
         this.back();
         return true;
      } else if (key == 257 || key == 335) {
         this.send();
         return true;
      } else if (!this.editable()) {
         return true;
      } else if (key == 259) {
         if (!this.text.isEmpty()) {
            if (hasControlDown()) {
               String t = this.text.stripTrailing();
               int i = t.lastIndexOf(' ');
               this.setText(i < 0 ? "" : t.substring(0, i + 1));
            } else {
               this.setText(this.text.substring(0, this.text.length() - 1));
            }
         }

         return true;
      } else if (key == 86 && hasControlDown()) {
         String clip = this.minecraft != null ? this.minecraft.keyboardHandler.getClipboard() : null;
         if (clip != null) {
            this.setText(this.text + StringUtil.filterText(clip.replace('\n', ' ').replace('\r', ' ').replace('\t', ' ')));
         }

         return true;
      } else {
         return true;
      }
   }
}
