package com.astralclient.modules.hypixel;

import com.astralclient.AstralClient;
import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.module.Modules;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.StringSetting;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.regex.Pattern;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.network.ServerInfo;

/**
 * Bedwars stats in the tab list (Hypixel only): star level with prestige colours and FKDR next to each name.
 * Data comes from the official Hypixel API with the user's own key, on one background thread (max ~1 request/s),
 * cached per UUID for 10 minutes. The render thread only reads the cache and never waits; errors are silent.
 */
public class HypixelStatsModule extends Module {
    public final StringSetting apiKey = this.add(new StringSetting("hypixelApiKey", "", 64).secret());
    public final BoolSetting showStars = this.add(new BoolSetting("hpStars", true));
    public final BoolSetting showFkdr = this.add(new BoolSetting("hpFkdr", true));

    private static final String API = "https://api.hypixel.net/v2/player?uuid=";
    private static final long TTL_OK = 10L * 60L * 1000L;
    private static final long TTL_FAIL = 60L * 1000L;
    private static final long MIN_GAP = 1100L;
    private static final int MAX_QUEUE = 256;
    private static final int MAX_CACHE = 2000;
    private static final int MAX_BODY = 2 * 1024 * 1024;
    private static final Pattern KEY = Pattern.compile("[0-9a-fA-F]{8}-?[0-9a-fA-F]{4}-?[0-9a-fA-F]{4}-?[0-9a-fA-F]{4}-?[0-9a-fA-F]{12}");
    private static final char STAR = '\u272B';
    private static final char[] RAINBOW = new char[]{'c', '6', 'e', 'a', 'b', 'd', '5'};

    private static final Map<UUID, Stats> CACHE = new ConcurrentHashMap<>();
    private static final Set<UUID> PENDING = ConcurrentHashMap.newKeySet();
    private static final ConcurrentLinkedQueue<UUID> QUEUE = new ConcurrentLinkedQueue<>();
    private static volatile boolean onHypixel;
    private static volatile String key = "";
    private static volatile String rejectedKey;
    private static volatile long backoffUntil;
    private static Thread worker;
    private static int styleStamp;
    private String lastAddress;

    public HypixelStatsModule() {
        super("hypixelstats", Category.HYPIXEL, false);
        Runnable restyle = new Runnable() {
            @Override
            public void run() {
                styleStamp++;
            }
        };
        this.showStars.onChange = restyle;
        this.showFkdr.onChange = restyle;
        this.apiKey.onChange = new Runnable() {
            @Override
            public void run() {
                HypixelStatsModule.this.syncKey();
            }
        };
    }

    /** One player's data. Written once by the worker (safe publication through the map); the decoration cache is render-thread only. */
    static final class Stats {
        final boolean ok;
        final int stars;
        final double fkdr;
        final long expires;
        int builtStamp = -1;
        String suffix;
        String lastBase;
        String lastFull;

        Stats(boolean ok, int stars, double fkdr, long expires) {
            this.ok = ok;
            this.stars = stars;
            this.fkdr = fkdr;
            this.expires = expires;
        }
    }

    private void syncKey() {
        String k = this.apiKey.get();
        k = k == null ? "" : k.trim();
        key = KEY.matcher(k).matches() ? k : "";
    }

    @Override
    public void onEnable() {
        this.syncKey();
        this.lastAddress = null;
    }

    @Override
    public void onDisable() {
        onHypixel = false;
        QUEUE.clear();
        PENDING.clear();
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (key.isEmpty() && !this.apiKey.get().isEmpty()) this.syncKey();
        ServerInfo s = mc.player != null ? mc.getCurrentServerEntry() : null;
        String addr = s != null ? s.address : null;
        if (addr != this.lastAddress) {
            this.lastAddress = addr;
            onHypixel = addr != null && addr.toLowerCase(Locale.ROOT).contains("hypixel");
            if (!onHypixel) {
                QUEUE.clear();
                PENDING.clear();
            }
        }
    }

    // ------------------------------------------------------------------ render thread

