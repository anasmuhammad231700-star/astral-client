package com.astralclient.modules.pvp;

import com.astralclient.hud.CpsCounter;
import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.ModeSetting;
import com.astralclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.Vec3;

/**
 * Custom crosshair with a live editor preview (Astral menu, crosshair settings page). Shape, size, gap, thickness,
 * colour, outline (colour / width / opacity), centre dot and an optional dynamic gap that opens while you move, jump
 * or attack and closes while sneaking. The same draw() feeds the HUD and the menu preview, so the preview is exact.
 */
public class CrosshairModule extends Module {
   public static final String[] STYLES = {"cross", "circle", "dot", "tshape", "xshape", "square", "chevron"};
   public final ModeSetting style = this.add(new ModeSetting("style", 0, STYLES));
   public final ColorSetting color = this.add(new ColorSetting("color", -1));
   public final NumberSetting size = this.add(new NumberSetting("size", 5.0, 1.0, 20.0, 1.0).suffix("px"));
   public final NumberSetting gap = this.add(new NumberSetting("gap", 2.0, 0.0, 12.0, 1.0).suffix("px"));
   public final NumberSetting thickness = this.add(new NumberSetting("thickness", 1.0, 1.0, 5.0, 1.0).suffix("px"));
   public final BoolSetting dot = this.add(new BoolSetting("dot", false));
   public final BoolSetting outline = this.add(new BoolSetting("outline", true));
   public final ColorSetting outlineColor = this.add(new ColorSetting("outlineColor", 0xFF111111));
   public final NumberSetting outlineWidth = this.add(new NumberSetting("outlineWidth", 1.0, 1.0, 3.0, 1.0).suffix("px"));
   public final NumberSetting outlineOpacity = this.add(new NumberSetting("outlineOpacity", 75.0, 10.0, 100.0, 5.0).suffix("%"));
   public final BoolSetting dynamic = this.add(new BoolSetting("dynamic", false));
   public final NumberSetting dynamicAmount = this.add(new NumberSetting("dynamicAmount", 4.0, 1.0, 10.0, 1.0).suffix("px"));
   public final BoolSetting thirdPerson = this.add(new BoolSetting("thirdPerson", false));
   private float spread;
   private long lastFrameNs;
   private GuiGraphicsExtractor target;
   private int pass;

   public CrosshairModule() {
      super("crosshair", Category.PVP, false);
   }

   public void render(GuiGraphicsExtractor ctx, Minecraft mc) {
      if ((mc.options.getCameraType().isFirstPerson() || this.thirdPerson.get()) && !mc.getDebugOverlay().showDebugScreen()) {
         this.draw(ctx, ctx.guiWidth() / 2, ctx.guiHeight() / 2, this.updateSpread(mc));
      }
   }

   /** Smoothed dynamic gap in GUI pixels (0 when Dynamic is off). */
   private float updateSpread(Minecraft mc) {
      long now = System.nanoTime();
      float dt = this.lastFrameNs == 0L ? 0.0F : Math.min(0.1F, (now - this.lastFrameNs) / 1.0E9F);
      this.lastFrameNs = now;
      float target = 0.0F;
      if (this.dynamic.get() && mc.player != null) {
         float amount = this.dynamicAmount.getF();
         Vec3 v = mc.player.getDeltaMovement();
         double horizontal = Math.sqrt(v.x * v.x + v.z * v.z);
         target = (float)Math.min(1.0, horizontal / 0.28) * amount;
         if (!mc.player.onGround()) {
            target += amount * 0.6F;
         }
         if (CpsCounter.sinceLeftNs() < 160_000_000L) {
            target += amount * 0.5F;
         }
         if (mc.player.isShiftKeyDown()) {
            target *= 0.5F;
         }
         target = Math.min(target, amount * 1.5F);
      }
      this.spread += (target - this.spread) * (1.0F - (float)Math.exp(-dt * 14.0F));
      if (Math.abs(target - this.spread) < 0.02F) {
         this.spread = target;
      }
      return this.spread;
   }

   /** Draws the crosshair centred on (cx, cy). spread = extra gap in pixels (dynamic mode / editor preview). */
   public void draw(GuiGraphicsExtractor ctx, int cx, int cy, float spread) {
      this.target = ctx;
      // outlines first, fills second: overlapping outlines never cover a neighbouring arm
      if (this.outline.get()) {
         this.pass = 0;
         this.shape(cx, cy, spread);
      }
      this.pass = 1;
      this.shape(cx, cy, spread);
      this.target = null;
   }

   private void shape(int cx, int cy, float spread) {
      int s = this.size.getI();
      int g = this.gap.getI() + Math.round(spread);
      int t = this.thickness.getI();
      int lo = t / 2;
      int hi = t - lo;
      switch (this.style.get()) {
         case "circle": {
            int r = s + g;
            int steps = Math.max(24, r * 7);
            for (int i = 0; i < steps; i++) {
               double a = Math.PI * 2.0 * i / steps;
               int x = cx + (int)Math.round(Math.cos(a) * r);
               int y = cy + (int)Math.round(Math.sin(a) * r);
               this.rect(x - lo, y - lo, x + hi, y + hi);
            }
            break;
         }
         case "dot":
            this.rect(cx - lo - 1, cy - lo - 1, cx + hi + 1, cy + hi + 1);
            break;
         case "xshape":
            for (int i = g; i < g + s; i++) {
               this.rect(cx + i - lo, cy + i - lo, cx + i + hi, cy + i + hi);
               this.rect(cx - i - lo, cy + i - lo, cx - i + hi, cy + i + hi);
               this.rect(cx + i - lo, cy - i - lo, cx + i + hi, cy - i + hi);
               this.rect(cx - i - lo, cy - i - lo, cx - i + hi, cy - i + hi);
            }
            break;
         case "chevron":
            for (int i = g; i < g + s; i++) {
               this.rect(cx + i - lo, cy + i - lo, cx + i + hi, cy + i + hi);
               this.rect(cx - i - lo, cy + i - lo, cx - i + hi, cy + i + hi);
            }
            break;
         case "square": {
            int r = g + s / 2 + 1;
            this.rect(cx - r - lo, cy - r - lo, cx + r + hi, cy - r + hi);
            this.rect(cx - r - lo, cy + r - lo, cx + r + hi, cy + r + hi);
            this.rect(cx - r - lo, cy - r + hi, cx - r + hi, cy + r - lo);
            this.rect(cx + r - lo, cy - r + hi, cx + r + hi, cy + r - lo);
            break;
         }
         default: {
            if (!this.style.is("tshape")) {
               this.rect(cx - lo, cy - g - s, cx + hi, cy - g);
            }
            this.rect(cx - lo, cy + g + hi, cx + hi, cy + g + hi + s);
            this.rect(cx - g - s, cy - lo, cx - g, cy + hi);
            this.rect(cx + g + hi, cy - lo, cx + g + hi + s, cy + hi);
         }
      }

      if (this.dot.get() && !this.style.is("dot")) {
         this.rect(cx - lo, cy - lo, cx + hi, cy + hi);
      }
   }

   private void rect(int x1, int y1, int x2, int y2) {
      if (this.pass == 0) {
         int w = this.outlineWidth.getI();
         int a = Math.round(this.outlineOpacity.getF() * 2.55F);
         this.target.fill(x1 - w, y1 - w, x2 + w, y2 + w, a << 24 | this.outlineColor.get() & 0xFFFFFF);
      } else {
         this.target.fill(x1, y1, x2, y2, this.color.get());
      }
   }
}
