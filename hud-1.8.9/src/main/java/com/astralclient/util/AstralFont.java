package com.astralclient.util;

import com.astralclient.AstralClient;
import com.astralclient.module.Modules;
import com.mojang.blaze3d.platform.GlStateManager;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

/**
 * v1.1 home redesign: smooth UI font for the 1.8.9 Astral menus (Inter, SIL OFL, assets/astralclient/font).
 * <p>
 * A TextRenderer whose glyphs come from atlases rendered at runtime from the bundled TTF with Java2D (anti-aliased,
 * fractional metrics). One atlas per weight and per screen-pixel scale (1..6, {@link #setPixelScale}), so glyphs are
 * rasterised at exactly the size they appear and drawn 1:1, snapped to the pixel grid. Layout code measures with this
 * same renderer (float advances), so widths match what is drawn. "\u00a7l" switches to the semibold weight, colour
 * codes are honoured; characters the font lacks fall back to the vanilla renderer. Only the Astral menus use it; the HUD
 * and the rest of the game keep the vanilla font. If the TTF cannot be loaded the menus fall back to vanilla.
 */
public final class AstralFont extends TextRenderer {
    /** em size in menu units (matches the 1.21.11/26.4 TTF provider size) and the baseline below the draw y */
    private static final float SIZE = 8.5F;
    private static final float BASELINE = 7.0F;
    private static final int[] COLORS = new int[32];
    private static AstralFont instance;
    private static boolean failed;
    private static int px = 2;

    private final Font[] base = new Font[2];
    private final Atlas[][] atlases = new Atlas[2][7];
    /** advances in units at a reference size, per weight, for chars < 0x2200 (0 = not in the font) */
    private final float[][] adv = new float[2][0x2200];
    private final TextRenderer vanilla;

    static {
        for (int i = 0; i < 32; i++) {
            int j = (i >> 3 & 1) * 85;
            int r = (i >> 2 & 1) * 170 + j;
            int g = (i >> 1 & 1) * 170 + j;
            int b = (i & 1) * 170 + j;
            if (i == 6) {
                r += 85;
            }

            if (i >= 16) {
                r /= 4;
                g /= 4;
                b /= 4;
            }

            COLORS[i] = (r & 0xFF) << 16 | (g & 0xFF) << 8 | b & 0xFF;
        }
    }

    private AstralFont(MinecraftClient mc) throws IOException, FontFormatException {
        super(mc.options, new Identifier("textures/font/ascii.png"), mc.getTextureManager(), false);
        this.vanilla = mc.textRenderer;
        this.fontHeight = 9;
        this.base[0] = load(mc, "font/inter-medium.ttf");
        this.base[1] = load(mc, "font/inter-semibold.ttf");
        FontRenderContext frc = new FontRenderContext(null, true, true);
        for (int w = 0; w < 2; w++) {
            Font f = this.base[w].deriveFont(SIZE * 4.0F);
            for (int c = 32; c < this.adv[w].length; c++) {
                if (f.canDisplay((char)c) && !Character.isISOControl(c)) {
                    GlyphVector gv = f.createGlyphVector(frc, String.valueOf((char)c));
                    this.adv[w][c] = (float)gv.getGlyphMetrics(0).getAdvanceX() / 4.0F;
                }
            }
        }
    }

    private static Font load(MinecraftClient mc, String path) throws IOException, FontFormatException {
        try (InputStream in = mc.getResourceManager().getResource(new Identifier("astralclient", path)).getInputStream()) {
            return Font.createFont(Font.TRUETYPE_FONT, in);
        }
    }

    /** The renderer a menu screen uses: the smooth font, or vanilla when "Smooth menu font" is off or the TTF failed. */
    public static TextRenderer forScreen(MinecraftClient mc) {
        if (!Modules.CLIENT.smoothFont.get() || failed) {
            return mc.textRenderer;
        }

        if (instance == null) {
            try {
                instance = new AstralFont(mc);
            } catch (Throwable t) {
                failed = true;
                AstralClient.LOGGER.warn("Astral UI font unavailable, using the vanilla font: {}", t.toString());
                return mc.textRenderer;
            }
        }

        return instance;
    }

    /** Real screen pixels per menu unit (the open menu sets it every frame); picks the glyph raster size. */
    public static void setPixelScale(float pixelsPerUnit) {
        px = Math.max(1, Math.min(6, Math.round(pixelsPerUnit)));
    }

    // ------------------------------------------------------------------ metrics

    private float advance(int weight, char c) {
        if (c < this.adv[weight].length) {
            float a = this.adv[weight][c];
            if (a > 0.0F) {
                return a;
            }
        }

        return this.vanilla.getCharWidth(c);
    }

