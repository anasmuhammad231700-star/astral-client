package com.astralclient.network;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Astral cosmetics sync (plain Java 8, no Minecraft classes).
 * All network I/O runs on one low-priority daemon thread; the render/game thread only reads the cache.
 * Every network failure is silent and backs off.
 */
public final class CosmeticsSync {
    public static final class Remote {
        public String name;
        public String cape = "none";
        public boolean wings;
        public int wingsColor = -1;
        public boolean halo;
        public int haloColor = -1;
        public String hat = "none";
        public String body = "none";
        public boolean pet;
        public String aura = "none";
    }

    private static final String CONFIG_URL = "https://anasmuhammad231700-star.github.io/astral-client/api.json";
    private static final String UA = "AstralClient-HUD";
    private static final long FETCH_EVERY = 30_000L;
    private static final long REPUBLISH_EVERY = 6L * 3600_000L;
    private static final ConcurrentHashMap<String, Remote> CACHE = new ConcurrentHashMap<String, Remote>();
    private static final ThreadPoolExecutor EX = new ThreadPoolExecutor(1, 1, 30L, TimeUnit.SECONDS,
        new ArrayBlockingQueue<Runnable>(4), r -> {
            Thread t = new Thread(r, "Astral-CosmeticsSync");
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            return t;
        }, new ThreadPoolExecutor.DiscardPolicy());

    private static volatile String base;
    private static volatile long baseAt;
    private static volatile long backoffUntil;
    private static volatile long lastFetch;
    private static volatile boolean fetchInFlight;
    private static volatile boolean publishInFlight;
    private static volatile String sentSig = "";
    private static volatile long sentAt;
    private static volatile String badToken;
    private static String pendingSig;
    /** Bumped whenever the cache changes, so render-side caches know when to rebuild. */
    private static volatile int version;
    private static long pendingSince;

    static {
        EX.allowCoreThreadTimeOut(true);
    }

    private CosmeticsSync() {
    }

    public static String key(UUID id) {
        return UuidKey.of(id);   // v1.6.2: cached (called per player per frame)
    }

    public static int version() {
        return version;
    }

    public static Remote get(UUID id) {
        return id == null ? null : CACHE.get(key(id));
    }

    public static boolean isAstral(UUID id) {
        return id != null && CACHE.containsKey(key(id));
    }

    public static boolean fetchDue() {
        long now = System.currentTimeMillis();
        return !fetchInFlight && now >= backoffUntil && now - lastFetch >= FETCH_EVERY;
    }

    /** Called from the game thread with a snapshot of UUIDs (tab list / nearby players). */
    public static void fetch(Collection<UUID> ids) {
        if (ids == null) {
            return;
        }
        lastFetch = System.currentTimeMillis();
        final List<String> keys = new ArrayList<String>();
        for (UUID id : ids) {
            String k = key(id);
            if (!k.isEmpty() && !keys.contains(k)) {
                keys.add(k);
            }
            if (keys.size() >= 200) {
                break;
            }
        }
        if (keys.isEmpty()) {
            return;
        }
        fetchInFlight = true;
        submit(() -> {
            try {
                String b = base();
                if (b == null) {
                    return;
                }
                StringBuilder q = new StringBuilder();
                for (String k : keys) {
                    if (q.length() > 0) {
                        q.append(',');
                    }
                    q.append(k);
                }
                String body = http("GET", b + "/v1/cosmetics?uuids=" + q, null, null);
                if (body == null) {
                    fail();
                    return;
                }
                JsonObject users = obj(parse(body), "users");
                for (String k : keys) {
                    JsonObject u = users == null ? null : obj(users, k);
                    AstralBadges.fromServer(k, u);
                    if (u == null) {
                        CACHE.remove(k);
                    } else {
                        CACHE.put(k, toRemote(u));
                    }
                }
                if (CACHE.size() > 2000) {
                    CACHE.clear();
                }
                version++;
            } catch (Throwable t) {
                fail();
            } finally {
                fetchInFlight = false;
            }
        }, () -> fetchInFlight = false);
    }

