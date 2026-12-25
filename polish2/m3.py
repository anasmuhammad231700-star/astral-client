import sys; sys.path.insert(0,'polish2')
from rep import *
p='hud-1.21.11/src/main/java/com/astralclient/screen/AstralMenuScreen.java'
s=open(p).read()
grid='''   private void renderMods(GuiGraphics ctx, int mx, int my) {
      int x = this.cX;
      int top = this.cTop;
      boolean searching = !this.search.getText().trim().isEmpty();
      String title = searching ? this.resultsTitle : this.catNames[this.cat.ordinal()];
      if (title != this.titleFor || this.titleForW != this.gridW - 80) {
         this.titleFor = title;
         this.titleForW = this.gridW - 80;
         this.titleShown = this.trim(title, this.gridW - 80);
      }

      // category header: line icon, title, count chip
      Ui.icon(ctx, searching ? Ui.I_SEARCH : this.cat.icon, x + 1, top + 1, 10.0F, searching ? INK_MUTED : accent());
      int tx = Ui.text(ctx, this.font, this.titleShown, x + 17, top + 2, INK, false);
      int cw = this.font.width(this.visibleCount) + 10;
      Ui.rrect(ctx, tx + 6, top, tx + 6 + cw, top + 12, 6.0F, 0x0AFFFFFF);
      Ui.rborder(ctx, tx + 6, top, tx + 6 + cw, top + 12, 6.0F, 1.0F, Ui.DS_BORDER);
      Ui.text(ctx, this.font, this.visibleCount, tx + 11, top + 2, INK_DIM, false);
      int gy = top + 20;
      this.renderGrid(ctx, x, gy, this.gridW, this.cBottom - gy, mx, my);
   }

   private void renderGrid(GuiGraphics ctx, int cx, int cy, int cw, int ch, int mx, int my) {
      this.cardH = ClientSettings.cardDescriptions.get() ? CARD_H_DESC : CARD_H;
      int rows = (this.visible.size() + this.cols - 1) / this.cols;
      this.contentHeight = rows * (this.cardH + CARD_GAP) - CARD_GAP + 6;
      this.viewHeight = ch;
      this.scissor(ctx, cx - 4, cy, cx + cw + 4, cy + ch);
      this.clipY1 = cy;
      this.clipY2 = cy + ch;
      float baseAlpha = Ui.alpha;
      long now = System.nanoTime();
      boolean inView = my >= cy && my < cy + ch;
      int iscroll = Math.round(this.scroll);

      for (int i = 0; i < this.visible.size(); i++) {
         AstralMenuScreen.Card c = this.visible.get(i);
         int x = cx + i % this.cols * (this.cardW + CARD_GAP);
         int y = cy + 3 + i / this.cols * (this.cardH + CARD_GAP) - iscroll;
         if (y + this.cardH >= cy && y <= cy + ch) {
            float appear = animationsOn() ? Anim.easeOutCubic(((now - this.listAnimStart) / 1.0E6F - Math.min(i, 16) * 8.0F) / 160.0F) : 1.0F;
            if (appear > 0.0F) {
               Ui.alpha = baseAlpha * appear;
               boolean hov = inView && Ui.inside(mx, my, x, y, this.cardW, this.cardH);
               this.renderCard(ctx, c, x, y + (1.0F - appear) * 4.0F, this.cardW, this.cardH, mx, my, hov, inView);
               Ui.alpha = baseAlpha;
               this.hit(x, y, this.cardW, this.cardH, c.toggle);
               this.hit(x, y, this.cardW, this.cardH, 1, c.open);
               this.hit(x + this.cardW - 28, y + this.cardH - 24, 20, 16, c.open);
               this.hit(x + this.cardW - 19, y + 5, 14, 13, c.fav);
            }
         }
      }

      Ui.alpha = baseAlpha;
      if (this.visible.isEmpty()) {
         this.renderEmpty(ctx, cx, cy, cw, ch, mx, my);
      }

      this.clipY1 = Integer.MIN_VALUE;
      this.clipY2 = Integer.MAX_VALUE;
      ctx.disableScissor();
      this.gridScrollbar(ctx, cx + cw + 4, cy, ch, mx, my);
   }

   /** Empty state: icon tile, title, one muted line and (for a search) a Clear search button. */
   private void renderEmpty(GuiGraphics ctx, int cx, int cy, int cw, int ch, int mx, int my) {
      boolean searching = !this.search.getText().trim().isEmpty();
      boolean favs = !searching && this.cat == AstralMenuScreen.Cat.FAVORITES;
      int mid = cx + cw / 2;
      int y = cy + Math.max(16, ch / 2 - 52);
      int s = 32;
      Ui.rrect(ctx, mid - s / 2, y, mid + s / 2, y + s, Ui.R_CARD, SURF);
      Ui.rborder(ctx, mid - s / 2, y, mid + s / 2, y + s, Ui.R_CARD, 1.0F, EDGE);
      Ui.icon(ctx, favs ? Ui.I_STAR : (searching ? Ui.I_SEARCH : this.cat.icon), mid - 7, y + 9, 14.0F, favs ? FAV : INK_MUTED);
      y += s + 10;
      Ui.centered(ctx, this.font, favs ? this.noFavorites : this.noResults, mid, y, INK, false);
      y += 13;
      String hint = favs ? this.noFavoritesHint : (searching ? this.noResultsHint : "");
      if (!hint.isEmpty()) {
         if (this.emptyHintFor != hint || this.emptyHintW != cw - 20) {
            this.emptyHintFor = hint;
            this.emptyHintW = cw - 20;
            this.emptyHintShown = this.trim(hint, cw - 20);
         }

         Ui.centered(ctx, this.font, this.emptyHintShown, mid, y, INK_MUTED, false);
         y += 18;
      }

      if (searching) {
         int bw = this.font.width(this.clearSearchLabel) + 24;
         this.pillFixed(ctx, mid - bw / 2, y, bw, this.clearSearchLabel, false, mx, my, this.clearSearchAction, this.clearSearchLabel);
      }
   }

   private String emptyHintFor;
   private int emptyHintW;
   private String emptyHintShown = "";

   private void renderCard(GuiGraphics ctx, AstralMenuScreen.Card c, int x, float yf, int w, int ch, int mx, int my, boolean hov, boolean inView) {
      Module m = c.m;
      boolean on = m.isEnabled();
      c.hover = this.ease(c.hover, hov ? 1.0F : 0.0F, SPEED);
      c.tog = this.ease(c.tog, on ? 1.0F : 0.0F, SPEED);
      float h = c.hover;
      float t = c.tog;
      float y = yf;
      int yi = Math.round(y);
      int acc = accent();
      float press = this.pressed(hov) * 0.7F;
      // card: surface-2 + hairline; hover -> surface-3 + border-strong; pressed a touch darker; enabled -> accent hairline (no lift, no glow)
      Ui.rrect(ctx, x, y, x + w, y + ch, Ui.R_CARD, Ui.lerp(Ui.lerp(Ui.DS_CARD, Ui.DS_HOVER, h), Ui.DS_PRESS, press));
      Ui.rborder(ctx, x, y, x + w, y + ch, Ui.R_CARD, 1.0F, Ui.lerp(Ui.lerp(Ui.DS_BORDER, Ui.DS_BORDER_STRONG, h), Ui.withAlpha(acc, 0.45F), t * 0.8F));
      // header row: icon tile | name + meta (category or NEW) | favourite star
      int ix = x + 8;
      int iy = yi + 8;
      Ui.rrect(ctx, ix, iy, ix + 26, iy + 26, Ui.R_SMALL, Ui.lerp(0xFF20232C, 0xFF262A34, h));
      if (t > 0.01F) {
         Ui.rrect(ctx, ix, iy, ix + 26, iy + 26, Ui.R_SMALL, Ui.withAlpha(acc, 0.18F * t));
      }

      float oa = Ui.alpha;
      Ui.alpha = oa * (0.6F + 0.4F * Math.max(t, h));
      this.texture(ctx, ModuleIconTextures.of(m), ix + 3, iy + 3, 20, 20, true);
      Ui.alpha = oa;
      int nx = x + 42;
      int nameMax = w - 42 - 22;
      if (c.nameFitW != nameMax) {
         c.nameFitW = nameMax;
         c.nameShown = this.trim(c.name, nameMax);
         c.catShown = this.trim(c.catLabel, w - 42 - 8 - (this.font.width(this.newWord) + 10));
      }

      Ui.text(ctx, this.font, c.nameShown, nx, yi + 10, Ui.lerp(0xFFC9CCD5, INK, Math.max(t, h)), false);
      int metaX = nx;
      if (ModuleTags.isNew(m)) {
         int nw = this.font.width(this.newWord) + 6;
         Ui.rrect(ctx, nx, y + 21.0F, nx + nw, y + 31.0F, 3.0F, Ui.withAlpha(GOOD, 0.16F));
         Ui.text(ctx, this.font, this.newWord, nx + 3, yi + 22, GOOD, false);
         metaX += nw + 5;
      }

      Ui.text(ctx, this.font, c.catShown, metaX, yi + 22, INK_DIM, false);
      boolean fav = ClientSettings.isFavorite(m.id);
      boolean fh = inView && Ui.inside(mx, my, x + w - 19, yi + 5, 14, 13);
      c.star = this.ease(c.star, fh ? 1.0F : 0.0F, SPEED);
      if (fav) {
         Ui.icon(ctx, Ui.I_STAR_FILL, x + w - 17, yi + 6, 10.0F, Ui.lerp(FAV, 0xFFFFD88A, c.star));
      } else if (h > 0.01F) {
         Ui.icon(ctx, Ui.I_STAR, x + w - 17, yi + 6, 10.0F, Ui.withAlpha(Ui.lerp(INK_DIM, INK_MUTED, c.star), h));
      }

      // description: two muted lines on the full card width
      if (ch > 60) {
         int dw = w - 16;
         if (c.wrapW != dw) {
            this.wrap(c, dw);
         }

         Ui.text(ctx, this.font, c.line1, x + 8, yi + 41, INK_MUTED, false);
         if (!c.line2.isEmpty()) {
            Ui.text(ctx, this.font, c.line2, x + 8, yi + 51, INK_MUTED, false);
         }
      }

      // footer row: switch + state word | settings gear
      int fy = yi + ch - 20;
      this.switchControl(ctx, x + 8, fy, t, h);
      int sw = t >= 0.5F ? this.enabledWordW : this.disabledWordW;
      if (36 + sw + 30 <= w) {
         Ui.text(ctx, this.font, t >= 0.5F ? this.enabledWord : this.disabledWord, x + 36, fy + 2, t >= 0.5F ? Ui.lerp(INK_MUTED, acc, 0.75F) : INK_DIM, false);
      }

      int gx = x + w - 28;
      int gy = yi + ch - 24;
      boolean gh = inView && Ui.inside(mx, my, gx, gy, 20, 16);
      c.gear = this.ease(c.gear, gh ? 1.0F : 0.0F, SPEED);
      float gp = this.pressed(gh);
      if (c.gear > 0.01F || gp > 0.0F) {
         Ui.rrect(ctx, gx, gy, gx + 20, gy + 16, Ui.R_SMALL, Ui.lerp(Ui.withAlpha(0xFF2A2E39, c.gear), Ui.DS_PRESS, gp));
      }

      Matrix3x2fStack ms = ctx.pose();
      ms.pushMatrix();
      ms.translate(gx + 10.0F, gy + 8.0F);
      ms.rotate(c.gear * (float)(Math.PI / 4.0));
      Ui.icon(ctx, Ui.I_GEAR, -5.0F, -5.0F, 10.0F, Ui.lerp(Ui.lerp(INK_DIM, INK_MUTED, h), INK, c.gear));
      ms.popMatrix();
   }
'''
s=between(s,'   private void renderMods(GuiGraphics ctx, int mx, int my) {','   private void wrap(AstralMenuScreen.Card c, int w) {', grid)
s=ed(s,'''      String catLabel = "";''','''      String catLabel = "";
      String catShown = "";''')
open(p,'w').write(s)
