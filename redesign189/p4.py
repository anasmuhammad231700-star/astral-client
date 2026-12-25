from rep import *
f='AstralMenuScreen.java'; s=load(f)
# ---- cosmetics shell
s=sub(s,'''        float appear = this.animations() ? Anim.easeOut((float)(System.currentTimeMillis() - this.switchedAt) / 260.0F) : 1.0F;
        int top = this.py + 33;
        boolean preview''','''        float appear = this.animations() ? Anim.easeOut((float)(System.currentTimeMillis() - this.switchedAt) / Theme.ENTER_MS) : 1.0F;
        int top = this.py + 33;
        boolean preview''')
s=sub(s,'''            Ui.round2(lx, top, lx + lw, top + lh, -15658729);
            Gfx.vGradient(lx + 1, top + lh / 2, lx + lw - 1, top + lh - 1, 9137407, 1082879231);
            Ui.outline2(lx, top, lx + lw, top + lh, -14013899);
            Gfx.centered(this.textRenderer, I18n.translate("astralclient.cosmetics.preview"), lx + lw / 2, top + 5, -7500644, false);''','''            Theme.rect(lx, top, lx + lw, top + lh, Theme.R_CARD, 0xFF14161C);
            Gfx.vGradient(lx + 1, top + lh / 2, lx + lw - 1, top + lh - 6, 0x007C8CFF, 0x1A7C8CFF);
            Gfx.fill(lx + 1, top + lh - 6, lx + lw - 1, top + lh - 5, 0x1A7C8CFF);
            Theme.stroke(lx, top, lx + lw, top + lh, Theme.R_CARD, Theme.BORDER);
            String pvLabel = this.upper("astralclient.cosmetics.preview");
            Theme.microLabel(this.textRenderer, pvLabel, lx + (lw - this.spacedW(pvLabel, 1)) / 2, top + 6, Theme.FAINT);''')
s=sub(s,'''                this.hit(lx, top, lw, lh, new Runnable() {
                    @Override
                    public void run() {
                        AstralMenuScreen.this.draggingPreview = true;
                        AstralMenuScreen.this.previewLastX = AstralMenuScreen.this.lastMouseX;
                    }
                });''','''                this.hit(lx, top, lw, lh, this.previewDragAction);''')
s=sub(s,'''this.trim(I18n.translate("astralclient.cosmetics.noWorld"), lw - 8), lx + lw / 2, top + lh - 22, -7500644, false''','''this.trim(I18n.translate("astralclient.cosmetics.noWorld"), lw - 8), lx + lw / 2, top + lh - 22, Theme.MUTED, false''')
s=sub(s,'''lx + lw / 2, top + lh - 11, -9671812, false);''','''lx + lw / 2, top + lh - 11, Theme.FAINT, false);''')
# category segmented bar
s=method(s,'        // category bar: icon + name; compact','        int vy = this.cy;\n','''        // category bar (segmented control): icon + name; compact (no icon, tighter) when the row would not fit
        int total = 0;
        for (int i = 0; i < COS_CATS.length; i++) {
            this.cosCatW[i] = this.textRenderer.getStringWidth(I18n.translate(COS_CATS[i])) + 22;
            total += this.cosCatW[i] + 2;
        }
        boolean compact = total + 2 > rw;
        if (compact) {
            for (int i = 0; i < COS_CATS.length; i++) {
                this.cosCatW[i] -= 12;
            }
            total -= 12 * COS_CATS.length;
        }
        int x = rx + 2;
        int selX = x;
        int selW = 0;
        Theme.box(rx, top, Math.min(rx + rw, rx + total + 2), top + 16, Theme.R_SMALL, Theme.INPUT, Theme.BORDER);

        for (int i = 0; i < COS_CATS.length; i++) {
            final int fi = i;
            int w = this.cosCatW[i];
            boolean sel = this.cosTab == i;
            boolean hov = Ui.inside(mx, my, x, top, w, 16);
            float h = this.anim.approach(COS_CAT_KEYS[i], sel ? 1.0F : (hov ? 1.0F : 0.0F), SPD);
            this.cosCatHv[i] = sel ? 1.0F : h;
            if (sel) {
                selX = x;
                selW = w;
            }

            if (this.cosCatPick[i] == null) {
                this.cosCatPick[i] = new Runnable() {
                    @Override
                    public void run() {
                        AstralMenuScreen.this.cosTab = fi;
                        AstralMenuScreen.lastCosTab = fi;
                        AstralMenuScreen.this.resetScroll();
                    }
                };
            }
            this.hit(x, top, w, 16, this.cosCatPick[i]);
            x += w + 2;
        }

        float ix = this.anim.approach("cosX", selX, SPD);
        float iw = this.anim.approach("cosW", selW, SPD);
        Theme.box(Math.round(ix), top + 2, Math.round(ix + iw), top + 14, 3, Theme.HOVER, Theme.BORDER_STRONG);
        x = rx + 2;

        for (int i = 0; i < COS_CATS.length; i++) {
            String l = I18n.translate(COS_CATS[i]);
            boolean sel = this.cosTab == i;
            int c = sel ? Theme.TEXT : Ui.lerp(Theme.MUTED, Theme.TEXT, this.cosCatHv[i]);
            if (compact) {
                Gfx.text(this.textRenderer, l, x + 5, top + 4, c, false);
            } else {
                Icons.draw(COS_CAT_ICONS[i], x + 5, top + 4, 1, sel ? Theme.ACCENT : Ui.lerp(Theme.FAINT, Theme.MUTED, this.cosCatHv[i]));
                Gfx.text(this.textRenderer, l, x + 17, top + 4, c, false);
            }
            x += this.cosCatW[i] + 2;
        }

''')
s=sub(s,'    private final int[] cosCatW = new int[COS_CATS.length];','    private final int[] cosCatW = new int[COS_CATS.length];\n    private final float[] cosCatHv = new float[COS_CATS.length];\n    private final Runnable[] emotePlay = new Runnable[ALL_EMOTES.length];')
s=sub(s,'int sy = vy - Math.round(this.scroll) + Math.round((1.0F - appear) * 8.0F);','int sy = vy - Math.round(this.scroll) + Math.round((1.0F - appear) * 6.0F);')

