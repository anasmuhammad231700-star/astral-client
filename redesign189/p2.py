from rep import *
f='AstralMenuScreen.java'; s=load(f)
s=method(s,'    private void renderSidebar(int mx, int my) {','    private String profileName(int i, String raw, int w) {','''    private void renderSidebar(int mx, int my) {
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
        // active item: accent-soft background + 2px accent bar on the left (slides between rows)
        float sy = this.anim.approach(K_CATY, ry0 + selIdx * rowH, SPD);
        int syi = Math.round(sy);
        Theme.rect(rx, syi, rx + rw, syi + rowH - 2, Theme.R_SMALL, Theme.ACCENT_SOFT);
        Theme.rect(rx, syi + 3, rx + 2, syi + rowH - 5, 1, Theme.ACCENT);

        for (int i = 0; i < fs.length; i++) {
            int ry = ry0 + i * rowH;
            boolean hov = Ui.inside(mx, my, rx, ry, rw, rowH - 2);
            float hv = this.anim.approach(fs[i], hov ? 1.0F : 0.0F, SPD);
            this.catHv[i] = hv;
            if (i != selIdx && hv > 0.01F) {
                Theme.rect(rx, ry, rx + rw, ry + rowH - 2, Theme.R_SMALL, Ui.alpha(0xFFFFFF, 0.045F * hv));
            }

            int ic = i == selIdx ? Theme.ACCENT : (fs[i] == ModuleTags.Filter.NEW ? Ui.lerp(Theme.SUCCESS, Theme.TEXT, hv) : Ui.lerp(Theme.FAINT, Theme.MUTED, hv));
            Icons.draw(FILTER_ICONS[i], rx + 7, ry + 3, 1, ic);
            this.hit(rx, ry, rw, rowH - 2, this.filterActions[i]);
        }

        int profTop = ry0 + fs.length * rowH + 8;
        Gfx.fill(rx + 2, profTop - 4, rx + rw - 2, profTop - 3, DIVIDER);
        int saveY = bottom - 19;
        int prowH = 13;
        int pry = profTop + 13;
        int active = Profiles.active();
        int shown = 0;
        for (int i = 0; i < Profiles.LIST.size() && pry + prowH <= saveY - 2; i++) {
            this.ensureProfileActions(i);
            boolean sel = i == active;
            boolean hov = Ui.inside(mx, my, rx, pry, rw, prowH);
            if (sel || hov) {
                Theme.rect(rx, pry, rx + rw, pry + prowH, Theme.R_SMALL, sel ? 0x0FFFFFFF : 0x08FFFFFF);
            }

            if (sel) {
                Theme.dot(rx + 4, pry + 5, Theme.SUCCESS);
            }

            if (this.renaming == i) {
                Theme.box(rx + 2, pry, rx + rw, pry + prowH, Theme.R_SMALL, Theme.INPUT, Theme.ACCENT_LINE);
            } else {
                this.hit(rx, pry, rw, prowH, this.profSwitch.get(i));
                if (hov) {
                    int ix = rx + rw - 11;
                    if (Profiles.LIST.size() > 1) {
                        boolean dh = Ui.inside(mx, my, ix, pry, 10, prowH);
                        Theme.cross(ix + 2, pry + 3, 6, dh ? Theme.DANGER : Theme.MUTED);
                        this.hit(ix, pry, 10, prowH, this.profDelete.get(i));
                        ix -= 11;
                    }

                    boolean eh = Ui.inside(mx, my, ix, pry, 10, prowH);
                    this.pencil(ix + 1, pry + 2, eh ? Theme.ACCENT_HOVER : Theme.MUTED);
                    this.hit(ix, pry, 10, prowH, this.profRename.get(i));
                }
            }

            pry += prowH + 1;
            shown++;
        }

        boolean shov = Ui.inside(mx, my, rx, saveY, rw, 14);
        float shv = this.anim.approach(K_SAVE, shov ? 1.0F : 0.0F, SPD);
        Theme.box(rx, saveY, rx + rw, saveY + 14, Theme.R_SMALL, Ui.lerp(Theme.CARD, Theme.HOVER, shv), Ui.lerp(Theme.BORDER, Theme.BORDER_STRONG, shv));
        this.hit(rx, saveY, rw, 14, this.saveProfileAction);
        // text pass
        this.spaced(this.txtCategories, rx + 4, top + 7, 1, Theme.FAINT, false);
        for (int i = 0; i < fs.length; i++) {
            int ry = ry0 + i * rowH;
            float hv = this.catHv[i];
            boolean s = i == selIdx;
            int cw = this.textRenderer.getStringWidth(this.filterCounts[i]);
            Gfx.text(this.textRenderer, this.filterLabels[i], rx + 19, ry + 3, s ? Theme.TEXT : Ui.lerp(Theme.MUTED, Theme.TEXT, hv), false);
            Gfx.text(this.textRenderer, this.filterCounts[i], rx + rw - 5 - cw, ry + 3, s ? Theme.ACCENT_HOVER : Theme.FAINT, false);
        }

        this.spaced(this.txtProfiles, rx + 4, profTop + 1, 1, Theme.FAINT, false);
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
                Gfx.text(this.textRenderer, name, rx + 10, pry + 3, i == active ? Theme.TEXT : Theme.MUTED, false);
            }

            pry += prowH + 1;
        }

        if (this.txtSaveCut == null || this.txtSaveCutW != rw) {
            this.txtSaveCutW = rw;
            this.txtSaveCut = this.trim(this.txtSaveProfile, rw - 8);
        }

        Gfx.centered(this.textRenderer, this.txtSaveCut, rx + rw / 2, saveY + 3, Ui.lerp(Theme.MUTED, Theme.TEXT, shv), false);
    }

''')
s=method(s,'    private void renderBottomBar(int mx, int my) {','    private int cols(int gw) {','''    private void renderBottomBar(int mx, int my) {
        int by = this.bottomBarY();
        Gfx.fill(this.px + 1, by, this.px + this.pw - 1, by + 1, DIVIDER);
        int bw = this.textRenderer.getStringWidth(this.txtEditHud) + 26;
        int bx = this.px + 7;
        int y = by + 4;
        boolean hov = Ui.inside(mx, my, bx, y, bw, 14);
        float hv = this.anim.approach(K_EDIT, hov ? 1.0F : 0.0F, SPD);
        Theme.rect(bx, y, bx + bw, y + 14, Theme.R_SMALL, Ui.lerp(Theme.ACCENT, Theme.ACCENT_HOVER, hv));
        Icons.draw("layers", bx + 7, y + 3, 1, Theme.ON_ACCENT);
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
            Theme.dot(sx - 9, by + 9, Theme.SUCCESS);
            Gfx.text(this.textRenderer, this.txtStatus, sx, by + 7, Theme.MUTED, false);
        }

        Gfx.text(this.textRenderer, this.txtEditHud, bx + 19, y + 3, Theme.ON_ACCENT, false);
        Gfx.text(this.textRenderer, this.txtVersion, this.px + this.pw - 9 - vw, by + 7, Theme.FAINT, false);
    }

''')
# grid: transitions + no hover lift
s=sub(s,'float appear = this.animations() ? Anim.easeOut((float)(System.currentTimeMillis() - this.switchedAt) / 260.0F) : 1.0F;\n        float baseAlpha','float appear = this.animations() ? Anim.easeOut((float)(System.currentTimeMillis() - this.switchedAt) / Theme.ENTER_MS) : 1.0F;\n        float baseAlpha')
s=sub(s,'float st = Anim.easeOut(Anim.clamp01(appear * 1.6F - (row * 0.12F + col * 0.04F)));','float st = Anim.easeOut(Anim.clamp01(appear * 1.5F - (row * 0.08F + col * 0.03F)));')
s=sub(s,'''            c.hov = this.anim.approach(c, hov ? 1.0F : 0.0F, 14.0F);
            c.on = this.anim.approach(m.enabled, m.isEnabled() ? 1.0F : 0.0F, 12.0F);
            c.g = this.anim.approach(c.kGear, gearHov ? 1.0F : 0.0F, 16.0F);
            c.fa = this.anim.approach(c.kFav, favHov ? 1.0F : 0.0F, 16.0F);
            int y = y0 + Math.round((1.0F - st) * 10.0F) - Math.round(c.hov);''','''            c.hov = this.anim.approach(c, hov ? 1.0F : 0.0F, SPD);
            c.on = this.anim.approach(m.enabled, m.isEnabled() ? 1.0F : 0.0F, SPD);
            c.g = this.anim.approach(c.kGear, gearHov ? 1.0F : 0.0F, SPD);
            c.fa = this.anim.approach(c.kFav, favHov ? 1.0F : 0.0F, SPD);
            int y = y0 + Math.round((1.0F - st) * 6.0F);''')
