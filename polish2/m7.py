import sys; sys.path.insert(0,'polish2')
from rep import *
base='hud-1.21.11/src/main/java/com/astralclient/screen/'
# ---------------- BugReport
p=base+'BugReportScreen.java'
s=open(p).read()
s=ed(s,'''   private final Runnable sendAction = this::send;''','''   private final Runnable sendAction = this::send;
   private float hCloseX;
   private int cancelW;
   private int sendW;''')
s=ed(s,'''      this.wrapW = -1;
      this.changed();
   }''','''      this.cancelW = Math.max(72, this.font.width(this.cancelLabel) + 28);
      this.sendW = Math.max(72, this.font.width(this.sendLabel) + 28);
      this.wrapW = -1;
      this.changed();
   }''')
s=between(s,'''      int w = this.panelW();
      int px = (this.width - w) / 2;
      int boxH = LINES * 10 + 10;''','''   private void send() {''','''      int w = this.panelW();
      int px = (this.width - w) / 2;
      int boxH = LINES * 10 + 12;
      int ph = 40 + boxH + 56;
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

      boolean ready = typing && BugReport.sanitize(this.text).length() >= BugReport.MIN_CHARS;
      float oa = Ui.alpha;
      Ui.alpha = oa * (ready ? 1.0F : 0.55F);
      this.button(ctx, sx, btnY, px + w - sx, 18, this.sendLabel, true, mx, my, this.sendAction);
      Ui.alpha = oa;
      Notice.render(ctx, this.font, this.width / 2, 8);
   }

''')
open(p,'w').write(s)
