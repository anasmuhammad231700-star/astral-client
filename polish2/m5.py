import sys; sys.path.insert(0,'polish2')
from rep import *
p='hud-1.21.11/src/main/java/com/astralclient/screen/AstralMenuScreen.java'
s=open(p).read()
wp='''   private int renderWaypoints(GuiGraphics ctx, int cx, int cw, int y, int mx, int my) {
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
            this.wpKey = this.minecraft != null ? WaypointsModule.worldKey(this.minecraft) : "";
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
'''
s=between(s,'   private int renderWaypoints(GuiGraphics ctx, int cx, int cw, int y, int mx, int my) {','   private long wpKeyAt;', wp)

st='''   private void renderSettingsTab(GuiGraphics ctx, int mx, int my) {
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
      yy = this.renderRows(ctx, ClientSettings.SETTINGS, cx, cw, yy, cy, cy + ch, mx, my);
      yy += 8;
      int bx = cx;
      bx += this.pill(ctx, bx, yy, this.resetHudLabel, false, mx, my, this.resetHudAction) + 6;
      this.pill(ctx, bx, yy, this.openFolderLabel, false, mx, my, this.openFolderAction);
      // SHARE: description card with export / import
      int shareY = this.sectionLabel(ctx, this.shareS, cx, yy + 30);
      int shareH = this.noteLines(N_SHARE, cw - 8).size() * 10 + 40;
      Ui.card(ctx, cx, shareY, cx + cw, shareY + shareH, Ui.R_CARD, 0.0F);
      int ny = this.note(ctx, cx + 4, cw - 8, shareY + 10, N_SHARE);
      int sbx = cx + 10;
      sbx += this.pill(ctx, sbx, ny + 4, this.shareExport, true, mx, my, this.exportAction) + 6;
      this.pill(ctx, sbx, ny + 4, this.shareImport, false, mx, my, this.importAction);
      // ABOUT: version, language and fair-play notes in one card
      int about = this.sectionLabel(ctx, this.aboutS, cx, shareY + shareH + 16);
      int aboutH = (this.noteLines(N_VERSION, cw - 8).size() + this.noteLines(N_LANG, cw - 8).size() + this.noteLines(N_FAIR, cw - 8).size()) * 10 + 8 + 18;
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

'''
s=between(s,'   private void renderSettingsTab(GuiGraphics ctx, int mx, int my) {','   private void glyph(GuiGraphics ctx,', st)
open(p,'w').write(s)
