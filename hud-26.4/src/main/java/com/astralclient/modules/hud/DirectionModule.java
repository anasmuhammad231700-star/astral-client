package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

public class DirectionModule extends HudModule {
   private static final String[] LABELS = new String[]{"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
   private static final String[] AXIS = new String[]{"+Z", "-X", "-Z", "+X"};
   private final NumberSetting stripWidth = this.add(new NumberSetting("stripWidth", 120.0, 60.0, 240.0, 10.0).suffix("px"));
   private final BoolSetting showAxis = this.add(new BoolSetting("showAxis", true));
   private final ColorSetting accent = this.add(new ColorSetting("accentColor", -41006));

   public DirectionModule() {
      super("direction", Category.HUD, false, 1, 0, 0, 26, true);
      this.updateInterval = 100;
   }

   @Override
   protected void refresh(Minecraft mc) {
      this.width = this.stripWidth.getI();
      this.height = this.showAxis.get() ? 21 : 12;
   }

   @Override
   public void render(GuiGraphicsExtractor ctx, Font tr, Minecraft mc) {
      if (mc.player != null) {
         float yaw = Mth.wrapDegrees(mc.player.getViewYRot(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)));
         float heading = Mth.positiveModulo(yaw, 360.0F);
         int w = this.width;
         int cx = w / 2;
         float span = 110.0F;
         float ppd = w / span;
         int base = this.color.get() & 16777215;

         for (int a = 0; a < 360; a += 15) {
            float rel = Mth.wrapDegrees(a - heading);
            if (!(Math.abs(rel) > span / 2.0F)) {
               int x = cx + Math.round(rel * ppd);
               float fade = 1.0F - Math.abs(rel) / (span / 2.0F);
               int alpha = (int)(255.0F * Math.min(1.0F, fade * 1.6F));
               if (alpha >= 8) {
                  if (a % 45 == 0) {
                     String l = LABELS[a / 45];
                     int c = (a % 90 == 0 ? base : 12170454) | alpha << 24;
                     this.text(ctx, tr, l, x - tr.width(l) / 2, 2, c);
                  } else {
                     ctx.fill(x, 4, x + 1, 8, alpha / 2 << 24 | 16777215);
                  }
               }
            }
         }

         int ac = this.accent.get();
         ctx.fill(cx - 2, 0, cx + 3, 1, ac);
         ctx.fill(cx - 1, 1, cx + 2, 2, ac);
         ctx.fill(cx, 2, cx + 1, 3, ac);
         if (this.showAxis.get()) {
            String s = Math.round(heading) % 360 + "°  " + AXIS[Math.floorMod(Math.round(heading / 90.0F), 4)];
            this.text(ctx, tr, s, cx - tr.width(s) / 2, 12, ac);
         }
      }
   }
}
