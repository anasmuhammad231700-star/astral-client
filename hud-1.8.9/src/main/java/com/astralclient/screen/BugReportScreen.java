package com.astralclient.screen;

import com.astralclient.module.Module;
import com.astralclient.module.Modules;
import com.astralclient.network.CosmeticsSync;
import com.astralclient.util.Gfx;
import com.astralclient.util.Theme;
import com.astralclient.util.Ui;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.resource.language.I18n;

/** Segnala un bug: una riga di testo + invio al server Astral (con versione e mod attive). */
public class BugReportScreen extends AstralScreen {
    @Override
    protected boolean smoothFont() {
        return true;
    }

    private final Screen parent;
    private TextFieldWidget field;
    private volatile int state; // 0 scrivi, 1 invio, 2 inviato, 3 errore
    private long sentAt;
    private final long openedAt = System.currentTimeMillis();
    private String txtTitle = "";
    private String txtHint = "";
    private String txtHint2 = "";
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

    public BugReportScreen(Screen parent) {
        this.parent = parent;
    }

    @Override
    public void init() {
        super.init();
        String old = this.field != null ? this.field.getText() : "";
        int w = Math.min(320, this.width - 40);
        // borderless vanilla field inside an Obsidian input box (box drawn in render, 20px tall like before)
        this.field = new TextFieldWidget(0, this.textRenderer, (this.width - w) / 2 + 6, this.height / 2 - 4, w - 12, 12);
        this.field.setHasBorder(false);
        this.field.setEditableColor(0xECEDF1);
        this.field.setMaxLength(400);
        this.field.setText(old);
        this.field.setFocused(true);
        this.txtTitle = I18n.translate("astralclient.bug.title");
        java.util.List<String> hl = this.textRenderer.wrapLines(I18n.translate("astralclient.bug.hint"), w);
        this.txtHint = hl.isEmpty() ? "" : hl.get(0);
        this.txtHint2 = hl.size() < 2 ? "" : (hl.size() == 2 ? hl.get(1) : this.textRenderer.trimToWidth(hl.get(1) + " " + hl.get(2), w - 8) + "...");
        this.txtCancel = I18n.translate("gui.cancel");
        this.txtSend = I18n.translate("astralclient.bug.send");
        this.txtSending = I18n.translate("astralclient.bug.sending");
        this.txtSent = I18n.translate("astralclient.bug.sent");
        this.txtFail = I18n.translate("astralclient.bug.fail");
    }

    @Override
    public void tick() {
        if (this.field != null) this.field.tick();
        if (this.state == 2 && System.currentTimeMillis() - this.sentAt > 1800 && this.client != null) {
            this.client.setScreen(this.parent);
        }
    }

    @Override
    public void render(int mouseX, int mouseY, float tickDelta) {
        this.beginFrame();
        com.astralclient.util.AstralFont.setPixelScale(com.astralclient.util.Res.scale);
        this.drawDim(Theme.SCRIM);
        float e = com.astralclient.util.Anim.easeOut((System.currentTimeMillis() - this.openedAt) / Theme.ENTER_MS);
        Gfx.alpha = e;
        int w = Math.min(320, this.width - 40);
        int px = (this.width - w) / 2, py = this.height / 2 - 52 + Math.round((1.0F - e) * 4.0F);
        int fy = this.height / 2 - 10;
        Theme.shadow(px - 12, py - 10, px + w + 12, py + 118, Theme.R_PANEL);
        Theme.box(px - 12, py - 10, px + w + 12, py + 118, Theme.R_PANEL, Theme.PANEL, Theme.BORDER_STRONG);
        Gfx.text(this.textRenderer, this.txtTitle, px, py, Theme.TEXT, false);
        Gfx.text(this.textRenderer, this.txtHint, px, py + 15, Theme.MUTED, false);
        if (!this.txtHint2.isEmpty()) {
            Gfx.text(this.textRenderer, this.txtHint2, px, py + 25, Theme.MUTED, false);
        }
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

    private void send() {
        final String text = this.field.getText().trim();
        if (text.length() < 3 || this.state == 1 || this.state == 2) return;
        this.state = 1;
        StringBuilder mods = new StringBuilder();
        for (Module m : Modules.ALL) {
            if (m.isEnabled()) {
                if (mods.length() > 0) mods.append(',');
                mods.append(m.id);
            }
        }
        String name = this.client != null && this.client.getSession() != null ? this.client.getSession().getUsername() : "?";
        final String json = "{\"text\":\"" + esc(text) + "\",\"mc\":\"1.8.9\",\"name\":\"" + esc(name)
            + "\",\"mods\":\"" + esc(mods.toString()) + "\"}";
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                int code = CosmeticsSync.sendBug(json);
                BugReportScreen.this.sentAt = System.currentTimeMillis();
                BugReportScreen.this.state = code >= 200 && code < 300 ? 2 : 3;
            }
        }, "Astral-BugReport");
        t.setDaemon(true);
        t.start();
    }

    private static String esc(String s) {
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c == '"' || c == '\\') b.append('\\').append(c);
            else if (c < 0x20) b.append(' ');
            else b.append(c);
        }
        return b.toString();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (!this.clickHits(mouseX, mouseY, button)) this.field.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void keyPressed(char id, int code) {
        if (code == 1) {
            if (this.client != null) this.client.setScreen(this.parent);
            return;
        }
        if (code == 28 || code == 156) {
            this.send();
            return;
        }
        if (this.state != 1 && this.state != 2) {
            this.field.keyPressed(id, code);
            if (this.state == 3) this.state = 0;
        }
    }
}
