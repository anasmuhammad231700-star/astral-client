from rep import *
f='AstralMenuScreen.java'; s=load(f)
s=sub(s,'''        float appear = this.animations() ? Anim.easeOut((float)(System.currentTimeMillis() - this.switchedAt) / 260.0F) : 1.0F;
        float base = Gfx.alpha;
        Gfx.alpha = base * appear;
        Gfx.scissor(this.cx - 2, top, this.cx + this.cw + 2, bottom);''','''        float appear = this.animations() ? Anim.easeOut((float)(System.currentTimeMillis() - this.switchedAt) / Theme.ENTER_MS) : 1.0F;
        float base = Gfx.alpha;
        Gfx.alpha = base * appear;
        Gfx.scissor(this.cx - 2, top, this.cx + this.cw + 2, bottom);''')
s=sub(s,'int y = top - Math.round(this.scroll) + Math.round((1.0F - appear) * 8.0F);\n        int y0 = y;','int y = top - Math.round(this.scroll) + Math.round((1.0F - appear) * 6.0F);\n        int y0 = y;')
s=sub(s,'''        this.button(this.cx + 4, var14, 120, 16, I18n.translate("astralclient.menu.editHud"), true, mx, my, new Runnable() {
            @Override
            public void run() {
                AstralMenuScreen.this.openEditor();
            }
        });
        this.button(this.cx + 130, var14, 120, 16, I18n.translate("astralclient.editor.reset"), false, mx, my, new Runnable() {
            @Override
            public void run() {
                for (HudModule m : Modules.HUD) {
                    m.resetPosition();
                    m.forceRefresh();
                }

                AstralConfig.save();
            }
        });''','''        this.button(this.cx + 4, var14, 120, 16, I18n.translate("astralclient.menu.editHud"), true, mx, my, this.editHudAction);
        this.button(this.cx + 130, var14, 120, 16, I18n.translate("astralclient.editor.reset"), false, mx, my, this.resetPositionsAction);''')
s=sub(s,'Gfx.text(this.textRenderer, this.txtLayoutHint, this.cx + 16 + lw * 2, var14 + 24, -7500644, false);','Gfx.text(this.textRenderer, this.txtLayoutHint, this.cx + 16 + lw * 2, var14 + 24, Theme.FAINT, false);')
s=sub(s,'''        Gfx.text(this.textRenderer, "Astral Client v" + AstralClient.VERSION + "  -  Minecraft 1.8.9  -  Legacy Fabric", this.cx + 6, var16, -855305, false);''','''        Gfx.text(this.textRenderer, this.txtAbout, this.cx + 6, var16, Theme.TEXT, false);''')
s=sub(s,'''this.trim(I18n.translate("astralclient.settings.aboutText"), this.cw - 12), this.cx + 6, var17, -7500644, false);''','''this.trim(I18n.translate("astralclient.settings.aboutText"), this.cw - 12), this.cx + 6, var17, Theme.MUTED, false);''')
s=sub(s,'''this.trim(I18n.translate("astralclient.settings.config"), this.cw - 12), this.cx + 6, var18, -9671812, false);''','''this.trim(I18n.translate("astralclient.settings.config"), this.cw - 12), this.cx + 6, var18, Theme.FAINT, false);''')
s=sub(s,'    private String txtStatus = "";','    private String txtStatus = "";\n    private final String txtAbout = "Astral Client v" + AstralClient.VERSION + "  -  Minecraft 1.8.9  -  Legacy Fabric";')
s=method(s,'    private int section(int y, String key) {','    private void updateScroll() {','''    private int section(int y, String key) {
        Theme.microLabel(this.textRenderer, this.upper(key), this.cx + 6, y + 5, Theme.FAINT);
        Gfx.fill(this.cx + 4, y + 15, this.cx + this.cw - 4, y + 16, DIVIDER);
        return y + 19;
    }

''')
s=method(s,'    private void scrollbar(int top, int bottom) {','    private static int nextColor(int c) {','''    private void scrollbar(int top, int bottom) {
        int vh = bottom - top;
        if (this.contentHeight > vh) {
            int barH = Math.max(16, vh * vh / this.contentHeight);
            int barY = top + (int)((vh - barH) * (this.scroll / (this.contentHeight - vh)));
            int x = this.px + this.pw - 6;
            Theme.rect(x, top, x + 3, bottom, 1, 0x08FFFFFF);
            Theme.rect(x, barY, x + 3, barY + barH, 1, 0x40FFFFFF);
        }
    }

''')
s=sub(s,'''        int dot = toastOk ? 0xFF34D399 : 0xFFFF5A6E;
        Ui.round2(x, y, x + w, y + 18, 0xF21A1D26);
        Ui.outline2(x, y, x + w, y + 18, toastOk ? 0x6634D399 : 0x66FF5A6E);
        Gfx.fill(x + 7, y + 7, x + 11, y + 11, dot);
        Gfx.text(this.textRenderer, msg, x + 16, y + 5, -855305, false);''','''        int dot = toastOk ? Theme.SUCCESS : Theme.DANGER;
        Theme.shadow(x, y, x + w, y + 18, Theme.R_SMALL);
        Theme.box(x, y, x + w, y + 18, Theme.R_SMALL, 0xFA181A21, Theme.BORDER_STRONG);
        Theme.dot(x + 7, y + 7, dot);
        Gfx.text(this.textRenderer, msg, x + 16, y + 5, Theme.TEXT, false);''')
# scroll step unchanged; remaining old 12/14/16 approach speeds in this file -> SPD
import re
save(f,s); print('p5 ok')
