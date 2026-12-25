package com.astralclient.modules.hud;

import com.astralclient.hud.CpsCounter;
import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ColorSetting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class KeystrokesModule extends HudModule {
   private static final int S = 22;
   private static final int G = 2;
   private final BoolSetting showMouse = this.add(new BoolSetting("showMouse", true));
   private final BoolSetting showCps = this.add(new BoolSetting("showCps", true));
   private final BoolSetting showSpace = this.add(new BoolSetting("showSpace", true));
   private final ColorSetting pressedColor = this.add(new ColorSetting("pressedColor", -7639809));
   private String lCps = "0 CPS";
   private String rCps = "0 CPS";
   private int lastL = -1;
   private int lastR = -1;

   public KeystrokesModule() {
      super("keystrokes", Category.HUD, true, 0, 0, 0, 120, true);
      this.updateInterval = 100;
   }

   @Override
   protected void refresh(Minecraft mc) {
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

      this.width = 70;
      this.height = 48;
      if (this.showMouse.get()) {
         this.height += 24;
      }

      if (this.showSpace.get()) {
         this.height += 12;
      }

      this.height -= 2;
   }

   @Override
   public void render(GuiGraphicsExtractor ctx, Font tr, Minecraft mc) {
      Options o = mc.options;
      int y = 0;
      this.key(ctx, tr, o.keyUp, "W", null, 24, y, 22, 22);
      y += 24;
      this.key(ctx, tr, o.keyLeft, "A", null, 0, y, 22, 22);
      this.key(ctx, tr, o.keyDown, "S", null, 24, y, 22, 22);
      this.key(ctx, tr, o.keyRight, "D", null, 48, y, 22, 22);
      y += 24;
      int w3 = this.width;
      if (this.showMouse.get()) {
         int half = (w3 - 2) / 2;
         String lc = this.showCps.get() ? this.lCps : null;
         String rc = this.showCps.get() ? this.rCps : null;
         this.key(ctx, tr, o.keyAttack, "LMB", lc, 0, y, half, 22);
         this.key(ctx, tr, o.keyUse, "RMB", rc, half + 2, y, w3 - half - 2, 22);
         y += 24;
      }

      if (this.showSpace.get()) {
         boolean on = o.keyJump.isDown();
         ctx.fill(0, y, w3, y + 10, on ? this.pressedColor.get() : this.bgColorKey());
         int c = on ? -16053992 : this.color.get();
         ctx.fill(w3 / 2 - 12, y + 4, w3 / 2 + 12, y + 5, c);
      }
   }

   @Override
   public boolean drawsOwnBackground() {
      return true;
   }

   private int bgColorKey() {
      return this.background.get() ? this.bgColor() : 0;
   }

   private void key(GuiGraphicsExtractor ctx, Font tr, KeyMapping k, String label, String sub, int x, int y, int w, int h) {
      boolean on = k.isDown();
      int bg = on ? this.pressedColor.get() : this.bgColorKey();
      if (bg != 0) {
         ctx.fill(x, y, x + w, y + h, bg);
      }

      int c = on ? -16053992 : this.color.get();
      if (sub == null) {
         ctx.text(tr, label, x + (w - tr.width(label)) / 2, y + (h - 8) / 2, c, this.shadowOn() && !on);
      } else {
         ctx.text(tr, label, x + (w - tr.width(label)) / 2, y + 3, c, this.shadowOn() && !on);
         ctx.pose().pushMatrix();
         ctx.pose().translate(x + w / 2.0F, y + 13);
         ctx.pose().scale(0.6F, 0.6F);
         ctx.text(tr, sub, -tr.width(sub) / 2, 0, c, false);
         ctx.pose().popMatrix();
      }
   }
}
