package com.astralclient.screen;

import com.astralclient.config.ClientSettings;
import com.astralclient.util.Anim;
import com.astralclient.util.Ui;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;

public abstract class AstralScreen extends Screen {
   public static float blurFactor = 1.0F;
   protected final List<AstralScreen.Hit> hits = new ArrayList<>();
   private final List<AstralScreen.Hit> hitPool = new ArrayList<>();
   private int hitPoolUsed;
   protected int clipY1 = Integer.MIN_VALUE;
   protected int clipY2 = Integer.MAX_VALUE;
   // design system motion: 120-180 ms ease-out, no bounce
   protected static final float OPEN_MS = 180.0F;
   protected static final float CLOSE_MS = 130.0F;
   /** eased hover values for button(), keyed by the (cached) label instance */
   protected final Anim.Values buttonAnims = new Anim.Values(true);
   private long openedAt = -1L;
   private long closingAt = -1L;
   private long lastFrame;
   protected float dt;
   protected float openEase = 1.0F;
   private float closeFrom = 1.0F;

   protected AstralScreen(Component title) {
      super(title);
   }

   /** smoothFont: build the screen with the smooth Astral UI font (util/UiFont) instead of the vanilla one. */
   protected AstralScreen(Component title, boolean smoothFont) {
      super(net.minecraft.client.Minecraft.getInstance(), smoothFont ? com.astralclient.util.UiFont.forScreen() : net.minecraft.client.Minecraft.getInstance().font, title);
   }

   protected static boolean animationsOn() {
      return ClientSettings.animations.get();
   }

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

   /** Starts the open animation again (a screen instance that is shown a second time, e.g. the home screen). */
   protected void restartOpenAnim() {
      this.openedAt = -1L;
      this.closingAt = -1L;
      this.lastFrame = 0L;
      this.openEase = animationsOn() ? 0.0F : 1.0F;
   }

   protected float openScale() {
      return 0.92F + 0.08F * this.openEase;
   }

   protected void drawBackdrop(GuiGraphicsExtractor ctx, float delta) {
      if (this.minecraft != null) {
         if (this.minecraft.level == null) {
            this.extractPanorama(ctx);
         }

         if (ClientSettings.blur.get() && this.openEase > 0.02F) {
            // 1.21.11 reads the blur radius once per frame (GameRenderer#render), so the factor persists until removed()
            blurFactor = this.openEase;
            this.extractBlurredBackground(ctx);
         }

         float a = this.openEase;
         var win = this.minecraft.getWindow();
         int gw = Math.max(this.width, win.getGuiScaledWidth());
         int gh = Math.max(this.height, win.getGuiScaledHeight());
         // v1.1 home: deeper dim, a soft vignette and a faint accent glow from the top
         ctx.fillGradient(0, 0, gw, gh, Ui.withAlpha(0x990A0B0F, a), Ui.withAlpha(0xC70A0B0F, a));
         float base = Ui.alpha;
         Ui.alpha = a;
         float cx = win.getGuiScaledWidth() / 2.0F;
         float cy = win.getGuiScaledHeight() / 2.0F;
         float diag = (float)Math.sqrt(cx * cx + cy * cy);
         Ui.ring(ctx, cx, cy, diag * 0.45F, diag * 1.05F, 0.0F, 360.0F, 0x00000000, 0x8C000000);
         Ui.ring(ctx, cx, -cy * 0.35F, 0.0F, diag * 0.85F, 0.0F, 360.0F, Ui.withAlpha(Ui.accent(), 0.10F), 0x00000000);
         Ui.alpha = base;
      }
   }

   protected void hit(int x, int y, int w, int h, Runnable action) {
      this.hit(x, y, w, h, 0, action);
   }

