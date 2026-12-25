package com.astralclient.cosmetics;

import com.astralclient.network.CosmeticsSync;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.KeySetting;
import com.astralclient.setting.ModeSetting;
import com.astralclient.setting.Setting;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

public final class Cosmetics {
   public static final String[] CAPES = new String[]{
      "none", "starry", "nebula", "aurora", "gradient", "logo", "italy",
      "eclipse", "comet_trail", "royal_crest", "ember", "glacier", "sakura_night", "circuit", "astral_monogram",
      "comet_trail_animated", "ember_animated",
      "midnight_tide", "solar_flare", "emerald_rune", "frost_star"
   };
   public static final String[] HATS = new String[]{
      "none", "bandana_paisley", "bandana_onyx", "bandana_bluecamo", "bandana_tricolore", "snapback_nightfall", "snapback_sandstone"
   };
   public static final String[] BODIES = new String[]{"none", "backpack_trailblazer", "backpack_nebula", "necklace_star"};
   public static final String[] AURAS = new String[]{"none", "aura_stardust", "aura_ember"};
   /** Capes added with the Astral Collection (menu badge "new"). */
   public static final int FIRST_COLLECTION_CAPE = 7;

   public static final KeyMapping EMOTE_KEY = new KeyMapping("key.astralclient.emotes", Type.KEYBOARD, com.mojang.blaze3d.platform.InputConstants.KEY_B, com.astralclient.util.Keys.CATEGORY);
   public static final ModeSetting cape = (ModeSetting)new ModeSetting("cape", 0, CAPES).hide();
   public static final BoolSetting wings = new BoolSetting("wings", false);
   public static final ColorSetting wingsColor = new ColorSetting("wingsColor", -1);
   public static final BoolSetting halo = new BoolSetting("halo", false);
   public static final ColorSetting haloColor = new ColorSetting("haloColor", -340971);
   public static final ModeSetting hat = (ModeSetting)new ModeSetting("hat", 0, HATS).hide();
   public static final ModeSetting body = (ModeSetting)new ModeSetting("body", 0, BODIES).hide();
   public static final BoolSetting pet = (BoolSetting)new BoolSetting("pet", false).hide();
   public static final ModeSetting aura = (ModeSetting)new ModeSetting("aura", 0, AURAS).hide();
   /** Own aura particles in first person (off by default; on = half spawn rate, as in the spec). */
   public static final BoolSetting auraFirstPerson = new BoolSetting("auraFirstPerson", false);
   public static final KeySetting emoteKey = new KeySetting("emoteKey", EMOTE_KEY);
   public static final BoolSetting emoteThirdPerson = new BoolSetting("emoteThirdPerson", true);
   public static final List<Setting> SETTINGS = List.of(cape, wings, wingsColor, halo, haloColor, hat, body, pet, aura, auraFirstPerson, emoteKey, emoteThirdPerson);
   public static final List<Setting> EXTRAS = List.of(wings, wingsColor, halo, haloColor);
   public static final List<Setting> HEAD_EXTRAS = List.of(halo, haloColor);
   public static final List<Setting> BODY_EXTRAS = List.of(wings, wingsColor);
   public static final List<Setting> AURA_SETTINGS = List.of(auraFirstPerson);
   public static final List<Setting> EMOTE_SETTINGS = List.of(emoteKey, emoteThirdPerson);
   public static final Identifier WINGS_TEXTURE = Identifier.fromNamespaceAndPath("astralclient", "textures/cosmetic/wings.png");
   public static final Identifier HALO_TEXTURE = Identifier.fromNamespaceAndPath("astralclient", "textures/cosmetic/halo.png");

   // ---- textures, built once ----
   private static final Map<String, Identifier> CAPE_TEX = new HashMap<>();
   private static final Map<String, Identifier[]> CAPE_FRAMES = new HashMap<>();
   /** frametime in ticks of the animated capes (spec 2.1: 2 ticks = 10 fps). */
   private static final int FRAME_TICKS = 2;

   static {
      for (String c : CAPES) {
         if (!c.equals("none")) {
            CAPE_TEX.put(c, Identifier.fromNamespaceAndPath("astralclient", "textures/cape/" + c + ".png"));
         }
      }

      CAPE_FRAMES.put("comet_trail_animated", frames("comet_trail_animated", 12));
      CAPE_FRAMES.put("ember_animated", frames("ember_animated", 10));
   }

   private static Identifier[] frames(String id, int n) {
      Identifier[] f = new Identifier[n];
      for (int k = 0; k < n; k++) {
         f[k] = Identifier.fromNamespaceAndPath("astralclient", "textures/cape/" + id + "/f" + k + ".png");
      }

      return f;
   }

   // ---- client clock for animations (ticks while a world is loaded) ----
   private static long ticks;

