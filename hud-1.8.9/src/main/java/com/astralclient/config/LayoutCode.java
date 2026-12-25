package com.astralclient.config;

import com.astralclient.AstralClient;
import com.astralclient.module.HudModule;
import com.astralclient.module.Modules;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.ModeSetting;
import com.astralclient.setting.NumberSetting;
import com.astralclient.setting.Setting;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map.Entry;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * HUD layout share codes: "ASTRAL1:" + base64(gzip(json)).
 * JSON: {"v":1,"m":{"<hudModuleId>":{"e":true,"s":{"<settingId>":value,...}},...}}
 * Only HUD modules are exported (position, anchor, scale and their visual settings, enabled state). Key binds and text
 * settings are never exported/imported. Settings equal to their default are omitted; on import a known module present in
 * the code gets every omitted setting reset to its default, so the layout is reproduced exactly. Modules missing from the
 * code are left untouched. Import is all-or-nothing: the whole code is validated before anything is applied.
 */
public final class LayoutCode {
    public static final String PREFIX = "ASTRAL1:";
    public static final int VERSION = 1;
    private static final int MAX_CODE_CHARS = 32 * 1024;
    private static final int MAX_GZIP_BYTES = 24 * 1024;
    private static final int MAX_JSON_BYTES = 256 * 1024;
    private static final int MAX_MODULES = 256;
    private static final int MAX_SETTINGS = 128;
    private static final Pattern HEX_COLOR = Pattern.compile("#?[0-9A-Fa-f]{6,8}");
    private static final Gson GSON = new Gson();

    private LayoutCode() {
    }

    /** Outcome of an import: ok + number of modules applied, or the i18n key of the error. */
    public static final class Result {
        public final boolean ok;
        public final int modules;
        public final String errorKey;

        private Result(boolean ok, int modules, String errorKey) {
            this.ok = ok;
            this.modules = modules;
            this.errorKey = errorKey;
        }

        static Result fail(String key) {
            return new Result(false, 0, key);
        }
    }

    static boolean exportable(Setting s) {
        return s instanceof BoolSetting || s instanceof NumberSetting || s instanceof ColorSetting || s instanceof ModeSetting;
    }

    private static boolean isDefault(Setting s) {
        if (s instanceof BoolSetting) {
            BoolSetting b = (BoolSetting)s;
            return b.get() == b.def;
        } else if (s instanceof NumberSetting) {
            NumberSetting n = (NumberSetting)s;
            return Math.abs(n.get() - n.def) < 1.0E-9;
        } else if (s instanceof ColorSetting) {
            ColorSetting c = (ColorSetting)s;
            return c.get() == c.def;
        } else if (s instanceof ModeSetting) {
            ModeSetting m = (ModeSetting)s;
            return m.index() == m.def;
        }
        return false;
    }

    /** Builds the share code of the current HUD layout. Never returns null. */
    public static String export() {
        JsonObject root = new JsonObject();
        root.addProperty("v", VERSION);
        JsonObject mods = new JsonObject();
        for (HudModule m : Modules.HUD) {
            if (!m.listed()) continue;
            JsonObject o = new JsonObject();
            o.addProperty("e", m.isEnabled());
            JsonObject s = new JsonObject();
            for (Setting st : m.settings) {
                if (st == m.enabled || !exportable(st) || isDefault(st)) continue;
                if (st instanceof NumberSetting) {
                    // compact numbers: positions are rounded to 1/100 px
                    double v = ((NumberSetting)st).get();
                    double r = Math.round(v * 100.0) / 100.0;
                    if (r == Math.rint(r)) s.addProperty(st.id, (long)r);
                    else s.addProperty(st.id, r);
                } else {
                    s.add(st.id, st.save());
                }
            }
            if (s.entrySet().size() > 0) o.add("s", s);
            mods.add(m.id, o);
        }
        root.add("m", mods);
        try {
            byte[] json = GSON.toJson(root).getBytes(StandardCharsets.UTF_8);
            ByteArrayOutputStream bos = new ByteArrayOutputStream(json.length / 3 + 64);
            GZIPOutputStream gz = new GZIPOutputStream(bos);
            gz.write(json);
            gz.close();
            return PREFIX + Base64.getEncoder().encodeToString(bos.toByteArray());
        } catch (Exception e) {
            AstralClient.LOGGER.warn("Astral: export layout failed", e);
            return "";
        }
    }