    /** Tab list name hook: returns the vanilla name, plus the cached stats when there are any. Never blocks. */
    public static String decorate(PlayerListEntry entry, String base) {
        try {
            HypixelStatsModule m = Modules.HYPIXEL_STATS;
            if (base == null || entry == null || m == null || !m.isEnabled() || !onHypixel || key.isEmpty()) return base;
            if (!m.showStars.get() && !m.showFkdr.get()) return base;
            GameProfile gp = entry.getProfile();
            UUID id = gp != null ? gp.getId() : null;
            if (id == null || id.version() != 4) return base; // NPCs / nicked placeholders use other UUID versions
            Stats st = CACHE.get(id);
            long now = System.currentTimeMillis();
            if ((st == null || now > st.expires) && !key.equals(rejectedKey) && now >= backoffUntil) request(id);
            if (st == null || !st.ok) return base;
            if (st.builtStamp != styleStamp || st.suffix == null) {
                st.builtStamp = styleStamp;
                st.suffix = suffix(st, m.showStars.get(), m.showFkdr.get());
                st.lastBase = null;
            }
            if (st.suffix.isEmpty()) return base;
            if (!base.equals(st.lastBase)) {
                st.lastBase = base;
                st.lastFull = base + st.suffix;
            }
            return st.lastFull;
        } catch (Throwable t) {
            return base;
        }
    }

    private static void request(UUID id) {
        if (QUEUE.size() >= MAX_QUEUE || !PENDING.add(id)) return;
        QUEUE.add(id);
        ensureWorker();
    }