s=sub(s,'''                Gfx.alpha = c.alpha * Math.min(1.0F, 0.6F + 0.4F * c.on + 0.15F * c.hov);
                Gfx.textureSmooth(ModuleIconTextures.of(c.m), c.x + 9, c.y + 9, 22, 22);''','''                Gfx.alpha = c.alpha * Math.min(1.0F, 0.55F + 0.45F * c.on + 0.15F * c.hov);
                Gfx.textureSmooth(ModuleIconTextures.of(c.m), c.x + 10, c.y + 10, 20, 20);''')
s=sub(s,'Gfx.centered(this.textRenderer, this.txtNoResults, gx + gw / 2, gy + 30, INK_MUTED, false);','Gfx.centered(this.textRenderer, this.txtNoResults, gx + gw / 2, gy + 30, Theme.MUTED, false);')
s=sub(s,'''        int tw = Gfx.text(this.textRenderer, this.filterLabels[fi], gx + 1, top, INK, false);
        Gfx.text(this.textRenderer, this.filterCounts[fi], tw + 5, top, 0xFF5C6170, false);''','''        int tw = Gfx.text(this.textRenderer, this.filterLabels[fi], gx + 1, top, Theme.TEXT, false);
        Gfx.text(this.textRenderer, this.filterCounts[fi], tw + 5, top, Theme.FAINT, false);''')
