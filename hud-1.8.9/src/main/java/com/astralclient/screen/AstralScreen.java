package com.astralclient.screen;

import com.astralclient.util.Anim;
import com.astralclient.util.Gfx;
import com.astralclient.util.Res;
import com.astralclient.util.Theme;
import com.astralclient.util.Ui;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

public abstract class AstralScreen extends Screen {
    protected final List<AstralScreen.Hit> hits = new ArrayList<>();
    private final List<AstralScreen.Hit> hitPool = new ArrayList<>();
    private int hitCount;
    protected int clipY1 = Integer.MIN_VALUE;
    protected int clipY2 = Integer.MAX_VALUE;
    /** Eased hover state of buttons, keyed by their (cached) action. */
    private final Anim buttonAnim = new Anim();
    /** Left mouse button held this frame (pressed states). */
    protected boolean mouseDown;

    protected void hit(int x, int y, int w, int h, Runnable action) {
        this.hit(x, y, w, h, 0, action);
    }

    protected void hit(int x, int y, int w, int h, int button, Runnable action) {
        int y1 = Math.max(y, this.clipY1);
        int y2 = Math.min(y + h, this.clipY2);
        if (y2 > y1) {
            // pooled: no per-frame Hit allocation once the pool is warm
            AstralScreen.Hit hr;
            if (this.hitCount < this.hitPool.size()) {
                hr = this.hitPool.get(this.hitCount);
            } else {
                hr = new AstralScreen.Hit();
                this.hitPool.add(hr);
            }
            hr.set(x, y1, w, y2 - y1, button, action);
            this.hitCount++;
            this.hits.add(hr);
        }
    }

    protected boolean clickHits(double mx, double my, int button) {
        for (int i = this.hits.size() - 1; i >= 0; i--) {
            AstralScreen.Hit h = this.hits.get(i);
            if ((h.button == button || h.button == -1) && Ui.inside(mx, my, h.x, h.y, h.w, h.h)) {
                h.action.run();
                return true;
            }
        }

        return false;
    }

    protected void button(int x, int y, int w, int h, String label, boolean accent, int mx, int my, Runnable action) {
        boolean hov = Ui.inside(mx, my, x, y, w, h) && my >= this.clipY1 && my < this.clipY2;
        float hv = this.buttonAnim.approach(action, hov ? 1.0F : 0.0F, Theme.MOTION);
        Theme.button(this.textRenderer, x, y, w, h, label, accent, hv, hov && this.mouseDown);
        this.hit(x, y, w, h, action);
    }

    protected void drawDim(int color) {
        if (this.client != null && this.client.world == null) {
            this.renderDirtBackground(0);
        }

        Gfx.fill(0, 0, this.width, this.height, color);
    }

    @Override
    public void init() {
        Keyboard.enableRepeatEvents(true);
        super.init();
        if (this.client != null && this.smoothFont()) {
            // v1.1: the Astral menus draw and measure with the smooth UI font (vanilla when the setting is off)
            this.textRenderer = com.astralclient.util.AstralFont.forScreen(this.client);
        }
    }

    /** true for screens that use the smooth Astral UI font (home, mod menu, bug report). */
    protected boolean smoothFont() {
        return false;
    }

    @Override
    public void removed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public void handleMouse() {
        super.handleMouse();
        int d = Mouse.getEventDWheel();
        if (d != 0) {
            int mx = Mouse.getEventX() * this.width / this.client.width;
            int my = this.height - Mouse.getEventY() * this.height / this.client.height - 1;
            this.onScroll(mx, my, d > 0 ? 1 : -1);
        }
    }

    protected void onScroll(int mx, int my, int dir) {
    }

    protected void beginFrame() {
        Theme.refreshAccent(com.astralclient.module.Modules.CLIENT.accentArgb());
        Res.update(this.client);
        this.buttonAnim.frame();
        this.mouseDown = Mouse.isButtonDown(0);
        this.hits.clear();
        this.hitCount = 0;
    }

    @Override
    public boolean shouldPauseGame() {
        return false;
    }

    protected static final class Hit {
        int x;
        int y;
        int w;
        int h;
        int button;
        Runnable action;

        void set(int x, int y, int w, int h, int button, Runnable action) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.button = button;
            this.action = action;
        }
    }
}
