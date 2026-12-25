package com.astralclient.screen;

import com.astralclient.module.Module;
import com.astralclient.module.Modules;
import com.astralclient.network.CosmeticsSync;
import com.astralclient.util.Gfx;
import com.astralclient.util.Ui;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.resource.language.I18n;

/** Segnala un bug: una riga di testo + invio al server Astral (con versione e mod attive). */
public class BugReportScreen extends AstralScreen {
    private final Screen parent;
    private TextFieldWidget field;
    private volatile int state; // 0 scrivi, 1 invio, 2 inviato, 3 errore
    private long sentAt;

    public BugReportScreen(Screen parent) {
        this.parent = parent;
    }

    @Override
    public void init() {
        super.init();
        String old = this.field != null ? this.field.getText() : "";
        int w = Math.min(320, this.width - 40);
        this.field = new TextFieldWidget(0, this.textRenderer, (this.width - w) / 2, this.height / 2 - 10, w, 20);
        this.field.setMaxLength(400);
        this.field.setText(old);
        this.field.setFocused(true);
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
        this.drawDim(-1610612736);
        int w = Math.min(320, this.width - 40);
        int px = (this.width - w) / 2, py = this.height / 2 - 52;
        Ui.round(px - 10, py - 8, px + w + 10, py + 118, -435747313);
        Gfx.centered(this.textRenderer, I18n.translate("astralclient.bug.title"), this.width / 2, py, -855305, true);
        Gfx.centered(this.textRenderer, I18n.translate("astralclient.bug.hint"), this.width / 2, py + 16, -7500644, false);
        this.field.render();
        String status = this.state == 1 ? I18n.translate("astralclient.bug.sending")
            : this.state == 2 ? I18n.translate("astralclient.bug.sent")
            : this.state == 3 ? I18n.translate("astralclient.bug.fail") : "";
        if (!status.isEmpty()) {
            Gfx.centered(this.textRenderer, status, this.width / 2, this.height / 2 + 16, this.state == 3 ? -43691 : -10558721, false);
        }
        int bw = (w - 6) / 2, by = this.height / 2 + 34;
        this.button(px, by, bw, 18, I18n.translate("gui.cancel"), false, mouseX, mouseY, new Runnable() {
            @Override
            public void run() {
                if (BugReportScreen.this.client != null) BugReportScreen.this.client.setScreen(BugReportScreen.this.parent);
            }
        });
        this.button(px + bw + 6, by, bw, 18, I18n.translate("astralclient.bug.send"), true, mouseX, mouseY, new Runnable() {
            @Override
            public void run() {
                BugReportScreen.this.send();
            }
        });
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