    /** Width of s in menu units, honouring colour / bold codes. */
    public float widthF(String s) {
        if (s == null || s.isEmpty()) {
            return 0.0F;
        }

        float w = 0.0F;
        int weight = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\u00a7' && i + 1 < s.length()) {
                weight = this.code(s.charAt(++i), weight);
                continue;
            }

            w += this.advance(weight, c);
        }

        return w;
    }

    private int code(char k, int weight) {
        k = Character.toLowerCase(k);
        if (k == 'l') {
            return 1;
        }

        if (k == 'r' || "0123456789abcdef".indexOf(k) >= 0) {
            return 0;
        }

        return weight;
    }

    @Override
    public int getStringWidth(String s) {
        return (int)Math.ceil(this.widthF(s) - 0.01F);
    }

    @Override
    public int getCharWidth(char c) {
        return Math.round(this.advance(0, c));
    }

    @Override
    public String trimToWidth(String s, int width) {
        return this.trimToWidth(s, width, false);
    }

    @Override
    public String trimToWidth(String s, int width, boolean backwards) {
        if (s == null) {
            return "";
        }

        float w = 0.0F;
        int weight = 0;
        StringBuilder sb = new StringBuilder();
        int n = s.length();
        for (int k = 0; k < n; k++) {
            int i = backwards ? n - 1 - k : k;
            char c = s.charAt(i);
            if (!backwards && c == '\u00a7' && i + 1 < n) {
                weight = this.code(s.charAt(i + 1), weight);
                sb.append(c).append(s.charAt(i + 1));
                k++;
                continue;
            }

            w += this.advance(weight, c);
            if (w > width + 0.01F) {
                break;
            }

            if (backwards) {
                sb.insert(0, c);
            } else {
                sb.append(c);
            }
        }

        return sb.toString();
    }

    @Override
    public List<String> wrapLines(String text, int width) {
        List<String> out = new ArrayList<>();
        if (text == null) {
            return out;
        }

        for (String para : text.split("\n", -1)) {
            String rest = para;
            while (this.widthF(rest) > width) {
                String head = this.trimToWidth(rest, width);
                int sp = head.lastIndexOf(' ');
                if (sp > 0) {
                    head = head.substring(0, sp);
                } else if (head.isEmpty()) {
                    head = rest.substring(0, 1);
                }

                out.add(head);
                rest = rest.substring(head.length()).trim();
            }

            out.add(rest);
        }

        return out;
    }

    @Override
    public int getHeightSplit(String text, int width) {
        return this.fontHeight * this.wrapLines(text, width).size();
    }

    @Override
    public void drawTrimmed(String text, int x, int y, int width, int color) {
        for (String line : this.wrapLines(text, width)) {
            this.draw(line, (float)x, (float)y, color, false);
            y += this.fontHeight;
        }
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public int drawWithShadow(String text, float x, float y, int color) {
        return this.draw(text, x, y, color, true);
    }

    @Override
    public int draw(String text, int x, int y, int color) {
        return this.draw(text, (float)x, (float)y, color, false);
    }

    @Override
    public int draw(String text, float x, float y, int color, boolean shadow) {
        if (text == null) {
            return 0;
        }

        if ((color & 0xFC000000) == 0) {
            color |= 0xFF000000;
        }

        if (shadow) {
            this.render(text, x + 1.0F / px, y + 1.0F / px, (color & 0xFCFCFC) >> 2 | color & 0xFF000000, true);
        }

        float end = this.render(text, x, y, color, false);
        return (int)Math.ceil(end) + (shadow ? 1 : 0);
    }

    private float render(String s, float x, float y, int color, boolean shadow) {
        int k = px;
        int weight = 0;
        int col = color;
        float cx = x;
        Atlas at = null;
        boolean open = false;
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\u00a7' && i + 1 < s.length()) {
                char code = Character.toLowerCase(s.charAt(++i));
                int idx = "0123456789abcdef".indexOf(code);
                if (idx >= 0) {
                    col = color & 0xFF000000 | COLORS[shadow ? idx + 16 : idx];
                    weight = 0;
                } else if (code == 'r') {
                    col = color;
                    weight = 0;
                } else if (code == 'l') {
                    weight = 1;
                }

                continue;
            }

            float a = this.advance(weight, c);
            if (c == ' ') {
                cx += a;
                continue;
            }

            Atlas want = this.atlas(weight, k);
            Atlas.G g = want == null ? null : want.glyph(c);
            if (g == null) {
                // not in the font: draw this one with the vanilla renderer
                if (open) {
                    t.draw();
                    open = false;
                }

                this.vanilla.draw(String.valueOf(c), cx, y, col, false);
                cx += a;
                continue;
            }

            if (want != at || !open) {
                if (open) {
                    t.draw();
                }

                at = want;
                GlStateManager.enableTexture();
                GlStateManager.enableBlend();
                GlStateManager.blendFuncSeparate(770, 771, 1, 0);
                GlStateManager.disableAlphaTest();
                GlStateManager.bindTexture(at.tex.getGlId());
                b.begin(7, VertexFormats.POSITION_TEXTURE_COLOR);
                open = true;
            }

            // snap the glyph origin to the pixel grid so the 1:1 raster stays crisp
            float gx = Math.round((cx + g.ox / k) * k) / (float)k;
            float gy = Math.round((y + BASELINE + g.oy / k) * k) / (float)k;
            float gw = g.w / (float)k;
            float gh = g.h / (float)k;
            int r = col >> 16 & 0xFF;
            int gg = col >> 8 & 0xFF;
            int bb = col & 0xFF;
            int al = col >>> 24;
            b.vertex(gx, gy + gh, 0.0).texture(g.u0, g.v1).color(r, gg, bb, al).next();
            b.vertex(gx + gw, gy + gh, 0.0).texture(g.u1, g.v1).color(r, gg, bb, al).next();
            b.vertex(gx + gw, gy, 0.0).texture(g.u1, g.v0).color(r, gg, bb, al).next();
            b.vertex(gx, gy, 0.0).texture(g.u0, g.v0).color(r, gg, bb, al).next();
            cx += a;
        }

        if (open) {
            t.draw();
        }

        GlStateManager.enableAlphaTest();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        return cx;
    }

    private Atlas atlas(int weight, int k) {
        Atlas a = this.atlases[weight][k];
        if (a == null) {
            try {
                a = new Atlas(this.base[weight].deriveFont(SIZE * k), this.adv[weight]);
            } catch (Throwable t) {
                AstralClient.LOGGER.warn("Astral UI font atlas failed: {}", t.toString());
                failed = true;
                return null;
            }

            this.atlases[weight][k] = a;
        }

        return a;
    }

    /** One weight at one pixel size: every displayable char < 0x2200 rendered white into one texture. */
    private static final class Atlas {
        final NativeImageBackedTexture tex;
        final G[] glyphs = new G[0x2200];

        static final class G {
            float u0;
            float v0;
            float u1;
            float v1;
            int w;
            int h;
            /** offset of the cell's top-left from the pen position on the baseline, in pixels */
            float ox;
            float oy;
        }

        Atlas(Font f, float[] adv) {
            FontRenderContext frc = new FontRenderContext(null, true, true);
            int pad = 2;
            int texW = 1024;
            List<int[]> cells = new ArrayList<>();
            List<Rectangle2D> bounds = new ArrayList<>();
            int x = 0;
            int y = 0;
            int rowH = 0;
            for (int c = 33; c < adv.length; c++) {
                if (adv[c] <= 0.0F) {
                    continue;
                }

                GlyphVector gv = f.createGlyphVector(frc, String.valueOf((char)c));
                Rectangle2D r = gv.getVisualBounds();
                if (r.isEmpty()) {
                    continue;
                }

                int w = (int)Math.ceil(r.getWidth()) + pad * 2 + 1;
                int h = (int)Math.ceil(r.getHeight()) + pad * 2 + 1;
                if (x + w > texW) {
                    x = 0;
                    y += rowH;
                    rowH = 0;
                }

                cells.add(new int[]{c, x, y, w, h});
                bounds.add(r);
                x += w;
                rowH = Math.max(rowH, h);
            }

            int texH = 1;
            while (texH < y + rowH) {
                texH <<= 1;
            }

            BufferedImage img = new BufferedImage(texW, texH, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = img.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setFont(f);
            g2.setColor(java.awt.Color.WHITE);
            for (int i = 0; i < cells.size(); i++) {
                int[] cell = cells.get(i);
                Rectangle2D r = bounds.get(i);
                // pen position inside the cell, on a whole pixel so the raster matches the snapped draw position
                int penX = cell[1] + pad - (int)Math.floor(r.getX());
                int penY = cell[2] + pad - (int)Math.floor(r.getY());
                g2.drawString(String.valueOf((char)cell[0]), penX, penY);
                G gl = new G();
                gl.w = cell[3];
                gl.h = cell[4];
                gl.u0 = cell[1] / (float)texW;
                gl.v0 = cell[2] / (float)texH;
                gl.u1 = (cell[1] + cell[3]) / (float)texW;
                gl.v1 = (cell[2] + cell[4]) / (float)texH;
                gl.ox = cell[1] - penX;
                gl.oy = cell[2] - penY;
                this.glyphs[cell[0]] = gl;
            }

            g2.dispose();
            this.tex = new NativeImageBackedTexture(img);
        }

        G glyph(char c) {
            return c < this.glyphs.length ? this.glyphs[c] : null;
        }
    }
}
