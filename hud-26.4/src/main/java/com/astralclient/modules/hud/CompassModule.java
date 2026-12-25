package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ColorSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

public class CompassModule extends HudModule {
   private static final String[] LABELS = new String[]{"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
   private final BoolSetting showDegrees = this.add(new BoolSetting("showDegrees", true));
   private final ColorSetting accent = this.add(new ColorSetting("accentColor", -8588289));
   private int lastDeg = -1;
   private String degText = "0";

   public CompassModule() {
      super("compass", Category.HUD, false, 1, 0, 0, 0, true);
      this.updateInterval = 50;
      this.width = 180;
      this.height = 22;
   }

   @Override
   protected void refresh(Minecraft mc) {
      this.width = 180;
      this.height = this.showDegrees.get() ? 22 : 13;
   }

   @Override
   public void render(GuiGraphicsExtractor ctx, Font tr, Minecraft mc) {
      if (mc.player != null) {
         float yaw = mc.player.getViewYRot(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
         float heading = Mth.positiveModulo(yaw + 180.0F, 360.0F);
         int cx = this.width / 2;
         float ppd = this.width / 180.0F;

         for (int a = 0; a < 360; a += 15) {
            float rel = Mth.wrapDegrees(a - heading);
            if (!(rel < -88.0F) && !(rel > 88.0F)) {
               int x = cx + Math.round(rel * ppd);
               if (a % 45 == 0) {
                  String l = LABELS[a / 45];
                  int c = a % 90 == 0 ? this.color.get() : -4606762;
                  this.text(ctx, tr, l, x - tr.width(l) / 2, 3, c);
               } else {
                  ctx.fill(x, 5, x + 1, 9, -1426063361);
               }
            }
         }

         ctx.fill(cx, 0, cx + 1, 12, this.accent.get());
         if (this.showDegrees.get()) {
            int d = Math.round(heading) % 360;
            if (d != this.lastDeg) {
               this.lastDeg = d;
               this.degText = String.valueOf(d);
            }

            this.text(ctx, tr, this.degText, cx - tr.width(this.degText) / 2, 13, this.accent.get());
         }
      }
   }
}
