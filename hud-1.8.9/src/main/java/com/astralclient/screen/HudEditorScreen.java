package com.astralclient.screen;

import com.astralclient.config.AstralConfig;
import com.astralclient.module.HudModule;
import com.astralclient.module.Modules;
import com.astralclient.render.HudRenderer;
import com.astralclient.util.Anim;
import com.astralclient.util.Gfx;
import com.astralclient.util.Theme;
import com.astralclient.util.Ui;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.resource.language.I18n;

public class HudEditorScreen extends AstralScreen {
    private static final int SNAP = 4;
    private final Screen parent;
    private HudModule dragging;
    private int offX;
    private int offY;
    private int guideX = -1;
    private int guideY = -1;
    private final float[] snapOut = new float[2];

    private final boolean hub;
    private final long openedAt = System.currentTimeMillis();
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
    private int wReset;
    private int wModules;
    private int wDone;
    private int hintW;
    private final Anim anim = new Anim();
    private HudModule infoFor;
    private int infoScale = -1;
    private String infoText = "";

    public HudEditorScreen(Screen parent) {
        this(parent, false);
    }

    public HudEditorScreen(Screen parent, boolean hub) {
        this.parent = parent;
        this.hub = hub;
    }

    private void openMods() {
        HudRenderer.editing = false;
        AstralConfig.save();
        if (this.client != null) {
            this.client.setScreen(new AstralMenuScreen(null));
        }
    }

