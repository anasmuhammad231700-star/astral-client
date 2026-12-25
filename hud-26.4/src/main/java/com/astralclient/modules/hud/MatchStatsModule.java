package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.module.Modules;
import com.astralclient.render.HudRenderer;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.NumberSetting;
import com.astralclient.util.Ui;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Match Stats (information only): melee hits landed on players, hits taken, current / best combo,
 * accuracy (confirmed hits / swings) and average CPS for the current fight. A fight ends after
 * 6 s without hits, then a summary card stays on screen for a few seconds. Optional session totals.
 * Hits are confirmed by the server's damage events, so swings into invulnerability frames do not count.
 */
public class MatchStatsModule extends HudModule {
   private static final long FIGHT_TIMEOUT = 6000L;
   private static final long PENDING_MS = 650L;
   private static final int W = 138;
   public final BoolSetting showLive = this.add(new BoolSetting("showLive", true));
   public final NumberSetting summarySeconds = this.add(new NumberSetting("summarySeconds", 6.0, 2.0, 15.0, 1.0).suffix("s"));
   public final BoolSetting sessionTotals = this.add(new BoolSetting("sessionTotals", false));

   // ---- live fight (main thread only)
   private static boolean inFight;
   private static long fightStart;
   private static long lastAction;
   private static int hits;
   private static int taken;
   private static int combo;
   private static int maxCombo;
   private static int swings;
   private static int version;
   // swings just before the first hit still belong to the fight
   private static final long[] RECENT_SWINGS = new long[16];
   private static int swingIdx;
   // attacks waiting for the server's damage event (servers that send no damage source)
   private static final int[] PENDING_ID = new int[4];
   private static final long[] PENDING_AT = new long[4];
   private static int pendingIdx;
   private static ClientLevel lastLevel;

   // ---- last summary
   private static long summaryUntil;
   private static int sHits;
   private static int sTaken;
   private static int sMaxCombo;
   private static int sAcc;
   private static float sCps;
   private static long sDuration;
   // ---- session totals
   private static int totFights;
   private static int totHits;
   private static int totTaken;
   private static int totSwings;
   private static int totBestCombo;

   // ---- cached display strings (rebuilt on change, never per frame)
   private int builtVersion = -1;
   private long builtSecond = -1L;
   private int mode;
   private String title = "";
   private String timeText = "";
   private String lHits = "";
   private String lTaken = "";
   private String lCombo = "";
   private String vHits = "";
   private String vTaken = "";
   private String vCombo = "";
   private String line2 = "";
   private String line3 = "";
   private String lang = "";
   private boolean builtSession;

   public MatchStatsModule() {
      super("matchstats", Category.PVP, false, 2, 1, 2, -30, true);
      this.updateInterval = 100;
      this.width = W;
      this.height = 46;
   }

   // ------------------------------------------------------------------ hooks

   private static boolean on() {
      return Modules.MATCH_STATS.isEnabled();
   }

   /** Left click in game (no screen open). */
   public static void onSwing() {
      if (!on()) {
         return;
      }

      long now = System.currentTimeMillis();
      RECENT_SWINGS[swingIdx] = now;
      swingIdx = (swingIdx + 1) % RECENT_SWINGS.length;
      if (inFight) {
         swings++;
         version++;
      }
   }

   /** Local player sent an attack. */
   public static void onAttack(Entity target) {
      if (!on() || !(target instanceof Player) || target == Minecraft.getInstance().player) {
         return;
      }

      PENDING_ID[pendingIdx] = target.getId();
      PENDING_AT[pendingIdx] = System.currentTimeMillis();
      pendingIdx = (pendingIdx + 1) % PENDING_ID.length;
   }

   /** Client received a damage event for {@code victim}. */
   public static void onDamage(LivingEntity victim, DamageSource src) {
      if (!on() || victim == null) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      Player self = mc.player;
      if (self == null) {
         return;
      }

      long now = System.currentTimeMillis();
      Entity direct = src == null ? null : src.getDirectEntity();
      Entity cause = src == null ? null : src.getEntity();
      if (victim == self) {
         boolean byPlayer = direct instanceof Player && direct != self;
         if (!byPlayer && direct == null && cause == null) {
            // servers translated from old protocols send no source: count it only mid-fight with a player close by
            byPlayer = (inFight || recentPending(now)) && playerNear(mc, self, 5.0);
         }

         if (byPlayer) {
            begin(now);
            taken++;
            combo = 0;
            lastAction = now;
            version++;
         }
      } else if (victim instanceof Player) {
         boolean mine = direct == self;
         if (!mine && direct == null && cause == null) {
            mine = takePending(victim.getId(), now);
         } else if (mine) {
            takePending(victim.getId(), now);
         }

         if (mine) {
            begin(now);
            hits++;
            combo++;
            if (combo > maxCombo) {
               maxCombo = combo;
            }

            lastAction = now;
            version++;
         }
      }
   }

