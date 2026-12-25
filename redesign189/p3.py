from rep import *
f='AstralMenuScreen.java'; s=load(f)
# card layout text column moved by 1px
s=sub(s,'this.name = s.trim(n, w - 39 - 16);\n            int dw = w - 39 - 7;','this.name = s.trim(n, w - 40 - 16);\n            int dw = w - 40 - 7;')
# cached actions (no per-frame Runnable allocation on the settings pages)
s=sub(s,'''    private final Runnable scrollGrabAction = new Runnable() {''','''    private final Map<Object, Runnable> rowActs = new IdentityHashMap<>();
    private final Map<Object, Runnable[]> rowActsN = new IdentityHashMap<>();
    private final Map<Object, String> upperCache = new java.util.HashMap<>();
    private final Runnable backAction = new Runnable() {
        @Override
        public void run() {
            AstralMenuScreen.this.backToList();
        }
    };
    private final Runnable toggleEditingAction = new Runnable() {
        @Override
        public void run() {
            if (AstralMenuScreen.this.editing != null) {
                AstralMenuScreen.this.editing.toggle();
            }
        }
    };
    private final Runnable resetEditingAction = new Runnable() {
        @Override
        public void run() {
            Module m = AstralMenuScreen.this.editing;
            if (m != null) {
                m.resetSettings();
                if (m instanceof HudModule) {
                    ((HudModule)m).forceRefresh();
                }

                AstralMenuScreen.this.reinit();
            }
        }
    };
    private final Runnable resetPositionsAction = new Runnable() {
        @Override
        public void run() {
            for (HudModule m : Modules.HUD) {
                m.resetPosition();
                m.forceRefresh();
            }

            AstralConfig.save();
        }
    };
    private final Runnable previewDragAction = new Runnable() {
        @Override
        public void run() {
            AstralMenuScreen.this.draggingPreview = true;
            AstralMenuScreen.this.previewLastX = AstralMenuScreen.this.lastMouseX;
        }
    };
    private final Runnable petToggleAction = new Runnable() {
        @Override
        public void run() {
            Cosmetics.pet.toggle();
            AstralConfig.save();
        }
    };
    private final Runnable auraFpToggleAction = new Runnable() {
        @Override
        public void run() {
            Cosmetics.firstPersonHide.toggle();
            AstralConfig.save();
        }
    };
    private final Runnable openWheelAction = new Runnable() {
        @Override
        public void run() {
            if (AstralMenuScreen.this.client != null) {
                AstralMenuScreen.this.client.setScreen(new EmoteWheelScreen(false));
            }
        }
    };
    private final Runnable scrollGrabAction = new Runnable() {''')
s=sub(s,'''        this.fields.clear();
        List<Setting> withText''','''        this.upperCache.clear();
        this.fields.clear();
        List<Setting> withText''')

