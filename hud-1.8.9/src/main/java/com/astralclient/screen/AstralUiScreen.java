package com.astralclient.screen;

import com.astralclient.gui.Anim;
import com.astralclient.gui.Component;
import com.astralclient.gui.Font;
import com.astralclient.gui.GuiGraphics;
import com.astralclient.gui.Ui;
import com.astralclient.module.Modules;
import com.mojang.blaze3d.platform.GlStateManager;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.Window;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/**
 * 1.8.9 base for the Astral screens that share their source with 1.21.11 / 26.4 (mod menu): the 1.21.11
 * {@code AstralScreen} API (open/close animation, hit regions, design-system buttons, backdrop) on top of a bridge from
 * LWJGL 2 input to the 1.21.11 callbacks. Key codes reach the screen as GLFW codes (so the shared code compares 256 for
 * Escape, 70 for F...); the original LWJGL 2 code travels in the scanCode argument (used to bind KeySettings).
 */
public abstract class AstralUiScreen extends Screen {
   protected final List<AstralUiScreen.Hit> hits = new ArrayList<AstralUiScreen.Hit>();
   private final List<AstralUiScreen.Hit> hitPool = new ArrayList<AstralUiScreen.Hit>();
   private int hitPoolUsed;
   protected int clipY1 = Integer.MIN_VALUE;
   protected int clipY2 = Integer.MAX_VALUE;
   protected static final float OPEN_MS = 180.0F;
   protected static final float CLOSE_MS = 130.0F;
   protected final Anim.Values buttonAnims = new Anim.Values(true);
   private long openedAt = -1L;
   private long closingAt = -1L;
   private long lastFrame;
   protected float dt;
   protected float openEase = 1.0F;
   private float closeFrom = 1.0F;
   protected final Component title;
   private final boolean smooth;
   /** the shared code's Font (smooth Astral UI font when that setting is on) */
   protected Font font;
   protected int lastModifiers;
   protected boolean mouseDown;
   private int heldButton = -1;
   private double lastRawX;
   private double lastRawY;

   protected AstralUiScreen(Component title) {
      this(title, false);
   }

   protected AstralUiScreen(Component title, boolean smoothFont) {
      this.title = title;
      this.smooth = smoothFont;
   }

   protected static boolean animationsOn() {
      return Modules.CLIENT.animations.get();
   }

   /** vanilla GUI units (what 1.21.11 passes to render / mouse callbacks); the menus apply their own scale on top */
   protected static Window guiWindow() {
      return new Window(MinecraftClient.getInstance());
   }

   // ------------------------------------------------------------------ 1.8.9 -> shared bridge

   @Override
   public void init(MinecraftClient mc, int w, int h) {
      this.client = mc;
      this.textRenderer = this.smooth ? com.astralclient.util.AstralFont.forScreen(mc) : mc.textRenderer;
      this.font = new Font(this.textRenderer);
      super.init(mc, w, h);
   }

   @Override
   public void init() {
      Keyboard.enableRepeatEvents(true);
   }

   @Override
   public void removed() {
      Keyboard.enableRepeatEvents(false);
   }

   private double rawX() {
      Window win = guiWindow();
      return Mouse.getX() * (double)win.getScaledWidth() / Math.max(1, this.client.width);
   }

   private double rawY() {
      Window win = guiWindow();
      return win.getScaledHeight() - Mouse.getY() * (double)win.getScaledHeight() / Math.max(1, this.client.height) - 1.0;
   }

   @Override
   public final void render(int mouseX, int mouseY, float delta) {
      com.astralclient.util.Res.override = 0;
      com.astralclient.util.Res.overrideF = 0.0F;
      GuiGraphics ctx = GuiGraphics.INSTANCE;
      ctx.resetScissor();
      this.mouseDown = Mouse.isButtonDown(0);
      GlStateManager.disableDepthTest();
      GlStateManager.disableLighting();
      this.render(ctx, (int)Math.floor(this.rawX()), (int)Math.floor(this.rawY()), delta);
      ctx.resetScissor();
      GlStateManager.enableDepthTest();
      GlStateManager.enableAlphaTest();
      GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
   }

   public abstract void render(GuiGraphics ctx, int mouseX, int mouseY, float delta);

