from rep import *
f='BugReportScreen.java'; s=load(f)
s=sub(s,'import com.astralclient.util.Gfx;\n','import com.astralclient.util.Gfx;\nimport com.astralclient.util.Theme;\n')
s=sub(s,'''    private long sentAt;
''','''    private long sentAt;
    private final long openedAt = System.currentTimeMillis();
    private String txtTitle = "";
    private String txtHint = "";
    private String txtCancel = "";
    private String txtSend = "";
    private String txtSending = "";
    private String txtSent = "";
    private String txtFail = "";
    private final Runnable cancelAction = new Runnable() {
        @Override
        public void run() {
            if (BugReportScreen.this.client != null) BugReportScreen.this.client.setScreen(BugReportScreen.this.parent);
        }
    };
    private final Runnable sendAction = new Runnable() {
        @Override
        public void run() {
            BugReportScreen.this.send();
        }
    };
''')
s=sub(s,'''        int w = Math.min(320, this.width - 40);
        this.field = new TextFieldWidget(0, this.textRenderer, (this.width - w) / 2, this.height / 2 - 10, w, 20);
        this.field.setMaxLength(400);''','''        int w = Math.min(320, this.width - 40);
        // borderless vanilla field inside an Obsidian input box (box drawn in render, 20px tall like before)
        this.field = new TextFieldWidget(0, this.textRenderer, (this.width - w) / 2 + 6, this.height / 2 - 4, w - 12, 12);
        this.field.setHasBorder(false);
        this.field.setEditableColor(0xECEDF1);
        this.field.setMaxLength(400);''')
s=sub(s,'''        this.field.setFocused(true);
    }''','''        this.field.setFocused(true);
        this.txtTitle = I18n.translate("astralclient.bug.title");
        this.txtHint = I18n.translate("astralclient.bug.hint");
        this.txtCancel = I18n.translate("gui.cancel");
        this.txtSend = I18n.translate("astralclient.bug.send");
        this.txtSending = I18n.translate("astralclient.bug.sending");
        this.txtSent = I18n.translate("astralclient.bug.sent");
        this.txtFail = I18n.translate("astralclient.bug.fail");
    }''')
s=method(s,'    @Override\n    public void render(int mouseX, int mouseY, float tickDelta) {','    private void send() {','''    @Override
    public void render(int mouseX, int mouseY, float tickDelta) {
        this.beginFrame();
        this.drawDim(Theme.SCRIM);
        float e = com.astralclient.util.Anim.easeOut((System.currentTimeMillis() - this.openedAt) / Theme.ENTER_MS);
        Gfx.alpha = e;
        int w = Math.min(320, this.width - 40);
        int px = (this.width - w) / 2, py = this.height / 2 - 52 + Math.round((1.0F - e) * 4.0F);
        int fy = this.height / 2 - 10;
        Theme.shadow(px - 12, py - 10, px + w + 12, py + 118, Theme.R_PANEL);
        Theme.box(px - 12, py - 10, px + w + 12, py + 118, Theme.R_PANEL, Theme.PANEL, Theme.BORDER_STRONG);
        Gfx.text(this.textRenderer, this.txtTitle, px, py, Theme.TEXT, false);
        Gfx.text(this.textRenderer, this.textRenderer.trimToWidth(this.txtHint, w), px, py + 14, Theme.MUTED, false);
        boolean focus = this.field.isFocused();
        Theme.box(px, fy, px + w, fy + 20, Theme.R_SMALL, Theme.INPUT, focus ? Theme.ACCENT_LINE : Theme.BORDER);
        Gfx.flush();
        this.field.render();
        String status = this.state == 1 ? this.txtSending : this.state == 2 ? this.txtSent : this.state == 3 ? this.txtFail : "";
        if (!status.isEmpty()) {
            int sw = this.textRenderer.getStringWidth(status);
            int sx = this.width / 2 - (sw + 8) / 2;
            Theme.dot(sx, this.height / 2 + 18, this.state == 3 ? Theme.DANGER : this.state == 2 ? Theme.SUCCESS : Theme.ACCENT);
            Gfx.text(this.textRenderer, status, sx + 8, this.height / 2 + 16, this.state == 3 ? Theme.DANGER : Theme.MUTED, false);
        }
        int bw = (w - 6) / 2, by = this.height / 2 + 34;
        this.button(px, by, bw, 18, this.txtCancel, false, mouseX, mouseY, this.cancelAction);
        this.button(px + bw + 6, by, bw, 18, this.txtSend, true, mouseX, mouseY, this.sendAction);
        Gfx.alpha = 1.0F;
    }

''')
save(f,s); print('p7 ok')
