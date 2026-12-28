package com.astralclient.gui;

import java.util.List;
import net.minecraft.client.font.TextRenderer;

/**
 * 1.8.9 stand-in for the 1.21.11 {@code Font}: measuring and drawing go through one TextRenderer (the smooth Astral UI
 * font when it is on), so widths always match what is drawn. Wrapped lines are plain Strings (FormattedCharSequence).
 */
public final class Font {
   public final TextRenderer tr;
   public final int lineHeight = 9;

   public Font(TextRenderer tr) {
      this.tr = tr;
   }

   public int width(String s) {
      return s == null ? 0 : this.tr.getStringWidth(s);
   }

   public int width(Component c) {
      return c == null ? 0 : this.tr.getStringWidth(c.getString());
   }

   public String plainSubstrByWidth(String s, int w) {
      return s == null ? "" : this.tr.trimToWidth(s, Math.max(0, w));
   }

   public List<String> split(Component c, int w) {
      return this.tr.wrapLines(c.getString(), Math.max(1, w));
   }

   public List<String> split(String s, int w) {
      return this.tr.wrapLines(s, Math.max(1, w));
   }
}
