package com.astralclient.cosmetics;

import com.astralclient.AstralClient;
import com.astralclient.network.CosmeticsSync;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.ModeSetting;
import com.astralclient.setting.Setting;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.imageio.ImageIO;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;

public final class Cosmetics {
    /** Shipped capes first (order kept for old configs), then the Astral Collection (COSMETICS_SPEC.md section 2). */
    public static final String[] CAPES = new String[]{
        "none", "starry", "nebula", "aurora", "violet", "logo", "italia", "synthwave",
        "eclipse", "comet_trail", "royal_crest", "ember", "glacier", "sakura_night", "circuit", "astral_monogram",
        "comet_trail_animated", "ember_animated",
        "midnight_tide", "solar_flare", "emerald_rune", "frost_star"
    };
    private static final Identifier[] TEX = new Identifier[CAPES.length];
    /** Animated strips (spec 2.1): frame count, frametime in ticks, static fallback cape while the frames are not ready. */
    private static final String[] ANIM_IDS = new String[]{"comet_trail_animated", "ember_animated"};
    private static final int[] ANIM_FRAMES = new int[]{12, 10};
    private static final int ANIM_FRAMETIME = 2;
    private static final String[] ANIM_FALLBACK = new String[]{"comet_trail", "ember"};
    private static final Identifier[][] ANIM_TEX = new Identifier[ANIM_IDS.length][];
    /** 0 = not loaded yet, 1 = frames registered, -1 = slicing failed (static fallback is used). */
    private static final int[] ANIM_STATE = new int[ANIM_IDS.length];
    private static final int[] CAPE_ANIM = new int[CAPES.length];
    private static final int[] CAPE_FALLBACK = new int[CAPES.length];

    public static final Identifier[] HAT_TEX = new Identifier[CosmeticIds.HATS.length];
    public static final Identifier[] BODY_TEX = new Identifier[CosmeticIds.BODIES.length];
    public static final Identifier[] AURA_TEX = new Identifier[CosmeticIds.AURAS.length];

    public static final ModeSetting cape;
    public static final BoolSetting wings;
    public static final ColorSetting wingsColor;
    public static final BoolSetting halo;
    public static final ColorSetting haloColor;
    public static final ModeSetting hat;
    public static final ModeSetting body;
    public static final ModeSetting aura;
    public static final BoolSetting pet;
    /** Own aura in first person: hidden by default (true). When false the local emitter spawns at half rate (spec 6). */
    public static final BoolSetting firstPersonHide;
    public static final List<Setting> SETTINGS;
    public static boolean previewRendering;

    private static UUID ownUuid;
    private static boolean ownUuidResolved;

    private Cosmetics() {
    }

    private static int capeIndex(String id) {
        if (id == null) {
            return 0;
        }
        for (int i = 1; i < CAPES.length; i++) {
            if (CAPES[i].equals(id)) {
                return i;
            }
        }
        return 0;
    }

    public static boolean isAnimatedCape(String id) {
        int i = capeIndex(id);
        return i > 0 && CAPE_ANIM[i] >= 0;
    }

    public static Identifier capeTexture(String id) {
        int i = capeIndex(id);
        if (i <= 0) {
            return null;
        }
        int a = CAPE_ANIM[i];
        if (a < 0) {
            return TEX[i];
        }
        if (ANIM_STATE[a] == 0) {
            loadAnimated(a);
        }
        if (ANIM_STATE[a] != 1) {
            return TEX[CAPE_FALLBACK[i]];
        }
        Identifier[] frames = ANIM_TEX[a];
        return frames[animFrame(frames.length)];
    }

    /** k = floor((worldTicks + partialTick) / frametime) mod N; menus without a world use the wall clock (20 t/s). */
    private static int animFrame(int n) {
        MinecraftClient mc = MinecraftClient.getInstance();
        double ticks;
        if (mc != null && mc.world != null) {
            ticks = mc.world.getLastUpdateTime() + AstralClient.tickDelta();
        } else {
            ticks = System.currentTimeMillis() / 50.0;
        }
        long k = (long) Math.floor(ticks / ANIM_FRAMETIME);
        int f = (int) (k % n);
        return f < 0 ? f + n : f;
    }

