package com.astralclient.cosmetics;

public enum Emote {
   WAVE("wave", "✋", 2.4F, false),
   DAB("dab", "✦", 1.8F, false),
   CLAP("clap", "✺", 2.6F, false),
   TPOSE("tpose", "T", 3.0F, false),
   DANCE("dance", "♫", 8.0F, true),
   BOW("bow", "❀", 2.2F, false),
   // Astral Collection (COSMETICS_SPEC.md 7)
   FACEPALM("facepalm", "\u2639", 2.6F, false),
   VICTORY("victory", "\u270c", 2.8F, false),
   SALUTE("salute", "\u2691", 2.5F, false),
   SHRUG("shrug", "\u00af", 2.2F, false),
   THINK("think", "?", 3.2F, false),
   CHEER("cheer", "\u2605", 3.0F, false);

   public final String id;
   public final String glyph;
   public final float duration;
   public final boolean loop;

   private Emote(String id, String glyph, float duration, boolean loop) {
      this.id = id;
      this.glyph = glyph;
      this.duration = duration;
      this.loop = loop;
   }

   public String nameKey() {
      return "astralclient.emote." + this.id;
   }
}