   private static boolean recentPending(long now) {
      for (int i = 0; i < PENDING_ID.length; i++) {
         if (PENDING_AT[i] != 0L && now - PENDING_AT[i] <= 3000L) {
            return true;
         }
      }

      return false;
   }

   private static boolean takePending(int id, long now) {
      for (int i = 0; i < PENDING_ID.length; i++) {
         if (PENDING_AT[i] != 0L && PENDING_ID[i] == id && now - PENDING_AT[i] <= PENDING_MS) {
            PENDING_AT[i] = 0L;
            return true;
         }
      }

      return false;
   }

   private static boolean playerNear(Minecraft mc, Player self, double r) {
      if (mc.level == null) {
         return false;
      }

      double r2 = r * r;
      for (Player p : mc.level.players()) {
         if (p != self && !p.isSpectator() && p.isAlive() && p.distanceToSqr(self) <= r2) {
            return true;
         }
      }

      return false;
   }

   private static void begin(long now) {
      if (inFight) {
         return;
      }

      inFight = true;
      fightStart = now;
      hits = 0;
      taken = 0;
      combo = 0;
      maxCombo = 0;
      swings = 0;
      for (long t : RECENT_SWINGS) {
         if (t != 0L && now - t <= 1500L) {
            swings++;
         }
      }

      summaryUntil = 0L;
      version++;
   }

   private void endFight(long now, boolean showSummary) {
      if (!inFight) {
         return;
      }

      inFight = false;
      int sw = Math.max(swings, hits);
      sHits = hits;
      sTaken = taken;
      sMaxCombo = maxCombo;
      sAcc = sw == 0 ? 0 : Math.round(hits * 100.0F / sw);
      sDuration = Math.max(0L, lastAction - fightStart);
      sCps = sw / Math.max(1.0F, sDuration / 1000.0F);
      totFights++;
      totHits += hits;
      totTaken += taken;
      totSwings += sw;
      totBestCombo = Math.max(totBestCombo, maxCombo);
      summaryUntil = showSummary ? now + (long)(this.summarySeconds.get() * 1000.0) : 0L;
      version++;
   }

   public void resetSession() {
      inFight = false;
      summaryUntil = 0L;
      totFights = totHits = totTaken = totSwings = totBestCombo = 0;
      version++;
   }

   @Override
   public void onEnable() {
      this.resetSession();
   }

   @Override
   public void onDisable() {
      inFight = false;
      summaryUntil = 0L;
   }

   @Override
   public void onTick(Minecraft mc) {
      long now = System.currentTimeMillis();
      if (mc.level != lastLevel) {
         lastLevel = mc.level;
         this.endFight(now, false);
         summaryUntil = 0L;
      }

      if (inFight && (now - lastAction > FIGHT_TIMEOUT || mc.player == null)) {
         this.endFight(now, mc.player != null);
      }
   }

   // ------------------------------------------------------------------ display

   private int currentMode(long now) {
      if (inFight && this.showLive.get()) {
         return 1;
      } else if (!inFight && summaryUntil > now) {
         return 2;
      } else {
         return 0;
      }
   }

   @Override
   public boolean shouldRender(Minecraft mc) {
      return this.currentMode(System.currentTimeMillis()) != 0;
   }

   @Override
   public boolean drawsOwnBackground() {
      return true;
   }

