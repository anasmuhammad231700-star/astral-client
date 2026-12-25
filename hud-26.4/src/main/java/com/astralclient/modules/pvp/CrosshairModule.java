package com.astralclient.modules.pvp;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.ModeSetting;
import com.astralclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class CrosshairModule extends Module {
   private final ModeSetting style = this.add(new ModeSetting("style", 0, "cross", "circle", "dot", "tshape", "xshape"));
   private final ColorSetting color = this.add(new ColorSetting("color", -1));
   private final NumberSetting size = this.add(new NumberSetting("size", 5.0, 1.0, 15.0, 1.0).suffix("px"));
   private final NumberSetting gap = this.add(new NumberSetting("gap", 2.0, 0.0, 8.0, 1.0).suffix("px"));
   private final NumberSetting thickness = this.add(new NumberSetting("thickness", 1.0, 1.0, 4.0, 1.0).suffix("px"));
   private final BoolSetting dot = this.add(new BoolSetting("dot", false));
   private final BoolSetting outline = this.add(new BoolSetting("outline", true));

   public CrosshairModule() {
      super("crosshair", Category.PVP, false);
   }

   public void render(GuiGraphicsExtractor ctx, Minecraft mc) {
      if (mc.options.getCameraType().isFirstPerson() && !mc.getDebugOverlay().showDebugScreen()) {
         int cx = ctx.guiWidth() / 2;
         int cy = ctx.guiHeight() / 2;
         int s = this.size.getI();
         int g = this.gap.getI();
         int t = this.thickness.getI();
         int c = this.color.get();
         int lo = t / 2;
         int hi = t - lo;
         String var11 = this.style.get();
         switch (var11) {
            case "circle":
               int r = s + g;

               for (int a = 0; a < 360; a += 10) {
                  double rad = Math.toRadians(a);
                  int x = cx + (int)Math.round(Math.cos(rad) * r);
                  int y = cy + (int)Math.round(Math.sin(rad) * r);
                  this.rect(ctx, x - lo, y - lo, x + hi, y + hi, c);
               }
               break;
            case "dot":
               this.rect(ctx, cx - lo - 1, cy - lo - 1, cx + hi + 1, cy + hi + 1, c);
               break;
            case "xshape":
               for (int i = g; i < g + s; i++) {
                  this.rect(ctx, cx + i - lo, cy + i - lo, cx + i + hi, cy + i + hi, c);
                  this.rect(ctx, cx - i - lo, cy + i - lo, cx - i + hi, cy + i + hi, c);
                  this.rect(ctx, cx + i - lo, cy - i - lo, cx + i + hi, cy - i + hi, c);
                  this.rect(ctx, cx - i - lo, cy - i - lo, cx - i + hi, cy - i + hi, c);
               }
               break;
            default:
               boolean top = !this.style.is("tshape");
               if (top) {
                  this.rect(ctx, cx - lo, cy - g - s, cx + hi, cy - g, c);
               }

               this.rect(ctx, cx - lo, cy + g + hi, cx + hi, cy + g + hi + s, c);
               this.rect(ctx, cx - g - s, cy - lo, cx - g, cy + hi, c);
               this.rect(ctx, cx + g + hi, cy - lo, cx + g + hi + s, cy + hi, c);
         }

         if (this.dot.get() && !this.style.is("dot")) {
            this.rect(ctx, cx - lo, cy - lo, cx + hi, cy + hi, c);
         }
      }
   }

   private void rect(GuiGraphicsExtractor ctx, int x1, int y1, int x2, int y2, int c) {
      if (this.outline.get()) {
         ctx.fill(x1 - 1, y1 - 1, x2 + 1, y2 + 1, -1073741824);
      }

      ctx.fill(x1, y1, x2, y2, c);
   }
}
