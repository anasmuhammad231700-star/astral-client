import sys; sys.path.insert(0,'polish2')
from rep import *
p='hud-1.21.11/src/main/java/com/astralclient/screen/AstralMenuScreen.java'
s=open(p).read()
header='''   private void renderHeader(GuiGraphics ctx, int mx, int my) {
      int y = this.py;
      int midY = y + (HEADER - 8) / 2 + 1;
      // wordmark: logo, ASTRAL (bold), letter-spaced CLIENT in faint ink
      this.texture(ctx, AstralClient.LOGO, this.px + 14, y + (HEADER - 16) / 2, 16, 16, true);
      int tx = Ui.text(ctx, this.font, this.brand, this.px + 36, midY, INK, false);
      if (this.showClientWord) {
         this.clientWordS.draw(ctx, this.font, tx + 6, midY, INK_DIM);
      }

      // search: line icon, placeholder, keyboard hint when idle, clear button once there is text
      boolean hasText = !this.search.getText().isEmpty();
      this.search.padRight = hasText ? 16 : 0;
      this.search.render(ctx, this.font, mx, my, this.dt);
      int sty = this.search.y + (this.search.h - 8) / 2 + 1;
      if (!hasText && !this.search.focused) {
         Ui.text(ctx, this.font, this.searchHintShown, this.search.x + 20, sty, INK_DIM, false);
         int kx = this.search.x + this.search.w - this.kbdSearchW - 5;
         if (kx > this.search.x + 24 + this.font.width(this.searchHintShown)) {
            Ui.kbd(ctx, this.font, this.kbdSearch, kx, this.search.y + (this.search.h - 11) / 2);
         }
      }

      this.clearShown = hasText;
      if (hasText) {
         this.clearX = this.search.x + this.search.w - 17;
         this.clearY = this.search.y + (this.search.h - 14) / 2;
         boolean ch = Ui.inside(mx, my, this.clearX, this.clearY, 14, 14);
         this.hClear = this.ease(this.hClear, ch ? 1.0F : 0.0F, SPEED);
         Ui.iconButton(ctx, this.clearX, this.clearY, 14, 14, Ui.I_CLOSE, 7.0F, this.hClear, this.pressed(ch));
      } else {
         this.hClear = 0.0F;
      }

      // close: 20x20 ghost icon button
      int s = 20;
      boolean xh = Ui.inside(mx, my, this.closeX, this.closeY, s, s);
      this.hClose = this.ease(this.hClose, xh ? 1.0F : 0.0F, SPEED);
      Ui.iconButton(ctx, this.closeX, this.closeY, s, s, Ui.I_CLOSE, 9.0F, this.hClose, this.pressed(xh));
      this.hit(this.closeX, this.closeY, s, s, this.closeAction);
   }

   private void renderFooter(GuiGraphics ctx, int mx, int my) {
      int y0 = this.py + this.ph - FOOTER;
      int bh = 18;
      int by = y0 + (FOOTER - bh) / 2;
      int bx = this.px + 12;
      int bw = this.font.width(this.editHudText) + 20;
      boolean eh = Ui.inside(mx, my, bx, by, bw, bh);
      this.hEdit = this.ease(this.hEdit, eh ? 1.0F : 0.0F, SPEED);
      Ui.button(ctx, this.font, bx, by, bw, bh, this.editHudFooter, Ui.BTN_PRIMARY, this.hEdit, this.pressed(eh));
      this.hit(bx, by, bw, bh, this.openEditorAction);
      int bugX = bx + bw + 6;
      int bugW = this.font.width(this.bugText) + 18;
      boolean bh2 = Ui.inside(mx, my, bugX, by, bugW, bh);
      this.hBug = this.ease(this.hBug, bh2 ? 1.0F : 0.0F, SPEED);
      Ui.button(ctx, this.font, bugX, by, bugW, bh, this.bugFooter, Ui.BTN_GHOST, this.hBug, this.pressed(bh2));
      this.hit(bugX, by, bugW, bh, this.openBugAction);
      int leftEnd = bugX + bugW;
      long now = System.nanoTime();
      if (now - this.countAt > 200000000L || this.countEnabled < 0) {
         this.countAt = now;
         int enabled = 0;

         for (Module m : Modules.ALL) {
            if (m.isEnabled()) {
               enabled++;
            }
         }

         if (enabled != this.countEnabled) {
            this.countEnabled = enabled;
            this.countText = I18n.get("astralclient.menu.enabledCount", new Object[]{enabled, Modules.ALL.size()});
         }
      }

      int ty = y0 + (FOOTER - 8) / 2 + 1;
      int vw = this.font.width(this.versionText);
      int vx = this.px + this.pw - 14 - vw;
      if (vx > leftEnd + 8) {
         Ui.text(ctx, this.font, this.versionText, vx, ty, INK_DIM, false);
      }

      int cw = this.font.width(this.countText);
      int cx = vx - 20 - cw;
      if (cx > leftEnd + 14) {
         Ui.circle(ctx, cx - 7, ty + 3.5F, 2.0F, GOOD);
         Ui.text(ctx, this.font, this.countText, cx, ty, INK_MUTED, false);
         // hairline separator between the count and the version
         ctx.fill(vx - 10, ty - 1, vx - 9, ty + 8, Ui.a(Ui.DS_BORDER_STRONG));
      }
   }

   // ------------------------------------------------------------------ sidebar

   /** Sidebar row: eased hover fill, a touch darker while pressed; the selected row is drawn by the moving indicator. */
   private void sideRowHover(GuiGraphics ctx, int rx, int ry, int rw, int rh, float hv, boolean sel) {
      if (sel) {
         return;
      }

      float press = this.pressed(hv > 0.5F && Ui.inside(this.lastMx, this.lastMy, rx, ry, rw, rh));
      if (hv > 0.01F || press > 0.0F) {
         Ui.rrect(ctx, rx, ry, rx + rw, ry + rh - 1, Ui.R_SMALL, Ui.lerp(Ui.withAlpha(SURF_HI, hv), Ui.DS_PRESS, press));
      }
   }

   private void renderSidebar(GuiGraphics ctx, int mx, int my) {
      int x = this.sideX;
      int y = this.sideY;
      int w = this.sideW;
      int b = this.sideB;
      int rx = x;
      int rw = w;
      int rh = this.sideRowH;
      int ty = (rh - 8) / 2 + 1;
      float iy = (rh - 10) / 2.0F;
      boolean mods = this.tab == AstralMenuScreen.Tab.MODS;
      int ry = y + 2;
      this.sideModulesS.draw(ctx, this.font, rx + 8, ry, INK_DIM);
      ry += 14;
      float selY = -1.0F;
      int catTop = ry;

      for (int i = 0; i < CATS.length; i++) {
         if (mods && CATS[i] == this.cat) {
            selY = ry;
         }

         ry += rh;
      }

      ry += 12;
      this.sideClientS.draw(ctx, this.font, rx + 8, ry, INK_DIM);
      ry += 14;
      int tabTop = ry;
      if (this.tab == AstralMenuScreen.Tab.SETTINGS) {
         selY = ry;
      } else if (this.tab == AstralMenuScreen.Tab.COSMETICS) {
         selY = ry + rh;
      }

      ry += rh * 2;
      if (selY >= 0.0F) {
         if (this.sideIndY < 0.0F) {
            this.sideIndY = selY;
         }

         this.sideIndY = this.ease(this.sideIndY, selY, SPEED);
         int acc = accent();
         Ui.rrect(ctx, rx, this.sideIndY, rx + rw, this.sideIndY + rh - 1, Ui.R_SMALL, Ui.withAlpha(acc, 0.14F));
         Ui.rrect(ctx, rx, this.sideIndY + 3.0F, rx + 2, this.sideIndY + rh - 4, 1.0F, acc);
      }

      ry = catTop;

      for (int i = 0; i < CATS.length; i++) {
         boolean sel = mods && CATS[i] == this.cat;
         boolean hov = Ui.inside(mx, my, rx, ry, rw, rh);
         this.catHover[i] = this.ease(this.catHover[i], hov ? 1.0F : 0.0F, SPEED);
         float hv = this.catHover[i];
         this.sideRowHover(ctx, rx, ry, rw, rh, hv, sel);
         int ic = sel ? accent() : (CATS[i] == AstralMenuScreen.Cat.FAVORITES ? Ui.lerp(Ui.withAlpha(FAV, 0.75F), FAV, hv) : Ui.lerp(INK_DIM, INK_MUTED, hv));
         Ui.icon(ctx, CATS[i].icon, rx + 9, ry + iy, 10.0F, ic);
         String cnt = this.catCounts[i];
         int cw = this.font.width(cnt);
         if (this.catShownW[i] != rw - 36 - cw) {
            this.catShownW[i] = rw - 36 - cw;
            this.catShown[i] = this.trim(this.catNames[i], rw - 36 - cw);
         }

         Ui.text(ctx, this.font, this.catShown[i], rx + 25, ry + ty, sel ? INK : Ui.lerp(INK_MUTED, INK, hv), false);
         Ui.text(ctx, this.font, cnt, rx + rw - 8 - cw, ry + ty, sel ? INK_MUTED : INK_DIM, false);
         this.hit(rx, ry, rw, rh, this.catActions[i]);
         ry += rh;
      }

      ry = tabTop;

      for (int i = 0; i < 2; i++) {
         boolean sel = this.tab == (i == 0 ? AstralMenuScreen.Tab.SETTINGS : AstralMenuScreen.Tab.COSMETICS);
         boolean hov = Ui.inside(mx, my, rx, ry, rw, rh);
         this.tabHover[i] = this.ease(this.tabHover[i], hov ? 1.0F : 0.0F, SPEED);
         float hv = this.tabHover[i];
         this.sideRowHover(ctx, rx, ry, rw, rh, hv, sel);
         Ui.icon(ctx, TAB_ICONS[i], rx + 9, ry + iy, 10.0F, sel ? accent() : Ui.lerp(INK_DIM, INK_MUTED, hv));
         if (this.tabShownW[i] != rw - 30) {
            this.tabShownW[i] = rw - 30;
            this.tabShown[i] = this.trim(this.tabNames[i], rw - 30);
         }

         Ui.text(ctx, this.font, this.tabShown[i], rx + 25, ry + ty, sel ? INK : Ui.lerp(INK_MUTED, INK, hv), false);
         this.hit(rx, ry, rw, rh, this.tabActions[i]);
         ry += rh;
      }

      ry = tabTop + rh * 2 + 12;
      if (ry + 14 + rh <= b - 4) {
         this.renderProfiles(ctx, rx, ry, rw, rh, b - 4, mx, my);
      }
   }

   private void renderProfiles(GuiGraphics ctx, int rx, int ry, int rw, int rh, int maxY, int mx, int my) {
      this.sideProfilesS.draw(ctx, this.font, rx + 8, ry, INK_DIM);
      int ax = rx + rw - 16;
      int ay = ry - 3;
      boolean ah = Ui.inside(mx, my, ax, ay, 14, 14);
      this.hAdd = this.ease(this.hAdd, ah ? 1.0F : 0.0F, SPEED);
      Ui.iconButton(ctx, ax, ay, 14, 14, Ui.I_PLUS, 8.0F, this.hAdd, this.pressed(ah));
      this.hit(ax, ay, 14, 14, this.newProfileAction);
      ry += 14;
      int ty = (rh - 8) / 2 + 1;
      int active = Profiles.active();
      this.ensureProfileActions();

      for (int i = 0; i < Profiles.LIST.size() && ry + rh <= maxY; i++) {
         Profiles.Profile p = Profiles.LIST.get(i);
         boolean sel = i == active;
         boolean hov = Ui.inside(mx, my, rx, ry, rw, rh);
         float hv = this.anims.get(p, hov ? 1.0F : 0.0F, SPEED, this.dt);
         if (sel) {
            Ui.rrect(ctx, rx, ry, rx + rw, ry + rh - 1, Ui.R_SMALL, Ui.lerp(Ui.withAlpha(SURF_HI, 0.7F), SURF_HI, hv));
         } else if (hv > 0.01F) {
            Ui.rrect(ctx, rx, ry, rx + rw, ry + rh - 1, Ui.R_SMALL, Ui.withAlpha(SURF_HI, hv));
         }

         Ui.circle(ctx, rx + 12, ry + rh / 2.0F, 2.0F, sel ? GOOD : INK_DIM);
         if (this.renaming == i) {
            this.renameBox.x = rx + 20;
            this.renameBox.y = ry;
            this.renameBox.w = rw - 20;
            this.renameBox.h = rh;
            this.renameBox.render(ctx, this.font, mx, my, this.dt);
         } else {
            int iconsW = hov ? (Profiles.LIST.size() > 1 ? 26 : 13) : 0;
            Ui.text(ctx, this.font, this.trim(p.name, rw - 30 - iconsW), rx + 22, ry + ty, sel ? INK : Ui.lerp(INK_MUTED, INK, hv), false);
            this.hit(rx, ry, rw, rh, this.profSwitch[i]);
            if (hov) {
               float ic = (rh - 8) / 2.0F;
               int ix = rx + rw - 13;
               if (Profiles.LIST.size() > 1) {
                  boolean dh = Ui.inside(mx, my, ix - 1, ry, 12, rh);
                  Ui.icon(ctx, Ui.I_CLOSE, ix, ry + ic, 8.0F, dh ? Ui.DS_DANGER : INK_MUTED);
                  this.hit(ix - 1, ry, 12, rh, this.profDelete[i]);
                  ix -= 13;
               }

               boolean eh = Ui.inside(mx, my, ix - 1, ry, 12, rh);
               Ui.icon(ctx, Ui.I_EDIT, ix, ry + ic, 8.0F, eh ? accent() : INK_MUTED);
               this.hit(ix - 1, ry, 12, rh, this.profRename[i]);
            }
         }

         ry += rh;
      }
   }
'''
s=between(s,'   private void renderHeader(GuiGraphics ctx, int mx, int my) {','   /** Per-index profile actions', header)
open(p,'w').write(s)
