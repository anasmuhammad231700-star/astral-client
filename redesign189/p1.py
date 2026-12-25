from rep import *
f='AstralMenuScreen.java'; s=load(f)
s=sub(s,'import com.astralclient.util.Res;\n','import com.astralclient.util.Res;\nimport com.astralclient.util.Theme;\n')
# palette -> Obsidian tokens
s=method(s,'    // redesign (0.5.0 menu): palette','    private static final int HEADER_H = 30;','''    // Obsidian design system (work/DESIGN_SYSTEM.md): tokens live in util/Theme
    private static final int PANEL_BG = Theme.PANEL;
    private static final int SIDEBAR = Theme.SIDEBAR;
    private static final int DIVIDER = Theme.DIVIDER;
    private static final int CARD = Theme.CARD;
    private static final int CARD_HOV = Theme.HOVER;
    private static final float SPD = Theme.MOTION;
''')
# open / close timing + backdrop + subtle scale
s=sub(s,'float p = 1.0F - (float)(now - this.closeAt) / 140.0F;','float p = 1.0F - (float)(now - this.closeAt) / Theme.EXIT_MS;')
s=sub(s,'e = this.animations() ? Anim.easeOut((float)(now - this.openedAt) / 200.0F) : 1.0F;','e = this.animations() ? Anim.easeOut((float)(now - this.openedAt) / Theme.ENTER_MS) : 1.0F;')
s=sub(s,'''            Gfx.vGradient(0, 0, this.width, this.height, -16185075, -15592936);
        } else {
            Gfx.vGradient(0, 0, this.width, this.height, Ui.alpha(-16448248, dim * 0.85F), Ui.alpha(-16119278, Math.min(1.0F, dim * 1.15F)));''','''            Gfx.vGradient(0, 0, this.width, this.height, Theme.BG, 0xFF0E0F14);
        } else {
            Gfx.vGradient(0, 0, this.width, this.height, Ui.alpha(0x0B0C10, dim * 0.85F), Ui.alpha(0x07080B, Math.min(1.0F, dim * 1.1F)));''')
s=sub(s,'float s = 0.94F + 0.06F * e;','float s = 0.97F + 0.03F * e;')

s=method(s,'    private void renderPanel() {','    private void renderTopBar(int mx, int my) {','''    private void renderPanel() {
        int x1 = this.px;
        int y1 = this.py;
        int x2 = this.px + this.pw;
        int y2 = this.py + this.ph;
        Theme.shadow(x1, y1, x2, y2, Theme.R_PANEL);
        Theme.rect(x1, y1, x2, y2, Theme.R_PANEL, PANEL_BG);
        Gfx.fill(x1 + 1, y1 + HEADER_H, x2 - 1, y1 + HEADER_H + 1, DIVIDER);
        Theme.stroke(x1, y1, x2, y2, Theme.R_PANEL, Theme.BORDER_STRONG);
    }

''')
s=method(s,'    private void renderTopBar(int mx, int my) {','    private void renderSidebar(int mx, int my) {','''    private void renderTopBar(int mx, int my) {
        int y = this.headerY;
        boolean chov = Ui.inside(mx, my, this.closeX, y, 16, 16);
        float ch = this.anim.approach(K_CLOSE, chov ? 1.0F : 0.0F, SPD);
        Theme.rect(this.closeX, y, this.closeX + 16, y + 16, Theme.R_SMALL, Ui.alpha(0xFFFFFF, 0.08F * ch));
        Theme.cross(this.closeX + 5, y + 5, 6, Ui.lerp(Theme.MUTED, Theme.TEXT, ch));
        this.hit(this.closeX, y, 16, 16, this.closeAction);
        // segmented control: inset track, the active segment slides (surface-3 + hairline), accent icon
        Theme.box(this.tabsX, y, this.tabsX + this.tabsW, y + 16, Theme.R_SMALL, Theme.INPUT, Theme.BORDER);
        AstralMenuScreen.Tab[] tabs = AstralMenuScreen.Tab.values();
        int sel = this.tab.ordinal();
        float ux = this.anim.approach(K_TABX, this.tabX[sel], SPD);
        float uw = this.anim.approach(K_TABW, this.tabW[sel], SPD);
        int ax = Math.round(ux);
        int aw = Math.round(uw);
        Theme.box(ax, y + 2, ax + aw, y + 14, 3, Theme.HOVER, Theme.BORDER_STRONG);

        for (int i = 0; i < tabs.length; i++) {
            boolean hov = Ui.inside(mx, my, this.tabX[i], y + 2, this.tabW[i], 12);
            float hv = this.anim.approach(tabs[i], hov ? 1.0F : 0.0F, SPD);
            this.tabHv[i] = hv;
            Icons.draw(tabs[i].icon, this.tabX[i] + 7, y + 4, 1, i == sel ? Theme.ACCENT : Ui.lerp(Theme.FAINT, Theme.MUTED, hv));
            this.hit(this.tabX[i], y + 2, this.tabW[i], 12, this.tabActions[i]);
        }

        if (this.searchVisible) {
            int sx = this.searchX;
            boolean focus = this.search.isFocused();
            float fh = this.anim.approach(this.search, focus ? 1.0F : (Ui.inside(mx, my, sx, y, this.searchW, 16) ? 0.4F : 0.0F), SPD);
            Theme.box(sx, y, sx + this.searchW, y + 16, Theme.R_SMALL, Theme.INPUT,
                focus ? Ui.lerp(Theme.BORDER_STRONG, Theme.ACCENT_LINE, fh) : Ui.lerp(Theme.BORDER, Theme.BORDER_STRONG, fh));
            Theme.searchIcon(sx + 6, y + 4, focus ? Theme.ACCENT : Ui.lerp(Theme.FAINT, Theme.MUTED, fh));
        }

        // text pass (one flush for all header quads above)
        Gfx.textureSmooth(AstralClient.LOGO, this.px + 9, this.py + 7, 16, 16);
        int bx = this.px + 30;
        int by = this.py + 11;
        int bw = Gfx.text(this.textRenderer, "\\u00a7lASTRAL", bx, by, Theme.TEXT, false) - bx;
        if (this.showBrandSub) {
            this.spaced(this.brandSub, bx + bw + 5, by, 1, Theme.FAINT, false);
        }

        for (int i = 0; i < tabs.length; i++) {
            boolean s = i == sel;
            float hv = this.tabHv[i];
            this.spaced(this.tabLabels[i], this.tabX[i] + 19, y + 4, 1, s ? Theme.TEXT : Ui.lerp(Theme.MUTED, Theme.TEXT, hv), false);
        }

        if (this.searchVisible) {
            this.search.x = this.searchX + 18;
            this.search.y = y + 4;
            if (this.search.getText().isEmpty() && !this.search.isFocused()) {
                Gfx.text(this.textRenderer, this.txtSearch, this.searchX + 18, y + 4, Theme.FAINT, false);
            }

            Gfx.flush();
            this.search.render();
        }
    }

''')
open(P+f,'w').write(s)
print('p1 ok')
