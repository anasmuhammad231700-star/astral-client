package com.astralclient.screen;

import com.astralclient.config.AstralConfig;
import com.astralclient.module.HudModule;
import com.astralclient.module.Modules;
import com.astralclient.render.HudRenderer;
import com.astralclient.util.Gfx;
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
        int pw = 150, ph = 74;
        int px = (this.width - pw) / 2, py = (this.height - ph) / 2 - 10;
        Ui.round(px - 4, py - 4, px + pw + 4, py + ph + 4, -435747313);
        Gfx.centered(this.textRenderer, "ASTRAL CLIENT", this.width / 2, py + 2, -855305, true);
        this.button(px, py + 16, pw, 24, I18n.translate("astralclient.hub.mods"), true, mouseX, mouseY, new Runnable() {
            @Override
            public void run() {
                HudEditorScreen.this.openMods();
            }
        });
        this.button(px, py + 46, pw, 18, I18n.translate("astralclient.bug.title"), false, mouseX, mouseY, new Runnable() {
            @Override
            public void run() {
                HudRenderer.editing = false;
                AstralConfig.save();
                if (HudEditorScreen.this.client != null) {
                    HudEditorScreen.this.client.setScreen(new BugReportScreen(HudEditorScreen.this));
                }
            }
        });
    }

    @Override
    public void init() {
        super.init();
        HudRenderer.editing = true;

        for (HudModule m : Modules.HUD) {
            m.forceRefresh();
        }
    }

    @Override
    public void render(int mouseX, int mouseY, float tickDelta) {
        this.beginFrame();
        Gfx.fill(0, 0, this.width, this.height, 1074070544);
        Gfx.fill(this.width / 2, 0, this.width / 2 + 1, this.height, 579558646);
        Gfx.fill(0, this.height / 2, this.width, this.height / 2 + 1, 579558646);
        if (this.client != null) {
            HudRenderer.renderAll(this.client, true);
            HudModule hover = this.dragging != null ? this.dragging : this.at(mouseX, mouseY);

            for (HudModule m : Modules.HUD) {
                if (m.isEnabled()) {
                    int x = m.screenX(this.width);
                    int y = m.screenY(this.height);
                    int w = Math.round(m.getWidth() * m.getScale());
                    int h = Math.round(m.getHeight() * m.getScale());
                    Ui.outline(x - 1, y - 1, x + w + 1, y + h + 1, m == hover ? -10558721 : 1728053247);
                    if (m == hover) {
                        String info = m.name() + "  " + Math.round(m.getScale() * 100.0F) + "%";
                        int ty = y - 11 < 0 ? y + h + 3 : y - 11;
                        Gfx.text(this.textRenderer, info, x, ty, -10558721, true);
                    }
                }
            }

            if (this.dragging != null) {
                if (this.guideX >= 0) {
                    Gfx.fill(this.guideX, 0, this.guideX + 1, this.height, -10570497);
                }

                if (this.guideY >= 0) {
                    Gfx.fill(0, this.guideY, this.width, this.guideY + 1, -10570497);
                }
            }

            if (this.hub && this.dragging == null) {
                this.drawHub(mouseX, mouseY);
            }

            int bw = 90;
            int total = bw * 3 + 12;
            int bx = (this.width - total) / 2;
            int by = this.height - 28;
            Ui.round(bx - 6, by - 6, bx + total + 6, by + 22, -435747313);
            this.button(bx, by, bw, 16, I18n.translate("astralclient.editor.reset"), false, mouseX, mouseY, new Runnable() {
                @Override
                public void run() {
                    HudEditorScreen.this.resetAll();
                }
            });
            this.button(bx + bw + 6, by, bw, 16, I18n.translate("astralclient.editor.modules"), false, mouseX, mouseY, new Runnable() {
                @Override
                public void run() {
                    if (HudEditorScreen.this.hub) HudEditorScreen.this.openMods();
                    else HudEditorScreen.this.close();
                }
            });
            this.button(bx + (bw + 6) * 2, by, bw, 16, I18n.translate("astralclient.done"), true, mouseX, mouseY, new Runnable() {
                @Override
                public void run() {
                    HudEditorScreen.this.done();
                }
            });
            String hint = I18n.translate("astralclient.editor.hint");
            int hw = this.textRenderer.getStringWidth(hint);
            float hs = Math.min(1.0F, (float)(this.width - 20) / Math.max(1, hw));
            Gfx.push();
            Gfx.translate(this.width / 2.0F, by - 16);
            Gfx.scale(hs);
            Gfx.text(this.textRenderer, hint, -hw / 2, 0, -7500644, true);
            Gfx.pop();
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