    private static final class Pending {
        final HudModule module;
        final Boolean enabled;
        final List<Setting> settings = new ArrayList<>();
        final List<JsonElement> values = new ArrayList<>();

        Pending(HudModule module, Boolean enabled) {
            this.module = module;
            this.enabled = enabled;
        }
    }

    private static HudModule hud(String id) {
        for (HudModule m : Modules.HUD) {
            if (m.id.equals(id)) return m;
        }
        return null;
    }

    private static Setting setting(HudModule m, String id) {
        for (Setting s : m.settings) {
            if (s != m.enabled && s.id.equals(id)) return s;
        }
        return null;
    }

    /** Strict type check of one value against its setting; returns the normalized value or null when it is invalid. */
    private static JsonElement validate(Setting s, JsonElement v) {
        if (v == null || !v.isJsonPrimitive()) return null;
        JsonPrimitive p = v.getAsJsonPrimitive();
        if (s instanceof BoolSetting) {
            return p.isBoolean() ? p : null;
        } else if (s instanceof NumberSetting) {
            if (!p.isNumber()) return null;
            double d;
            try {
                d = p.getAsDouble();
            } catch (Exception e) {
                return null;
            }
            if (Double.isNaN(d) || Double.isInfinite(d)) return null;
            NumberSetting n = (NumberSetting)s;
            return new JsonPrimitive(Math.max(n.min, Math.min(n.max, d)));
        } else if (s instanceof ColorSetting) {
            if (!p.isString()) return null;
            String c = p.getAsString();
            if (c.length() > 9 || !HEX_COLOR.matcher(c).matches()) return null;
            String hex = c.startsWith("#") ? c.substring(1) : c;
            if (hex.length() == 7) return null;
            // 6 digits = opaque RGB (without this the color would load fully transparent)
            return new JsonPrimitive("#" + (hex.length() == 6 ? "FF" + hex : hex).toUpperCase(java.util.Locale.ROOT));
        } else if (s instanceof ModeSetting) {
            if (!p.isString()) return null;
            String c = p.getAsString();
            for (String mode : ((ModeSetting)s).modes) {
                if (mode.equals(c)) return p;
            }
            return null;
        }
        return null;
    }