    /**
     * Called every tick from the game thread with the local player's equipped cosmetics.
     * Publishes at start-up, after a change (debounced 2 s) and every 6 h.
     */
    public static void tickPublish(final String token, final UUID own, final String name, String cape, boolean wings, int wingsColor, boolean halo, int haloColor,
                                   String hat, String body, boolean pet, String aura) {
        if (token == null || token.length() < 20 || own == null || token.equals(badToken) || publishInFlight) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now < backoffUntil) {
            return;
        }
        final String sig = key(own) + "|" + cape + "|" + wings + "|" + wingsColor + "|" + halo + "|" + haloColor + "|" + hat + "|" + body + "|" + pet + "|" + aura;
        boolean changed = !sig.equals(sentSig);
        if (!changed && now - sentAt < REPUBLISH_EVERY) {
            pendingSig = null;
            return;
        }
        if (changed && !sentSig.isEmpty()) {
            if (!sig.equals(pendingSig)) {
                pendingSig = sig;
                pendingSince = now;
                return;
            }
            if (now - pendingSince < 2000L) {
                return;
            }
        }
        pendingSig = null;
        final JsonObject c = new JsonObject();
        c.addProperty("cape", cape == null ? "none" : cape);
        c.addProperty("wings", wings);
        c.addProperty("wingsColor", wingsColor);
        c.addProperty("halo", halo);
        c.addProperty("haloColor", haloColor);
        c.addProperty("hat", hat == null ? "none" : hat);
        c.addProperty("body", body == null ? "none" : body);
        c.addProperty("pet", pet);
        c.addProperty("aura", aura == null ? "none" : aura);
        final JsonObject payload = new JsonObject();
        payload.addProperty("uuid", key(own));
        payload.addProperty("name", name == null ? "" : name);
        payload.add("cosmetics", c);
        publishInFlight = true;
        sentSig = sig;
        sentAt = now;
        submit(() -> {
            try {
                String b = base();
                if (b == null) {
                    sentSig = "";
                    backoffUntil = System.currentTimeMillis() + 120_000L;
                    return;
                }
                int[] code = new int[1];
                String auth = AstralAuth.token(token, own, name);
                if (auth == null) {
                    sentSig = "";
                    backoffUntil = System.currentTimeMillis() + 300_000L;
                    return;
                }
                String r = http("POST", b + "/v1/cosmetics", payload.toString(), auth, code);
                if (r == null) {
                    if (code[0] == 401 || code[0] == 403) {
                        AstralAuth.reset();
                        badToken = token;
                    } else {
                        sentSig = "";
                        fail();
                    }
                } else {
                    Remote me = new Remote();
                    me.name = name;
                    me.cape = c.get("cape").getAsString();
                    me.wings = c.get("wings").getAsBoolean();
                    me.wingsColor = c.get("wingsColor").getAsInt();
                    me.halo = c.get("halo").getAsBoolean();
                    me.haloColor = c.get("haloColor").getAsInt();
                    me.hat = c.get("hat").getAsString();
                    me.body = c.get("body").getAsString();
                    me.pet = c.get("pet").getAsBoolean();
                    me.aura = c.get("aura").getAsString();
                    CACHE.put(key(own), me);
                    version++;
                }
            } catch (Throwable t) {
                sentSig = "";
                fail();
            } finally {
                publishInFlight = false;
            }
        }, () -> {
            sentSig = "";
            publishInFlight = false;
        });
    }

    private static void submit(Runnable r, Runnable onReject) {
        try {
            EX.execute(r);
        } catch (Throwable t) {
            onReject.run();
        }
    }

    private static void fail() {
        backoffUntil = System.currentTimeMillis() + 60_000L;
    }

    private static String base() {
        String sys = System.getProperty("astral.api");
        if (sys != null && sys.startsWith("http")) {
            return trim(sys);
        }
        long now = System.currentTimeMillis();
        if (base != null && now - baseAt < 3600_000L) {
            return base;
        }
        if (base == null && now - baseAt < 300_000L && baseAt != 0L) {
            return null;
        }
        baseAt = now;
        try {
            String cfg = http("GET", CONFIG_URL + "?t=" + (now / 3600_000L), null, null);
            JsonElement e = cfg == null ? null : parse(cfg);
            if (e != null && e.isJsonObject() && e.getAsJsonObject().has("api")) {
                String api = e.getAsJsonObject().get("api").getAsString();
                if (api.startsWith("https://")) {
                    base = trim(api);
                }
            }
        } catch (Throwable ignored) {
        }
        return base;
    }

    private static String trim(String s) {
        while (s.endsWith("/")) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }

    private static Remote toRemote(JsonObject u) {
        Remote r = new Remote();
        if (u.has("name") && u.get("name").isJsonPrimitive()) {
            r.name = u.get("name").getAsString();
        }
        JsonObject c = obj(u, "cosmetics");
        if (c != null) {
            r.cape = str(c, "cape", "none");
            r.wings = bool(c, "wings");
            r.wingsColor = integer(c, "wingsColor", -1);
            r.halo = bool(c, "halo");
            r.haloColor = integer(c, "haloColor", -1);
            r.hat = str(c, "hat", "none");
            r.body = str(c, "body", "none");
            r.pet = bool(c, "pet"); // only a JSON boolean true counts
            r.aura = str(c, "aura", "none");
        }
        return r;
    }

    private static String str(JsonObject o, String k, String def) {
        try {
            JsonElement e = o.get(k);
            if (e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isString()) {
                String v = e.getAsString();
                return v.length() <= 48 ? v : def;
            }
        } catch (Throwable ignored) {
        }
        return def;
    }

    private static boolean bool(JsonObject o, String k) {
        try {
            JsonElement e = o.get(k);
            return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean() && e.getAsBoolean();
        } catch (Throwable t) {
            return false;
        }
    }

    private static int integer(JsonObject o, String k, int def) {
        try {
            JsonElement e = o.get(k);
            if (e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber()) {
                return (int) e.getAsLong();
            }
        } catch (Throwable ignored) {
        }
        return def;
    }

    @SuppressWarnings("deprecation")
    private static JsonElement parse(String s) {
        return new JsonParser().parse(s);
    }

    private static JsonObject obj(JsonElement e, String k) {
        if (e == null || !e.isJsonObject()) {
            return null;
        }
        JsonElement v = e.getAsJsonObject().get(k);
        return v != null && v.isJsonObject() ? v.getAsJsonObject() : null;
    }

    private static String http(String method, String url, String body, String bearer) {
        return http(method, url, body, bearer, null);
    }

    private static String http(String method, String url, String body, String bearer, int[] codeOut) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setRequestMethod(method);
            c.setConnectTimeout(4000);
            c.setReadTimeout(5000);
            c.setUseCaches(false);
            c.setRequestProperty("User-Agent", UA);
            c.setRequestProperty("Accept", "application/json");
            if (bearer != null) {
                c.setRequestProperty("Authorization", "Bearer " + bearer);
            }
            if (body != null) {
                byte[] b = body.getBytes(StandardCharsets.UTF_8);
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json");
                c.setFixedLengthStreamingMode(b.length);
                OutputStream o = c.getOutputStream();
                o.write(b);
                o.close();
            }
            int code = c.getResponseCode();
            if (codeOut != null) {
                codeOut[0] = code;
            }
            if (code < 200 || code >= 300) {
                return null;
            }
            InputStream in = c.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                if (out.size() > 1_000_000) {
                    return null;
                }
            }
            in.close();
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (Throwable t) {
            return null;
        } finally {
            if (c != null) {
                c.disconnect();
            }
        }
    }

    public static Map<String, Remote> snapshot() {
        return CACHE;
    }
}
