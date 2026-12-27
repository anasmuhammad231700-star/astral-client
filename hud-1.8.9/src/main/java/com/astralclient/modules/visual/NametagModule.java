package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.network.AstralBadges;
import com.astralclient.network.AstralNetwork;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.KeySetting;
import com.astralclient.setting.NumberSetting;
import com.astralclient.util.Gfx;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL11;

public class NametagModule extends Module {
    public static final KeyBinding KEY = new KeyBinding("key.astralclient.nametags", 0, "key.categories.astralclient");
    public final BoolSetting showOwn = this.add(new BoolSetting("showOwn", true));
    public final BoolSetting textShadow = this.add(new BoolSetting("shadow", false));
    public final NumberSetting bgOpacity = this.add(new NumberSetting("bgOpacity", 25.0, 0.0, 100.0, 5.0).suffix("%"));
    public final BoolSetting logo = this.add(new BoolSetting("astralLogo", true));
    public final KeySetting key = this.add(new KeySetting("toggleKey", KEY));
    public boolean hidden;
    private static final Identifier BADGE = new Identifier("astralclient", "textures/gui/nametag_logo.png");
    private static final Identifier FOUNDER_BADGE = new Identifier("astralclient", "textures/gui/nametag_founder.png");
    /** v1.4 rank badges: white Astral mark tinted per rank; founder variant with a soft halo. */
    private static final Identifier RANK_BADGE = new Identifier("astralclient", "textures/gui/badge.png");
    private static final Identifier RANK_BADGE_GLOW = new Identifier("astralclient", "textures/gui/badge_glow.png");
    /** Tab list: decorated name string -> player UUID (the string carries 3 leading spaces where the badge is drawn). */
    private static final java.util.Map<String, java.util.UUID> TAB = new java.util.concurrent.ConcurrentHashMap<String, java.util.UUID>();
    private static final String TAB_PAD = "   ";
    /** Astral Client founder rank, bound to the Mojang account UUID (cannot be claimed by name). */
    private static final java.util.UUID FOUNDER = java.util.UUID.fromString("72856044-1678-48e8-b44f-d14baabff204");

    public static boolean isFounder(Entity e) {
        return e instanceof PlayerEntity && FOUNDER.equals(e.getUuid());
    }