    /** Validates and, only if the whole code is valid, applies it and saves the config. */
    public static Result importCode(String raw) {
        if (raw == null) return Result.fail("astralclient.layout.empty");
        String code = raw.trim();
        if (code.isEmpty()) return Result.fail("astralclient.layout.empty");
        if (code.length() > MAX_CODE_CHARS) return Result.fail("astralclient.layout.tooBig");
        if (!code.startsWith(PREFIX)) {
            return code.startsWith("ASTRAL") ? Result.fail("astralclient.layout.version") : Result.fail("astralclient.layout.invalid");
        }
        StringBuilder b64 = new StringBuilder(code.length());
        for (int i = PREFIX.length(); i < code.length(); i++) {
            char c = code.charAt(i);
            if (c == ' ' || c == '\n' || c == '\r' || c == '\t') continue;
            boolean ok = c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z' || c >= '0' && c <= '9' || c == '+' || c == '/' || c == '=';
            if (!ok) return Result.fail("astralclient.layout.invalid");
            b64.append(c);
        }
        JsonObject root;
        try {
            byte[] gz = Base64.getDecoder().decode(b64.toString());
            if (gz.length == 0 || gz.length > MAX_GZIP_BYTES) return Result.fail("astralclient.layout.invalid");
            byte[] json = gunzip(gz);
            if (json == null) return Result.fail("astralclient.layout.invalid");
            JsonElement e = new JsonParser().parse(new String(json, StandardCharsets.UTF_8));
            if (e == null || !e.isJsonObject()) return Result.fail("astralclient.layout.invalid");
            root = e.getAsJsonObject();
        } catch (Throwable t) {
            return Result.fail("astralclient.layout.invalid");
        }

        JsonElement ver = root.get("v");
        if (ver == null || !ver.isJsonPrimitive() || !ver.getAsJsonPrimitive().isNumber()) return Result.fail("astralclient.layout.invalid");
        double vd;
        try {
            vd = ver.getAsDouble();
        } catch (Exception ex) {
            return Result.fail("astralclient.layout.invalid");
        }
        if (vd != VERSION) return Result.fail("astralclient.layout.version");
        JsonElement me = root.get("m");
        if (me == null || !me.isJsonObject()) return Result.fail("astralclient.layout.invalid");
        JsonObject mods = me.getAsJsonObject();
        if (mods.entrySet().size() > MAX_MODULES) return Result.fail("astralclient.layout.tooBig");

        List<Pending> todo = new ArrayList<>();
        for (Entry<String, JsonElement> me2 : mods.entrySet()) {
            HudModule m = hud(me2.getKey());
            if (m == null || !m.listed()) continue; // unknown module (other version): ignored
            if (!me2.getValue().isJsonObject()) return Result.fail("astralclient.layout.invalid");
            JsonObject o = me2.getValue().getAsJsonObject();
            Boolean en = null;
            JsonElement ee = o.get("e");
            if (ee != null) {
                if (!ee.isJsonPrimitive() || !ee.getAsJsonPrimitive().isBoolean()) return Result.fail("astralclient.layout.invalid");
                en = ee.getAsBoolean();
            }
            Pending p = new Pending(m, en);
            JsonElement se = o.get("s");
            if (se != null) {
                if (!se.isJsonObject()) return Result.fail("astralclient.layout.invalid");
                JsonObject s = se.getAsJsonObject();
                if (s.entrySet().size() > MAX_SETTINGS) return Result.fail("astralclient.layout.tooBig");
                for (Entry<String, JsonElement> st : s.entrySet()) {
                    Setting set = setting(m, st.getKey());
                    if (set == null || !exportable(set)) continue; // unknown setting: ignored
                    JsonElement v = validate(set, st.getValue());
                    if (v == null) return Result.fail("astralclient.layout.invalid");
                    p.settings.add(set);
                    p.values.add(v);
                }
            }
            todo.add(p);
        }
        if (todo.isEmpty()) return Result.fail("astralclient.layout.noModules");

        // everything is valid: apply
        for (Pending p : todo) {
            HudModule m = p.module;
            for (Setting s : m.settings) {
                if (s == m.enabled || !exportable(s)) continue;
                int i = p.settings.indexOf(s);
                try {
                    if (i >= 0) {
                        s.load(p.values.get(i));
                    } else {
                        s.reset();
                    }
                } catch (Throwable t) {
                    AstralClient.LOGGER.warn("Astral: layout setting {}.{} not applied", m.id, s.id, t);
                }
            }
            if (p.enabled != null) {
                try {
                    m.enabled.set(p.enabled);
                } catch (Throwable t) {
                    AstralClient.LOGGER.warn("Astral: layout enable {} failed", m.id, t);
                }
            }
            m.forceRefresh();
        }
        AstralConfig.save();
        return new Result(true, todo.size(), null);
    }

    private static byte[] gunzip(byte[] gz) {
        try (InputStream in = new GZIPInputStream(new ByteArrayInputStream(gz))) {
            ByteArrayOutputStream out = new ByteArrayOutputStream(4096);
            byte[] buf = new byte[4096];
            int total = 0;
            int n;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > MAX_JSON_BYTES) return null; // zip bomb guard
                out.write(buf, 0, n);
            }
            return out.toByteArray();
        } catch (Throwable t) {
            return null;
        }
    }
}