# capes
s=method(s,'                float h = this.anim.approach(CAPE_HOV[i]','                if (this.capePick[i] == null) {','''                float h = this.anim.approach(CAPE_HOV[i], hov ? 1.0F : 0.0F, SPD);
                float s = this.anim.approach(CAPE_SEL[i], sel ? 1.0F : 0.0F, SPD);
                int yy = y;
                this.itemCard(x, yy, cardW, cardH, h, s);
                Identifier tex = Cosmetics.capeTexture(id);
                int iw = 30;
                int ih = 48;
                int ix = x + (cardW - iw) / 2;
                int iy = yy + 6;
                if (tex != null) {
                    Gfx.fill(ix - 1, iy - 1, ix + iw + 1, iy + ih + 1, 0x60000000);
                    Gfx.textureUV(tex, ix, iy, iw, ih, 0.015625F, 0.03125F, 0.171875F, 0.53125F);
                } else {
                    Theme.stroke(ix, iy, ix + iw, iy + ih, 2, Theme.FAINT);

                    for (int k = 0; k < 24; k++) {
                        Gfx.fill(ix + 3 + k, iy + 12 + k, ix + 5 + k, iy + 14 + k, Theme.FAINT);
                    }
                }

                if (i >= FIRST_NEW_CAPE) {
                    this.pill(x + 3, yy + 3, Cosmetics.isAnimatedCape(id) ? "astralclient.cosmetics.animated" : "astralclient.cosmetics.new");
                }

                String name = I18n.translate(CAPE_NAME[i]);
                Gfx.centered(this.textRenderer, this.trim(name, cardW - 4), x + cardW / 2, yy + cardH - 13, sel ? Theme.ACCENT_HOVER : Ui.lerp(0xFFC9CCD5, Theme.TEXT, h), false);
                if (sel) {
                    this.selBadge(x + cardW - 11, yy + 3);
                }

''')
# pill + section title + helpers
s=method(s,'    /** Small accent label in a card corner (NEW / ANIM). */','    private void renderHeadTab(','''    /** Small accent label in a card corner (NEW / ANIM). */
    private void pill(int x, int y, String key) {
        String t = I18n.translate(key);
        int tw = this.textRenderer.getStringWidth(t);
        Gfx.push();
        Gfx.translate(x, y);
        Gfx.scale(0.5F);
        Theme.rect(0, 0, tw + 8, 12, 4, 0xE67C8CFF);
        Gfx.text(this.textRenderer, t, 4, 2, Theme.ON_ACCENT, false);
        Gfx.pop();
    }

    /** Shared cosmetics item card: surface-2 -> surface-3 on hover, hairline border, accent border when selected. */
    private void itemCard(int x, int y, int w, int h, float hov, float sel) {
        Theme.rect(x, y, x + w, y + h, Theme.R_CARD, Ui.lerp(Theme.CARD, Theme.HOVER, hov));
        Theme.stroke(x, y, x + w, y + h, Theme.R_CARD, Ui.lerp(Ui.lerp(Theme.BORDER, Theme.BORDER_STRONG, hov), Theme.ACCENT, sel));
    }

    /** Selected marker: accent disc (8x8) with a white check. */
    private void selBadge(int x, int y) {
        Theme.rect(x, y, x + 9, y + 9, 4, Theme.ACCENT);
        Gfx.fill(x + 2, y + 4, x + 3, y + 5, Theme.ON_ACCENT);
        Gfx.fill(x + 3, y + 5, x + 4, y + 6, Theme.ON_ACCENT);
        Gfx.fill(x + 4, y + 4, x + 5, y + 5, Theme.ON_ACCENT);
        Gfx.fill(x + 5, y + 3, x + 6, y + 4, Theme.ON_ACCENT);
        Gfx.fill(x + 6, y + 2, x + 7, y + 3, Theme.ON_ACCENT);
    }

    /** Upper-cased translation, cached until the next init (language changes re-init the screen). */
    private String upper(String key) {
        String u = this.upperCache.get(key);
        if (u == null) {
            u = I18n.translate(key).toUpperCase(Locale.ROOT);
            this.upperCache.put(key, u);
        }

        return u;
    }

    private int sectionTitle(int x, int y, String key) {
        Theme.microLabel(this.textRenderer, this.upper(key), x + 2, y + 3, Theme.FAINT);
        return y + 15;
    }

''')
s=sub(s,'Gfx.text(this.textRenderer, this.trim(I18n.translate("astralclient.cosmetics.hatHint"), w - 4), x0 + 2, y, -9671812, false);','Gfx.text(this.textRenderer, this.trim(I18n.translate("astralclient.cosmetics.hatHint"), w - 4), x0 + 2, y, Theme.FAINT, false);')
s=sub(s,'Gfx.text(this.textRenderer, this.trim(I18n.translate("astralclient.cosmetics.bodyHint"), w - 4), x0 + 2, y, -9671812, false);','Gfx.text(this.textRenderer, this.trim(I18n.translate("astralclient.cosmetics.bodyHint"), w - 4), x0 + 2, y, Theme.FAINT, false);')
# pet tab
s=method(s,'        float hv = this.anim.approach("petH"','        float age = this.uiAge();\n        if (y + h >= top','''        float hv = this.anim.approach("petH", hov ? 1.0F : 0.0F, SPD);
        float t = this.anim.approach("petOn", on ? 1.0F : 0.0F, SPD);
        this.itemCard(x0, y, w, h, hv, t * 0.6F);
        int pv = 84;
        Theme.rect(x0 + 6, y + 6, x0 + 6 + pv, y + 6 + pv, Theme.R_SMALL, 0xFF111217);
        Gfx.vGradient(x0 + 7, y + 6 + pv / 2, x0 + 5 + pv, y + 5 + pv, 0x007C8CFF, 0x1F7C8CFF);
''')
s=sub(s,'''        Gfx.text(this.textRenderer, I18n.translate("astralclient.pet.mini_me"), tx, y + 10, -855305, false);
        Gfx.text(this.textRenderer, this.trim(I18n.translate("astralclient.cosmetics.petDesc"), w - pv - 56), tx, y + 23, -7500644, false);
        Gfx.text(this.textRenderer, this.trim(I18n.translate("astralclient.cosmetics.petDesc2"), w - pv - 20), tx, y + 35, -9671812, false);
        Ui.toggle(x0 + w - 30, y + 8, t);
        this.hit(x0, y, w, h, new Runnable() {
            @Override
            public void run() {
                Cosmetics.pet.toggle();
                AstralConfig.save();
            }
        });''','''        Gfx.text(this.textRenderer, I18n.translate("astralclient.pet.mini_me"), tx, y + 10, Theme.TEXT, false);
        Gfx.text(this.textRenderer, this.trim(I18n.translate("astralclient.cosmetics.petDesc"), w - pv - 56), tx, y + 23, Theme.MUTED, false);
        Gfx.text(this.textRenderer, this.trim(I18n.translate("astralclient.cosmetics.petDesc2"), w - pv - 20), tx, y + 35, Theme.FAINT, false);
        Theme.toggle(x0 + w - 30, y + 8, t, hv);
        this.hit(x0, y, w, h, this.petToggleAction);''')
