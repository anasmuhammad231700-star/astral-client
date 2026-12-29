package com.astralclient.modules.hud;

import com.astralclient.hud.CpsCounter;
import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.ModeSetting;
import com.astralclient.setting.NumberSetting;
import com.astralclient.gui.GuiGraphics;
import com.astralclient.gui.Ui;
import com.astralclient.util.Gfx;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;

/**
 * Keystrokes: W A S D (labels follow your real key bindings), LMB / RMB with live CPS, space bar. Rounded or square
 * keys, key size and spacing, idle / pressed / text colours and a short press fade.
 */
public class KeystrokesModule extends HudModule {
   private final BoolSetting showMouse = this.add(new BoolSetting("showMouse", true));
   private final BoolSetting showCps = this.add(new BoolSetting("showCps", true));
   private final BoolSetting showSpace = this.add(new BoolSetting("showSpace", true));
   private final ModeSetting keyStyle = this.add(new ModeSetting("keyStyle", 0, "rounded", "square"));
   private final NumberSetting keySize = this.add(new NumberSetting("keySize", 22.0, 16.0, 30.0, 1.0).suffix("px"));
   private final NumberSetting keyGap = this.add(new NumberSetting("keyGap", 2.0, 0.0, 6.0, 1.0).suffix("px"));
   private final ColorSetting keyColor = this.add(new ColorSetting("keyColor", 0xFF111111));
   private final ColorSetting pressedColor = this.add(new ColorSetting("pressedColor", -7639809));
   private final ColorSetting pressedTextColor = this.add(new ColorSetting("pressedTextColor", 0xFF111111));
   private final BoolSetting keyBorder = this.add(new BoolSetting("keyBorder", false));
   private final BoolSetting boundLabels = this.add(new BoolSetting("boundLabels", true));
   private final BoolSetting fade = this.add(new BoolSetting("fade", true));
   private final float[] press = new float[7];
   private final String[] labels = {"W", "A", "S", "D"};
   private String lCps = "0 CPS";
   private String rCps = "0 CPS";
   private int lastL = -1;
   private int lastR = -1;
   private long lastNs;

   public KeystrokesModule() {
      super("keystrokes", Category.HUD, true, 0, 0, 0, 120, true);
      this.updateInterval = 50;
   }

   @Override
   protected void refresh(MinecraftClient mc) {
      int l = CpsCounter.left();
      int r = CpsCounter.right();
      if (l != this.lastL) {
         this.lastL = l;
         this.lCps = l + " CPS";
      }

      if (r != this.lastR) {
         this.lastR = r;
         this.rCps = r + " CPS";
      }

      GameOptions o = mc.options;
      KeyBinding[] move = {o.forwardKey, o.leftKey, o.backKey, o.rightKey};
      String[] def = {"W", "A", "S", "D"};
      for (int i = 0; i < 4; i++) {
         String s = this.boundLabels.get() ? GameOptions.getFormattedNameForKeyCode(move[i].getCode()) : def[i];
         this.labels[i] = s.length() > 3 ? s.substring(0, 3) : s;
      }

      int k = this.keySize.getI();
      int g = this.keyGap.getI();
      this.width = k * 3 + g * 2;
      this.height = k * 2 + g;
      if (this.showMouse.get()) {
         this.height += g + k;
      }

      if (this.showSpace.get()) {
         this.height += g + Math.max(10, k / 2);
      }
   }

