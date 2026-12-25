package com.astralclient.modules.pvp;

import com.astralclient.AstralClient;
import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.module.Modules;
import com.astralclient.screen.HudEditorScreen;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.NumberSetting;
import com.astralclient.util.Gfx;
import com.astralclient.util.Ui;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Match Stats: visual-only fight statistics of the local player (hits landed on players, hits taken, combo, accuracy,
 * average CPS). It only observes the player's own clicks/attacks and the player's own hurt animation; it never sends
 * anything, never changes input, targeting or timing, so it gives no gameplay advantage.
 *
 * A fight starts with the first hit landed on a player (or a hit taken with another player within 6 blocks) and ends
 * after 6 s without hits, on death, on the opponent's death or on world change. A summary card is then shown.
 * "Hits" counts attacks on a player that can register (target not in its hurt-invulnerability); "accuracy" is
 * left clicks that connected with a player / all left clicks during the fight.
 */
public class MatchStatsModule extends HudModule {
    public final BoolSetting live = this.add(new BoolSetting("matchLive", true));
    public final BoolSetting session = this.add(new BoolSetting("matchSession", false));
    public final NumberSetting seconds = this.add(new NumberSetting("matchSeconds", 8.0, 3.0, 20.0, 1.0).suffix("s"));

    private static final long FIGHT_TIMEOUT = 6000L;
    private static final long COMBO_TIMEOUT = 3000L;
    private static final double NEAR_SQ = 6.0 * 6.0;

    // ---- fight state (client thread only) ----
    private static boolean active;
    private static long startAt;
    private static long lastActivity;
    private static long lastHitAt;
    private static int swings;
    private static int connected;
    private static int hits;
    private static int taken;
    private static int combo;
    private static int maxCombo;
    private static Entity lastTarget;
    private static final long[] RECENT = new long[16];
    private static int recentIdx;
    private static int lastHurt;
    private static Object lastWorld;
    private static Object lastPlayer;
    private static int version;

    // ---- last fight summary ----
    private static int sHits;
    private static int sTaken;
    private static int sMaxCombo;
    private static int sAcc = -1;
    private static float sCps;
    private static long sDur;
    private static int sOutcome; // 0 neutral, 1 win, 2 loss
    private static long summaryAt;
    private static long summaryUntil;

    // ---- session totals ----
    private static int fights;
    private static int wins;
    private static int losses;
    private static int tHits;
    private static int tTaken;
    private static int tSwings;
    private static int tConnected;
    private static int best;

    // ---- render cache (rebuilt in refresh, never per frame) ----
    private static final int MAX_ROWS = 10;
    private static final int MODE_NONE = 0;
    private static final int MODE_LIVE = 1;
    private static final int MODE_SUMMARY = 2;
    private static final int MODE_PREVIEW = 3;
    private final String[] labels = new String[MAX_ROWS];
    private final String[] values = new String[MAX_ROWS];
    private final int[] valueW = new int[MAX_ROWS];
    private int rows;
    private int sessionRow = -1;
    private String title = "";
    private String sessionLabel = "";
    private String right = "";
    private int rightW;
    private int accentA = 0xFF5FD4FF;
    private int accentB = 0xFF8B5CF6;
    private int mode = MODE_NONE;
    private int builtVersion = -1;
    private int builtMode = -1;
    private long builtSec = -1L;
    private int builtLang = -1;
    private boolean builtSession;

    public MatchStatsModule() {
        super("matchstats", Category.PVP, false, 2, 1, 4, 0, true);
        this.updateInterval = 100;
        this.width = 110;
        this.height = 70;
        this.session.onChange = new Runnable() {
            @Override
            public void run() {
                MatchStatsModule.this.forceRefresh();
            }
        };
    }

    private static boolean on() {
        return Modules.MATCH_STATS != null && Modules.MATCH_STATS.isEnabled();
    }

    // ------------------------------------------------------------------ hooks

    /** Left click (attack key on mouse button 0), from KeyBindingMixin. */
    public static void onSwing() {
        if (!on()) return;
        long now = System.currentTimeMillis();
        RECENT[recentIdx] = now;
        recentIdx = (recentIdx + 1) % RECENT.length;
        if (active) {
            swings++;
            version++;
        }
    }

