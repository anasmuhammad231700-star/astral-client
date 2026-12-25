package com.astralclient.module;

import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public abstract class HudModule extends Module {
   public static final int MARGIN = 2;
   public final NumberSetting x;
   public final NumberSetting y;
   public final NumberSetting anchorX;
   public final NumberSetting anchorY;
   public final NumberSetting scale;
   public final ColorSetting color;
   public final BoolSetting background;
   public final NumberSetting bgOpacity;
   public final BoolSetting shadow;
   protected int width = 40;
   protected int height = 12;
   protected int updateInterval = 200;
   private long lastUpdate;

   protected HudModule(String id, Category category, boolean def, int ax, int ay, int ox, int oy, boolean bgDefault) {
      super(id, category, def);
      this.anchorX = (NumberSetting)new NumberSetting("anchorX", ax, 0.0, 2.0, 1.0).hide();
      this.anchorY = (NumberSetting)new NumberSetting("anchorY", ay, 0.0, 2.0, 1.0).hide();
      this.x = (NumberSetting)new NumberSetting("x", ox, -4000.0, 4000.0, 0.0).hide();
      this.y = (NumberSetting)new NumberSetting("y", oy, -4000.0, 4000.0, 0.0).hide();
      this.settings.add(this.anchorX);
      this.settings.add(this.anchorY);
      this.settings.add(this.x);
      this.settings.add(this.y);
      this.scale = this.add(new NumberSetting("scale", 1.0, 0.5, 3.0, 0.05).suffix("x"));
      this.color = this.add(new ColorSetting("color", -1));
      this.background = this.add(new BoolSetting("background", bgDefault));
      this.bgOpacity = this.add(new NumberSetting("bgOpacity", 55.0, 0.0, 100.0, 5.0).suffix("%"));
      this.shadow = this.add(new BoolSetting("shadow", true));
      Runnable dirty = this::forceRefresh;
      this.scale.onChange = dirty;
   }

   public final void update(long now, Minecraft mc) {
      if (now - this.lastUpdate >= this.updateInterval) {
         this.lastUpdate = now;
         this.refresh(mc);
      }
   }

   public void forceRefresh() {
      this.lastUpdate = 0L;
   }

   protected abstract void refresh(Minecraft var1);

   public abstract void render(GuiGraphicsExtractor var1, Font var2, Minecraft var3);

   public boolean shouldRender(Minecraft mc) {
      return true;
   }

   public boolean drawsOwnBackground() {
      return false;
   }

   public int getWidth() {
      return this.width;
   }

   public int getHeight() {
      return this.height;
   }

   public float getScale() {
      return this.scale.getF();
   }

   public int bgColor() {
      int a = (int)(this.bgOpacity.get() * 2.55);
      return a << 24 | 460303;
   }

   protected void text(GuiGraphicsExtractor ctx, Font tr, String s, int x, int y, int color) {
      ctx.text(tr, s, x, y, color, this.shadowOn());
   }

   /** This module's shadow option AND the global "HUD text shadow" switch. */
   public boolean shadowOn() {
      return this.shadow.get() && com.astralclient.config.ClientSettings.hudShadow.get();
   }

   public int screenX(int sw) {
      float w = this.width * this.getScale();
      float off = (float)this.x.get();

      float px = switch (this.anchorX.getI()) {
         case 1 -> (sw - w) / 2.0F + off;
         case 2 -> sw - w - 2.0F - off;
         default -> 2.0F + off;
      };
      return Math.round(Math.max(0.0F, Math.min(sw - w, px)));
   }

   public int screenY(int sh) {
      float h = this.height * this.getScale();
      float off = (float)this.y.get();

      float py = switch (this.anchorY.getI()) {
         case 1 -> (sh - h) / 2.0F + off;
         case 2 -> sh - h - 2.0F - off;
         default -> 2.0F + off;
      };
      return Math.round(Math.max(0.0F, Math.min(sh - h, py)));
   }

   public void setScreenPos(float px, float py, int sw, int sh) {
      float w = this.width * this.getScale();
      float h = this.height * this.getScale();
      float cx = px + w / 2.0F;
      float cy = py + h / 2.0F;
      int ax = cx < sw / 3.0F ? 0 : (cx > sw * 2 / 3.0F ? 2 : 1);
      int ay = cy < sh / 3.0F ? 0 : (cy > sh * 2 / 3.0F ? 2 : 1);
      this.anchorX.setRaw(ax);
      this.anchorY.setRaw(ay);

      this.x.setRaw(switch (ax) {
         case 1 -> px - (sw - w) / 2.0F;
         case 2 -> sw - w - 2.0F - px;
         default -> px - 2.0F;
      });

      this.y.setRaw(switch (ay) {
         case 1 -> py - (sh - h) / 2.0F;
         case 2 -> sh - h - 2.0F - py;
         default -> py - 2.0F;
      });
   }

   public void resetPosition() {
      this.anchorX.reset();
      this.anchorY.reset();
      this.x.reset();
      this.y.reset();
      this.scale.reset();
   }
}