s=method(s,'    private void cardQuads(AstralMenuScreen.Card c, int x, int y, int w) {','    private void gridScrollbar(int x, int top, int h, int mx, int my) {','''    private void cardQuads(AstralMenuScreen.Card c, int x, int y, int w) {
        float h = c.hov;
        float t = c.on;
        // card: surface-2 -> surface-3 on hover, hairline border (accent tint when on); no lift / scale bounce
        Theme.rect(x, y, x + w, y + CARD_H, Theme.R_CARD, Ui.lerp(CARD, CARD_HOV, h));
        Theme.stroke(x, y, x + w, y + CARD_H, Theme.R_CARD, Ui.lerp(Ui.lerp(Theme.BORDER, 0x407C8CFF, t), Ui.lerp(Theme.BORDER_STRONG, Theme.ACCENT_LINE, t), h));
        // icon tile
        Theme.rect(x + 6, y + 6, x + 34, y + 34, Theme.R_SMALL, Ui.lerp(0xFF1F2129, 0xFF262B45, t));
        boolean fav = ModuleTags.isFavorite(c.m);
        Ui.star(x + w - 12, y + 5, fav ? Ui.lerp(Theme.WARNING, 0xFFFFD27A, c.fa) : Ui.lerp(0x26FFFFFF, Theme.MUTED, c.fa));
        int by = y + CARD_H - 17;
        Gfx.fill(x + 6, by - 3, x + w - 6, by - 2, Theme.DIVIDER);
        Theme.dot(x + 9, by + 5, Ui.lerp(Theme.FAINT, Theme.SUCCESS, t));
        if (ModuleTags.isNew(c.m)) {
            int sw = this.textRenderer.getStringWidth(t >= 0.5F ? this.txtOn : this.txtOff);
            int nx = x + 18 + sw + 5;
            int nw = this.textRenderer.getStringWidth(this.txtNew) + 6;
            if (nx + nw < x + w - 52) {
                Theme.rect(nx, by + 2, nx + nw, by + 12, 3, Theme.ACCENT_SOFT);
            }
        }

        int gx = x + w - 49;
        Theme.rect(gx, by, gx + 15, by + 14, Theme.R_SMALL, Ui.alpha(0xFFFFFF, 0.08F * c.g));
        Ui.gear(gx + 4, by + 3, Ui.lerp(Theme.MUTED, Theme.TEXT, c.g));
        this.switchQuads(x + w - 29, by + 1, t, h);
    }

    /** Toggle pill (Theme.toggle); t is the animated on-state (0..1). */
    private void switchQuads(int x, int y, float t, float hover) {
        Theme.toggle(x, y, t, hover);
    }

    private void cardText(AstralMenuScreen.Card c, int x, int y, int w) {
        c.layout(this, w);
        float t = c.on;
        float h = c.hov;
        Gfx.text(this.textRenderer, c.name, x + 40, y + 8, Ui.lerp(0xFFC9CCD5, Theme.TEXT, Math.max(t, h)), false);
        if (c.d1 != null) {
            Gfx.text(this.textRenderer, c.d1, x + 40, y + 19, 0xFF80859300 >>> 0 == 0 ? Theme.FAINT : 0xFF7E8392, false);
        }

        if (c.d2 != null) {
            Gfx.text(this.textRenderer, c.d2, x + 40, y + 28, 0xFF7E8392, false);
        }

        int by = y + CARD_H - 17;
        String s = t >= 0.5F ? this.txtOn : this.txtOff;
        int sx = Gfx.text(this.textRenderer, s, x + 18, by + 3, Ui.lerp(Theme.FAINT, 0xFF8FE3B8, t), false);
        if (ModuleTags.isNew(c.m)) {
            int nx = sx + 5;
            int nw = this.textRenderer.getStringWidth(this.txtNew) + 6;
            if (nx + nw < x + w - 52) {
                Gfx.text(this.textRenderer, this.txtNew, nx + 3, by + 3, Theme.ACCENT_HOVER, false);
            }
        }
    }

''')
s=method(s,'    private void gridScrollbar(int x, int top, int h, int mx, int my) {','    private void grabScrollbar() {','''    private void gridScrollbar(int x, int top, int h, int mx, int my) {
        if (this.contentHeight > h) {
            int barH = Math.max(18, h * h / this.contentHeight);
            float max = this.contentHeight - h;
            int barY = top + Math.round((h - barH) * (this.scroll / max));
            boolean hv = this.scrollDrag || Ui.inside(mx, my, x - 3, top, 9, h);
            float k = this.anim.approach(K_SBAR, hv ? 1.0F : 0.0F, SPD);
            Theme.rect(x, top, x + 3, top + h, 1, Ui.lerp(0x08FFFFFF, 0x12FFFFFF, k));
            Theme.rect(x, barY, x + 3, barY + barH, 1, this.scrollDrag ? Theme.ACCENT : Ui.lerp(0x33FFFFFF, 0x66FFFFFF, k));
            this.sbTop = top;
            this.sbH = h;
            this.sbBarH = barH;
            this.sbBarY = barY;
            this.hit(x - 3, top, 9, h, this.scrollGrabAction);
        }
    }

''')
s=sub(s,'''            this.box(tx, ty, tx + w + 10, ty + th, -199879139, 822083583);
            int yy = ty + 4;

            for (String l : lines) {
                Gfx.text(this.textRenderer, l, tx + 5, yy, -2434332, false);''','''            Theme.box(tx, ty, tx + w + 10, ty + th, Theme.R_SMALL, 0xF7181A21, Theme.BORDER_STRONG);
            int yy = ty + 4;

            for (String l : lines) {
                Gfx.text(this.textRenderer, l, tx + 5, yy, 0xFFD4D6DD, false);''')
save(f,s); print('p2 ok')