    /** Champagne-gold shimmer: a soft highlight sweeps across the name every ~2.4 s. */
    private static int founderColor(int i, int n) {
        double t = (System.currentTimeMillis() % 2400L) / 2400.0;
        double pos = n <= 1 ? 0.5 : (double) i / (n - 1);
        double dist = Math.abs(pos - (t * 1.6 - 0.3));
        double hi = Math.max(0.0, 1.0 - dist * 4.0);
        int r = (int) (232 + (255 - 232) * hi), g = (int) (176 + (241 - 176) * hi), b = (int) (74 + (204 - 74) * hi);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    public NametagModule() {
        super("nametag", Category.VISUAL, true);
    }

    @Override
    public boolean tickAlways() {
        return true;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        while (KEY.wasPressed()) {
            if (this.isEnabled()) {
                this.hidden = !this.hidden;
            }
        }
    }

    public boolean hasLogo(Entity e) {
        if (this.logo.get() && e instanceof PlayerEntity) {
            MinecraftClient mc = MinecraftClient.getInstance();
            return e == mc.player || isFounder(e) ? true : AstralNetwork.isAstralUser(e.getUuid());
        } else {
            return false;
        }
    }

    private boolean tabBadge(java.util.UUID id) {
        if (!this.logo.get() || id == null) {
            return false;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null && id.equals(mc.player.getUuid())) {
            return true;
        }
        return AstralNetwork.isAstralUser(id) || AstralBadges.FOUNDER_UUID.equals(AstralBadges.key(id));
    }

    /** Tab list (width pass and draw pass): reserves room for the badge in front of the name. */
    public String tabName(net.minecraft.client.network.PlayerListEntry entry, String name) {
        try {
            java.util.UUID id = entry == null || entry.getProfile() == null ? null : entry.getProfile().getId();
            if (name == null || !this.tabBadge(id)) {
                return name;
            }
            String out = TAB_PAD + name;
            if (TAB.size() > 600) {
                TAB.clear();
            }
            TAB.put(out, id);
            return out;
        } catch (Throwable t) {
            return name;
        }
    }

    /** Tab list draw pass: draws the badge in the reserved space (spectator names come with a leading italic code). */
    public static void drawTabBadge(String s, float x, float y) {
        if (s == null || s.length() < 4) {
            return;
        }
        String k = s.startsWith("\u00a7o") ? s.substring(2) : s;
        if (!k.startsWith(TAB_PAD)) {
            return;
        }
        java.util.UUID id = TAB.get(k);
        if (id == null) {
            return;
        }
        drawBadge(id, x + 4.0F, y + 3.5F, 1.0F);
    }
    public void render(Entity entity, String text, double x, double y, double z, int maxDistance, EntityRenderDispatcher erd, TextRenderer tr) {
        if (!this.hidden) {
            double d = entity.squaredDistanceTo(erd.field_11098);
            if (!(d > maxDistance * maxDistance)) {
                boolean founder = isFounder(entity);
                boolean star = this.hasLogo(entity);
                float scale = 0.02666667F;
                GlStateManager.pushMatrix();
                GlStateManager.translate((float)x + 0.0F, (float)y + entity.height + 0.5F, (float)z);
                GL11.glNormal3f(0.0F, 1.0F, 0.0F);
                GlStateManager.rotate(-erd.yaw, 0.0F, 1.0F, 0.0F);
                GlStateManager.rotate(erd.pitch, 1.0F, 0.0F, 0.0F);
                GlStateManager.scale(-scale, -scale, scale);
                GlStateManager.disableLighting();
                GlStateManager.depthMask(false);
                GlStateManager.disableDepthTest();
                GlStateManager.enableBlend();
                GlStateManager.blendFuncSeparate(770, 771, 1, 0);
                int off = "deadmau5".equals(text) ? -10 : 0;
                int starW = star ? 10 : 0;
                int tw = tr.getStringWidth(text);
                int half = (tw + starW) / 2;
                float bg = (float)(this.bgOpacity.get() / 100.0);
                Tessellator t = Tessellator.getInstance();
                BufferBuilder b = t.getBuffer();
                GlStateManager.disableTexture();
                if (bg > 0.0F) {
                    b.begin(7, VertexFormats.POSITION_COLOR);
                    b.vertex(-half - 1, -1 + off, 0.0).color(0.0F, 0.0F, 0.0F, bg).next();
                    b.vertex(-half - 1, 8 + off, 0.0).color(0.0F, 0.0F, 0.0F, bg).next();
                    b.vertex(half + 1, 8 + off, 0.0).color(0.0F, 0.0F, 0.0F, bg).next();
                    b.vertex(half + 1, -1 + off, 0.0).color(0.0F, 0.0F, 0.0F, bg).next();
                    t.draw();
                }
                if (founder) {
                    // thin gold rule under the tag
                    b.begin(7, VertexFormats.POSITION_COLOR);
                    b.vertex(-half - 1, 8 + off, 0.0).color(0.91F, 0.69F, 0.29F, 0.9F).next();
                    b.vertex(-half - 1, 8.6 + off, 0.0).color(0.91F, 0.69F, 0.29F, 0.9F).next();
                    b.vertex(half + 1, 8.6 + off, 0.0).color(1.0F, 0.9F, 0.6F, 0.9F).next();
                    b.vertex(half + 1, 8 + off, 0.0).color(1.0F, 0.9F, 0.6F, 0.9F).next();
                    t.draw();
                }

                GlStateManager.enableTexture();
                int tx = -half + starW;
                boolean sh = this.textShadow.get();
                tr.draw(text, tx, off, 553648127, false);
                if (star) {
                    drawBadge(entity.getUuid(), -half + 4, off + 3.5F, 0.25F);
                }

                GlStateManager.enableDepthTest();
                GlStateManager.depthMask(true);
                if (founder && text.indexOf('\u00a7') < 0) {
                    float cx = tx;
                    int n = text.length();
                    for (int i = 0; i < n; i++) {
                        String ch = String.valueOf(text.charAt(i));
                        tr.draw(ch, (int) cx, off, founderColor(i, n), sh);
                        cx += tr.getStringWidth(ch);
                    }
                } else {
                    tr.draw(text, tx, off, -1, sh);
                }
                if (star) {
                    drawBadge(entity.getUuid(), -half + 4, off + 3.5F, 1.0F);
                }

                GlStateManager.enableLighting();
                GlStateManager.disableBlend();
                GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                GlStateManager.popMatrix();
            }
        }
    }

    /** Rank badge centred on (cx, cy), 8x8, tinted with the rank colour; alpha for the see-through pass. */
    public static void drawBadge(java.util.UUID id, float cx, float cy, float alpha) {
        AstralBadges.Rank r = AstralBadges.rankOf(id);
        int c = AstralBadges.color(r);
        boolean glow = r == AstralBadges.Rank.FOUNDER;
        int size = glow ? 10 : 8;
        Gfx.flush();
        MinecraftClient.getInstance().getTextureManager().bindTexture(glow ? RANK_BADGE_GLOW : RANK_BADGE);
        GL11.glTexParameteri(3553, 10241, 9729);
        GL11.glTexParameteri(3553, 10240, 9729);
        GlStateManager.enableTexture();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(((c >> 16) & 255) / 255.0F, ((c >> 8) & 255) / 255.0F, (c & 255) / 255.0F, alpha);
        int x = Math.round(cx - size / 2.0F), y = Math.round(cy - size / 2.0F);
        net.minecraft.client.gui.DrawableHelper.drawTexture(x, y, 0.0F, 0.0F, size, size, (float) size, (float) size);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