# aura first person
s=sub(s,'''        float hv = this.anim.approach("auraFpH", hov ? 1.0F : 0.0F, 12.0F);
        float t = this.anim.approach("auraFp", show ? 1.0F : 0.0F, 12.0F);
        Ui.round2(x0, y, x0 + w, y + h, Ui.lerp(-15263970, -14671831, hv));
        Ui.outline2(x0, y, x0 + w, y + h, Ui.lerp(-14013899, -7639809, hv));
        Gfx.text(this.textRenderer, this.trim(I18n.translate("astralclient.cosmetics.auraFirstPerson"), w - 50), x0 + 8, y + 5, -855305, false);
        Gfx.text(this.textRenderer, this.trim(I18n.translate("astralclient.cosmetics.auraFirstPersonDesc"), w - 50), x0 + 8, y + 16, -7500644, false);
        Ui.toggle(x0 + w - 30, y + 8, t);
        this.hit(x0, y, w, h, new Runnable() {
            @Override
            public void run() {
                Cosmetics.firstPersonHide.toggle();
                AstralConfig.save();
            }
        });''','''        float hv = this.anim.approach("auraFpH", hov ? 1.0F : 0.0F, SPD);
        float t = this.anim.approach("auraFp", show ? 1.0F : 0.0F, SPD);
        this.itemCard(x0, y, w, h, hv, 0.0F);
        Gfx.text(this.textRenderer, this.trim(I18n.translate("astralclient.cosmetics.auraFirstPerson"), w - 50), x0 + 8, y + 5, Theme.TEXT, false);
        Gfx.text(this.textRenderer, this.trim(I18n.translate("astralclient.cosmetics.auraFirstPersonDesc"), w - 50), x0 + 8, y + 16, Theme.MUTED, false);
        Theme.toggle(x0 + w - 30, y + 8, t, hv);
        this.hit(x0, y, w, h, this.auraFpToggleAction);''')