    /** Slices the vertical strip once into N DynamicTextures: astralclient:textures/cape/<id>/f<k>. Render thread only. */
    private static void loadAnimated(int a) {
        ANIM_STATE[a] = -1;
        InputStream in = null;
        try {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc == null || mc.getResourceManager() == null || mc.getTextureManager() == null) {
                ANIM_STATE[a] = 0;
                return;
            }
            Resource res = mc.getResourceManager().getResource(new Identifier("astralclient", "textures/cape/" + ANIM_IDS[a] + ".png"));
            in = res.getInputStream();
            BufferedImage strip = ImageIO.read(in);
            int n = ANIM_FRAMES[a];
            if (strip == null || strip.getWidth() <= 0 || strip.getHeight() < n) {
                return;
            }
            int fh = strip.getHeight() / n;
            TextureManager tm = mc.getTextureManager();
            Identifier[] frames = new Identifier[n];
            for (int k = 0; k < n; k++) {
                BufferedImage sub = strip.getSubimage(0, k * fh, strip.getWidth(), fh);
                Identifier id = new Identifier("astralclient", "textures/cape/" + ANIM_IDS[a] + "/f" + k);
                tm.loadTexture(id, new NativeImageBackedTexture(sub));
                frames[k] = id;
            }
            ANIM_TEX[a] = frames;
            ANIM_STATE[a] = 1;
        } catch (Throwable t) {
            ANIM_STATE[a] = -1;
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static UUID ownUuid(MinecraftClient mc) {
        if (!ownUuidResolved) {
            try {
                if (mc.getSession() != null && mc.getSession().getProfile() != null) {
                    ownUuid = mc.getSession().getProfile().getId();
                    ownUuidResolved = true;
                }
            } catch (Throwable t) {
                ownUuidResolved = true;
            }
        }
        return ownUuid;
    }

    public static boolean isLocal(PlayerEntity p) {
        if (p == null) {
            return false;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (p == mc.player) {
            return true;
        }
        UUID own = ownUuid(mc);
        return own != null && own.equals(p.getUuid());
    }

    private static CosmeticsSync.Remote remote(PlayerEntity p) {
        return p == null ? null : CosmeticsSync.get(p.getUuid());
    }

    public static Identifier capeFor(PlayerEntity p) {
        if (p == null) {
            return null;
        }
        if (isLocal(p)) {
            return capeTexture(cape.get());
        }
        CosmeticsSync.Remote rc = remote(p);
        return rc != null ? capeTexture(rc.cape) : null;
    }

    public static boolean wingsFor(PlayerEntity p) {
        if (isLocal(p)) {
            return wings.get();
        }
        CosmeticsSync.Remote rc = remote(p);
        return rc != null && rc.wings;
    }

    public static boolean haloFor(PlayerEntity p) {
        if (isLocal(p)) {
            return halo.get();
        }
        CosmeticsSync.Remote rc = remote(p);
        return rc != null && rc.halo;
    }

    public static int wingsColorFor(PlayerEntity p) {
        if (isLocal(p)) {
            return wingsColor.get();
        }
        CosmeticsSync.Remote rc = remote(p);
        return rc != null ? rc.wingsColor : wingsColor.get();
    }

    public static int haloColorFor(PlayerEntity p) {
        if (isLocal(p)) {
            return haloColor.get();
        }
        CosmeticsSync.Remote rc = remote(p);
        return rc != null ? rc.haloColor : haloColor.get();
    }

    /** Index into CosmeticIds.HATS, 0 = none (also for players without Astral). */
    public static int hatFor(PlayerEntity p) {
        if (isLocal(p)) {
            return hat.index();
        }
        CosmeticsSync.Remote rc = remote(p);
        return rc != null ? clamp(rc.hat, CosmeticIds.HATS.length) : 0;
    }

    public static int bodyFor(PlayerEntity p) {
        if (isLocal(p)) {
            return body.index();
        }
        CosmeticsSync.Remote rc = remote(p);
        return rc != null ? clamp(rc.body, CosmeticIds.BODIES.length) : 0;
    }

    public static int auraFor(PlayerEntity p) {
        if (isLocal(p)) {
            return aura.index();
        }
        CosmeticsSync.Remote rc = remote(p);
        return rc != null ? clamp(rc.aura, CosmeticIds.AURAS.length) : 0;
    }

    public static boolean petFor(PlayerEntity p) {
        if (isLocal(p)) {
            return pet.get();
        }
        CosmeticsSync.Remote rc = remote(p);
        return rc != null && rc.pet;
    }

    private static int clamp(int i, int n) {
        return i > 0 && i < n ? i : 0;
    }

    static {
        for (int i = 1; i < CAPES.length; i++) {
            TEX[i] = new Identifier("astralclient", "textures/cape/" + CAPES[i] + ".png");
        }
        for (int i = 0; i < CAPES.length; i++) {
            CAPE_ANIM[i] = -1;
            CAPE_FALLBACK[i] = i;
            for (int a = 0; a < ANIM_IDS.length; a++) {
                if (ANIM_IDS[a].equals(CAPES[i])) {
                    CAPE_ANIM[i] = a;
                    CAPE_FALLBACK[i] = capeIndex(ANIM_FALLBACK[a]);
                }
            }
        }
        for (int i = 1; i < HAT_TEX.length; i++) {
            HAT_TEX[i] = new Identifier("astralclient", "textures/cosmetic/hat/" + CosmeticIds.HATS[i] + ".png");
        }
        for (int i = 1; i < BODY_TEX.length; i++) {
            BODY_TEX[i] = new Identifier("astralclient", "textures/cosmetic/body/" + CosmeticIds.BODIES[i] + ".png");
        }
        for (int i = 1; i < AURA_TEX.length; i++) {
            AURA_TEX[i] = new Identifier("astralclient", "textures/cosmetic/aura/" + CosmeticIds.AURAS[i] + ".png");
        }

        cape = new ModeSetting("cape", 0, CAPES);
        wings = new BoolSetting("wings", false);
        wingsColor = new ColorSetting("wingsColor", -7639809);
        halo = new BoolSetting("halo", false);
        haloColor = new ColorSetting("haloColor", -7558);
        hat = new ModeSetting("hat", 0, CosmeticIds.HATS);
        body = new ModeSetting("body", 0, CosmeticIds.BODIES);
        aura = new ModeSetting("aura", 0, CosmeticIds.AURAS);
        pet = new BoolSetting("pet", false);
        firstPersonHide = new BoolSetting("hideInFirstPerson", true);
        SETTINGS = new ArrayList<>();
        SETTINGS.add(cape);
        SETTINGS.add(wings);
        SETTINGS.add(wingsColor);
        SETTINGS.add(halo);
        SETTINGS.add(haloColor);
        SETTINGS.add(hat);
        SETTINGS.add(body);
        SETTINGS.add(aura);
        SETTINGS.add(pet);
        SETTINGS.add(firstPersonHide);
    }
}