   @Override
   public void handleMouse() {
      int button = Mouse.getEventButton();
      boolean state = Mouse.getEventButtonState();
      double x = this.rawX();
      double y = this.rawY();
      this.lastModifiers = modifiers();
      if (button >= 0) {
         if (state) {
            this.heldButton = button;
            if (button == 0) {
               this.mouseDown = true;
            }
            this.lastRawX = x;
            this.lastRawY = y;
            this.mouseClicked(x, y, button);
         } else {
            if (button == 0) {
               this.mouseDown = false;
            }
            if (this.heldButton == button) {
               this.heldButton = -1;
            }
            this.mouseReleased(x, y, button);
         }
      } else if (this.heldButton >= 0 && (Mouse.getEventDX() != 0 || Mouse.getEventDY() != 0)) {
         this.mouseDragged(x, y, this.heldButton, x - this.lastRawX, y - this.lastRawY);
         this.lastRawX = x;
         this.lastRawY = y;
      }

      int d = Mouse.getEventDWheel();
      if (d != 0) {
         this.mouseScrolled(x, y, 0.0, d > 0 ? 1.0 : -1.0);
      }
   }

   @Override
   protected final void keyPressed(char chr, int code) {
      this.lastModifiers = modifiers();
      int key = glfwKey(code);
      boolean handled = false;
      if (key != 0 || code != 0) {
         handled = this.keyPressed(key, code, this.lastModifiers);
      }

      if (chr >= ' ' && chr != 127 && !(hasControlDown() && !hasAltDown())) {
         this.charTyped(chr, this.lastModifiers);
      } else if (!handled && key == 256) {
         this.onClose();
      }
   }

   public boolean mouseClicked(double mx, double my, int button) {
      return false;
   }

   public boolean mouseReleased(double mx, double my, int button) {
      return false;
   }

