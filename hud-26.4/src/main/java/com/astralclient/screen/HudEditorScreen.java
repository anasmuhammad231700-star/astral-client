package com.astralclient.screen;

import com.astralclient.config.AstralConfig;
import com.astralclient.module.HudModule;
import com.astralclient.module.Modules;
import com.astralclient.render.HudRenderer;
import com.astralclient.util.Ui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class HudEditorScreen extends AstralScreen {
   private static final int SNAP = 4;
   private final Screen parent;
   private HudModule dragging;
   private double offX;
   private double offY;
   private int guideX = -1;
   private int guideY = -1;
   /** Right-Shift hub (like Lunar): the HUD editor with a MODS button in the middle. */
   private final boolean hub;
   private Component modsLabel;
   private Component bugLabel;
   private Component brandLabel;
   private String clientWord = "";
   private Ui.Spaced clientWordS;
   private int hintW;
   private String hubHint = "";
   private Component resetLabel;
   private Component menuLabel;
   private Component doneLabel;
   private Component hintLabel;
   private final Runnable openModsAction = this::openMods;
   private final Runnable openBugAction = this::openBug;
   private int hubX;
   private int hubY;
   private int hubW;
   private int hubH;
   private final Runnable resetAction = this::resetAll;
   private final Runnable closeAction = this::onClose;
   private final Runnable doneAction = this::done;
   private int barBw = -1;
   private HudModule infoFor;
   private int infoPct = -1;
   private String infoText = "";

   public HudEditorScreen(Screen parent) {
      this(parent, false);
   }

   public HudEditorScreen(Screen parent, boolean hub) {
      super(Component.translatable("astralclient.editor.title"));
      this.parent = parent;
      this.hub = hub;
   }

   private void openMods() {
      HudRenderer.editing = false;
      this.dragging = null;
      AstralConfig.save();
      if (this.minecraft != null) {
         this.minecraft.gui.setScreen(new AstralMenuScreen(null));
      }
   }

   private void openBug() {
      HudRenderer.editing = false;
      this.dragging = null;
      AstralConfig.save();
      if (this.minecraft != null) {
         this.minecraft.gui.setScreen(new BugReportScreen(this));
      }
   }

   private void drawHub(GuiGraphicsExtractor ctx, int mx, int my) {
      int pw = 188;
      int ph = 100;
      int px = (this.width - pw) / 2;
      int py = (this.height - ph) / 2 - 10;
      this.hubX = px;
      this.hubY = py;
      this.hubW = pw;
      this.hubH = ph;
      Ui.panel(ctx, px, py, px + pw, py + ph, Ui.R_PANEL);
      int bw = this.font.width(this.brandLabel) + 6 + this.clientWordS.width;
      int bx = (this.width - bw - 20) / 2;
      int alphaC = Math.round(Math.min(1.0F, Ui.alpha) * 255.0F) << 24 | 0xFFFFFF;
      ctx.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, com.astralclient.AstralClient.LOGO, bx, py + 9, 0.0F, 0.0F, 14, 14, 14, 14, 14, 14, alphaC);
      int tx = Ui.text(ctx, this.font, this.brandLabel, bx + 20, py + 12, Ui.DS_TEXT, false);
      this.clientWordS.draw(ctx, this.font, tx + 6, py + 12, Ui.DS_FAINT);
      Ui.divider(ctx, px + 1, px + pw - 1, py + 30);
      this.button(ctx, px + 12, py + 40, pw - 24, 24, this.modsLabel, true, mx, my, this.openModsAction);
      this.button(ctx, px + 12, py + 70, pw - 24, 18, this.bugLabel, false, mx, my, this.openBugAction);
      int hw = this.font.width(this.hubHint);
      int hy = py + ph + 8;
      Ui.rrect(ctx, (this.width - hw) / 2 - 7, hy - 4, (this.width + hw) / 2 + 7, hy + 11, Ui.R_SMALL, 0xB3121318);
      Ui.centered(ctx, this.font, this.hubHint, this.width / 2, hy, Ui.DS_MUTED, false);
   }

   protected void init() {
      HudRenderer.editing = true;
      this.modsLabel = Component.translatable("astralclient.hub.mods").withStyle(net.minecraft.ChatFormatting.BOLD);
      this.bugLabel = Component.translatable("astralclient.menu.reportBug");
      this.brandLabel = Component.literal("ASTRAL").withStyle(net.minecraft.ChatFormatting.BOLD);
      this.clientWord = net.minecraft.client.resources.language.I18n.get("astralclient.menu.brand").toUpperCase(java.util.Locale.ROOT);
      this.clientWordS = new Ui.Spaced(this.font, this.clientWord, 1);
      this.hubHint = net.minecraft.client.resources.language.I18n.get("astralclient.hub.hint");
      if (this.font.width(this.hubHint) > this.width - 20) {
         this.hubHint = this.font.plainSubstrByWidth(this.hubHint, this.width - 30) + "…";
      }
      this.resetLabel = Component.translatable("astralclient.editor.reset");
      this.menuLabel = Component.translatable("astralclient.editor.modules");
      this.doneLabel = Component.translatable("astralclient.done");
      this.hintLabel = Component.translatable("astralclient.editor.hint");
      this.hintW = this.font.width(this.hintLabel);
      this.barBw = -1;

      for (HudModule m : Modules.HUD) {
         m.forceRefresh();
      }
   }

   /** "Name  120%" tag over the hovered module, rebuilt only when the module or its scale changes. */
   private String infoText(HudModule m) {
      int pct = Math.round(m.getScale() * 100.0F);
      if (m != this.infoFor || pct != this.infoPct) {
         this.infoFor = m;
         this.infoPct = pct;
         this.infoText = m.name() + "  " + pct + "%";
      }

      return this.infoText;
   }

   public void render(GuiGraphicsExtractor ctx, int mx, int my, float delta) {
      this.beginFrame();
      this.hits.clear();
      this.hubW = 0;
      int acc = Ui.accent();
      ctx.fill(0, 0, this.width, this.height, 0x400B0C10);
      int guide = Ui.withAlpha(acc, 0.16F);
      ctx.fill(this.width / 2, 0, this.width / 2 + 1, this.height, guide);
      ctx.fill(0, this.height / 2, this.width, this.height / 2 + 1, guide);
      if (this.minecraft != null) {
         HudRenderer.renderAll(ctx, this.minecraft, true);
         HudModule hover = this.dragging != null ? this.dragging : this.at(mx, my);

         for (HudModule m : Modules.HUD) {
            if (m.isEnabled()) {
               int x = m.screenX(this.width);
               int y = m.screenY(this.height);
               int w = Math.round(m.getWidth() * m.getScale());
               int h = Math.round(m.getHeight() * m.getScale());
               if (m == hover) {
                  ctx.fill(x - 1, y - 1, x + w + 1, y + h + 1, Ui.withAlpha(acc, 0.10F));
               }

               Ui.outline(ctx, x - 1, y - 1, x + w + 1, y + h + 1, m == hover ? acc : 0x40FFFFFF);
               if (m == hover) {
                  String info = this.infoText(m);
                  int iw = this.font.width(info) + 16;
                  int ty = y - 16 < 0 ? y + h + 4 : y - 16;
                  int tx0 = Math.max(2, Math.min(this.width - 2 - iw, x - 1));
                  Ui.rrect(ctx, tx0, ty, tx0 + iw, ty + 13, Ui.R_SMALL, 0xF0121318);
                  Ui.rborder(ctx, tx0, ty, tx0 + iw, ty + 13, Ui.R_SMALL, 1.0F, Ui.withAlpha(acc, 0.55F));
                  Ui.circle(ctx, tx0 + 6, ty + 6.5F, 2.0F, acc);
                  Ui.text(ctx, this.font, info, tx0 + 11, ty + 3, Ui.DS_TEXT, false);
               }
            }
         }

         if (this.dragging != null) {
            if (this.guideX >= 0) {
               ctx.fill(this.guideX, 0, this.guideX + 1, this.height, acc);
            }

            if (this.guideY >= 0) {
               ctx.fill(0, this.guideY, this.width, this.guideY + 1, acc);
            }
         }

         if (this.hub && this.dragging == null) {
            this.drawHub(ctx, mx, my);
         }

         // bottom toolbar. Wide screens: one row [hint | Reset  Mod menu  Done]; narrow ones: hint above the buttons.
         if (this.barBw < 0) {
            int lw = Math.max(this.font.width(this.resetLabel), Math.max(this.font.width(this.menuLabel), this.font.width(this.doneLabel)));
            this.barBw = Math.max(72, lw + 24);
         }

         int hw = this.hintW;
         int oneRow = 12 + hw + 13 + this.barBw * 3 + 12 + 6;
         if (oneRow <= this.width - 16) {
            int barW = oneRow;
            int x0 = (this.width - barW) / 2;
            int bh = 18;
            int y0 = this.height - 38;
            Ui.panel(ctx, x0, y0, x0 + barW, y0 + bh + 12, Ui.R_PANEL);
            Ui.text(ctx, this.font, this.hintLabel, x0 + 12, y0 + 6 + (bh - 8) / 2 + 1, Ui.DS_MUTED, false);
            int sep = x0 + 12 + hw + 6;
            ctx.fill(sep, y0 + 9, sep + 1, y0 + bh + 3, Ui.a(Ui.DS_BORDER_STRONG));
            int bx = sep + 7;
            int by = y0 + 6;
            this.button(ctx, bx, by, this.barBw, bh, this.resetLabel, false, mx, my, this.resetAction);
            this.button(ctx, bx + this.barBw + 6, by, this.barBw, bh, this.menuLabel, false, mx, my, this.hub ? this.openModsAction : this.closeAction);
            this.button(ctx, bx + (this.barBw + 6) * 2, by, this.barBw, bh, this.doneLabel, true, mx, my, this.doneAction);
         } else {
            int bw = Math.min(this.barBw, (this.width - 40) / 3);
            int total = bw * 3 + 12;
            int bx = (this.width - total) / 2;
            int by = this.height - 30;
            int panelW = Math.min(this.width - 8, Math.max(total, hw) + 20);
            float hs = Math.min(1.0F, (float)(panelW - 20) / Math.max(1, hw));
            int pxl = (this.width - panelW) / 2;
            Ui.panel(ctx, pxl, by - 22, pxl + panelW, by + 24, Ui.R_PANEL);
            ctx.pose().pushMatrix();
            ctx.pose().translate(this.width / 2.0F, by - 14);
            ctx.pose().scale(hs, hs);
            Ui.text(ctx, this.font, this.hintLabel, -hw / 2, 0, Ui.DS_MUTED, false);
            ctx.pose().popMatrix();
            this.button(ctx, bx, by, bw, 18, this.resetLabel, false, mx, my, this.resetAction);
            this.button(ctx, bx + bw + 6, by, bw, 18, this.menuLabel, false, mx, my, this.hub ? this.openModsAction : this.closeAction);
            this.button(ctx, bx + (bw + 6) * 2, by, bw, 18, this.doneLabel, true, mx, my, this.doneAction);
         }

         com.astralclient.util.Notice.render(ctx, this.font, this.width / 2, 8);
      }
   }

   @Override
   public boolean keyPressed(int key, int scanCode, int modifiers) {
      if (key == 256 || this.hub && this.dragging == null && this.currentKeyEvent() != null
         && com.astralclient.config.ClientSettings.MENU_KEY.matches(this.currentKeyEvent())) {
         if (this.hub) {
            this.done();
         } else {
            this.onClose();
         }

         return true;
      }

      return super.keyPressed(key, scanCode, modifiers);
   }

   private HudModule at(double mx, double my) {
      for (int i = Modules.HUD.size() - 1; i >= 0; i--) {
         HudModule m = Modules.HUD.get(i);
         if (m.isEnabled()) {
            int x = m.screenX(this.width);
            int y = m.screenY(this.height);
            int w = Math.round(m.getWidth() * m.getScale());
            int h = Math.round(m.getHeight() * m.getScale());
            if (Ui.inside(mx, my, x, y, Math.max(w, 4), Math.max(h, 4))) {
               return m;
            }
         }
      }

      return null;
   }

   private void resetAll() {
      for (HudModule m : Modules.HUD) {
         m.resetPosition();
         m.forceRefresh();
      }
   }

   private void done() {
      AstralConfig.save();
      HudRenderer.editing = false;
      if (this.minecraft != null) {
         this.minecraft.gui.setScreen(null);
      }
   }

   public boolean mouseClicked(double mx, double my, int button) {
      if (this.clickHits(mx, my, button)) {
         return true;
      } else if (this.hub && this.dragging == null && this.hubW > 0 && Ui.inside(mx, my, this.hubX, this.hubY, this.hubW, this.hubH)) {
         return true;
      } else {
         HudModule m = this.at(mx, my);
         if (m == null) {
            return false;
         } else if (button == 1) {
            HudRenderer.editing = false;
            AstralConfig.save();
            if (this.minecraft != null) {
               this.minecraft.gui.setScreen(new AstralMenuScreen(null, m));
            }

            return true;
         } else {
            if (button == 0) {
               this.dragging = m;
               this.offX = mx - m.screenX(this.width);
               this.offY = my - m.screenY(this.height);
            }

            return true;
         }
      }
   }

   public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
      if (this.dragging == null) {
         return false;
      } else {
         HudModule m = this.dragging;
         float w = m.getWidth() * m.getScale();
         float h = m.getHeight() * m.getScale();
         float nx = (float)(mx - this.offX);
         float ny = (float)(my - this.offY);
         this.guideX = -1;
         this.guideY = -1;
         float[] sx = snap(nx, w, 2.0F, this.width - 2, this.width / 2.0F);
         nx = sx[0];
         this.guideX = (int)sx[1];
         float[] sy = snap(ny, h, 2.0F, this.height - 2, this.height / 2.0F);
         ny = sy[0];
         this.guideY = (int)sy[1];

         for (HudModule o : Modules.HUD) {
            if (o != m && o.isEnabled()) {
               int ox = o.screenX(this.width);
               int oy = o.screenY(this.height);
               int ow = Math.round(o.getWidth() * o.getScale());
               int oh = Math.round(o.getHeight() * o.getScale());
               if (this.guideX < 0) {
                  if (Math.abs(nx - ox) < 4.0F) {
                     nx = ox;
                     this.guideX = ox;
                  } else if (Math.abs(nx + w - (ox + ow)) < 4.0F) {
                     nx = ox + ow - w;
                     this.guideX = ox + ow;
                  } else if (Math.abs(nx - (ox + ow)) < 4.0F) {
                     nx = ox + ow;
                     this.guideX = ox + ow;
                  }
               }

               if (this.guideY < 0) {
                  if (Math.abs(ny - (oy + oh)) < 4.0F) {
                     ny = oy + oh;
                     this.guideY = oy + oh;
                  } else if (Math.abs(ny + h - oy) < 4.0F) {
                     ny = oy - h;
                     this.guideY = oy;
                  } else if (Math.abs(ny - oy) < 4.0F) {
                     ny = oy;
                     this.guideY = oy;
                  }
               }
            }
         }

         nx = Math.max(2.0F, Math.min(this.width - 2 - w, nx));
         ny = Math.max(2.0F, Math.min(this.height - 2 - h, ny));
         m.setScreenPos(nx, ny, this.width, this.height);
         return true;
      }
   }

   private static float[] snap(float p, float size, float min, float max, float center) {
      if (Math.abs(p - min) < 4.0F) {
         return new float[]{min, min};
      } else if (Math.abs(p + size - max) < 4.0F) {
         return new float[]{max - size, max};
      } else {
         return Math.abs(p + size / 2.0F - center) < 4.0F ? new float[]{center - size / 2.0F, center} : new float[]{p, -1.0F};
      }
   }

   public boolean mouseReleased(double mx, double my, int button) {
      this.dragging = null;
      this.guideX = this.guideY = -1;
      return true;
   }

   public boolean mouseScrolled(double mx, double my, double h, double v) {
      HudModule m = this.at(mx, my);
      if (m != null && v != 0.0) {
         int cx = m.screenX(this.width);
         int cy = m.screenY(this.height);
         m.scale.set(m.scale.get() + (v > 0.0 ? 0.1 : -0.1));
         m.setScreenPos(cx, cy, this.width, this.height);
         return true;
      } else {
         return false;
      }
   }

   public void removed() {
      HudRenderer.editing = false;

      for (HudModule m : Modules.HUD) {
         m.forceRefresh();
      }

      AstralConfig.save();
   }

   @Override
   protected void finishClose() {
      this.onClose();
   }

   public void onClose() {
      HudRenderer.editing = false;
      AstralConfig.save();
      if (this.minecraft != null) {
         this.minecraft.gui.setScreen(this.parent);
      }
   }
}
