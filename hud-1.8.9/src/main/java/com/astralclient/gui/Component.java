package com.astralclient.gui;

import net.minecraft.client.resource.language.I18n;

/**
 * 1.8.9 stand-in for the 1.21.11 {@code Component} used by the shared Astral menu code: an already translated, immutable
 * label. Semibold is carried as the "\u00a7l" code the smooth UI font (util/AstralFont) understands.
 */
public final class Component {
   private final String text;

   private Component(String text) {
      this.text = text == null ? "" : text;
   }

   public static Component literal(String s) {
      return new Component(s);
   }

   public static Component translatable(String key, Object... args) {
      return new Component(I18n.translate(key, args));
   }

   public static Component empty() {
      return new Component("");
   }

   public Component append(Component c) {
      return new Component(this.text + c.text);
   }

   public Component append(String s) {
      return new Component(this.text + s);
   }

   public Component withStyle(ChatFormatting f) {
      return f == ChatFormatting.BOLD ? new Component("\u00a7l" + this.text) : this;
   }

   public Component copy() {
      return this;
   }

   public String getString() {
      return this.text;
   }

   @Override
   public String toString() {
      return this.text;
   }
}
