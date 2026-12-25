package com.astralclient.screen;

import com.astralclient.AstralClient;
import com.astralclient.cosmetics.Emotes;
import com.astralclient.util.Anim;
import com.astralclient.util.Gfx;
import com.astralclient.util.Icons;
import com.astralclient.util.Theme;
import com.astralclient.util.Ui;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.resource.language.I18n;
import org.lwjgl.input.Keyboard;

public class EmoteWheelScreen extends AstralScreen {
    private static final Emotes.Emote[] EMOTES = Emotes.Emote.values();
    private final Anim anim = new Anim();
    private final long opened = System.currentTimeMillis();
    private final boolean holdMode;
    private int hovered = -1;
    private boolean released;
    /** Labels translated and trimmed once per open (no per-frame string work); sized for the slice width. */
    private String[] labels;
    private String[] titles;
    private float labelFor = -1.0F;
    private String hintText;
    private final Runnable[] picks = new Runnable[EMOTES.length];

    public EmoteWheelScreen(boolean holdMode) {
        this.holdMode = holdMode;
    }

    @Override
    public void render(int mouseX, int mouseY, float tickDelta) {
        this.beginFrame();
        this.anim.frame();
        float open = Anim.easeOut((float)(System.currentTimeMillis() - this.opened) / Theme.ENTER_MS);
        Gfx.alpha = open;
        Gfx.vGradient(0, 0, this.width, this.height, 0x800B0C10, 0xA6050608);
        float cx = this.width / 2.0F;
        float cy = this.height / 2.0F;
        // 11+ emotes: a larger ring so every slice keeps room for its icon + a short label
        float r2 = Math.max(60.0F, Math.min(112.0F, this.height / 2.0F - 22.0F));
        float r1 = r2 * 0.34F;
        double dx = mouseX - cx;
        double dy = mouseY - cy;
        double dist = Math.sqrt(dx * dx + dy * dy);
        int n = EMOTES.length;
        double seg = (Math.PI * 2) / n;
        float lrMid = (r1 + r2) / 2.0F;
        // chord at the label radius, in label units (labels are drawn at 0.75 scale)
        float slotW = (2.0F * lrMid * (float) Math.sin(seg / 2.0) - 6.0F) / 0.75F;
        if (this.labels == null || this.labelFor != slotW) {
            this.buildLabels((int) slotW);
            this.labelFor = slotW;
        }
        this.hovered = -1;
        if (dist > r1 * 0.8) {
            double ang = Math.atan2(dy, dx) + (Math.PI / 2) + seg / 2.0;
            ang = (ang % (Math.PI * 2) + (Math.PI * 2)) % (Math.PI * 2);
            this.hovered = (int)(ang / seg) % n;
        }

        GlStateManager.pushMatrix();
        GlStateManager.translate(cx, cy, 0.0F);
        float sc = 0.94F + 0.06F * open;
        GlStateManager.scale(sc, sc, 1.0F);
        GlStateManager.translate(-cx, -cy, 0.0F);

        for (int i = 0; i < n; i++) { final int fi = i;
            double a0 = (-Math.PI / 2) - seg / 2.0 + i * seg + 0.03;
            double a1 = a0 + seg - 0.06;
            float h = this.anim.approach(EMOTES[i], i == this.hovered ? 1.0F : 0.0F, Theme.MOTION);
            float ro = r2 + h * 3.0F;
            // slice: surface-2 -> accent-tinted surface, radial light toward the rim; accent rim + inner notch on hover
            int fillIn = Ui.lerp(0xE6161820, 0xF21F2440, h);
            int fillOut = Ui.lerp(0xE61B1D25, 0xF2283058, h);
            Gfx.ringSegment(cx, cy, r1, ro, a0, a1, fillIn, fillOut);
            int rim = Ui.lerp(0x1AFFFFFF, Theme.ACCENT, h);
            Gfx.ringSegment(cx, cy, ro - 1.0F, ro, a0, a1, rim, rim);
            if (h > 0.01F) {
                int notch = Ui.alpha(0x93A0FF, h);
                Gfx.ringSegment(cx, cy, r1, r1 + 2.0F, a0 + 0.12, a1 - 0.12, notch, notch);
            }
            double mid = (a0 + a1) / 2.0;
            float lr = (r1 + ro) / 2.0F;
            int ix = Math.round(cx + (float)Math.cos(mid) * lr);
            int iy = Math.round(cy + (float)Math.sin(mid) * lr);
            Icons.draw(EMOTES[i].icon, ix - 8, iy - 11, 2, Ui.lerp(Theme.MUTED, Theme.ACCENT_HOVER, h));
            Gfx.push();
            Gfx.translate(ix, iy + 7);
            Gfx.scale(0.75F);
            Gfx.centered(this.textRenderer, this.labels[i], 0, 0, Ui.lerp(Theme.MUTED, Theme.TEXT, h), false);
            Gfx.pop();
            if (this.picks[i] == null) {
                this.picks[i] = new Runnable() {
                    @Override
                    public void run() {
                        EmoteWheelScreen.this.pick(fi);
                    }
                };
            }
            this.hit(ix - 14, iy - 12, 28, 26, this.picks[i]);
        }

        Gfx.ringSegment(cx, cy, 0.0F, r1 - 3.0F, 0.0, Math.PI * 2, 0xF2121318, 0xF20E0F13);
        Gfx.ringSegment(cx, cy, r1 - 4.0F, r1 - 3.0F, 0.0, Math.PI * 2, 0x24FFFFFF, 0x24FFFFFF);
        Gfx.star(cx, cy - 6.0F, 5.0F, Theme.ACCENT, Theme.ACCENT_HOVER);
        String title = this.hovered >= 0 ? this.titles[this.hovered] : this.titles[n];
        Gfx.centered(this.textRenderer, title, (int)cx, (int)cy + 4, Theme.TEXT, false);
        GlStateManager.popMatrix();
        if (this.hintText == null) {
            this.hintText = I18n.translate(this.holdMode ? "astralclient.emote.hintHold" : "astralclient.emote.hintClick");
        }
        int hw = this.textRenderer.getStringWidth(this.hintText);
        Theme.box(this.width / 2 - hw / 2 - 8, this.height - 19, this.width / 2 + hw / 2 + 8, this.height - 4, 4, 0xD9121318, Theme.BORDER);
        Gfx.centered(this.textRenderer, this.hintText, this.width / 2, this.height - 15, Theme.MUTED, false);
        Gfx.alpha = 1.0F;
        if (this.holdMode && !this.released && System.currentTimeMillis() - this.opened > 120L) {
            int code = AstralClient.EMOTE_KEY.getCode();
            boolean down = code > 0 && code < 256 && Keyboard.isKeyDown(code);
            if (!down) {
                this.released = true;
                if (this.hovered >= 0) {
                    this.pick(this.hovered);
                } else if (System.currentTimeMillis() - this.opened > 400L) {
                    this.closeWheel();
                }
            }
        }
    }