# item grid
s=method(s,'            float h = this.anim.approach(hovKeys[i]','            if (i == 0) {\n                // "none"','''            float h = this.anim.approach(hovKeys[i], hov ? 1.0F : 0.0F, SPD);
            float s = this.anim.approach(selKeys[i], sel ? 1.0F : 0.0F, SPD);
            int yy = y;
            this.itemCard(x, yy, cardW, cardH, h, s);
            int pvx = x + 4;
            int pvy = yy + 4;
            int pvw = cardW - 8;
            int pvh = cardH - 22;
            Theme.rect(pvx, pvy, pvx + pvw, pvy + pvh, Theme.R_SMALL, 0xFF111217);
            Gfx.vGradient(pvx + 1, pvy + pvh / 2, pvx + pvw - 1, pvy + pvh - 1, 0x007C8CFF, Ui.alpha(0x7C8CFF, 0.08F + 0.10F * h));
''')
s=sub(s,'''                Gfx.ringSegment(ccx, ccy, 9.0F, 11.0F, 0.0, Math.PI * 2, -7500644, -7500644);
                for (int k = -7; k <= 7; k++) {
                    Gfx.fill(ccx + k, ccy - k - 1, ccx + k + 1, ccy - k + 1, -7500644);''','''                Gfx.ringSegment(ccx, ccy, 9.0F, 10.5F, 0.0, Math.PI * 2, Theme.FAINT, Theme.FAINT);
                for (int k = -7; k <= 7; k++) {
                    Gfx.fill(ccx + k, ccy - k - 1, ccx + k + 1, ccy - k, Theme.FAINT);''')
s=sub(s,'''            Gfx.centered(this.textRenderer, this.trim(name, cardW - 6), x + cardW / 2, yy + cardH - 14, sel ? -10558721 : -855305, false);
            if (sel) {
                Gfx.star(x + cardW - 8, yy + 8, 4.0F, -10558721, -10570497);
            } else if (i > 0) {''','''            Gfx.centered(this.textRenderer, this.trim(name, cardW - 6), x + cardW / 2, yy + cardH - 14, sel ? Theme.ACCENT_HOVER : Ui.lerp(0xFFC9CCD5, Theme.TEXT, h), false);
            if (sel) {
                this.selBadge(x + cardW - 13, yy + 7);
            } else if (i > 0) {''')
