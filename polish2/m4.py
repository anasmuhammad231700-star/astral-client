import sys; sys.path.insert(0,'polish2')
from rep import *
p='hud-1.21.11/src/main/java/com/astralclient/screen/AstralMenuScreen.java'
s=open(p).read()
modset='''   private void renderModuleSettings(GuiGraphics ctx, Module m, int mx, int my) {
      int x1 = this.cX;
      int y1 = this.cTop;
      int x2 = this.cRight;
      int y2 = this.cBottom;
      float open = animationsOn() ? Anim.easeOutCubic((System.nanoTime() - this.subOpenedAt) / 1.0E6F / 170.0F) : 1.0F;
      float oa = Ui.alpha;
      Ui.alpha = oa * open;
      Matrix3x2fStack ms = ctx.pose();
      ms.pushMatrix();
      ms.translate((1.0F - open) * 8.0F, 0.0F);
      int cx = x1;
      int cy = y1;
      int cw = x2 - x1 - 8;
      // header card: back, icon, name + description, master switch
      int hh = 40;
      Ui.card(ctx, cx, cy, cx + cw, cy + hh, Ui.R_CARD, 0.0F);
      int bkx = cx + 10;
      int bky = cy + 10;
      boolean bh = Ui.inside(mx, my, bkx, bky, 20, 20);
      this.hBack = this.ease(this.hBack, bh ? 1.0F : 0.0F, SPEED);
      Ui.rrect(ctx, bkx, bky, bkx + 20, bky + 20, Ui.R_SMALL, Ui.lerp(Ui.lerp(0xFF20232C, 0xFF2A2E39, this.hBack), Ui.DS_PRESS, this.pressed(bh)));
      Ui.rborder(ctx, bkx, bky, bkx + 20, bky + 20, Ui.R_SMALL, 1.0F, Ui.lerp(Ui.DS_BORDER, Ui.DS_BORDER_STRONG, this.hBack));
      Ui.icon(ctx, Ui.I_BACK, bkx + 5, bky + 5, 10.0F, Ui.lerp(INK_MUTED, INK, this.hBack));
      this.hit(bkx, bky, 20, 20, this.backAction);
      boolean on = m.isEnabled();
      AstralMenuScreen.Card card = this.cards.get(m);
      float t = card != null ? (card.tog = this.ease(card.tog, on ? 1.0F : 0.0F, SPEED)) : (on ? 1.0F : 0.0F);
      int ix = bkx + 30;
      int iy = cy + 8;
      Ui.rrect(ctx, ix, iy, ix + 24, iy + 24, Ui.R_SMALL, 0xFF20232C);
      if (t > 0.01F) {
         Ui.rrect(ctx, ix, iy, ix + 24, iy + 24, Ui.R_SMALL, accentA(0.18F * t));
      }

      this.texture(ctx, ModuleIconTextures.of(m), ix + 2, iy + 2, 20, 20, true);
      String name = card != null ? card.name : m.name();
      String desc = card != null ? card.desc : I18n.get(m.descKey(), new Object[0]);
      int textW = cw - (ix + 34 - cx) - 46;
      if (card != null && card.headerDescW != textW) {
         card.headerDescW = textW;
         card.headerDesc = this.trim(desc, textW);
      }

      Ui.text(ctx, this.font, name, ix + 34, iy + 3, INK, false);
      Ui.text(ctx, this.font, card != null ? card.headerDesc : desc, ix + 34, iy + 14, INK_MUTED, false);
      int sx = cx + cw - 12 - 22;
      boolean th = Ui.inside(mx, my, sx - 4, cy + 12, 30, 16);
      this.hHdrToggle = this.ease(this.hHdrToggle, th ? 1.0F : 0.0F, SPEED);
      this.switchControl(ctx, sx, cy + 14, t, this.hHdrToggle);
      this.hit(sx - 4, cy + 12, 30, 16, this.toggleEditingAction);
      int top = cy + hh + 10;
      int bottom = y2 - 4;
      this.settingRows.clear();

      for (Setting s : m.settings) {
         if (!s.hidden) {
            this.settingRows.add(s);
         }
      }

      this.viewHeight = bottom - top;
      this.scissor(ctx, cx - 4, top, cx + cw + 4, bottom);
      this.clipY1 = top;
      this.clipY2 = bottom;
      int y0 = top - Math.round(this.scroll);
      int y = y0;
      if (!this.settingRows.isEmpty()) {
         y = this.sectionLabel(ctx, this.optionsS, cx, y);
         y = this.renderRows(ctx, this.settingRows, cx, cw, y, top, bottom, mx, my);
         y += 10;
      }

      int bx = cx;
      bx += this.pill(ctx, bx, y, this.resetLabel, false, mx, my, this.resetModuleAction) + 6;
      if (m instanceof HudModule) {
         this.pill(ctx, bx, y, this.editHudLabel, true, mx, my, this.openEditorAction);
      }

      y += 30;
      if (m == Modules.WAYPOINTS) {
         y = this.renderWaypoints(ctx, cx, cw, y, mx, my);
      }

      this.contentHeight = y - y0 + 4;
      this.clipY1 = Integer.MIN_VALUE;
      this.clipY2 = Integer.MAX_VALUE;
      ctx.disableScissor();
      this.gridScrollbar(ctx, cx + cw + 4, top, bottom - top, mx, my);
      ms.popMatrix();
      Ui.alpha = oa;
   }

   /** Uppercase, letter-spaced micro-label in faint ink (design system section header). Returns the y below it. */
   private int sectionLabel(GuiGraphics ctx, Ui.Spaced label, int x, int y) {
      label.draw(ctx, this.font, x + 2, y + 1, INK_DIM);
      return y + 14;
   }

'''
s=between(s,'   private void renderModuleSettings(GuiGraphics ctx, Module m, int mx, int my) {','   // ------------------------------------------------------------------ types', modset)