    private static synchronized void ensureWorker() {
        if (worker != null && worker.isAlive()) return;
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                HypixelStatsModule.loop();
            }
        }, "Astral-HypixelStats");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        worker = t;
        t.start();
    }

    static String suffix(Stats st, boolean stars, boolean fkdr) {
        StringBuilder sb = new StringBuilder(48);
        if (stars) {
            sb.append(" \u00a77[");
            prestige(sb, st.stars);
            sb.append("\u00a77]");
        }
        if (fkdr) {
            sb.append(" \u00a77FKDR ").append(fkdrColor(st.fkdr)).append(String.format(Locale.ROOT, "%.2f", st.fkdr));
        }
        return sb.toString();
    }

    /** Roughly Hypixel's Bedwars prestige colours (every 100 stars a new colour, 1000+ rainbow). */
    static void prestige(StringBuilder sb, int level) {
        String txt = level + String.valueOf(STAR);
        if (level >= 1000) {
            for (int i = 0; i < txt.length(); i++) {
                sb.append('\u00a7').append(RAINBOW[i % RAINBOW.length]).append(txt.charAt(i));
            }
            return;
        }
        char c;
        switch (Math.max(0, level) / 100) {
            case 0: c = '7'; break;
            case 1: c = 'f'; break;
            case 2: c = '6'; break;
            case 3: c = 'b'; break;
            case 4: c = '2'; break;
            case 5: c = '3'; break;
            case 6: c = '4'; break;
            case 7: c = 'd'; break;
            case 8: c = '9'; break;
            default: c = '5'; break;
        }
        sb.append('\u00a7').append(c).append(txt);
    }

    static String fkdrColor(double f) {
        if (f < 1.0) return "\u00a77";
        if (f < 2.0) return "\u00a7f";
        if (f < 3.0) return "\u00a7e";
        if (f < 5.0) return "\u00a76";
        if (f < 10.0) return "\u00a7c";
        return "\u00a75";
    }

    // ------------------------------------------------------------------ worker thread

    private static void loop() {
        long last = 0L;
        while (true) {
            try {
                UUID id = QUEUE.peek();
                if (id == null) {
                    Thread.sleep(250L);
                    continue;
                }
                HypixelStatsModule m = Modules.HYPIXEL_STATS;
                String k = key;
                if (m == null || !m.isEnabled() || !onHypixel || k.isEmpty() || k.equals(rejectedKey)) {
                    QUEUE.clear();
                    PENDING.clear();
                    Thread.sleep(500L);
                    continue;
                }
                long now = System.currentTimeMillis();
                if (now < backoffUntil) {
                    Thread.sleep(Math.min(1000L, backoffUntil - now));
                    continue;
                }
                long wait = last + MIN_GAP - now;
                if (wait > 0L) {
                    Thread.sleep(wait);
                    continue;
                }
                QUEUE.poll();
                Stats cur = CACHE.get(id);
                if (cur != null && System.currentTimeMillis() <= cur.expires) {
                    PENDING.remove(id);
                    continue;
                }
                last = System.currentTimeMillis();
                Stats st = fetch(id, k);
                if (st != null) {
                    if (CACHE.size() >= MAX_CACHE) prune();
                    CACHE.put(id, st);
                }
                PENDING.remove(id);
            } catch (InterruptedException ie) {
                return;
            } catch (Throwable t) {
                // never die on a bad response
                try {
                    Thread.sleep(1000L);
                } catch (InterruptedException ie) {
                    return;
                }
            }
        }
    }

    private static void prune() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<UUID, Stats>> it = CACHE.entrySet().iterator();
        while (it.hasNext()) {
            if (now > it.next().getValue().expires) it.remove();
        }
        if (CACHE.size() >= MAX_CACHE) CACHE.clear();
    }

    /** Returns the stats to cache, or null to retry later (no cache entry). */
    private static Stats fetch(UUID id, String k) {
        HttpURLConnection c = null;
        long now = System.currentTimeMillis();
        try {
            c = (HttpURLConnection)new URL(API + id.toString()).openConnection();
            c.setConnectTimeout(5000);
            c.setReadTimeout(8000);
            c.setUseCaches(false);
            c.setInstanceFollowRedirects(false);
            c.setRequestProperty("API-Key", k);
            c.setRequestProperty("User-Agent", "AstralClient/" + AstralClient.VERSION);
            c.setRequestProperty("Accept", "application/json");
            int code = c.getResponseCode();
            if (code == 403) {
                rejectedKey = k; // invalid/expired key: stop until the user changes it
                return null;
            }
            if (code == 429) {
                backoffUntil = now + 60000L;
                return null;
            }
            if (code != 200) {
                return new Stats(false, 0, 0.0, now + TTL_FAIL);
            }
            String body = read(c.getInputStream());
            if (body == null) return new Stats(false, 0, 0.0, now + TTL_FAIL);
            JsonElement re = new JsonParser().parse(body);
            if (re == null || !re.isJsonObject()) return new Stats(false, 0, 0.0, now + TTL_FAIL);
            JsonObject root = re.getAsJsonObject();
            if (!bool(root, "success")) return new Stats(false, 0, 0.0, now + TTL_FAIL);
            JsonObject p = obj(root, "player");
            if (p == null) return new Stats(false, 0, 0.0, now + TTL_OK); // never joined Hypixel / nicked
            JsonObject ach = obj(p, "achievements");
            JsonObject stats = obj(p, "stats");
            JsonObject bw = stats != null ? obj(stats, "Bedwars") : null;
            int level = ach != null ? (int)Math.max(0L, Math.min(100000L, num(ach, "bedwars_level"))) : 0;
            long fk = bw != null ? num(bw, "final_kills_bedwars") : 0L;
            long fd = bw != null ? num(bw, "final_deaths_bedwars") : 0L;
            double fkdr = fd <= 0L ? (double)fk : (double)fk / fd;
            if (Double.isNaN(fkdr) || Double.isInfinite(fkdr)) fkdr = 0.0;
            return new Stats(true, level, fkdr, now + TTL_OK);
        } catch (Throwable t) {
            return new Stats(false, 0, 0.0, now + TTL_FAIL);
        } finally {
            if (c != null) {
                try {
                    c.disconnect();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static String read(InputStream in) {
        try (InputStream is = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream(16384);
            byte[] buf = new byte[8192];
            int total = 0;
            int n;
            while ((n = is.read(buf)) > 0) {
                total += n;
                if (total > MAX_BODY) return null;
                out.write(buf, 0, n);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (Throwable t) {
            return null;
        }
    }

    private static JsonObject obj(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e != null && e.isJsonObject() ? e.getAsJsonObject() : null;
    }

    private static boolean bool(JsonObject o, String k) {
        JsonElement e = o.get(k);
        try {
            return e != null && e.isJsonPrimitive() && e.getAsBoolean();
        } catch (Exception ex) {
            return false;
        }
    }

    private static long num(JsonObject o, String k) {
        JsonElement e = o.get(k);
        try {
            if (e == null || !e.isJsonPrimitive() || !e.getAsJsonPrimitive().isNumber()) return 0L;
            double d = e.getAsDouble();
            return Double.isNaN(d) || Double.isInfinite(d) ? 0L : (long)d;
        } catch (Exception ex) {
            return 0L;
        }
    }
}