   protected void hit(int x, int y, int w, int h, int button, Runnable action) {
      int y1 = Math.max(y, this.clipY1);
      int y2 = Math.min(y + h, this.clipY2);
      if (y2 > y1) {
         // pooled: hit regions are rebuilt every frame, so reuse the objects instead of allocating
         if (this.hits.isEmpty()) {
            this.hitPoolUsed = 0;
         }

         AstralScreen.Hit hb;
         if (this.hitPoolUsed < this.hitPool.size()) {
            hb = this.hitPool.get(this.hitPoolUsed);
         } else {
            hb = new AstralScreen.Hit();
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
         AstralScreen.Hit h = this.hits.get(i);
         if ((h.button == button || h.button == -1) && Ui.inside(mx, my, h.x, h.y, h.w, h.h)) {
            h.action.run();
            return true;
         }
      }

      return false;
   }

   /** Design-system button: accent=true is the primary (solid accent), otherwise secondary (surface-2 + hairline). */
   protected void button(GuiGraphicsExtractor ctx, int x, int y, int w, int h, Component label, boolean accent, int mx, int my, Runnable action) {
      boolean hov = Ui.inside(mx, my, x, y, w, h);
      float t = animationsOn() ? this.buttonAnims.get(label, hov ? 1.0F : 0.0F, Ui.SPEED, this.dt) : (hov ? 1.0F : 0.0F);
      Ui.button(ctx, this.font, x, y, w, h, label, accent ? Ui.BTN_PRIMARY : Ui.BTN_SECONDARY, t, this.pressed(hov));
      this.hit(x, y, w, h, action);
   }

   /** 1 while the left button is held over a control that is hovered (design system pressed state), else 0. */
   protected float pressed(boolean hovered) {
      return hovered && this.mouseDown ? 1.0F : 0.0F;
   }

   public void renderBackground(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta) {
   }

   // ---- 26.x render bridge: extractRenderState -> classic render(ctx, mx, my, delta) ----
   @Override
   public void extractRenderState(GuiGraphicsExtractor ctx) {
      this.render(ctx, ctx.mouseX(), ctx.mouseY(), ctx.partialTicks());
   }

   public void render(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta) {
      super.extractRenderState(ctx);
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor ctx) {
      this.renderBackground(ctx, ctx.mouseX(), ctx.mouseY(), ctx.partialTicks());
   }

   protected void drawDim(GuiGraphicsExtractor ctx, int color) {
      if (this.minecraft != null && this.minecraft.level == null) {
         this.extractPanorama(ctx);
      }

      ctx.fill(0, 0, this.width, this.height, color);
   }

   @Override
   public void removed() {
      blurFactor = 1.0F;
      super.removed();
   }

   public boolean isPauseScreen() {
      return false;
   }

   // ---- 26.x input bridge: SDL events -> classic (double, double, int) / GLFW-code signatures ----
   protected int lastModifiers;
   private MouseButtonEvent lastMouse;
   /** left mouse button held (drives the pressed look of buttons and cards) */
   protected boolean mouseDown;
   private KeyEvent lastKey;
   private CharacterEvent lastChar;

   @Override
   public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
      this.lastModifiers = e.modifiers();
      this.lastMouse = e;
      if (com.astralclient.util.Keys.mouseToLegacy(e.button()) == 0) {
         this.mouseDown = true;
      }
      return this.mouseClicked(e.x(), e.y(), com.astralclient.util.Keys.mouseToLegacy(e.button()));
   }

   private MouseButtonEvent mouseEvent(double mx, double my, int button) {
      MouseButtonEvent l = this.lastMouse;
      if (l != null && l.x() == mx && l.y() == my) {
         return l;
      }
      return new MouseButtonEvent(mx, my, new MouseButtonInfo(com.astralclient.util.Keys.mouseFromLegacy(button), this.lastModifiers));
   }

   public boolean mouseClicked(double mx, double my, int button) {
      return super.mouseClicked(this.mouseEvent(mx, my, button), false);
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent e) {
      this.lastMouse = e;
      if (com.astralclient.util.Keys.mouseToLegacy(e.button()) == 0) {
         this.mouseDown = false;
      }
      return this.mouseReleased(e.x(), e.y(), com.astralclient.util.Keys.mouseToLegacy(e.button()));
   }

   public boolean mouseReleased(double mx, double my, int button) {
      return super.mouseReleased(this.mouseEvent(mx, my, button));
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
      this.lastMouse = e;
      return this.mouseDragged(e.x(), e.y(), com.astralclient.util.Keys.mouseToLegacy(e.button()), dx, dy);
   }

   public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
      return super.mouseDragged(this.mouseEvent(mx, my, button), dx, dy);
   }

   @Override
   public boolean keyPressed(KeyEvent e) {
      this.lastModifiers = e.modifiers();
      this.lastKey = e;
      return this.keyPressed(com.astralclient.util.Keys.toLegacy(e.key()), e.keycode(), e.modifiers());
   }

   public boolean keyPressed(int key, int scanCode, int modifiers) {
      return this.lastKey != null && super.keyPressed(this.lastKey);
   }

   @Override
   public boolean keyReleased(KeyEvent e) {
      this.lastKey = e;
      return this.keyReleased(com.astralclient.util.Keys.toLegacy(e.key()), e.keycode(), e.modifiers());
   }

   public boolean keyReleased(int key, int scanCode, int modifiers) {
      return this.lastKey != null && super.keyReleased(this.lastKey);
   }

   /** The original SDL key event being handled (for KeyMapping matching). */
   protected KeyEvent currentKeyEvent() {
      return this.lastKey;
   }

   @Override
   public boolean charTyped(CharacterEvent e) {
      if (!Character.isValidCodePoint(e.codepoint()) || Character.isSupplementaryCodePoint(e.codepoint())) {
         return super.charTyped(e);
      }
      this.lastChar = e;
      return this.charTyped((char)e.codepoint(), this.lastModifiers);
   }

   public boolean charTyped(char chr, int modifiers) {
      return super.charTyped(this.lastChar != null && this.lastChar.codepoint() == chr ? this.lastChar : new CharacterEvent(chr));
   }

   protected static boolean hasControlDown() {
      return net.minecraft.client.Minecraft.getInstance().hasControlDown();
   }

   protected static boolean hasShiftDown() {
      return net.minecraft.client.Minecraft.getInstance().hasShiftDown();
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