   public static void tick(Minecraft mc) {
      if (mc.level != null) {
         ticks++;
      }
   }

   /** Client animation clock in ticks, with the partial tick. */
   public static float animTicks() {
      Minecraft mc = Minecraft.getInstance();
      if (mc == null || mc.level == null) {
         // no world (menus): real time at 20 ticks per second so the menu thumbnails still animate
         long n = System.nanoTime();
         return (n / 50_000_000L % 1_000_000L) + (n % 50_000_000L) / 5.0E7F;
      }

      float pt = 0.0F;
      try {
         pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
      } catch (Throwable ignored) {
      }

      return (ticks % 1_000_000L) + pt;
   }

   private Cosmetics() {
   }

   public static boolean isAnimatedCape(String id) {
      return id != null && CAPE_FRAMES.containsKey(id);
   }

   public static Identifier capeTexture(String id) {
      if (id == null || id.equals("none")) {
         return null;
      }

      Identifier[] f = CAPE_FRAMES.get(id);
      if (f != null) {
         int k = (int)Math.floor(animTicks() / FRAME_TICKS);
         return f[Math.floorMod(k, f.length)];
      }

      return CAPE_TEX.get(id);
   }

   public static int indexOf(String[] ids, String id) {
      if (id != null) {
         for (int i = 0; i < ids.length; i++) {
            if (ids[i].equals(id)) {
               return i;
            }
         }
      }

      return 0;
   }

   /** Unknown / old ids become "none". The returned string is the canonical constant from the list. */
   public static String sanitize(String[] ids, String id) {
      return ids[indexOf(ids, id)];
   }

   public static boolean isBackpack(String body) {
      return body != null && body.startsWith("backpack_");
   }

   private static boolean isLocal(Player p) {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && (p == mc.player || p.getUUID().equals(mc.player.getUUID()));
   }

   // ---- state caches: no allocation per frame ----
   private static Cosmetics.State local;
   private static final Map<UUID, Cosmetics.State> REMOTE = new HashMap<>();
   private static int remoteVersion = -1;

   public static Cosmetics.State localState() {
      Cosmetics.State s = local;
      String c = cape.get();
      String h = hat.get();
      String b = body.get();
      String a = aura.get();
      if (s == null
         || s.cape() != c
         || s.wings() != wings.get()
         || s.wingsColor() != wingsColor.get()
         || s.halo() != halo.get()
         || s.haloColor() != haloColor.get()
         || s.hat() != h
         || s.body() != b
         || s.pet() != pet.get()
         || s.aura() != a) {
         s = new Cosmetics.State(c, wings.get(), wingsColor.get(), halo.get(), haloColor.get(), h, b, pet.get(), a);
         local = s;
      }

      return s;
   }

   /** Cosmetics of a player: the local settings, the synced record of another Astral player, or null (nothing to draw). */
   public static Cosmetics.State stateFor(Player p) {
      if (p == null) {
         return null;
      } else if (isLocal(p)) {
         return localState();
      } else {
         return remoteState(p.getUUID());
      }
   }

   public static Cosmetics.State remoteState(UUID id) {
      if (id == null) {
         return null;
      }

      int v = CosmeticsSync.version();
      if (v != remoteVersion) {
         REMOTE.clear();
         remoteVersion = v;
      }

      Cosmetics.State s = REMOTE.get(id);
      if (s == null && !REMOTE.containsKey(id)) {
         CosmeticsSync.Remote r = CosmeticsSync.get(id);
         if (r != null) {
            s = new Cosmetics.State(
               sanitize(CAPES, r.cape), r.wings, r.wingsColor, r.halo, r.haloColor, sanitize(HATS, r.hat), sanitize(BODIES, r.body), r.pet, sanitize(AURAS, r.aura)
            );
            if (s.isEmpty()) {
               s = null;
            }
         }

         if (REMOTE.size() > 1024) {
            REMOTE.clear();
         }

         REMOTE.put(id, s);
      }

      return s;
   }

   public static Identifier capeFor(Player p) {
      Cosmetics.State s = stateFor(p);
      return s == null ? null : capeTexture(s.cape());
   }

   public record State(String cape, boolean wings, int wingsColor, boolean halo, int haloColor, String hat, String body, boolean pet, String aura) {
      public boolean isEmpty() {
         return "none".equals(this.cape) && !this.wings && !this.halo && "none".equals(this.hat) && "none".equals(this.body) && !this.pet && "none".equals(this.aura);
      }

      public boolean hasHat() {
         return this.hat != null && !"none".equals(this.hat);
      }

      public boolean hasBody() {
         return this.body != null && !"none".equals(this.body);
      }

      public boolean hasAura() {
         return this.aura != null && !"none".equals(this.aura);
      }
   }
}