    private void buildLabels(int maxW) {
        int n = EMOTES.length;
        this.labels = new String[n];
        this.titles = new String[n + 1];
        float r1 = Math.max(60.0F, Math.min(112.0F, this.height / 2.0F - 22.0F)) * 0.34F;
        int titleW = (int) (2.0F * (r1 - 4.0F));
        for (int i = 0; i < n; i++) {
            String name = I18n.translate(EMOTES[i].nameKey());
            this.labels[i] = this.fit(name, Math.max(16, maxW));
            this.titles[i] = this.fit(name, Math.max(30, titleW));
        }
        this.titles[n] = this.fit(I18n.translate("astralclient.emote.title"), Math.max(30, titleW));
    }

    private String fit(String s, int w) {
        if (this.textRenderer == null || this.textRenderer.getStringWidth(s) <= w) {
            return s;
        }
        String e = "..";
        int ew = this.textRenderer.getStringWidth(e);
        int k = s.length();
        while (k > 1 && this.textRenderer.getStringWidth(s.substring(0, k)) + ew > w) {
            k--;
        }
        return s.substring(0, k) + e;
    }

    private void pick(int i) {
        if (this.client != null) {
            this.client.setScreen(null);
        }

        Emotes.play(EMOTES[i]);
    }

    private void closeWheel() {
        if (this.client != null) {
            this.client.setScreen(null);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (button == 0 && this.hovered >= 0) {
            this.pick(this.hovered);
        } else {
            if (!this.clickHits(mouseX, mouseY, button) && button == 1) {
                this.closeWheel();
            }
        }
    }

    @Override
    protected void keyPressed(char id, int code) {
        if (code == 1 || !this.holdMode && code == AstralClient.EMOTE_KEY.getCode()) {
            this.closeWheel();
        }
    }
}