   public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
      return false;
   }

   public boolean mouseScrolled(double mx, double my, double h, double v) {
      return false;
   }

   public boolean keyPressed(int key, int scanCode, int modifiers) {
      return false;
   }

   public boolean keyReleased(int key, int scanCode, int modifiers) {
      return false;
   }

   public boolean charTyped(char chr, int modifiers) {
      return false;
   }

   public void onClose() {
      this.client.setScreen(null);
   }

   private static int modifiers() {
      int m = 0;
      if (hasShiftDown()) {
         m |= 1;
      }
      if (hasControlDown()) {
         m |= 2;
      }
      if (hasAltDown()) {
         m |= 4;
      }
      return m;
   }

   /** LWJGL 2 key code -> GLFW key code (the values the shared 1.21.11 code compares against). 0 = no equivalent. */
   public static int glfwKey(int c) {
      switch (c) {
         case Keyboard.KEY_ESCAPE: return 256;
         case Keyboard.KEY_RETURN: return 257;
         case Keyboard.KEY_TAB: return 258;
         case Keyboard.KEY_BACK: return 259;
         case Keyboard.KEY_INSERT: return 260;
         case Keyboard.KEY_DELETE: return 261;
         case Keyboard.KEY_RIGHT: return 262;
         case Keyboard.KEY_LEFT: return 263;
         case Keyboard.KEY_DOWN: return 264;
         case Keyboard.KEY_UP: return 265;
         case Keyboard.KEY_PRIOR: return 266;
         case Keyboard.KEY_NEXT: return 267;
         case Keyboard.KEY_HOME: return 268;
         case Keyboard.KEY_END: return 269;
         case Keyboard.KEY_SPACE: return 32;
         case Keyboard.KEY_NUMPADENTER: return 335;
         case Keyboard.KEY_LSHIFT: return 340;
         case Keyboard.KEY_LCONTROL: return 341;
         case Keyboard.KEY_LMENU: return 342;
         case Keyboard.KEY_RSHIFT: return 344;
         case Keyboard.KEY_RCONTROL: return 345;
         case Keyboard.KEY_RMENU: return 346;
         default:
            break;
      }

      if (c >= Keyboard.KEY_F1 && c <= Keyboard.KEY_F10) {
         return 290 + (c - Keyboard.KEY_F1);
      }

      String n = Keyboard.getKeyName(c);
      if (n != null && n.length() == 1) {
         char ch = n.charAt(0);
         if (ch >= 'A' && ch <= 'Z' || ch >= '0' && ch <= '9') {
            return ch;
         }
      }

      return 0;
   }

   // ------------------------------------------------------------------ 1.21.11 AstralScreen API

   protected boolean beginFrame() {
      long now = System.nanoTime();
      if (this.openedAt < 0L) {
         this.openedAt = now;
      }

      this.dt = this.lastFrame == 0L ? 0.016F : Math.min(0.1F, (float)(now - this.lastFrame) / 1.0E9F);
      this.lastFrame = now;
      if (!animationsOn()) {
         this.openEase = this.closingAt >= 0L ? 0.0F : 1.0F;
         return this.closingAt < 0L;
      } else if (this.closingAt >= 0L) {
         float p = (float)(now - this.closingAt) / 1000000.0F / CLOSE_MS;
         this.openEase = 1.0F - Anim.easeOutCubic(p);
         this.openEase = Math.max(0.0F, Math.min(this.openEase, this.closeFrom));
         return p < 1.0F;
      } else {
         this.openEase = Anim.easeOutCubic((float)(now - this.openedAt) / 1000000.0F / OPEN_MS);
         return true;
      }
   }

   protected boolean isClosing() {
      return this.closingAt >= 0L;
   }

   protected void startClose() {
      if (this.closingAt < 0L) {
         if (!animationsOn()) {
            this.finishClose();
         } else {
            this.closeFrom = this.openEase;
            this.closingAt = System.nanoTime();
         }
      }
   }

   protected abstract void finishClose();

   protected void restartOpenAnim() {
      this.openedAt = -1L;
      this.closingAt = -1L;
      this.lastFrame = 0L;
      this.openEase = animationsOn() ? 0.0F : 1.0F;
   }

   protected float openScale() {
      return 0.92F + 0.08F * this.openEase;
   }

   /** Backdrop: the Astral title background without a world, otherwise the (Menu Blur) dim; vignette + accent glow. */
   protected void drawBackdrop(GuiGraphics ctx, float delta) {
      if (this.client == null) {
         return;
      }

      Window win = guiWindow();
      int gw = Math.max(this.width, win.getWidth());
      int gh = Math.max(this.height, win.getHeight());
      float a = this.openEase;
      if (this.client.world == null) {
         com.astralclient.gui.MenuBackground.render(ctx, gw, gh, com.astralclient.gui.MenuBackground.current(), -1, -1, this.dt);
      }

      float dim = Modules.MENU_BLUR.isEnabled() ? (float)(Modules.MENU_BLUR.dim.get() / 100.0) : 0.6F;
      float d1 = Math.min(1.0F, dim * 0.95F + 0.05F);
      float d2 = Math.min(1.0F, dim * 1.2F + 0.1F);
      ctx.fillGradient(0, 0, gw, gh, Ui.withAlpha(0xFF0A0B0F, d1 * a), Ui.withAlpha(0xFF0A0B0F, d2 * a));
      float base = Ui.alpha;
      Ui.alpha = a;
      float cx = win.getWidth() / 2.0F;
      float cy = win.getHeight() / 2.0F;
      float diag = (float)Math.sqrt(cx * cx + cy * cy);
      Ui.ring(ctx, cx, cy, diag * 0.45F, diag * 1.05F, 0.0F, 360.0F, 0x00000000, 0x8C000000);
      Ui.ring(ctx, cx, -cy * 0.35F, 0.0F, diag * 0.85F, 0.0F, 360.0F, Ui.withAlpha(Ui.accent(), 0.10F), 0x00000000);
      Ui.alpha = base;
   }

   protected void hit(int x, int y, int w, int h, Runnable action) {
      this.hit(x, y, w, h, 0, action);
   }

   protected void hit(int x, int y, int w, int h, int button, Runnable action) {
      int y1 = Math.max(y, this.clipY1);
      int y2 = Math.min(y + h, this.clipY2);
      if (y2 > y1) {
         if (this.hits.isEmpty()) {
            this.hitPoolUsed = 0;
         }

         AstralUiScreen.Hit hb;
         if (this.hitPoolUsed < this.hitPool.size()) {
            hb = this.hitPool.get(this.hitPoolUsed);
         } else {
            hb = new AstralUiScreen.Hit();
            this.hitPool.add(hb);
         }

         this.hitPoolUsed++;
         hb.x = x;
         hb.y = y1;
         hb.w = w;
         hb.h = y2 - y1;
         hb.button = button;
         hb.action = action;
         this.hits.add(hb);
      }
   }

   protected boolean clickHits(double mx, double my, int button) {
      for (int i = this.hits.size() - 1; i >= 0; i--) {
         AstralUiScreen.Hit h = this.hits.get(i);
         if ((h.button == button || h.button == -1) && Ui.inside(mx, my, h.x, h.y, h.w, h.h)) {
            h.action.run();
            return true;
         }
      }

      return false;
   }

   protected void button(GuiGraphics ctx, int x, int y, int w, int h, Component label, boolean accent, int mx, int my, Runnable action) {
      boolean hov = Ui.inside(mx, my, x, y, w, h);
      float t = animationsOn() ? this.buttonAnims.get(label, hov ? 1.0F : 0.0F, Ui.SPEED, this.dt) : (hov ? 1.0F : 0.0F);
      Ui.button(ctx, this.font, x, y, w, h, label, accent ? Ui.BTN_PRIMARY : Ui.BTN_SECONDARY, t, this.pressed(hov));
      this.hit(x, y, w, h, action);
   }

   protected float pressed(boolean hovered) {
      return hovered && this.mouseDown ? 1.0F : 0.0F;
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
   }
}
