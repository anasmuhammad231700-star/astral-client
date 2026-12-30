package com.astralclient.network;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Astral rank badges (plain Java 8, no Minecraft classes; same file in every mod version).
 *
 * The badge (Astral "A" mark next to the name) is only ever drawn for players the cosmetics backend
 * lists as Astral users, i.e. Mojang-verified accounts (certificate-signed publish). This class only
 * decides the COLOUR, by rank:
 *   1. "rank" field the Worker returns with each /v1/cosmetics user (server-side, verified accounts only);
 *   2. the public rank directory ranks.json (GitHub Pages, the single place where ranks are edited);
 *   3. the last copy of that directory cached on disk (config/astralclient/ranks-cache.json);
 *   4. the built-in founder UUID;
 *   5. otherwise USER (white).
 * Every network failure is silent; with no network at all every Astral user simply shows a white badge.
 */
public final class AstralBadges {
    public enum Rank {
        USER("user", 0xF2F3F7),
        BETA("beta", 0x4FD8EB),
        PLUS("plus", 0xF5C451),
        CREATOR("creator", 0xF472D0),
        STAFF("staff", 0xFF4D5E),
        FOUNDER("founder", 0x7C8CFF);

        public final String id;
        public final int rgb;

        Rank(String id, int rgb) {
            this.id = id;
            this.rgb = rgb;
        }

        public static Rank of(String s) {
            if (s == null) return null;
            String v = s.trim().toLowerCase();
            if (v.equals("owner")) return FOUNDER;
            if (v.equals("partner")) return CREATOR;
            if (v.equals("premium") || v.equals("astral+")) return PLUS;
            for (Rank r : values()) {
                if (r.id.equals(v)) return r;
            }
            return null;
        }
    }

    public static final String RANKS_URL = "https://anasmuhammad231700-star.github.io/astral-client/ranks.json";
    /** Founder of Astral Client (Mojang account UUID, cannot be claimed by name). */
    public static final String FOUNDER_UUID = "72856044167848e8b44fd14baabff204";
    private static final long DIR_EVERY = 3600_000L;
    private static final long DIR_RETRY = 600_000L;
    private static final ConcurrentHashMap<String, Rank> SERVER = new ConcurrentHashMap<String, Rank>();
    private static volatile Map<String, Rank> directory = new ConcurrentHashMap<String, Rank>();
    private static volatile long dirNext;
    private static volatile boolean dirBusy;
    private static volatile boolean diskLoaded;

    private AstralBadges() {
    }

    public static String key(UUID id) {
        return UuidKey.of(id);   // v1.6.2: cached (called per player per frame)
    }

    /** Rank colour for a player that IS an Astral user. Never null. Cheap: safe on the render thread. */
    public static Rank rankOf(UUID id) {
        poke();
        String k = key(id);
        if (k.isEmpty()) return Rank.USER;
        Rank r = SERVER.get(k);
        if (r == null) r = directory.get(k);
        if (r == null && FOUNDER_UUID.equals(k)) r = Rank.FOUNDER;
        return r == null ? Rank.USER : r;
    }

    /** RGB (no alpha) to tint the badge with. Founder breathes between the accent and a lighter tint every ~2.8 s. */
    public static int color(Rank r) {
        if (r != Rank.FOUNDER) return r.rgb;
        double t = (System.currentTimeMillis() % 2800L) / 2800.0;
        double k = 0.5 - 0.5 * Math.cos(t * Math.PI * 2.0);
        return lerp(0x7C8CFF, 0xC3CBFF, k);
    }

