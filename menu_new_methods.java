    // ---------------------------------------------------------------- layout (cached in init)

    private int sideW() {
        return Math.max(96, Math.min(124, Math.round(this.pw * 0.2F)));
    }

    private int bottomBarY() {
        return this.py + this.ph - BOTTOM_H;
    }

    /** Header geometry, tab labels and every static string of the chrome. Runs in init only, never per frame. */
    private void layoutChrome() {
        ModuleTags.Filter[] fs = ModuleTags.Filter.values();
        if (this.filterLabels == null || this.filterLabels.length != fs.length) {
            this.filterLabels = new String[fs.length];
            this.filterCounts = new String[fs.length];
            this.filterCountN = new int[fs.length];
            this.filterActions = new Runnable[fs.length];
            for (int i = 0; i < fs.length; i++) {
                final ModuleTags.Filter f = fs[i];
                this.filterActions[i] = new Runnable() {
                    @Override
                    public void run() {
                        AstralMenuScreen.this.selectFilter(f);
                    }
                };
            }
        }

        for (int i = 0; i < fs.length; i++) {
            this.filterLabels[i] = I18n.translate(fs[i].nameKey());
        }

        this.recount();
        AstralMenuScreen.Tab[] tabs = AstralMenuScreen.Tab.values();
        if (this.tabLabels == null) {
            this.tabLabels = new String[tabs.length];
            this.tabW = new int[tabs.length];
            this.tabX = new int[tabs.length];
            this.tabActions = new Runnable[tabs.length];
            for (int i = 0; i < tabs.length; i++) {
                final AstralMenuScreen.Tab t = tabs[i];
                this.tabActions[i] = new Runnable() {
                    @Override
                    public void run() {
                        AstralMenuScreen.this.switchTab(t);
                    }
                };
            }
        }

        this.brandSub = I18n.translate("astralclient.menu.brand").toUpperCase(Locale.ROOT);
        this.txtEditHud = I18n.translate("astralclient.menu.editHudLayout");
        this.txtSaveProfile = "+ " + I18n.translate("astralclient.menu.saveProfile");
        this.txtProfiles = I18n.translate("astralclient.menu.profiles").toUpperCase(Locale.ROOT);
        this.txtCategories = I18n.translate("astralclient.menu.tab4.mods").toUpperCase(Locale.ROOT);
        this.txtOn = I18n.translate("astralclient.menu.enabled");
        this.txtOff = I18n.translate("astralclient.menu.disabled");
        this.txtNew = I18n.translate("astralclient.menu.new").toUpperCase(Locale.ROOT);
        this.txtSearch = I18n.translate("astralclient.menu.search");
        this.txtNoResults = I18n.translate("astralclient.menu.noResults");
        this.txtVersion = "Astral Client v" + AstralClient.VERSION + "  \u00b7  1.8.9";
        this.statusEnabled = -1;
        int y = this.py + 7;
        this.closeX = this.px + this.pw - 23;
        int brandX = this.px + 30;
        int bw = this.textRenderer.getStringWidth("\u00a7lASTRAL");
        int brandEnd = brandX + bw + 5 + this.spacedW(this.brandSub, 1);
        int total = 4;
        for (int i = 0; i < tabs.length; i++) {
            this.tabLabels[i] = I18n.translate(tabs[i].key).toUpperCase(Locale.ROOT);
            this.tabW[i] = this.spacedW(this.tabLabels[i], 1) + 26;
            total += this.tabW[i] + (i > 0 ? 2 : 0);
        }

        boolean wantSearch = this.tab == AstralMenuScreen.Tab.MODS;
        int right = this.closeX - 8;
        int sw = wantSearch ? Math.min(140, Math.max(0, this.pw / 4)) : 0;
        int tabsRight = right - (sw > 0 ? sw + 8 : 0);
        this.showBrandSub = true;
        int tx = Math.max(brandEnd + 14, this.px + (this.pw - total) / 2);
        if (tx + total > tabsRight) {
            this.showBrandSub = false;
            brandEnd = brandX + bw;
            tx = Math.max(brandEnd + 10, Math.min(tx, tabsRight - total));
        }

        if (tx + total > tabsRight && sw > 0) {
            sw = Math.max(0, right - 8 - (tx + total));
            tabsRight = right - (sw > 0 ? sw + 8 : 0);
        }

        this.tabsX = tx;
        this.tabsW = total;
        int x = tx + 2;
        for (int i = 0; i < tabs.length; i++) {
            this.tabX[i] = x;
            x += this.tabW[i] + 2;
        }

        this.searchVisible = sw >= 56;
        this.searchW = this.searchVisible ? sw : 0;
        this.searchX = right - this.searchW;
        this.headerY = y;
    }

    private void recount() {
        ModuleTags.Filter[] fs = ModuleTags.Filter.values();
        List<Module> all = Modules.ALL;
        for (int i = 0; i < fs.length; i++) {
            int n = 0;
            for (int j = 0; j < all.size(); j++) {
                Module m = all.get(j);
                if (m.listed() && ModuleTags.matches(m, fs[i])) {
                    n++;
                }
            }

            if (this.filterCounts[i] == null || this.filterCountN[i] != n) {
                this.filterCountN[i] = n;
                this.filterCounts[i] = Integer.toString(n);
            }
        }
    }

    private void selectFilter(ModuleTags.Filter f) {
        this.filter = f;
        lastFilter = f;
        this.resetScroll();
        if (this.editing != null) {
            this.backToList();
        } else {
            this.refilter();
        }
    }

    private AstralMenuScreen.Card card(Module m) {
        AstralMenuScreen.Card c = this.cards.get(m);
        if (c == null) {
            c = new AstralMenuScreen.Card(this, m);
            this.cards.put(m, c);
        }

        return c;
    }

    // ---------------------------------------------------------------- chrome

    private void renderPanel() {
        int x1 = this.px;
        int y1 = this.py;
        int x2 = this.px + this.pw;
        int y2 = this.py + this.ph;
        for (int i = 6; i >= 1; i--) {
            Ui.round2(x1 - i, y1 - i + 3, x2 + i, y2 + i + 3, Ui.alpha(0, 0.045F + 0.02F * (6 - i)));
        }

        Ui.round2(x1, y1, x2, y2, PANEL_BG);
        Gfx.vGradient(x1 + 2, y1 + 1, x2 - 2, y1 + 44, 0x12FFFFFF, 0x00FFFFFF);
        Gfx.fill(x1 + 1, y1 + HEADER_H, x2 - 1, y1 + HEADER_H + 1, DIVIDER);
        Ui.outline2(x1, y1, x2, y2, 0x1FFFFFFF);
        Gfx.hGradient(x1 + 40, y1, x1 + this.pw / 2, y1 + 1, 0x008B6DFF, 0xB08B6DFF);
        Gfx.hGradient(x1 + this.pw / 2, y1, x2 - 40, y1 + 1, 0xB05FE4FF, 0x005FE4FF);
    }

    private void renderTopBar(int mx, int my) {
        int y = this.headerY;
        boolean chov = Ui.inside(mx, my, this.closeX, y, 16, 16);
        float ch = this.anim.approach(K_CLOSE, chov ? 1.0F : 0.0F, 16.0F);
        Ui.round2(this.closeX, y, this.closeX + 16, y + 16, Ui.lerp(0x0DFFFFFF, 0xC0E0475A, ch));
        this.cross(this.closeX + 5, y + 5, 6, Ui.lerp(INK_MUTED, -1, ch));
        this.hit(this.closeX, y, 16, 16, this.closeAction);
        Ui.round2(this.tabsX, y, this.tabsX + this.tabsW, y + 16, 0x33000000);
        Ui.outline2(this.tabsX, y, this.tabsX + this.tabsW, y + 16, 0x14FFFFFF);
        AstralMenuScreen.Tab[] tabs = AstralMenuScreen.Tab.values();
        int sel = this.tab.ordinal();
        float ux = this.anim.approach(K_TABX, this.tabX[sel], 18.0F);
        float uw = this.anim.approach(K_TABW, this.tabW[sel], 18.0F);
        int ax = Math.round(ux);
        int aw = Math.round(uw);
        Ui.round2(ax, y + 2, ax + aw, y + 14, 0xFF6A55E8);
        Gfx.hGradient(ax + 2, y + 2, ax + aw - 2, y + 14, 0xFF7B62FF, 0xFF4F8DF5);

        for (int i = 0; i < tabs.length; i++) {
            boolean hov = Ui.inside(mx, my, this.tabX[i], y + 2, this.tabW[i], 12);
            float hv = this.anim.approach(tabs[i], hov ? 1.0F : 0.0F, 16.0F);
            if (i != sel && hv > 0.01F) {
                Ui.round2(this.tabX[i], y + 2, this.tabX[i] + this.tabW[i], y + 14, Ui.alpha(0xFFFFFF, 0.07F * hv));
            }

            Icons.draw(tabs[i].icon, this.tabX[i] + 7, y + 4, 1, i == sel ? -1 : Ui.lerp(INK_MUTED, INK, hv));
            this.hit(this.tabX[i], y + 2, this.tabW[i], 12, this.tabActions[i]);
        }

        if (this.searchVisible) {
            int sx = this.searchX;
            boolean focus = this.search.isFocused();
            float fh = this.anim.approach(this.search, focus ? 1.0F : (Ui.inside(mx, my, sx, y, this.searchW, 16) ? 0.45F : 0.0F), 14.0F);
            Ui.round2(sx, y, sx + this.searchW, y + 16, Ui.lerp(0x33000000, 0x55000000, fh));
            Ui.outline2(sx, y, sx + this.searchW, y + 16, Ui.lerp(0x1AFFFFFF, 0xC08B6DFF, fh));
            int lx = sx + 6;
            int ly = y + 4;
            int ic = Ui.lerp(INK_MUTED, ACC2, fh);
            Ui.outline(lx, ly, lx + 6, ly + 6, ic);
            for (int i = 0; i < 3; i++) {
                Gfx.fill(lx + 5 + i, ly + 5 + i, lx + 7 + i, ly + 6 + i, ic);
            }
        }

        // text pass (one flush for all header quads above)
        Gfx.textureSmooth(AstralClient.LOGO, this.px + 9, this.py + 7, 16, 16);
        int bx = this.px + 30;
        int by = this.py + 11;
        int bw = Gfx.text(this.textRenderer, "\u00a7lASTRAL", bx, by, INK, false) - bx;
        if (this.showBrandSub) {
            this.spaced(this.brandSub, bx + bw + 5, by, 1, INK_MUTED, false);
        }

        for (int i = 0; i < tabs.length; i++) {
            boolean s = i == sel;
            float hv = this.anim.approach(tabs[i], Ui.inside(mx, my, this.tabX[i], y + 2, this.tabW[i], 12) ? 1.0F : 0.0F, 16.0F);
            this.spaced(this.tabLabels[i], this.tabX[i] + 19, y + 4, 1, s ? -1 : Ui.lerp(INK_MUTED, INK, hv), false);
        }

        if (this.searchVisible) {
            this.search.x = this.searchX + 18;
            this.search.y = y + 4;
            if (this.search.getText().isEmpty() && !this.search.isFocused()) {
                Gfx.text(this.textRenderer, this.txtSearch, this.searchX + 18, y + 4, 0xFF6E7380, false);
            }

            Gfx.flush();
            this.search.render();
        }
    }

    private void renderSidebar(int mx, int my) {
        int x = this.px + 1;
        int w = this.sideW();
        int top = this.py + HEADER_H + 1;
        int bottom = this.bottomBarY();
        Gfx.fill(x, top, x + w - 1, bottom, SIDEBAR);
        Gfx.fill(x + w - 1, top, x + w, bottom, DIVIDER);
        ModuleTags.Filter[] fs = ModuleTags.Filter.values();
        int rx = x + 5;
        int rw = w - 11;
        int ry0 = top + 18;
        int rowH = 16;
        int selIdx = this.filter.ordinal();
        float sy = this.anim.approach(K_CATY, ry0 + selIdx * rowH, 18.0F);
        int syi = Math.round(sy);
        Ui.round2(rx, syi, rx + rw, syi + rowH - 2, 0x2E8B6DFF);
        Gfx.vGradient(rx, syi + 2, rx + 2, syi + rowH - 4, ACC1, ACC2);

        for (int i = 0; i < fs.length; i++) {
            int ry = ry0 + i * rowH;
            boolean hov = Ui.inside(mx, my, rx, ry, rw, rowH - 2);
            float hv = this.anim.approach(fs[i], hov ? 1.0F : 0.0F, 16.0F);
            if (i != selIdx && hv > 0.01F) {
                Ui.round2(rx, ry, rx + rw, ry + rowH - 2, Ui.alpha(0xFFFFFF, 0.06F * hv));
            }

            int ic = i == selIdx ? -1 : (fs[i] == ModuleTags.Filter.NEW ? Ui.lerp(0xFF5FD38B, INK, hv) : Ui.lerp(INK_MUTED, INK, hv));
            Icons.draw(FILTER_ICONS[i], rx + 7, ry + 3, 1, ic);
            this.hit(rx, ry, rw, rowH - 2, this.filterActions[i]);
        }

        int profTop = ry0 + fs.length * rowH + 8;
        Gfx.fill(rx + 2, profTop - 4, rx + rw - 2, profTop - 3, DIVIDER);
        int saveY = bottom - 18;
        int prowH = 13;
        int pry = profTop + 13;
        int active = Profiles.active();
        int shown = 0;
        for (int i = 0; i < Profiles.LIST.size() && pry + prowH <= saveY - 2; i++) {
            this.ensureProfileActions(i);
            boolean sel = i == active;
            boolean hov = Ui.inside(mx, my, rx, pry, rw, prowH);
            if (sel || hov) {
                Ui.round2(rx, pry, rx + rw, pry + prowH, sel ? 0x1FFFFFFF : 0x0FFFFFFF);
            }

            if (sel) {
                Gfx.fill(rx + 4, pry + 5, rx + 7, pry + 8, 0xFF5FD38B);
            }

            if (this.renaming == i) {
                Ui.round2(rx + 2, pry, rx + rw, pry + prowH, 0x33000000);
                Ui.outline2(rx + 2, pry, rx + rw, pry + prowH, ACC1);
            } else {
                this.hit(rx, pry, rw, prowH, this.profSwitch.get(i));
                if (hov) {
                    int ix = rx + rw - 11;
                    if (Profiles.LIST.size() > 1) {
                        boolean dh = Ui.inside(mx, my, ix, pry, 10, prowH);
                        this.cross(ix + 2, pry + 3, 6, dh ? OFF : INK_MUTED);
                        this.hit(ix, pry, 10, prowH, this.profDelete.get(i));
                        ix -= 11;
                    }

                    boolean eh = Ui.inside(mx, my, ix, pry, 10, prowH);
                    this.pencil(ix + 1, pry + 2, eh ? ACC2 : INK_MUTED);
                    this.hit(ix, pry, 10, prowH, this.profRename.get(i));
                }
            }

            pry += prowH + 1;
            shown++;
        }

        boolean shov = Ui.inside(mx, my, rx, saveY, rw, 14);
        float shv = this.anim.approach(K_SAVE, shov ? 1.0F : 0.0F, 16.0F);
        Ui.round2(rx, saveY, rx + rw, saveY + 14, Ui.lerp(0x0DFFFFFF, 0x1FFFFFFF, shv));
        Ui.outline2(rx, saveY, rx + rw, saveY + 14, Ui.lerp(0x14FFFFFF, 0x808B6DFF, shv));
        this.hit(rx, saveY, rw, 14, this.saveProfileAction);
        // text pass
        this.spaced(this.txtCategories, rx + 4, top + 7, 1, 0xFF5C6170, false);
        for (int i = 0; i < fs.length; i++) {
            int ry = ry0 + i * rowH;
            float hv = this.anim.approach(fs[i], Ui.inside(mx, my, rx, ry, rw, rowH - 2) ? 1.0F : 0.0F, 16.0F);
            boolean s = i == selIdx;
            int cw = this.textRenderer.getStringWidth(this.filterCounts[i]);
            Gfx.text(this.textRenderer, this.filterLabels[i], rx + 19, ry + 3, s ? -1 : Ui.lerp(0xFFB4B8C4, INK, hv), false);
            Gfx.text(this.textRenderer, this.filterCounts[i], rx + rw - 5 - cw, ry + 3, s ? 0xFFC9BEFF : 0xFF5C6170, false);
        }

        this.spaced(this.txtProfiles, rx + 4, profTop + 1, 1, 0xFF5C6170, false);
        pry = profTop + 13;
        for (int i = 0; i < shown; i++) {
            Profiles.Profile p = Profiles.LIST.get(i);
            boolean hov = Ui.inside(mx, my, rx, pry, rw, prowH);
            if (this.renaming == i) {
                Gfx.flush();
                this.renameField.x = rx + 6;
                this.renameField.y = pry + 3;
                this.renameField.render();
            } else {
                int iconsW = hov ? (Profiles.LIST.size() > 1 ? 22 : 11) : 0;
                String name = this.profileName(i, p.name, rw - 14 - iconsW);
                Gfx.text(this.textRenderer, name, rx + 10, pry + 3, i == active ? INK : 0xFFA0A4B0, false);
            }

            pry += prowH + 1;
        }

        if (this.txtSaveCut == null || this.txtSaveCutW != rw) {
            this.txtSaveCutW = rw;
            this.txtSaveCut = this.trim(this.txtSaveProfile, rw - 8);
        }

        Gfx.centered(this.textRenderer, this.txtSaveCut, rx + rw / 2, saveY + 3, Ui.lerp(INK_MUTED, INK, shv), false);
    }

    private String profileName(int i, String raw, int w) {
        while (this.profNameCache.size() <= i) {
            this.profNameCache.add(null);
            this.profNameSrc.add(null);
            this.profNameW.add(-1);
        }

        if (this.profNameSrc.get(i) != raw || this.profNameW.get(i) != w) {
            this.profNameSrc.set(i, raw);
            this.profNameW.set(i, w);
            this.profNameCache.set(i, this.trim(raw, w));
        }

        return this.profNameCache.get(i);
    }

    private void ensureProfileActions(int i) {
        while (this.profSwitch.size() <= i) {
            final int fi = this.profSwitch.size();
            this.profSwitch.add(new Runnable() {
                @Override
                public void run() {
                    Profiles.switchTo(fi);
                }
            });
            this.profDelete.add(new Runnable() {
                @Override
                public void run() {
                    Profiles.delete(fi);
                    AstralMenuScreen.this.renaming = -1;
                }
            });
            this.profRename.add(new Runnable() {
                @Override
                public void run() {
                    AstralMenuScreen.this.startRename(fi);
                }
            });
        }
    }

    private void renderBottomBar(int mx, int my) {
        int by = this.bottomBarY();
        Gfx.fill(this.px + 1, by, this.px + this.pw - 1, by + 1, DIVIDER);
        Gfx.fill(this.px + 2, by + 1, this.px + this.pw - 2, this.py + this.ph - 2, 0x1A000000);
        int bw = this.textRenderer.getStringWidth(this.txtEditHud) + 26;
        int bx = this.px + 7;
        int y = by + 4;
        boolean hov = Ui.inside(mx, my, bx, y, bw, 14);
        float hv = this.anim.approach(K_EDIT, hov ? 1.0F : 0.0F, 16.0F);
        Ui.round2(bx, y, bx + bw, y + 14, Ui.lerp(0xFF6A55E8, 0xFF7E6BFF, hv));
        Gfx.hGradient(bx + 2, y, bx + bw - 2, y + 14, Ui.lerp(0xFF7B62FF, 0xFF8E78FF, hv), Ui.lerp(0xFF4F8DF5, 0xFF63A0FF, hv));
        Icons.draw("layers", bx + 7, y + 3, 1, -1);
        this.hit(bx, y, bw, 14, this.editHudAction);
        int total = 0;
        int on = 0;
        List<Module> all = Modules.ALL;
        for (int i = 0; i < all.size(); i++) {
            Module m = all.get(i);
            if (m.listed()) {
                total++;
                if (m.isEnabled()) {
                    on++;
                }
            }
        }

        if (on != this.statusEnabled || total != this.statusTotal) {
            this.statusEnabled = on;
            this.statusTotal = total;
            this.txtStatus = on + " / " + total;
        }

        int vw = this.textRenderer.getStringWidth(this.txtVersion);
        int stw = this.textRenderer.getStringWidth(this.txtStatus);
        int sx = this.px + (this.pw - stw) / 2 + 5;
        if (sx - 10 > bx + bw + 6 && sx + stw < this.px + this.pw - 10 - vw - 6) {
            Gfx.fill(sx - 9, by + 9, sx - 5, by + 13, ON);
            Gfx.text(this.textRenderer, this.txtStatus, sx, by + 7, 0xFF8A8F9C, false);
        }

        Gfx.text(this.textRenderer, this.txtEditHud, bx + 19, y + 3, -1, false);
        Gfx.text(this.textRenderer, this.txtVersion, this.px + this.pw - 9 - vw, by + 7, 0xFF5C6170, false);
    }

    private int cols(int gw) {
        return Math.max(1, Math.min(4, (gw + CARD_GAP) / (CARD_MIN_W + CARD_GAP)));
    }

    private void renderMods(int mx, int my) {
        int gx = this.px + this.sideW() + 9;
        int gright = this.px + this.pw - 8;
        int top = this.py + HEADER_H + 7;
        int bottom = this.bottomBarY() - 2;
        int fi = this.filter.ordinal();
        int gy = top + 15;
        int gw = gright - gx - 7;
        int gh = bottom - gy;
        int cols = this.cols(gw);
        int cardW = (gw - CARD_GAP * (cols - 1)) / cols;
        int rows = (this.visible.size() + cols - 1) / cols;
        this.contentHeight = rows * (CARD_H + CARD_GAP) - CARD_GAP + 6;
        this.viewH = gh;
        float appear = this.animations() ? Anim.easeOut((float)(System.currentTimeMillis() - this.switchedAt) / 260.0F) : 1.0F;
        float baseAlpha = Gfx.alpha;
        boolean inView = my >= gy && my < gy + gh;
        Module hovered = null;
        int n = this.visible.size();
        int scrollI = Math.round(this.scroll);
        int first = Math.max(0, (scrollI - 4) / (CARD_H + CARD_GAP) * cols);
        Gfx.scissor(gx - 3, gy, gx + gw + 3, gy + gh);
        this.clipY1 = gy;
        this.clipY2 = gy + gh;
        // pass 1: every card quad (one batched draw)
        for (int i = first; i < n; i++) {
            Module m = this.visible.get(i);
            AstralMenuScreen.Card c = this.card(m);
            int col = i % cols;
            int row = i / cols;
            int x = gx + col * (cardW + CARD_GAP);
            int y0 = gy + 3 + row * (CARD_H + CARD_GAP) - scrollI;
            if (y0 > gy + gh) {
                break;
            }

            c.visible = y0 + CARD_H + 2 >= gy;
            if (!c.visible) {
                continue;
            }

            float st = Anim.easeOut(Anim.clamp01(appear * 1.6F - (row * 0.12F + col * 0.04F)));
            c.alpha = baseAlpha * st;
            boolean hov = inView && Ui.inside(mx, my, x, y0, cardW, CARD_H);
            boolean gearHov = inView && Ui.inside(mx, my, x + cardW - 49, y0 + CARD_H - 17, 15, 14);
            boolean favHov = inView && Ui.inside(mx, my, x + cardW - 15, y0 + 2, 13, 12);
            c.hov = this.anim.approach(c, hov ? 1.0F : 0.0F, 14.0F);
            c.on = this.anim.approach(m.enabled, m.isEnabled() ? 1.0F : 0.0F, 12.0F);
            c.g = this.anim.approach(c.kGear, gearHov ? 1.0F : 0.0F, 16.0F);
            c.fa = this.anim.approach(c.kFav, favHov ? 1.0F : 0.0F, 16.0F);
            int y = y0 + Math.round((1.0F - st) * 10.0F) - Math.round(c.hov);
            c.x = x;
            c.y = y;
            c.w = cardW;
            if (hov && !gearHov && !favHov && my < y0 + CARD_H - 18) {
                hovered = m;
            }

            Gfx.alpha = c.alpha;
            this.cardQuads(c, x, y, cardW);
            Gfx.alpha = baseAlpha;
            this.hit(x, y0, cardW, CARD_H, c.toggle);
            this.hit(x, y0, cardW, CARD_H, 1, c.open);
            this.hit(x + cardW - 49, y0 + CARD_H - 17, 15, 14, c.open);
            this.hit(x + cardW - 31, y0 + CARD_H - 17, 26, 14, c.toggle);
            this.hit(x + cardW - 15, y0 + 2, 13, 12, c.fav);
        }

        // pass 2: icons
        for (int i = first; i < n; i++) {
            AstralMenuScreen.Card c = this.card(this.visible.get(i));
            if (c.visible && c.y <= gy + gh) {
                Gfx.alpha = c.alpha * Math.min(1.0F, 0.6F + 0.4F * c.on + 0.15F * c.hov);
                Gfx.textureSmooth(ModuleIconTextures.of(c.m), c.x + 9, c.y + 9, 22, 22);
            }
        }

        // pass 3: text
        for (int i = first; i < n; i++) {
            AstralMenuScreen.Card c = this.card(this.visible.get(i));
            if (c.visible && c.y <= gy + gh) {
                Gfx.alpha = c.alpha;
                this.cardText(c, c.x, c.y, c.w);
            }
        }

        for (int i = 0; i < first && i < n; i++) {
            this.card(this.visible.get(i)).visible = false;
        }

        Gfx.alpha = baseAlpha;
        if (this.visible.isEmpty()) {
            Gfx.centered(this.textRenderer, this.txtNoResults, gx + gw / 2, gy + 30, INK_MUTED, false);
        }

        this.clipY1 = Integer.MIN_VALUE;
        this.clipY2 = Integer.MAX_VALUE;
        Gfx.noScissor();
        if (hovered != this.tipModule) {
            this.tipModule = hovered;
            this.tipSince = System.currentTimeMillis();
        }

        this.gridScrollbar(gright - 3, gy, gh, mx, my);
        // title row
        int tw = Gfx.text(this.textRenderer, this.filterLabels[fi], gx + 1, top, INK, false);
        Gfx.text(this.textRenderer, this.filterCounts[fi], tw + 5, top, 0xFF5C6170, false);
    }

    private void cardQuads(AstralMenuScreen.Card c, int x, int y, int w) {
        float h = c.hov;
        float t = c.on;
        if (h > 0.01F) {
            Ui.round2(x - 1, y + 1, x + w + 1, y + CARD_H + 3, Ui.alpha(0, 0.35F * h));
        }

        Ui.round2(x, y, x + w, y + CARD_H, Ui.lerp(CARD, CARD_HOV, h));
        if (t > 0.01F) {
            Gfx.vGradient(x + 2, y + 1, x + w - 2, y + 22, Ui.alpha(0x8B6DFF, 0.10F * t), 0x008B6DFF);
        }

        Ui.outline2(x, y, x + w, y + CARD_H, Ui.lerp(Ui.lerp(0x14FFFFFF, 0x408B6DFF, t), 0x998B6DFF, h));
        Ui.round2(x + 6, y + 6, x + 34, y + 34, Ui.lerp(0x1A000000, Ui.alpha(0x8B6DFF, 0.20F), t));
        boolean fav = ModuleTags.isFavorite(c.m);
        Ui.star(x + w - 12, y + 5, fav ? Ui.lerp(0xFFFFC94D, -1, 0.3F * c.fa) : Ui.lerp(0x30FFFFFF, 0xFFFFE08A, c.fa));
        int by = y + CARD_H - 17;
        int dotC = Ui.lerp(0xFF5C6170, ON, t);
        Gfx.fill(x + 9, by + 5, x + 13, by + 9, dotC);
        Gfx.fill(x + 10, by + 4, x + 12, by + 10, dotC);
        Gfx.fill(x + 8, by + 6, x + 14, by + 8, dotC);
        if (ModuleTags.isNew(c.m)) {
            int sw = this.textRenderer.getStringWidth(t >= 0.5F ? this.txtOn : this.txtOff);
            int nx = x + 18 + sw + 5;
            int nw = this.textRenderer.getStringWidth(this.txtNew) + 6;
            if (nx + nw < x + w - 52) {
                Ui.round(nx, by + 2, nx + nw, by + 12, 0xC02E9E5F);
            }
        }

        int gx = x + w - 49;
        Ui.round2(gx, by, gx + 15, by + 14, Ui.lerp(0x0DFFFFFF, 0x26FFFFFF, c.g));
        Ui.gear(gx + 4, by + 3, Ui.lerp(0xFF8A8F9C, ACC2, c.g));
        this.switchQuads(x + w - 30, by + 2, t, h);
    }

    /** Pill switch with an eased knob; t is the animated on-state (0..1). */
    private void switchQuads(int x, int y, float t, float hover) {
        float e = Anim.easeInOut(t);
        int w = 24;
        int h = 10;
        Ui.round2(x, y, x + w, y + h, Ui.lerp(0xFF2A2D36, 0xFF34384A, hover * (1.0F - e)));
        if (e > 0.01F) {
            int a = (int)(e * 255.0F) << 24;
            Ui.round2(x, y, x + w, y + h, 0x6A55E8 | a);
            Gfx.hGradient(x + 2, y, x + w - 2, y + h, 0x7B62FF | a, 0x4F8DF5 | a);
        }

        int kx = x + 1 + Math.round(e * (w - 10));
        Ui.round2(kx, y + 1, kx + 8, y + h - 1, Ui.lerp(0xFF9599A6, -1, e));
    }

    private void cardText(AstralMenuScreen.Card c, int x, int y, int w) {
        c.layout(this, w);
        float t = c.on;
        float h = c.hov;
        Gfx.text(this.textRenderer, c.name, x + 39, y + 8, Ui.lerp(0xFFC4C8D2, -1, Math.max(t, h)), false);
        if (c.d1 != null) {
            Gfx.text(this.textRenderer, c.d1, x + 39, y + 19, 0xFF7D8290, false);
        }

        if (c.d2 != null) {
            Gfx.text(this.textRenderer, c.d2, x + 39, y + 28, 0xFF7D8290, false);
        }

        int by = y + CARD_H - 17;
        String s = t >= 0.5F ? this.txtOn : this.txtOff;
        int sx = Gfx.text(this.textRenderer, s, x + 18, by + 3, Ui.lerp(0xFF7D8290, 0xFF8FE3B0, t), false);
        if (ModuleTags.isNew(c.m)) {
            int nx = sx + 5;
            int nw = this.textRenderer.getStringWidth(this.txtNew) + 6;
            if (nx + nw < x + w - 52) {
                Gfx.text(this.textRenderer, this.txtNew, nx + 3, by + 3, 0xFFE9FFF0, false);
            }
        }
    }

    private void gridScrollbar(int x, int top, int h, int mx, int my) {
        if (this.contentHeight > h) {
            int barH = Math.max(18, h * h / this.contentHeight);
            float max = this.contentHeight - h;
            int barY = top + Math.round((h - barH) * (this.scroll / max));
            boolean hv = this.scrollDrag || Ui.inside(mx, my, x - 3, top, 9, h);
            float k = this.anim.approach(K_SBAR, hv ? 1.0F : 0.0F, 16.0F);
            Ui.round(x, top, x + 3, top + h, Ui.lerp(0x0FFFFFFF, 0x1FFFFFFF, k));
            Ui.round(x, barY, x + 3, barY + barH, Ui.lerp(0x55FFFFFF, ACC1, k));
            this.sbTop = top;
            this.sbH = h;
            this.sbBarH = barH;
            this.sbBarY = barY;
            this.hit(x - 3, top, 9, h, this.scrollGrabAction);
        }
    }

    private void grabScrollbar() {
        this.scrollDrag = true;
        this.scrollGrab = this.lastMouseY >= this.sbBarY && this.lastMouseY <= this.sbBarY + this.sbBarH ? this.lastMouseY - this.sbBarY : this.sbBarH / 2.0F;
        this.scrollTrackBuf[0] = this.sbTop;
        this.scrollTrackBuf[1] = this.sbH;
        this.scrollTrackBuf[2] = this.sbBarH;
        this.scrollTrack = this.scrollTrackBuf;
        this.dragScrollTo(this.lastMouseY);
    }
