package com.astralclient.util;

import com.astralclient.config.ClientSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GlyphSource;
import net.minecraft.client.gui.font.glyphs.EffectGlyph;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

/**
 * Smooth UI font for the Astral menus only (Inter, SIL OFL, assets/astralclient/font).
 * <p>
 * A {@link Font} whose default font resolves to {@code astralclient:ui_N} (Inter Medium) and whose
 * {@link #SEMIBOLD} font resolves to {@code astralclient:ui_semibold_N}. Vanilla font textures are sampled
 * NEAREST, so N (the TTF oversample, 1..6) follows the real pixels per menu unit ({@link #setPixelScale}):
 * glyphs are rasterised at exactly the size they appear on screen. Layout code measures with this same Font,
 * so widths always match what is drawn. Everything else in the game keeps the vanilla font.
 */
public final class UiFont {
   private static final FontDescription.Resource[] REGULAR = new FontDescription.Resource[7];
   private static final FontDescription.Resource[] SEMI = new FontDescription.Resource[7];
   /** Semibold weight for titles; resolves to the matching pixel scale inside a smooth-font screen. */
   public static final FontDescription.Resource SEMIBOLD = res("ui_semibold");
   private static int px = 2;
   private static Font font;

   static {
      for (int i = 1; i <= 6; i++) {
         REGULAR[i] = res("ui_" + i);
         SEMI[i] = res("ui_semibold_" + i);
      }
   }

   private UiFont() {
   }

   private static FontDescription.Resource res(String path) {
      return new FontDescription.Resource(Identifier.fromNamespaceAndPath("astralclient", path));
   }

   public static boolean enabled() {
      return ClientSettings.smoothFont.get();
   }

   /** The font a menu screen is built with: the smooth UI font, or vanilla when "Smooth menu font" is off. */
   public static Font forScreen() {
      Minecraft mc = Minecraft.getInstance();
      if (!enabled()) {
         return mc.font;
      }

      if (font == null) {
         final Font.Provider base = mc.font.provider;
         font = new Font(new Font.Provider() {
            @Override
            public GlyphSource glyphs(FontDescription d) {
               if (FontDescription.DEFAULT.equals(d)) {
                  return base.glyphs(REGULAR[px]);
               }

               return base.glyphs(SEMIBOLD.equals(d) ? SEMI[px] : d);
            }

            @Override
            public EffectGlyph effect() {
               return base.effect();
            }
         });
      }

      return font;
   }

   /** Real screen pixels per menu unit; picks the glyph raster size (rounded, 1..6). */
   public static void setPixelScale(float pixelsPerUnit) {
      px = Math.max(1, Math.min(6, Math.round(pixelsPerUnit)));
   }

   /** Real screen pixels per menu unit, rounded (1..6), as last set by the open menu screen. */
   public static int pixelScale() {
      return px;
   }

   /** Title text in the semibold weight (plain text when the smooth font is off). */
   public static MutableComponent semi(String s) {
      MutableComponent c = Component.literal(s);
      return enabled() ? c.withStyle(st -> st.withFont(SEMIBOLD)) : c;
   }

   public static MutableComponent semi(Component s) {
      MutableComponent c = s.copy();
      return enabled() ? c.withStyle(st -> st.withFont(SEMIBOLD)) : c;
   }
}