   @Override
   public void render(TextRenderer tr, MinecraftClient mc) {
      GuiGraphics ctx = GuiGraphics.INSTANCE;
      long now = System.nanoTime();
      float dt = this.lastNs == 0L ? 1.0F : Math.min(0.1F, (now - this.lastNs) / 1.0E9F);
      this.lastNs = now;
      GameOptions o = mc.options;
      int k = this.keySize.getI();
      int g = this.keyGap.getI();
      int y = 0;
      this.key(ctx, tr, 0, o.forwardKey, this.labels[0], null, k + g, y, k, k, dt);
      y += k + g;
      this.key(ctx, tr, 1, o.leftKey, this.labels[1], null, 0, y, k, k, dt);
      this.key(ctx, tr, 2, o.backKey, this.labels[2], null, k + g, y, k, k, dt);
      this.key(ctx, tr, 3, o.rightKey, this.labels[3], null, 2 * (k + g), y, k, k, dt);
      y += k + g;
      int w3 = this.width;
      if (this.showMouse.get()) {
         int half = (w3 - g) / 2;
         String lc = this.showCps.get() ? this.lCps : null;
         String rc = this.showCps.get() ? this.rCps : null;
         this.key(ctx, tr, 4, o.attackKey, "LMB", lc, 0, y, half, k, dt);
         this.key(ctx, tr, 5, o.useKey, "RMB", rc, half + g, y, w3 - half - g, k, dt);
         y += k + g;
      }

      if (this.showSpace.get()) {
         int sh = Math.max(10, k / 2);
         float t = this.anim(6, o.jumpKey.isPressed(), dt);
         this.box(ctx, 0, y, w3, y + sh, t);
         int c = Ui.lerp(this.color.get(), this.pressedTextColor.get() | 0xFF000000, t);
         ctx.fill(w3 / 2 - w3 / 6, y + sh / 2, w3 / 2 + w3 / 6, y + sh / 2 + 1, c);
      }
   }

   private float anim(int i, boolean down, float dt) {
      float target = down ? 1.0F : 0.0F;
      if (!this.fade.get()) {
         this.press[i] = target;
      } else {
         // fast attack, softer release (reads as a real key press)
         float speed = down ? 40.0F : 14.0F;
         this.press[i] += (target - this.press[i]) * (1.0F - (float)Math.exp(-dt * speed));
         if (Math.abs(target - this.press[i]) < 0.01F) {
            this.press[i] = target;
         }
      }
      return this.press[i];
   }

   @Override
   public boolean drawsOwnBackground() {
      return true;
   }

   private int idleColor() {
      if (!this.background.get()) {
         return 0;
      }
      int a = (int)(this.bgOpacity.get() * 2.55);
      return a << 24 | this.keyColor.get() & 0xFFFFFF;
   }

   private void box(GuiGraphics ctx, int x1, int y1, int x2, int y2, float t) {
      int idle = this.idleColor();
      int pressed = this.pressedColor.get() | 0xFF000000;
      int bg = t <= 0.0F ? idle : (idle == 0 ? Ui.withAlpha(pressed, t) : Ui.lerp(idle, pressed, t));
      boolean round = this.keyStyle.is("rounded");
      float r = Math.min(4.0F, (y2 - y1) / 4.0F);
      if (bg >>> 24 != 0) {
         if (round) {
            Ui.rrect(ctx, x1, y1, x2, y2, r, bg);
         } else {
            ctx.fill(x1, y1, x2, y2, bg);
         }
      }

      if (this.keyBorder.get()) {
         int bc = Ui.lerp(0x33FFFFFF, pressed, t);
         if (round) {
            Ui.rborder(ctx, x1, y1, x2, y2, r, 1.0F, bc);
         } else {
            ctx.fill(x1, y1, x2, y1 + 1, bc);
            ctx.fill(x1, y2 - 1, x2, y2, bc);
            ctx.fill(x1, y1 + 1, x1 + 1, y2 - 1, bc);
            ctx.fill(x2 - 1, y1 + 1, x2, y2 - 1, bc);
         }
      }
   }

   private void key(GuiGraphics ctx, TextRenderer tr, int idx, KeyBinding km, String label, String sub, int x, int y, int w, int h, float dt) {
      float t = this.anim(idx, km.isPressed(), dt);
      this.box(ctx, x, y, x + w, y + h, t);
      int c = Ui.lerp(this.color.get(), this.pressedTextColor.get() | 0xFF000000, t);
      boolean sh = this.shadowOn() && t < 0.5F;
      if (sub == null) {
         Gfx.text(tr, label, x + (w - tr.getStringWidth(label)) / 2, y + (h - 8) / 2 + 1, c, sh);
      } else {
         int ly = y + Math.max(2, (h - 15) / 2);
         Gfx.text(tr, label, x + (w - tr.getStringWidth(label)) / 2, ly, c, sh);
         Gfx.push();
         Gfx.translate(x + w / 2.0F, ly + 10);
         Gfx.scale(0.6F);
         Gfx.text(tr, sub, -tr.getStringWidth(sub) / 2, 0, c, false);
         Gfx.pop();
      }
   }
}
