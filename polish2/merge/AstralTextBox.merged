package com.astralclient.screen;

import com.astralclient.util.Ui;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.StringUtil;

public class AstralTextBox {
   public int x;
   public int y;
   public int w;
   public int h;
   private String text = "";
   private final String placeholder;
   private final int maxLength;
   private final String icon;
   private Consumer<String> onChange;
   public boolean focused;
   /** line icon (Ui.I_*) drawn at the left instead of a text glyph; -1 = none */
   public int iconId = -1;
   /** space kept free at the right edge (e.g. for a clear button drawn by the owner) */
   public int padRight;
   /** secrets (API keys): shown as dots + last 4 characters unless the field is focused */
   public boolean masked;
   private String maskFor;
   private String mask = "";
   private float focusAnim;
   private float hoverAnim;
   private int phFor = Integer.MIN_VALUE;
   private String phShown = "";
   private String shownFor;
   private int shownAvail = Integer.MIN_VALUE;
   private String shown = "";

   public AstralTextBox(String placeholder, int maxLength, String icon) {
      this.placeholder = placeholder;
      this.maxLength = maxLength;
      this.icon = icon;
   }

   public AstralTextBox onChange(Consumer<String> c) {
      this.onChange = c;
      return this;
   }

   public String getText() {
      return this.text;
   }

   public void setText(String s) {
      if (s == null) {
         s = "";
      }

      if (s.length() > this.maxLength) {
         s = s.substring(0, this.maxLength);
      }

      if (!s.equals(this.text)) {
         this.text = s;
         if (this.onChange != null) {
            this.onChange.accept(s);
         }
      }
   }

   public boolean contains(double mx, double my) {
      return Ui.inside(mx, my, this.x, this.y, this.w, this.h);
   }

   public void render(GuiGraphicsExtractor ctx, Font tr, int mx, int my, float dt) {
      // ~160 ms ease-out (design system motion)
      float k = Math.min(1.0F, dt * 18.0F);
      boolean hov = this.contains(mx, my);
      this.focusAnim = this.focusAnim + ((this.focused ? 1.0F : 0.0F) - this.focusAnim) * k;
      this.hoverAnim = this.hoverAnim + ((hov ? 1.0F : 0.0F) - this.hoverAnim) * k;
      Ui.field(ctx, this.x, this.y, this.w, this.h, this.hoverAnim, this.focusAnim);
      int ty = this.y + (this.h - 8) / 2 + 1;
      int tx = this.x + 6;
      if (this.iconId >= 0) {
         Ui.icon(ctx, this.iconId, tx, this.y + (this.h - 9) / 2.0F, 9.0F, Ui.lerp(Ui.lerp(Ui.DS_FAINT, Ui.DS_MUTED, this.hoverAnim), Ui.accent(), this.focusAnim));
         tx += 14;
      } else if (this.icon != null) {
         Ui.text(ctx, tr, this.icon, tx, ty, Ui.lerp(Ui.DS_FAINT, Ui.accent(), this.focusAnim), false);
         tx += tr.width(this.icon) + 4;
      }

      int avail = this.x + this.w - 6 - this.padRight - tx;
      if (this.text.isEmpty() && !this.focused) {
         if (!this.placeholder.isEmpty()) {
            if (this.phFor != avail) {
               this.phFor = avail;
               this.phShown = tr.plainSubstrByWidth(this.placeholder, Math.max(0, avail));
            }

            Ui.text(ctx, tr, this.phShown, tx, ty, Ui.DS_FAINT, false);
         }
      } else {
         String src = this.text;
         boolean useMask = this.masked && !this.focused;
         if (useMask) {
            if (this.maskFor != this.text) {
               this.maskFor = this.text;
               int n = this.text.length();
               StringBuilder b = new StringBuilder();
               for (int i = 0; i < Math.min(12, Math.max(0, n - 4)); i++) {
                  b.append('\u2022');
               }
               b.append(n > 4 ? this.text.substring(n - 4) : "");
               this.mask = b.toString();
            }

            src = this.mask;
         }

         // tail that fits, recomputed only when the text or the width changes (no per-frame substrings)
         if (this.shownFor != src || this.shownAvail != avail) {
            this.shownFor = src;
            this.shownAvail = avail;
            String shown = src;
            while (tr.width(shown) > avail - 4 && !shown.isEmpty()) {
               shown = shown.substring(1);
            }

            this.shown = shown;
         }

         int end = Ui.text(ctx, tr, this.shown, tx, ty, Ui.DS_TEXT, false);
         if (this.focused && System.currentTimeMillis() / 500L % 2L == 0L) {
            ctx.fill(end + 1, this.y + (this.h - 10) / 2, end + 2, this.y + (this.h - 10) / 2 + 10, Ui.a(Ui.accent()));
         }
      }
   }

   public boolean charTyped(char chr) {
      if (!this.focused) {
         return false;
      } else if (!StringUtil.isAllowedChatCharacter(chr)) {
         return true;
      } else {
         this.setText(this.text + chr);
         return true;
      }
   }

   public boolean keyPressed(int key) {
      if (!this.focused) {
         return false;
      } else {
         switch (key) {
            case 86:
               if (net.minecraft.client.Minecraft.getInstance().hasControlDown()) {
                  String clip = Minecraft.getInstance().keyboardHandler.getClipboard();
                  if (clip != null) {
                     this.setText(this.text + StringUtil.filterText(clip.replace('\n', ' ')));
                  }

                  return true;
               }
            default:
               return key != 258;
            case 256:
            case 257:
            case 335:
               this.focused = false;
               return true;
            case 259:
               if (!this.text.isEmpty()) {
                  if (net.minecraft.client.Minecraft.getInstance().hasControlDown()) {
                     String t = this.text.stripTrailing();
                     int i = t.lastIndexOf(32);
                     this.setText(i < 0 ? "" : t.substring(0, i + 1));
                  } else {
                     this.setText(this.text.substring(0, this.text.length() - 1));
                  }
               }

               return true;
         }
      }
   }
}