    /** Local player attacked an entity (ClientPlayerInteractionManager.attackEntity HEAD). */
    public static void onAttack(Entity target) {
        if (!on() || !(target instanceof PlayerEntity)) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.player == null || target == mc.player) return;
        long now = System.currentTimeMillis();
        if (!active) {
            int seed = 0;
            for (long t : RECENT) {
                if (t > 0L && now - t <= 300L) seed++;
            }
            start(now, Math.max(1, seed));
        }
        connected++;
        if (connected > swings) swings = connected;
        if (((LivingEntity)target).hurtTime <= 0) {
            if (now - lastHitAt > COMBO_TIMEOUT) combo = 0;
            hits++;
            combo++;
            if (combo > maxCombo) maxCombo = combo;
            lastHitAt = now;
        }
        lastTarget = target;
        lastActivity = now;
        version++;
    }

    private static void start(long now, int seedSwings) {
        active = true;
        startAt = now;
        lastActivity = now;
        lastHitAt = 0L;
        swings = seedSwings;
        connected = 0;
        hits = 0;
        taken = 0;
        combo = 0;
        maxCombo = 0;
        lastTarget = null;
        summaryUntil = 0L;
        version++;
    }

    private static void end(long now, boolean show, int outcome) {
        if (!active) return;
        active = false;
        lastTarget = null;
        version++;
        if (!show || hits + taken <= 0) return;
        sHits = hits;
        sTaken = taken;
        sMaxCombo = maxCombo;
        sAcc = swings > 0 ? Math.min(100, Math.round(connected * 100.0F / swings)) : -1;
        sDur = Math.max(0L, lastActivity - startAt);
        sCps = swings / (float)Math.max(1.0, sDur / 1000.0);
        sOutcome = outcome;
        fights++;
        if (outcome == 1) wins++;
        if (outcome == 2) losses++;
        tHits += hits;
        tTaken += taken;
        tSwings += swings;
        tConnected += connected;
        if (maxCombo > best) best = maxCombo;
        summaryAt = now;
        MatchStatsModule m = Modules.MATCH_STATS;
        long secs = m != null ? Math.round(m.seconds.get()) : 8L;
        summaryUntil = now + secs * 1000L;
    }

    private static boolean playerNearby(MinecraftClient mc) {
        List<PlayerEntity> list = mc.world.playerEntities;
        if (list == null) return false;
        for (int i = 0, n = list.size(); i < n; i++) {
            PlayerEntity p = list.get(i);
            if (p != null && p != mc.player && !p.removed && mc.player.squaredDistanceTo(p) <= NEAR_SQ) return true;
        }
        return false;
    }

    @Override
    public void onDisable() {
        active = false;
        lastTarget = null;
        summaryUntil = 0L;
        version++;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        if (mc.player == null || mc.world == null) {
            end(now, false, 0);
            lastWorld = null;
            lastPlayer = null;
            lastHurt = 0;
            return;
        }
        if (mc.world != lastWorld) {
            // game over / lobby switch: show what we had
            end(now, true, 0);
            lastWorld = mc.world;
        }
        if (mc.player != lastPlayer) {
            lastPlayer = mc.player;
            lastHurt = mc.player.hurtTime;
        }
        int ht = mc.player.hurtTime;
        if (ht > lastHurt && ht > 0 && mc.player.getHealth() > 0.0F) {
            if (active || playerNearby(mc)) {
                if (!active) start(now, 0);
                taken++;
                combo = 0;
                lastActivity = now;
                version++;
            }
        }
        lastHurt = ht;
        if (active) {
            if (mc.player.getHealth() <= 0.0F) {
                end(now, true, 2);
            } else if (lastTarget instanceof LivingEntity && ((LivingEntity)lastTarget).getHealth() <= 0.0F && now - lastActivity < 2500L) {
                end(now, true, 1);
            } else if (now - lastActivity > FIGHT_TIMEOUT) {
                end(now, true, 0);
            }
        }
    }

    // ------------------------------------------------------------------ hud

    @Override
    public boolean shouldRender(MinecraftClient mc) {
        if (active) return this.live.get();
        return System.currentTimeMillis() < summaryUntil;
    }

    @Override
    public boolean drawsOwnBackground() {
        return true;
    }

    private static String dur(long ms) {
        long s = ms / 1000L;
        return s / 60L + ":" + (s % 60L < 10L ? "0" : "") + s % 60L;
    }

    private static String pct(int p) {
        return p < 0 ? "-" : p + "%";
    }

    private void row(String labelKey, String value) {
        if (this.rows >= MAX_ROWS) return;
        this.labels[this.rows] = AstralClient.tr(labelKey);
        this.values[this.rows] = value;
        this.rows++;
    }

    @Override
    protected void refresh(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        int m;
        if (mc.currentScreen instanceof HudEditorScreen && !active && now >= summaryUntil) {
            m = MODE_PREVIEW;
        } else if (active) {
            m = MODE_LIVE;
        } else if (now < summaryUntil) {
            m = MODE_SUMMARY;
        } else {
            m = MODE_NONE;
        }
        long sec = m == MODE_LIVE ? (now - startAt) / 1000L : 0L;
        boolean ses = this.session.get();
        if (m == this.builtMode && version == this.builtVersion && sec == this.builtSec && AstralClient.langStamp == this.builtLang && ses == this.builtSession) {
            return;
        }
        this.mode = m;
        this.builtMode = m;
        this.builtVersion = version;
        this.builtSec = sec;
        this.builtLang = AstralClient.langStamp;
        this.builtSession = ses;
        if (m == MODE_NONE) return; // keep the last size so the element does not jump

        this.rows = 0;
        this.sessionRow = -1;
        if (m == MODE_LIVE) {
            this.title = AstralClient.tr("astralclient.match.live");
            this.right = dur(now - startAt);
            this.accentA = 0xFFFF5A6E;
            this.accentB = 0xFFFFA24C;
            int acc = swings > 0 ? Math.min(100, Math.round(connected * 100.0F / swings)) : -1;
            float cps = swings / (float)Math.max(1.0, (now - startAt) / 1000.0);
            this.row("astralclient.match.hits", String.valueOf(hits));
            this.row("astralclient.match.taken", String.valueOf(taken));
            this.row("astralclient.match.combo", combo + "  (" + maxCombo + ")");
            this.row("astralclient.match.accuracy", pct(acc));
            this.row("astralclient.match.cps", String.format(Locale.ROOT, "%.1f", cps));
        } else {
            boolean pv = m == MODE_PREVIEW;
            int outcome = pv ? 1 : sOutcome;
            this.title = AstralClient.tr(outcome == 1 ? "astralclient.match.win" : outcome == 2 ? "astralclient.match.loss" : "astralclient.match.summary");
            this.right = dur(pv ? 24000L : sDur);
            if (outcome == 1) {
                this.accentA = 0xFF34D399;
                this.accentB = 0xFF5FD4FF;
            } else if (outcome == 2) {
                this.accentA = 0xFFFF5A6E;
                this.accentB = 0xFF8B5CF6;
            } else {
                this.accentA = 0xFF5FD4FF;
                this.accentB = 0xFF8B5CF6;
            }
            this.row("astralclient.match.hits", String.valueOf(pv ? 14 : sHits));
            this.row("astralclient.match.taken", String.valueOf(pv ? 6 : sTaken));
            this.row("astralclient.match.maxCombo", String.valueOf(pv ? 5 : sMaxCombo));
            this.row("astralclient.match.accuracy", pct(pv ? 62 : sAcc));
            this.row("astralclient.match.cps", String.format(Locale.ROOT, "%.1f", pv ? 8.4F : sCps));
            if (ses) {
                this.sessionRow = this.rows;
                int tAcc = tSwings > 0 ? Math.min(100, Math.round(tConnected * 100.0F / tSwings)) : -1;
                this.row("astralclient.match.fights", String.valueOf(pv ? 3 : fights));
                this.row("astralclient.match.wl", (pv ? 2 : wins) + " / " + (pv ? 1 : losses));
                this.row("astralclient.match.hits", String.valueOf(pv ? 41 : tHits));
                this.row("astralclient.match.best", String.valueOf(pv ? 7 : best));
                this.row("astralclient.match.accuracy", pct(pv ? 58 : tAcc));
            }
        }

        TextRenderer tr = mc.textRenderer;
        this.rightW = tr.getStringWidth(this.right);
        int w = tr.getStringWidth(this.title) + this.rightW + 26;
        for (int i = 0; i < this.rows; i++) {
            this.valueW[i] = tr.getStringWidth(this.values[i]);
            w = Math.max(w, tr.getStringWidth(this.labels[i]) + this.valueW[i] + 20);
        }
        this.sessionLabel = AstralClient.tr("astralclient.match.session");
        if (this.sessionRow >= 0) {
            w = Math.max(w, tr.getStringWidth(this.sessionLabel) + 12);
        }
        this.width = Math.max(100, w);
        this.height = 19 + this.rows * 10 + (this.sessionRow >= 0 ? 13 : 0) + 2;
    }

    private float fade(long now) {
        if (this.mode == MODE_SUMMARY) {
            float in = Math.min(1.0F, (now - summaryAt) / 180.0F);
            float out = Math.min(1.0F, (summaryUntil - now) / 450.0F);
            return Math.max(0.0F, Math.min(in, out));
        }
        return 1.0F;
    }

    @Override
    public void render(TextRenderer tr, MinecraftClient mc) {
        if (this.mode == MODE_NONE || this.title == null) return;
        long now = System.currentTimeMillis();
        float prev = Gfx.alpha;
        Gfx.alpha = prev * this.fade(now);
        try {
            int w = this.width;
            int h = this.height;
            if (this.background.get()) {
                Ui.round2(0, 0, w, h, this.bgColor());
            }
            Gfx.hGradient(2, 0, w - 2, 1, this.accentA, this.accentB);
            // status dot (pulses while the fight is live)
            float pulse = this.mode == MODE_LIVE ? 0.55F + 0.45F * (float)Math.sin(now / 160.0) : 1.0F;
            Gfx.fill(5, 5, 9, 9, Ui.alpha(this.accentA, pulse));
            this.text(tr, this.title, 12, 4, this.accentA);
            this.text(tr, this.right, w - 5 - this.rightW, 4, 0xFF9AA3B2);
            Gfx.fill(4, 15, w - 4, 16, 0x26FFFFFF);
            int y = 19;
            int val = this.color.get();
            for (int i = 0; i < this.rows; i++) {
                if (i == this.sessionRow) {
                    y += 2;
                    Gfx.fill(4, y, w - 4, y + 1, 0x1AFFFFFF);
                    this.text(tr, this.sessionLabel, 5, y + 3, this.accentB);
                    y += 11;
                }
                this.text(tr, this.labels[i], 5, y, 0xFF9AA3B2);
                this.text(tr, this.values[i], w - 5 - this.valueW[i], y, val);
                y += 10;
            }
        } finally {
            Gfx.alpha = prev;
        }
    }
}