s=method(s,'    private void renderModuleSettings(int mx, int my) {','    private void renderWaypoints(int y, int mx, int my) {','''    private void renderModuleSettings(int mx, int my) {
        final Module m = this.editing;
        float slide = this.animations() ? Anim.easeOut((float)(System.currentTimeMillis() - this.switchedAt) / Theme.ENTER_MS) : 1.0F;
        float base = Gfx.alpha;
        Gfx.alpha = base * slide;
        int off = Math.round((1.0F - slide) * 12.0F);
        int hx = this.cx + off;
        int hy = this.py + 33;
        // header: back (ghost), icon tile, title + description, master toggle
        boolean bh = Ui.inside(mx, my, hx, hy, 18, 16);
        float bhv = this.anim.approach(this.backAction, bh ? 1.0F : 0.0F, SPD);
        Theme.box(hx, hy, hx + 18, hy + 16, Theme.R_SMALL, Ui.lerp(Theme.CARD, Theme.HOVER, bhv), Ui.lerp(Theme.BORDER, Theme.BORDER_STRONG, bhv));
        Theme.chevronLeft(hx + 7, hy + 4, Ui.lerp(Theme.MUTED, Theme.TEXT, bhv));
        this.hit(hx, hy, 18, 16, this.backAction);
        float on = this.anim.approach(m.enabled, m.isEnabled() ? 1.0F : 0.0F, SPD);
        Theme.rect(hx + 24, hy - 1, hx + 42, hy + 17, Theme.R_SMALL, Ui.lerp(0xFF1F2129, 0xFF262B45, on));
        Icons.draw(m.icon(), hx + 25, hy, 2, Ui.lerp(Theme.MUTED, Theme.ACCENT_HOVER, on));
        Gfx.text(this.textRenderer, m.name(), hx + 48, hy + 1, Theme.TEXT, false);
        Gfx.text(this.textRenderer, this.trim(m.description(), this.cw - 110), hx + 48, hy + 11, Theme.MUTED, false);
        boolean th = Ui.inside(mx, my, this.cx + this.cw - 30, hy, 30, 17);
        Theme.toggle(this.cx + this.cw - 26, hy + 3, on, th ? 1.0F : 0.0F);
        this.hit(this.cx + this.cw - 30, hy, 30, 17, this.toggleEditingAction);
        int count = 0;
        for (int i = 0; i < m.settings.size(); i++) {
            if (!m.settings.get(i).hidden) {
                count++;
            }
        }

        int rowH = 20;
        int extra = m == Modules.WAYPOINTS ? 30 + WaypointsModule.WAYPOINTS.size() * 20 : 0;
        this.contentHeight = count * rowH + 30 + extra;
        this.viewH = this.ch;
        int top = this.cy;
        int bottom = this.cy + this.ch;
        Gfx.fill(this.cx, top - 3, this.cx + this.cw, top - 2, DIVIDER);
        Gfx.scissor(this.cx - 2, top, this.cx + this.cw + 2, bottom);
        this.clipY1 = top;
        this.clipY2 = bottom;
        int y = top - Math.round(this.scroll);

        for (int i = 0; i < m.settings.size(); i++) {
            Setting sx = m.settings.get(i);
            if (!sx.hidden) {
                this.renderRow(sx, this.cx + off, y, this.cw, mx, my, top, bottom);
                y += rowH;
            }
        }

        this.button(this.cx + 4 + off, y + 6, 90, 16, I18n.translate("astralclient.menu.reset"), false, mx, my, this.resetEditingAction);
        if (m instanceof HudModule) {
            this.button(this.cx + 100 + off, y + 6, 90, 16, I18n.translate("astralclient.menu.editHud"), false, mx, my, this.editHudAction);
        }

        y += 30;
        if (m == Modules.WAYPOINTS) {
            this.renderWaypoints(y, mx, my);
        }

        this.clipY1 = Integer.MIN_VALUE;
        this.clipY2 = Integer.MAX_VALUE;
        Gfx.noScissor();
        this.scrollbar(top, bottom);
        Gfx.alpha = base;
    }

    private void renderRow(Setting s, int x, int y, int w, int mx, int my, int top, int bottom) {
        boolean show = y + 20 > top && y < bottom;
        boolean hov = Ui.inside(mx, my, x, y, w, 18) && my >= top && my < bottom;
        float h = this.anim.approach(s, hov ? 1.0F : 0.0F, SPD);
        if (h > 0.01F) {
            Theme.rect(x, y, x + w, y + 18, Theme.R_SMALL, Ui.alpha(0xFFFFFF, 0.04F * h));
        }

        Gfx.fill(x + 6, y + 19, x + w - 6, y + 20, DIVIDER);
        Gfx.text(this.textRenderer, this.trim(I18n.translate(s.nameKey()), w / 2 - 6), x + 6, y + 5, Ui.lerp(0xFFD4D6DD, Theme.TEXT, h), false);
        this.control(s, x, y, w, mx, my, show, top, bottom);
    }

    private Runnable[] acts(Object key, int n) {
        Runnable[] a = this.rowActsN.get(key);
        if (a == null || a.length != n) {
            a = new Runnable[n];
            this.rowActsN.put(key, a);
        }

        return a;
    }

    /** Slider grab action; x / w are refreshed every frame, so the cached instance always matches the drawn track. */
    private final class DragAct implements Runnable {
        final NumberSetting n;
        int x;
        int w;

        DragAct(NumberSetting n) {
            this.n = n;
        }

        @Override
        public void run() {
            AstralMenuScreen.this.dragging = this.n;
            AstralMenuScreen.this.dragX = this.x;
            AstralMenuScreen.this.dragW = this.w;
            AstralMenuScreen.this.drag(AstralMenuScreen.this.lastMouseX);
        }
    }

    private void control(Setting s, int rx, int y, int rw, int mx, int my, boolean show, int top, int bottom) {
        if (s instanceof BoolSetting) {
            final BoolSetting b = (BoolSetting)s;
            float t = this.anim.approach(b, b.get() ? 1.0F : 0.0F, SPD);
            boolean hov = Ui.inside(mx, my, rx, y, rw, 18);
            Theme.toggle(rx + rw - 28, y + 3, t, hov ? 1.0F : 0.0F);
            Runnable a = this.rowActs.get(b);
            if (a == null) {
                a = new Runnable() {
                    @Override
                    public void run() {
                        b.toggle();
                    }
                };
                this.rowActs.put(b, a);
            }
            this.hit(rx, y, rw, 18, a);
        } else if (s instanceof NumberSetting) {
            final NumberSetting n = (NumberSetting)s;
            final int tw = Math.min(104, rw / 3);
            final int x = rx + rw - tw - 46;
            int ty = y + 8;
            float f = this.dragging == n ? this.anim.approach(n, (float)n.fraction(), 60.0F) : this.anim.approach(n, (float)n.fraction(), SPD);
            Theme.rect(x, ty, x + tw, ty + 3, 1, Theme.TRACK);
            int fx = x + Math.round(f * tw);
            Theme.rect(x, ty, fx, ty + 3, 1, Theme.ACCENT);
            boolean hk = this.dragging == n || Ui.inside(mx, my, x - 3, y + 1, tw + 6, 16);
            int k = hk ? 4 : 3;
            Theme.rect(fx - k, ty + 1 - k, fx + k + 1, ty + 2 + k, 4, Theme.TEXT);
            if (hk) {
                Theme.stroke(fx - k - 1, ty - k, fx + k + 2, ty + 3 + k, 4, Theme.ACCENT_LINE);
            }
            Gfx.text(this.textRenderer, n.display(), x + tw + 8, y + 5, hk ? Theme.ACCENT_HOVER : Theme.MUTED, false);
            Runnable a = this.rowActs.get(n);
            if (!(a instanceof DragAct)) {
                a = new DragAct(n);
                this.rowActs.put(n, a);
            }
            ((DragAct)a).x = x;
            ((DragAct)a).w = tw;
            this.hit(x - 3, y + 1, tw + 6, 16, a);
        } else if (s instanceof ColorSetting) {
            final ColorSetting c = (ColorSetting)s;
            int count = ColorSetting.PRESETS.length;
            int sx = rx + rw - 6 - count * 12;
            Runnable[] picks = this.acts(c, count);

            for (int i = 0; i < count; i++) {
                final int col = ColorSetting.PRESETS[i];
                int bx = sx + i * 12;
                if ((c.get() | 0xFF000000) == col) {
                    Theme.stroke(bx - 2, y + 2, bx + 12, y + 16, 3, Theme.ACCENT);
                }

                Theme.rect(bx, y + 4, bx + 10, y + 14, 2, col);
                Theme.stroke(bx, y + 4, bx + 10, y + 14, 2, Theme.BORDER);
                if (picks[i] == null) {
                    picks[i] = new Runnable() {
                        @Override
                        public void run() {
                            c.set(col);
                        }
                    };
                }
                this.hit(bx - 1, y + 3, 12, 12, picks[i]);
            }
        } else if (s instanceof ModeSetting) {
            final ModeSetting md = (ModeSetting)s;
            int bw = 106;
            int bx = rx + rw - bw - 6;
            Runnable[] a = this.acts(md, 2);
            if (a[0] == null) {
                a[0] = new Runnable() {
                    @Override
                    public void run() {
                        md.cycle(1);
                    }
                };
                a[1] = new Runnable() {
                    @Override
                    public void run() {
                        md.cycle(-1);
                    }
                };
            }
            boolean hov = Ui.inside(mx, my, bx, y + 1, bw, 16);
            Theme.box(bx, y + 1, bx + bw, y + 17, Theme.R_SMALL, hov ? Theme.HOVER : Theme.CARD, hov ? Theme.BORDER_STRONG : Theme.BORDER);
            int cc = hov ? Theme.TEXT : Theme.FAINT;
            Theme.chevronLeft(bx + 6, y + 6, cc);
            for (int i = 0; i < 4; i++) {
                Gfx.fill(bx + bw - 10 + i, y + 6 + i, bx + bw - 9 + i, y + 7 + i, cc);
                if (i < 3) {
                    Gfx.fill(bx + bw - 10 + i, y + 12 - i, bx + bw - 9 + i, y + 13 - i, cc);
                }
            }
            String label = this.trim(I18n.translate(md.modeKey()), bw - 28);
            Gfx.centered(this.textRenderer, label, bx + bw / 2, y + 5, Theme.TEXT, false);
            this.hit(bx, y + 1, bw, 16, a[0]);
            this.hit(bx, y + 1, bw, 16, 1, a[1]);
        } else if (s instanceof KeySetting) {
            final KeySetting k = (KeySetting)s;
            int bw = 90;
            int bx = rx + rw - bw - 6;
            String label = this.listening == k ? "> " + I18n.translate("astralclient.menu.pressKey") + " <" : k.displayName();
            Runnable a = this.rowActs.get(k);
            if (a == null) {
                a = new Runnable() {
                    @Override
                    public void run() {
                        AstralMenuScreen.this.listening = k;
                    }
                };
                this.rowActs.put(k, a);
            }
            this.button(bx, y + 1, bw, 16, this.trim(label, bw - 8), this.listening == k, mx, my, a);
        } else if (s instanceof StringSetting) {
            TextFieldWidget f = this.fields.get(s);
            if (f != null) {
                int fx = rx + rw - 136;
                int fy = y + 1;
                f.x = fx + 4;
                f.y = fy + 4;
                f.setVisible(show && fy >= top && fy + 16 <= bottom);
                if (f.isVisible()) {
                    Theme.box(fx, fy, fx + 130, fy + 16, Theme.R_SMALL, Theme.INPUT, f.isFocused() ? Theme.ACCENT_LINE : Theme.BORDER);
                    Gfx.flush();
                    f.render();
                }
            }
        }
    }

''')
# waypoints recolour
s=sub(s,'Gfx.text(this.textRenderer, I18n.translate("astralclient.waypoints.title"), this.cx + 6, y + 4, -10558721, false);','Gfx.text(this.textRenderer, I18n.translate("astralclient.waypoints.title"), this.cx + 6, y + 4, Theme.TEXT, false);')
s=sub(s,'Gfx.text(this.textRenderer, I18n.translate("astralclient.waypoints.empty"), this.cx + 6, y + 4, -7500644, false);','Gfx.text(this.textRenderer, I18n.translate("astralclient.waypoints.empty"), this.cx + 6, y + 4, Theme.MUTED, false);')
s=sub(s,'''                Ui.round2(this.cx, y, this.cx + this.cw, y + 18, -15263970);
                Gfx.fill(this.cx + 5, y + 4, this.cx + 15, y + 14, wp.color | 0xFF000000);''','''                Theme.box(this.cx, y, this.cx + this.cw, y + 18, Theme.R_SMALL, Theme.CARD, Theme.BORDER);
                Theme.rect(this.cx + 5, y + 4, this.cx + 15, y + 14, 2, wp.color | 0xFF000000);''')
s=sub(s,'key.equals(wp.world) ? -855305 : -7500644, false);','key.equals(wp.world) ? Theme.TEXT : Theme.MUTED, false);')
s=sub(s,'Ui.toggle(this.cx + this.cw - 50, y + 4, this.anim.approach(wp, wp.visible ? 1.0F : 0.0F, 12.0F));','Theme.toggle(this.cx + this.cw - 50, y + 3, this.anim.approach(wp, wp.visible ? 1.0F : 0.0F, SPD), 0.0F);')
s=sub(s,'''                Gfx.text(this.textRenderer, "x", this.cx + this.cw - 14, y + 5, dh ? -10570497 : -7500644, false);''','''                Theme.cross(this.cx + this.cw - 15, y + 6, 6, dh ? Theme.DANGER : Theme.MUTED);''')
save(f,s); print('p3 ok')