   @Override
   protected void refresh(Minecraft mc) {
      long now = System.currentTimeMillis();
      int m = this.currentMode(now);
      boolean preview = m == 0 && HudRenderer.editing;
      int shownMode = preview ? 3 : m;
      String curLang = mc.options != null ? mc.options.languageCode : "";
      long second = m == 1 ? (now - fightStart) / 1000L : 0L;
      if (shownMode == this.mode && this.builtVersion == version && this.builtSecond == second && curLang.equals(this.lang) && this.builtSession == this.sessionTotals.get()) {
         return;
      }

      this.mode = shownMode;
      this.builtVersion = version;
      this.builtSecond = second;
      this.lang = curLang;
      this.builtSession = this.sessionTotals.get();
      this.lHits = I18n.get("astralclient.match.hits");
      this.lTaken = I18n.get("astralclient.match.taken");
      this.lCombo = I18n.get("astralclient.match.combo");
      boolean session = this.sessionTotals.get() && totFights > 0;
      if (shownMode == 1) {
         int sw = Math.max(swings, hits);
         int acc = sw == 0 ? 0 : Math.round(hits * 100.0F / sw);
         float secs = Math.max(1.0F, (now - fightStart) / 1000.0F);
         this.title = I18n.get("astralclient.match.live");
         this.timeText = clock(now - fightStart);
         this.vHits = String.valueOf(hits);
         this.vTaken = String.valueOf(taken);
         this.vCombo = combo + " / " + maxCombo;
         this.line2 = I18n.get("astralclient.match.acc") + " " + acc + "%   " + I18n.get("astralclient.match.cps") + " " + fmt(sw / secs);
         this.line3 = "";
      } else if (preview) {
         this.title = I18n.get("astralclient.match.summary");
         this.timeText = "0:18";
         this.vHits = "14";
         this.vTaken = "6";
         this.vCombo = "5";
         this.line2 = I18n.get("astralclient.match.acc") + " 64%   " + I18n.get("astralclient.match.cps") + " 8.2";
         this.line3 = this.sessionTotals.get() ? I18n.get("astralclient.match.session", 4, 61, 7) : "";
      } else {
         this.title = I18n.get("astralclient.match.summary");
         this.timeText = clock(sDuration);
         this.vHits = String.valueOf(sHits);
         this.vTaken = String.valueOf(sTaken);
         this.vCombo = String.valueOf(sMaxCombo);
         this.line2 = I18n.get("astralclient.match.acc") + " " + sAcc + "%   " + I18n.get("astralclient.match.cps") + " " + fmt(sCps);
         int totAcc = totSwings == 0 ? 0 : Math.round(totHits * 100.0F / totSwings);
         this.line3 = session ? I18n.get("astralclient.match.session", totFights, totAcc, totBestCombo) : "";
      }

      if (shownMode == 1) {
         this.lCombo = I18n.get("astralclient.match.comboLive");
      }

      int w = W;
      int need = mc.font.width(this.line2) + 12;
      if (!this.line3.isEmpty()) {
         need = Math.max(need, mc.font.width(this.line3) + 12);
      }

      need = Math.max(need, mc.font.width(this.title) + mc.font.width(this.timeText) + 24);
      this.width = Math.max(w, need);
      this.height = 50 + (this.line3.isEmpty() ? 0 : 11);
   }

   private static String clock(long ms) {
      long s = Math.max(0L, ms / 1000L);
      return s / 60L + ":" + (s % 60L < 10L ? "0" : "") + s % 60L;
   }

   private static String fmt(float v) {
      return String.format(Locale.ROOT, "%.1f", v);
   }

   @Override
   public void render(GuiGraphicsExtractor ctx, Font tr, Minecraft mc) {
      int w = this.width;
      int h = this.height;
      int accent = this.color.get() | 0xFF000000;
      if (accent == 0xFFFFFFFF) {
         accent = 0xFFA07CFF;
      }

      boolean live = this.mode == 1;
      if (this.background.get()) {
         int a = (int)(this.bgOpacity.get() * 2.55);
         Ui.rrect(ctx, 0.0F, 0.0F, w, h, 5.0F, a << 24 | 0x14161C, a << 24 | 0x0B0C10);
         Ui.rborder(ctx, 0.0F, 0.0F, w, h, 5.0F, 1.0F, Ui.withAlpha(accent, 0.35F * Math.min(1.0F, a / 140.0F + 0.3F)));
      }

      ctx.fill(4, 4, 6, 12, live ? 0xFFFF5A5A : accent);
      this.text(ctx, tr, this.title, 9, 4, 0xFFF2F3F7);
      this.text(ctx, tr, this.timeText, w - 5 - tr.width(this.timeText), 4, 0xFF8E94A3);
      int cw = (w - 12) / 3;
      int y = 16;
      this.stat(ctx, tr, 4, y, cw, this.lHits, this.vHits, 0xFF3DDC84);
      this.stat(ctx, tr, 6 + cw, y, cw, this.lTaken, this.vTaken, 0xFFFF6B6B);
      this.stat(ctx, tr, 8 + cw * 2, y, cw, this.lCombo, this.vCombo, accent);
      this.text(ctx, tr, this.line2, 6, 40, 0xFFC9CDD6);
      if (!this.line3.isEmpty()) {
         this.text(ctx, tr, this.line3, 6, 51, 0xFF8E94A3);
      }
   }

   private void stat(GuiGraphicsExtractor ctx, Font tr, int x, int y, int w, String label, String value, int color) {
      ctx.fill(x + 1, y, x + w - 1, y + 21, 0x1EFFFFFF);
      ctx.fill(x, y + 1, x + 1, y + 20, 0x1EFFFFFF);
      ctx.fill(x + w - 1, y + 1, x + w, y + 20, 0x1EFFFFFF);
      int lw = tr.width(label);
      ctx.pose().pushMatrix();
      ctx.pose().translate(x + w / 2.0F, y + 2.0F);
      ctx.pose().scale(0.75F, 0.75F);
      ctx.text(tr, label, -lw / 2, 0, 0xFF8E94A3, false);
      ctx.pose().popMatrix();
      this.text(ctx, tr, value, x + (w - tr.width(value)) / 2, y + 11, color);
   }
}