rows='''   /** A group of setting rows: one card, hairline dividers between rows, an inset highlight on hover. */
   private int renderRows(GuiGraphics ctx, List<Setting> rows, int x, int w, int y, int top, int bottom, int mx, int my) {
      int n = rows.size();
      if (n == 0) {
         return y;
      }

      int gh = n * ROW_H;
      if (y + gh > top && y < bottom) {
         Ui.card(ctx, x, y, x + w, y + gh, Ui.R_CARD, 0.0F);
      }

      for (int i = 0; i < n; i++) {
         Setting s = rows.get(i);
         boolean show = y + ROW_H > top && y < bottom;
         if (show) {
            boolean hov = Ui.inside(mx, my, x, y, w, ROW_H) && my >= top && my < bottom;
            float h = this.anims.get(s, hov ? 1.0F : 0.0F, SPEED, this.dt);
            if (i > 0) {
               ctx.fill(x + 10, y, x + w - 10, y + 1, Ui.a(Ui.DS_BORDER));
            }

            if (h > 0.01F) {
               Ui.rrect(ctx, x + 2, y + 2, x + w - 2, y + ROW_H - 2, Ui.R_SMALL, Ui.withAlpha(SURF_HI, h));
            }

            int ctrlW = this.controlWidth(s, w);
            Ui.text(ctx, this.font, this.rowLabel(s, w - ctrlW - 26), x + 10, y + 8, Ui.lerp(0xFFD5D7DE, INK, h), false);
            this.control(ctx, s, x, w, y, mx, my, h, top, bottom);
         } else if (s instanceof StringSetting ss) {
            AstralTextBox f = this.fields.get(ss);
            if (f != null && f.focused) {
               f.focused = false;
            }
         }

         y += ROW_H;
      }

      return y;
   }
'''
s=between(s,'   private int renderRows(GuiGraphics ctx, List<Setting> rows,','   private int controlWidth(Setting s, int w) {', rows)
# control offsets for ROW_H 24
for a,b in [
('''         Ui.toggle(ctx, right - 22, y + 4, t, hover);
         this.hit(x, y, w, ROW_H - 2, this.boolToggle(b));''','''         Ui.toggle(ctx, right - 22, y + 6, t, hover);
         this.hit(x, y, w, ROW_H, this.boolToggle(b));'''),
('''         int tx = right - 36 - tw;
         int ty = y + 9;''','''         int tx = right - 36 - tw;
         int ty = y + 11;'''),
('''         boolean kh = this.dragging == n || Ui.inside(mx, my, tx - 4, y + 2, tw + 8, 16);''','''         boolean kh = this.dragging == n || Ui.inside(mx, my, tx - 4, y + 4, tw + 8, 16);'''),
('''         Ui.text(ctx, this.font, v, right - this.font.width(v), y + 6, Ui.lerp(INK_MUTED, INK, Math.max(k, hover)), false);''','''         Ui.text(ctx, this.font, v, right - this.font.width(v), y + 8, Ui.lerp(INK_MUTED, INK, Math.max(k, hover)), false);'''),
('''         this.hit(tx - 4, y + 2, tw + 8, 16, this.numberGrab(n, tx, tw));''','''         this.hit(tx - 4, y + 4, tw + 8, 16, this.numberGrab(n, tx, tw));'''),
('''            float cyp = y + 10;''','''            float cyp = y + 12;'''),
('''            boolean h = Ui.inside(mx, my, (int)cxp - 6, y + 3, 12, 14);''','''            boolean h = Ui.inside(mx, my, (int)cxp - 6, y + 5, 12, 14);'''),
('''            this.hit((int)cxp - 6, y + 3, 12, 14, picks[i]);''','''            this.hit((int)cxp - 6, y + 5, 12, 14, picks[i]);'''),
('''         this.pillFixed(ctx, bx, y + 2, bw, this.modeLabel(md), false, mx, my, cyc[0], md);
         this.hit(bx, y + 2, bw, 16, 1, cyc[1]);''','''         this.pillFixed(ctx, bx, y + 4, bw, this.modeLabel(md), false, mx, my, cyc[0], md);
         this.hit(bx, y + 4, bw, 16, 1, cyc[1]);'''),
('''         this.pillFixed(ctx, bx, y + 2, bw, label, this.listening == k, mx, my, this.listenAction(k), k);''','''         this.pillFixed(ctx, bx, y + 4, bw, label, this.listening == k, mx, my, this.listenAction(k), k);'''),
('''         f.y = y + 2;
         f.w = fw;
         f.h = 16;
         if (y + 2 >= top && y + 18 <= bottom) {''','''         f.y = y + 4;
         f.w = fw;
         f.h = 16;
         if (y + 4 >= top && y + 20 <= bottom) {'''),
]:
    s=ed(s,a,b)
open(p,'w').write(s)