# cosmeticCard (halo / wings)
s=method(s,'        int h = 52;\n        boolean hov = Ui.inside(mx, my, x, y, w, h) && my >= top && my < bottom;\n        float hv = this.anim.approach(title','        this.control(color, x, y + 30, w, mx, my, true, top, bottom);','''        int h = 52;
        boolean hov = Ui.inside(mx, my, x, y, w, h) && my >= top && my < bottom;
        float hv = this.anim.approach(title, hov ? 1.0F : 0.0F, SPD);
        float t = this.anim.approach(on, on.get() ? 1.0F : 0.0F, SPD);
        this.itemCard(x, y, w, h, hv, t * 0.6F);
        Theme.rect(x + 6, y + 6, x + 26, y + 26, Theme.R_SMALL, Ui.lerp(0xFF1F2129, 0xFF262B45, t));
        Icons.draw(icon, x + 8, y + 8, 2, Ui.lerp(Theme.MUTED, Theme.ACCENT_HOVER, t));
        Gfx.text(this.textRenderer, I18n.translate(title), x + 32, y + 7, Theme.TEXT, false);
        Gfx.text(this.textRenderer, this.trim(I18n.translate(desc), w - 70), x + 32, y + 18, Theme.MUTED, false);
        Theme.toggle(x + w - 30, y + 8, t, hov && my < y + 28 ? 1.0F : 0.0F);
        Runnable[] a = this.acts(on, 1);
        if (a[0] == null) {
            a[0] = new Runnable() {
                @Override
                public void run() {
                    on.toggle();
                    AstralConfig.save();
                }
            };
        }
        this.hit(x, y, w, 28, a[0]);
        Gfx.fill(x + 6, y + 29, x + w - 6, y + 30, DIVIDER);
''')
s=sub(s,'Gfx.text(this.textRenderer, I18n.translate(color.nameKey()), x + 8, y + 35, -7500644, false);','Gfx.text(this.textRenderer, I18n.translate(color.nameKey()), x + 8, y + 35, Theme.MUTED, false);')
# emotes
s=sub(s,'Gfx.text(this.textRenderer, this.trim(hint, w - 4), x0 + 2, y0 + 2, -7500644, false);','Gfx.text(this.textRenderer, this.trim(hint, w - 4), x0 + 2, y0 + 2, Theme.MUTED, false);')
s=method(s,'            float h = this.anim.approach(em, hov ? 1.0F : 0.0F, 12.0F);','        int rows = (all.length + cols - 1) / cols;\n        int by = gy','''            float h = this.anim.approach(em, hov ? 1.0F : 0.0F, SPD);
            int yy = y;
            this.itemCard(x, yy, cardW, cardH, h, 0.0F);
            Theme.rect(x + 6, yy + 6, x + 26, yy + 26, Theme.R_SMALL, Ui.lerp(0xFF1F2129, 0xFF262B45, h));
            Icons.draw(em.icon, x + 8, yy + 8, 2, Ui.lerp(Theme.MUTED, Theme.ACCENT_HOVER, h));
            Gfx.text(this.textRenderer, this.trim(I18n.translate(em.nameKey()), cardW - 36), x + 32, yy + 8, Theme.TEXT, false);
            Gfx.text(this.textRenderer, em.duration / 1000.0F + "s", x + 32, yy + 20, Theme.FAINT, false);
            if (inWorld) {
                if (this.emotePlay[i] == null) {
                    this.emotePlay[i] = new Runnable() {
                        @Override
                        public void run() {
                            AstralMenuScreen.this.requestClose(null);
                            Emotes.play(em);
                        }
                    };
                }
                this.hit(x, y, cardW, cardH, this.emotePlay[i]);
            }
        }

''')
s=sub(s,'''            this.button(x0, by, 140, 16, I18n.translate("astralclient.cosmetics.openWheel"), true, mx, my, new Runnable() {
                @Override
                public void run() {
                    if (AstralMenuScreen.this.client != null) {
                        AstralMenuScreen.this.client.setScreen(new EmoteWheelScreen(false));
                    }
                }
            });
        } else {
            Gfx.text(this.textRenderer, I18n.translate("astralclient.cosmetics.noWorld"), x0 + 2, by + 4, -7500644, false);''','''            this.button(x0, by, 140, 16, I18n.translate("astralclient.cosmetics.openWheel"), true, mx, my, this.openWheelAction);
        } else {
            Gfx.text(this.textRenderer, I18n.translate("astralclient.cosmetics.noWorld"), x0 + 2, by + 4, Theme.MUTED, false);''')
save(f,s); print('p4 ok')