    public static int lerp(int a, int b, double k) {
        int r = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * k);
        int g = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * k);
        int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * k);
        return r << 16 | g << 8 | bl;
    }

    /** Called by CosmeticsSync for every user object of a /v1/cosmetics answer. Older Workers send no rank: keep what we know. */
    static void fromServer(String k, JsonObject u) {
        try {
            if (k == null || u == null || !u.has("rank")) return;
            JsonElement e = u.get("rank");
            Rank r = e != null && e.isJsonPrimitive() ? Rank.of(e.getAsString()) : null;
            if (r == null) SERVER.remove(k);
            else SERVER.put(k, r);
            if (SERVER.size() > 4000) SERVER.clear();
        } catch (Throwable ignored) {
        }
    }

    /** Refreshes the rank directory in the background (hourly; 10 min after a failure). */
    private static void poke() {
        long now = System.currentTimeMillis();
        if (dirBusy || now < dirNext) return;
        dirBusy = true;
        dirNext = now + DIR_RETRY;
        try {
            Thread t = new Thread(AstralBadges::refresh, "Astral-Badges");
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            t.start();
        } catch (Throwable t) {
            dirBusy = false;
        }
    }

    private static void refresh() {
        try {
            if (!diskLoaded) {
                diskLoaded = true;
                String c = read(cacheFile());
                Map<String, Rank> m = c == null ? null : parseDirectory(c);
                if (m != null) directory = m;
            }
            String body = get(RANKS_URL + "?t=" + (System.currentTimeMillis() / DIR_EVERY));
            Map<String, Rank> m = body == null ? null : parseDirectory(body);
            if (m != null) {
                directory = m;
                dirNext = System.currentTimeMillis() + DIR_EVERY;
                write(cacheFile(), body);
            }
        } catch (Throwable ignored) {
        } finally {
            dirBusy = false;
        }
    }

    @SuppressWarnings("deprecation")
    static Map<String, Rank> parseDirectory(String s) {
        try {
            JsonElement e = new JsonParser().parse(s);
            if (e == null || !e.isJsonObject()) return null;
            JsonElement re = e.getAsJsonObject().get("ranks");
            if (re == null || !re.isJsonObject()) return null;
            Map<String, Rank> m = new ConcurrentHashMap<String, Rank>();
            for (Map.Entry<String, JsonElement> en : re.getAsJsonObject().entrySet()) {
                String k = en.getKey().replace("-", "").toLowerCase();
                if (!k.matches("[0-9a-f]{32}") || !en.getValue().isJsonPrimitive()) continue;
                Rank r = Rank.of(en.getValue().getAsString());
                if (r != null) m.put(k, r);
                if (m.size() >= 5000) break;
            }
            return m;
        } catch (Throwable t) {
            return null;
        }
    }

    private static File cacheFile() {
        File dir;
        try {
            dir = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("astralclient").toFile();
        } catch (Throwable t) {
            dir = new File("config", "astralclient");
        }
        return new File(dir, "ranks-cache.json");
    }

    private static String read(File f) {
        try {
            if (!f.isFile() || f.length() > 1_000_000L) return null;
            InputStream in = new FileInputStream(f);
            try {
                return new String(readAll(in), StandardCharsets.UTF_8);
            } finally {
                in.close();
            }
        } catch (Throwable t) {
            return null;
        }
    }

    private static void write(File f, String s) {
        try {
            f.getParentFile().mkdirs();
            File tmp = new File(f.getPath() + ".part");
            FileOutputStream o = new FileOutputStream(tmp);
            try {
                o.write(s.getBytes(StandardCharsets.UTF_8));
            } finally {
                o.close();
            }
            if (!tmp.renameTo(f)) {
                f.delete();
                tmp.renameTo(f);
            }
        } catch (Throwable ignored) {
        }
    }

    private static byte[] readAll(InputStream in) throws java.io.IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
            if (out.size() > 1_000_000) throw new java.io.IOException("too large");
        }
        return out.toByteArray();
    }

    private static String get(String url) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(4000);
            c.setReadTimeout(5000);
            c.setUseCaches(false);
            c.setRequestProperty("User-Agent", "AstralClient-HUD");
            c.setRequestProperty("Accept", "application/json");
            if (c.getResponseCode() != 200) return null;
            InputStream in = c.getInputStream();
            try {
                return new String(readAll(in), StandardCharsets.UTF_8);
            } finally {
                in.close();
            }
        } catch (Throwable t) {
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }
}