    private void drawHub(int mouseX, int mouseY) {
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

    @Override
    public void init() {
        super.init();
        HudRenderer.editing = true;
        this.txtReset = I18n.translate("astralclient.editor.reset");
        this.txtModules = I18n.translate("astralclient.editor.modules");
        this.txtDone = I18n.translate("astralclient.done");
        this.txtHint = I18n.translate("astralclient.editor.hint");
        this.txtHubMods = I18n.translate("astralclient.hub.mods");
        this.txtHubBug = I18n.translate("astralclient.bug.title");
        this.infoFor = null;
        // toolbar buttons sized to their labels (Italian strings included), measured once
        this.wReset = Math.max(64, this.textRenderer.getStringWidth(this.txtReset) + 24);
        this.wModules = Math.max(64, this.textRenderer.getStringWidth(this.txtModules) + 24);
        this.wDone = Math.max(64, this.textRenderer.getStringWidth(this.txtDone) + 28);
        this.hintW = this.textRenderer.getStringWidth(this.txtHint);

        for (HudModule m : Modules.HUD) {
            m.forceRefresh();
        }
    }

    @Override
    public void render(int mouseX, int mouseY, float tickDelta) {
        this.beginFrame();
        this.anim.frame();
        Gfx.fill(0, 0, this.width, this.height, 0x400B0C10);
        Gfx.fill(this.width / 2, 0, this.width / 2 + 1, this.height, 0x147C8CFF);
        Gfx.fill(0, this.height / 2, this.width, this.height / 2 + 1, 0x147C8CFF);
        if (this.client != null) {
            HudRenderer.renderAll(this.client, true);
            HudModule hover = this.dragging != null ? this.dragging : this.at(mouseX, mouseY);

            for (int i = 0; i < Modules.HUD.size(); i++) {
                HudModule m = Modules.HUD.get(i);
                if (m.isEnabled()) {
                    int x = m.screenX(this.width);
                    int y = m.screenY(this.height);
                    int w = Math.round(m.getWidth() * m.getScale());
                    int h = Math.round(m.getHeight() * m.getScale());
                    // eased hover: soft accent wash + accent outline; idle elements keep a quiet dashed-feel hairline
                    float hv = this.anim.approach(m, m == hover ? 1.0F : 0.0F, Theme.MOTION);
                    if (hv > 0.01F) {
                        Gfx.fill(x - 1, y - 1, x + w + 1, y + h + 1, Ui.alpha(0x7C8CFF, 0.14F * hv));
                    }
                    Theme.stroke(x - 2, y - 2, x + w + 2, y + h + 2, 2, Ui.lerp(0x33FFFFFF, Theme.ACCENT, hv));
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

            // floating toolbar: hint on the left, actions on the right (ghost | secondary | primary), one soft shadow
            float in = Anim.easeOut((System.currentTimeMillis() - this.openedAt) / Theme.ENTER_MS);
            int gap = 6;
            int btns = this.wReset + this.wModules + this.wDone + gap * 2;
            int pad = 6;
            int maxHint = Math.max(0, this.width - 24 - btns - pad * 2 - 14);
            boolean inline = maxHint >= this.hintW * 0.8F;
            int hintShown = inline ? Math.min(this.hintW, maxHint) : 0;
            int total = btns + (inline ? hintShown + 14 : 0);
            int bx = (this.width - total) / 2;
            int by = this.height - 28 + Math.round((1.0F - in) * 8.0F);
            Theme.shadow(bx - pad, by - pad, bx + total + pad, by + 16 + pad, Theme.R_PANEL);
            Theme.box(bx - pad, by - pad, bx + total + pad, by + 16 + pad, Theme.R_PANEL, Theme.PANEL, Theme.BORDER_STRONG);
            Gfx.fill(bx - pad + Theme.R_PANEL, by - pad + 1, bx + total + pad - Theme.R_PANEL, by - pad + 2, 0x0DFFFFFF);
            int x = bx;
            if (inline) {
                float hs = Math.min(1.0F, (float)hintShown / Math.max(1, this.hintW));
                Gfx.push();
                Gfx.translate(x + 2, by + 4 + (1.0F - hs) * 4.0F);
                Gfx.scale(hs);
                Gfx.text(this.textRenderer, this.txtHint, 0, 0, Theme.MUTED, false);
                Gfx.pop();
                x += hintShown + 6;
                Gfx.fill(x, by + 2, x + 1, by + 14, Theme.DIVIDER);
                x += 8;
            }

            this.button(x, by, this.wReset, 16, this.txtReset, false, mouseX, mouseY, this.resetAction);
            x += this.wReset + gap;
            this.button(x, by, this.wModules, 16, this.txtModules, false, mouseX, mouseY, this.modulesAction);
            x += this.wModules + gap;
            this.button(x, by, this.wDone, 16, this.txtDone, true, mouseX, mouseY, this.doneAction);
            if (!inline) {
                // narrow window: hint as a quiet pill above the toolbar, scaled to fit
                int hw = this.hintW;
                float hs = Math.min(1.0F, (float)(this.width - 28) / Math.max(1, hw));
                int pw = Math.round(hw * hs) + 12;
                int ph = Math.round(8 * hs) + 6;
                int hx = (this.width - pw) / 2;
                int hy = by - pad - 6 - ph;
                Theme.box(hx, hy, hx + pw, hy + ph, 4, 0xC0121318, Theme.BORDER);
                Gfx.push();
                Gfx.translate(this.width / 2.0F, hy + 3);
                Gfx.scale(hs);
                Gfx.text(this.textRenderer, this.txtHint, -hw / 2, 0, Theme.MUTED, false);
                Gfx.pop();
            }
        }
    }

    private HudModule at(int mx, int my) {
        for (int i = Modules.HUD.size() - 1; i >= 0; i--) {
            HudModule m = Modules.HUD.get(i);
            if (m.isEnabled()) {
                int x = m.screenX(this.width);
                int y = m.screenY(this.height);
                int w = Math.round(m.getWidth() * m.getScale());
                int h = Math.round(m.getHeight() * m.getScale());
                if (Ui.inside(mx, my, x, y, Math.max(w, 4), Math.max(h, 4))) {
                    return m;
                }
            }
        }

        return null;
    }

    private void resetAll() {
        for (HudModule m : Modules.HUD) {
            m.resetPosition();
            m.forceRefresh();
        }
    }

    private void done() {
        AstralConfig.save();
        HudRenderer.editing = false;
        if (this.client != null) {
            this.client.setScreen(null);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (!this.clickHits(mouseX, mouseY, button)) {
            HudModule m = this.at(mouseX, mouseY);
            if (m != null) {
                if (button == 1) {
                    HudRenderer.editing = false;
                    AstralConfig.save();
                    if (this.client != null) {
                        this.client.setScreen(new AstralMenuScreen(null, m));
                    }
                } else {
                    if (button == 0) {
                        this.dragging = m;
                        this.offX = mouseX - m.screenX(this.width);
                        this.offY = mouseY - m.screenY(this.height);
                    }
                }
            }
        }
    }

    @Override
    protected void mouseDragged(int mouseX, int mouseY, int button, long mouseLastClicked) {
        if (this.dragging != null) {
            HudModule m = this.dragging;
            float w = m.getWidth() * m.getScale();
            float h = m.getHeight() * m.getScale();
            float nx = mouseX - this.offX;
            float ny = mouseY - this.offY;
            this.guideX = -1;
            this.guideY = -1;
            this.snap(nx, w, 2.0F, this.width - 2, this.width / 2.0F);
            nx = this.snapOut[0];
            this.guideX = (int)this.snapOut[1];
            this.snap(ny, h, 2.0F, this.height - 2, this.height / 2.0F);
            ny = this.snapOut[0];
            this.guideY = (int)this.snapOut[1];

            for (HudModule o : Modules.HUD) {
                if (o != m && o.isEnabled()) {
                    int ox = o.screenX(this.width);
                    int oy = o.screenY(this.height);
                    int ow = Math.round(o.getWidth() * o.getScale());
                    int oh = Math.round(o.getHeight() * o.getScale());
                    if (this.guideX < 0) {
                        if (Math.abs(nx - ox) < 4.0F) {
                            nx = ox;
                            this.guideX = ox;
                        } else if (Math.abs(nx + w - (ox + ow)) < 4.0F) {
                            nx = ox + ow - w;
                            this.guideX = ox + ow;
                        } else if (Math.abs(nx - (ox + ow)) < 4.0F) {
                            nx = ox + ow;
                            this.guideX = ox + ow;
                        }
                    }

                    if (this.guideY < 0) {
                        if (Math.abs(ny - (oy + oh)) < 4.0F) {
                            ny = oy + oh;
                            this.guideY = oy + oh;
                        } else if (Math.abs(ny + h - oy) < 4.0F) {
                            ny = oy - h;
                            this.guideY = oy;
                        } else if (Math.abs(ny - oy) < 4.0F) {
                            ny = oy;
                            this.guideY = oy;
                        }
                    }
                }
            }

            nx = Math.max(2.0F, Math.min(this.width - 2 - w, nx));
            ny = Math.max(2.0F, Math.min(this.height - 2 - h, ny));
            m.setScreenPos(nx, ny, this.width, this.height);
        }
    }

    private void snap(float p, float size, float min, float max, float center) {
        if (Math.abs(p - min) < 4.0F) {
            this.snapOut[0] = min;
            this.snapOut[1] = min;
        } else if (Math.abs(p + size - max) < 4.0F) {
            this.snapOut[0] = max - size;
            this.snapOut[1] = max;
        } else if (Math.abs(p + size / 2.0F - center) < 4.0F) {
            this.snapOut[0] = center - size / 2.0F;
            this.snapOut[1] = center;
        } else {
            this.snapOut[0] = p;
            this.snapOut[1] = -1.0F;
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int button) {
        this.dragging = null;
        this.guideX = this.guideY = -1;
    }

    @Override
    protected void onScroll(int mx, int my, int dir) {
        HudModule m = this.at(mx, my);
        if (m != null) {
            int x = m.screenX(this.width);
            int y = m.screenY(this.height);
            m.scale.set(m.scale.get() + (dir > 0 ? 0.1 : -0.1));
            m.setScreenPos(x, y, this.width, this.height);
        }
    }

    @Override
    protected void keyPressed(char id, int code) {
        if (code == 1) {
            this.close();
        }
    }

    @Override
    public void removed() {
        super.removed();
        HudRenderer.editing = false;

        for (HudModule m : Modules.HUD) {
            m.forceRefresh();
        }

        AstralConfig.save();
    }

    private void close() {
        HudRenderer.editing = false;
        AstralConfig.save();
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }
}
