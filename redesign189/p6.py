from rep import *
f='HudEditorScreen.java'; s=load(f)
s=sub(s,'import com.astralclient.util.Gfx;\n','import com.astralclient.util.Gfx;\nimport com.astralclient.util.Theme;\n')
s=sub(s,'''    private final boolean hub;
''','''    private final boolean hub;
    // cached actions and strings: the editor draws every frame over the game, so nothing is allocated per frame
    private final Runnable openModsAction = new Runnable() {
        @Override
        public void run() {
            HudEditorScreen.this.openMods();
        }
    };
    private final Runnable bugAction = new Runnable() {
        @Override
        public void run() {
            HudRenderer.editing = false;
            AstralConfig.save();
            if (HudEditorScreen.this.client != null) {
                HudEditorScreen.this.client.setScreen(new BugReportScreen(HudEditorScreen.this));
            }
        }
    };
    private final Runnable resetAction = new Runnable() {
        @Override
        public void run() {
            HudEditorScreen.this.resetAll();
        }
    };
    private final Runnable modulesAction = new Runnable() {
        @Override
        public void run() {
            if (HudEditorScreen.this.hub) HudEditorScreen.this.openMods();
            else HudEditorScreen.this.close();
        }
    };
    private final Runnable doneAction = new Runnable() {
        @Override
        public void run() {
            HudEditorScreen.this.done();
        }
    };
    private String txtReset = "";
    private String txtModules = "";
    private String txtDone = "";
    private String txtHint = "";
    private String txtHubMods = "";
    private String txtHubBug = "";
    private HudModule infoFor;
    private int infoScale = -1;
    private String infoText = "";
''')
s=method(s,'    private void drawHub(int mouseX, int mouseY) {','    @Override\n    public void init() {','''    private void drawHub(int mouseX, int mouseY) {
        int pw = 160, ph = 84;
        int px = (this.width - pw) / 2, py = (this.height - ph) / 2 - 10;
        Theme.shadow(px - 8, py - 8, px + pw + 8, py + ph, Theme.R_PANEL);
        Theme.box(px - 8, py - 8, px + pw + 8, py + ph, Theme.R_PANEL, Theme.PANEL, Theme.BORDER_STRONG);
        int lw = 0;
        String t = "ASTRAL CLIENT";
        for (int i = 0; i < t.length(); i++) {
            lw += this.textRenderer.getStringWidth(Gfx.ch(t.charAt(i))) + 1;
        }
        Theme.microLabel(this.textRenderer, t, this.width / 2 - (lw - 1) / 2, py + 2, Theme.MUTED);
        Gfx.fill(px, py + 14, px + pw, py + 15, Theme.DIVIDER);
        this.button(px, py + 22, pw, 24, this.txtHubMods, true, mouseX, mouseY, this.openModsAction);
        this.button(px, py + 52, pw, 18, this.txtHubBug, false, mouseX, mouseY, this.bugAction);
    }

''')
s=sub(s,'''        super.init();
        HudRenderer.editing = true;
''','''        super.init();
        HudRenderer.editing = true;
        this.txtReset = I18n.translate("astralclient.editor.reset");
        this.txtModules = I18n.translate("astralclient.editor.modules");
        this.txtDone = I18n.translate("astralclient.done");
        this.txtHint = I18n.translate("astralclient.editor.hint");
        this.txtHubMods = I18n.translate("astralclient.hub.mods");
        this.txtHubBug = I18n.translate("astralclient.bug.title");
        this.infoFor = null;
''')
s=method(s,'    @Override\n    public void render(int mouseX, int mouseY, float tickDelta) {','    private HudModule at(int mx, int my) {','''    @Override
    public void render(int mouseX, int mouseY, float tickDelta) {
        this.beginFrame();
        Gfx.fill(0, 0, this.width, this.height, 0x400B0C10);
        Gfx.fill(this.width / 2, 0, this.width / 2 + 1, this.height, 0x147C8CFF);
        Gfx.fill(0, this.height / 2, this.width, this.height / 2 + 1, 0x147C8CFF);
        if (this.client != null) {
            HudRenderer.renderAll(this.client, true);
            HudModule hover = this.dragging != null ? this.dragging : this.at(mouseX, mouseY);

            for (HudModule m : Modules.HUD) {
                if (m.isEnabled()) {
                    int x = m.screenX(this.width);
                    int y = m.screenY(this.height);
                    int w = Math.round(m.getWidth() * m.getScale());
                    int h = Math.round(m.getHeight() * m.getScale());
                    if (m == hover) {
                        Gfx.fill(x - 1, y - 1, x + w + 1, y + h + 1, Theme.ACCENT_SOFT);
                    }
                    Theme.stroke(x - 2, y - 2, x + w + 2, y + h + 2, 2, m == hover ? Theme.ACCENT : 0x40FFFFFF);
                }
            }

            if (hover != null && hover.isEnabled()) {
                // name + scale chip next to the hovered element (string rebuilt only when it changes)
                int sc = Math.round(hover.getScale() * 100.0F);
                if (hover != this.infoFor || sc != this.infoScale) {
                    this.infoFor = hover;
                    this.infoScale = sc;
                    this.infoText = hover.name() + "  " + sc + "%";
                }
                int x = hover.screenX(this.width);
                int y = hover.screenY(this.height);
                int h = Math.round(hover.getHeight() * hover.getScale());
                int tw = this.textRenderer.getStringWidth(this.infoText);
                int ty = y - 15 < 0 ? y + h + 4 : y - 15;
                int tx = Math.max(2, Math.min(this.width - tw - 10, x - 2));
                Theme.box(tx, ty, tx + tw + 8, ty + 12, 3, 0xF0181A21, Theme.ACCENT_LINE);
                Gfx.text(this.textRenderer, this.infoText, tx + 4, ty + 2, Theme.TEXT, false);
            }

            if (this.dragging != null) {
                if (this.guideX >= 0) {
                    Gfx.fill(this.guideX, 0, this.guideX + 1, this.height, Theme.ACCENT);
                }

                if (this.guideY >= 0) {
                    Gfx.fill(0, this.guideY, this.width, this.guideY + 1, Theme.ACCENT);
                }
            }

            if (this.hub && this.dragging == null) {
                this.drawHub(mouseX, mouseY);
            }

            // floating toolbar: one soft shadow, panel surface, hairline border
            int bw = 90;
            int total = bw * 3 + 12;
            int bx = (this.width - total) / 2;
            int by = this.height - 28;
            Theme.shadow(bx - 6, by - 6, bx + total + 6, by + 22, Theme.R_PANEL);
            Theme.box(bx - 6, by - 6, bx + total + 6, by + 22, Theme.R_PANEL, Theme.PANEL, Theme.BORDER_STRONG);
            this.button(bx, by, bw, 16, this.txtReset, false, mouseX, mouseY, this.resetAction);
            this.button(bx + bw + 6, by, bw, 16, this.txtModules, false, mouseX, mouseY, this.modulesAction);
            this.button(bx + (bw + 6) * 2, by, bw, 16, this.txtDone, true, mouseX, mouseY, this.doneAction);
            int hw = this.textRenderer.getStringWidth(this.txtHint);
            float hs = Math.min(1.0F, (float)(this.width - 28) / Math.max(1, hw));
            int pw = Math.round(hw * hs) + 12;
            int ph = Math.round(8 * hs) + 6;
            int hx = (this.width - pw) / 2;
            int hy = by - 12 - ph;
            Theme.rect(hx, hy, hx + pw, hy + ph, 4, 0xC0121318);
            Gfx.push();
            Gfx.translate(this.width / 2.0F, hy + 3);
            Gfx.scale(hs);
            Gfx.text(this.textRenderer, this.txtHint, -hw / 2, 0, Theme.MUTED, false);
            Gfx.pop();
        }
    }

''')
save(f,s); print('p6 ok')
