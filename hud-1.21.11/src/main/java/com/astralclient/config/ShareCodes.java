package com.astralclient.config;

import com.astralclient.AstralClient;
import com.astralclient.module.HudModule;
import com.astralclient.module.Module;
import com.astralclient.module.Modules;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.KeySetting;
import com.astralclient.setting.ModeSetting;
import com.astralclient.setting.NumberSetting;
import com.astralclient.setting.Setting;
import com.astralclient.setting.StringSetting;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.stream.JsonReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import net.minecraft.SharedConstants;

/**
 * HUD layout share codes, identical on every Astral version (1.8.9 / 1.21.11 / 26.4):
 * <pre>
 *   ASTRAL1:&lt;base64( gzip( UTF-8 JSON ) )&gt;
 *   {"v":1,"mc":"1.21.11","mods":{"fps":{"on":true,"s":{"anchorX":0,"x":2.0,"scale":1.0,"color":"#FFFFFFFF",...}},...}}
 * </pre>
 * Booleans are JSON booleans, numbers JSON numbers, colours "#AARRGGBB" (a JSON number is accepted too),
 * modes their mode id, texts strings. Key binds and secret texts (API keys) are never exported.
 * Import ignores unknown modules / settings, skips values of the wrong type, clamps numbers to the
 * setting's range and leaves modules missing from the code untouched.
 */
public final class ShareCodes {
   public static final String PREFIX = "ASTRAL1:";
   public static final int FORMAT = 1;
   /** hard limits for codes pasted from untrusted sources */
   public static final int MAX_CODE_CHARS = 48000;
   public static final int MAX_JSON_BYTES = 262144;
   private static final int MAX_MODULES = 512;
   private static final int MAX_SETTINGS = 160;

   private ShareCodes() {
   }

   // ------------------------------------------------------------------ export

   public static String export() {
      JsonObject mods = new JsonObject();
      for (Module m : Modules.ALL) {
         JsonObject s = new JsonObject();
         for (Setting st : m.settings) {
            JsonElement v = exportValue(st);
            if (v != null) {
               s.add(st.id, v);
            }
         }

         JsonObject o = new JsonObject();
         o.addProperty("on", m.isEnabled());
         o.add("s", s);
         mods.add(m.id, o);
      }

      JsonObject root = new JsonObject();
      root.addProperty("v", FORMAT);
      root.addProperty("mc", SharedConstants.getCurrentVersion().name());
      root.add("mods", mods);
      byte[] json = root.toString().getBytes(StandardCharsets.UTF_8);
      try {
         ByteArrayOutputStream bos = new ByteArrayOutputStream(json.length / 3 + 64);
         try (GZIPOutputStream gz = new GZIPOutputStream(bos)) {
            gz.write(json);
         }

         return PREFIX + Base64.getEncoder().encodeToString(bos.toByteArray());
      } catch (Exception e) {
         AstralClient.LOGGER.warn("Astral share code export failed", e);
         return null;
      }
   }

   private static JsonElement exportValue(Setting st) {
      if (st instanceof KeySetting) {
         return null;
      } else if (st instanceof BoolSetting b) {
         return new JsonPrimitive(b.get());
      } else if (st instanceof NumberSetting n) {
         double v = n.get();
         return Double.isFinite(v) ? new JsonPrimitive(v) : null;
      } else if (st instanceof ColorSetting c) {
         return new JsonPrimitive(String.format(Locale.ROOT, "#%08X", c.get()));
      } else if (st instanceof ModeSetting md) {
         return new JsonPrimitive(md.get());
      } else if (st instanceof StringSetting s) {
         return s.secret ? null : new JsonPrimitive(s.get());
      } else {
         return null;
      }
   }

   // ------------------------------------------------------------------ import

   /** Outcome of an import: ok + how many modules were applied, or an error key (astralclient.share.err.*). */
   public record Result(boolean ok, int modules, String error) {
   }

   private record Change(Setting setting, Object value) {
   }

   public static Result importCode(String raw) {
      if (raw == null) {
         return new Result(false, 0, "empty");
      }

      if (raw.length() > MAX_CODE_CHARS + 64) {
         return new Result(false, 0, "tooLong");
      }

      StringBuilder sb = new StringBuilder(raw.length());
      for (int i = 0; i < raw.length(); i++) {
         char c = raw.charAt(i);
         if (!Character.isWhitespace(c)) {
            sb.append(c);
         }
      }

      String code = sb.toString();
      if (code.isEmpty()) {
         return new Result(false, 0, "empty");
      }

      if (!code.startsWith(PREFIX)) {
         return new Result(false, 0, "prefix");
      }

      String b64 = code.substring(PREFIX.length());
      if (b64.isEmpty() || b64.length() > MAX_CODE_CHARS) {
         return new Result(false, 0, b64.isEmpty() ? "corrupt" : "tooLong");
      }

      for (int i = 0; i < b64.length(); i++) {
         char c = b64.charAt(i);
         boolean okChar = c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z' || c >= '0' && c <= '9' || c == '+' || c == '/' || c == '=' || c == '-' || c == '_';
         if (!okChar) {
            return new Result(false, 0, "corrupt");
         }
      }

      JsonObject root;
      try {
         byte[] gz = b64.indexOf('-') >= 0 || b64.indexOf('_') >= 0 ? Base64.getUrlDecoder().decode(b64) : Base64.getDecoder().decode(b64);
         byte[] json = gunzip(gz, MAX_JSON_BYTES);
         if (json == null) {
            return new Result(false, 0, "tooLong");
         }

         JsonReader reader = new JsonReader(new StringReader(new String(json, StandardCharsets.UTF_8)));
         reader.setStrictness(com.google.gson.Strictness.STRICT);
         JsonElement e = JsonParser.parseReader(reader);
         if (e == null || !e.isJsonObject() || reader.peek() != com.google.gson.stream.JsonToken.END_DOCUMENT) {
            return new Result(false, 0, "corrupt");
         }

         root = e.getAsJsonObject();
      } catch (Throwable t) {
         return new Result(false, 0, "corrupt");
      }

      JsonElement ver = root.get("v");
      if (ver == null || !ver.isJsonPrimitive() || !ver.getAsJsonPrimitive().isNumber()) {
         return new Result(false, 0, "corrupt");
      }

      if (ver.getAsDouble() != FORMAT) {
         return new Result(false, 0, "version");
      }

      JsonElement modsEl = root.get("mods");
      if (modsEl == null || !modsEl.isJsonObject()) {
         return new Result(false, 0, "corrupt");
      }

      JsonObject mods = modsEl.getAsJsonObject();
      if (mods.size() > MAX_MODULES) {
         return new Result(false, 0, "tooLong");
      }

      // validate everything first, then apply in one go (a bad code never half-applies)
      List<Change> changes = new ArrayList<>();
      List<Module> touched = new ArrayList<>();
      List<Boolean> enable = new ArrayList<>();
      for (Map.Entry<String, JsonElement> me : mods.entrySet()) {
         Module m = Modules.byId(me.getKey());
         if (m == null || !me.getValue().isJsonObject()) {
            continue;
         }

         JsonObject o = me.getValue().getAsJsonObject();
         Boolean on = null;
         JsonElement onEl = o.get("on");
         if (onEl != null && onEl.isJsonPrimitive() && onEl.getAsJsonPrimitive().isBoolean()) {
            on = onEl.getAsBoolean();
         }

         JsonElement sEl = o.get("s");
         if (sEl != null && sEl.isJsonObject()) {
            JsonObject s = sEl.getAsJsonObject();
            if (s.size() > MAX_SETTINGS) {
               return new Result(false, 0, "tooLong");
            }

            for (Setting st : m.settings) {
               JsonElement v = s.get(st.id);
               if (v != null) {
                  Object parsed = parse(st, v);
                  if (parsed != null) {
                     changes.add(new Change(st, parsed));
                  }
               }
            }
         }

         touched.add(m);
         enable.add(on);
      }

      if (touched.isEmpty()) {
         return new Result(false, 0, "nothing");
      }

      for (Change c : changes) {
         apply(c.setting(), c.value());
      }

      for (int i = 0; i < touched.size(); i++) {
         Boolean on = enable.get(i);
         if (on != null) {
            touched.get(i).enabled.set(on);
         }
      }

      for (HudModule h : Modules.HUD) {
         h.forceRefresh();
      }

      AstralConfig.save();
      return new Result(true, touched.size(), null);
   }

   /** Type-checks one value; returns the parsed value or null when it must be skipped. */
   private static Object parse(Setting st, JsonElement v) {
      if (!v.isJsonPrimitive()) {
         return null;
      }

      JsonPrimitive p = v.getAsJsonPrimitive();
      if (st instanceof KeySetting) {
         return null;
      } else if (st instanceof BoolSetting) {
         return p.isBoolean() ? p.getAsBoolean() : null;
      } else if (st instanceof NumberSetting n) {
         if (!p.isNumber()) {
            return null;
         }

         double d = p.getAsDouble();
         if (!Double.isFinite(d)) {
            return null;
         }

         return Math.max(n.min, Math.min(n.max, d));
      } else if (st instanceof ColorSetting) {
         if (p.isNumber()) {
            double d = p.getAsDouble();
            return Double.isFinite(d) ? (int)(long)d : null;
         } else if (p.isString()) {
            String s = p.getAsString();
            if (s.startsWith("#")) {
               s = s.substring(1);
            }

            if (s.length() != 6 && s.length() != 8) {
               return null;
            }

            for (int i = 0; i < s.length(); i++) {
               if (Character.digit(s.charAt(i), 16) < 0) {
                  return null;
               }
            }

            int c = (int)Long.parseLong(s, 16);
            return s.length() == 6 ? c | 0xFF000000 : c;
         } else {
            return null;
         }
      } else if (st instanceof ModeSetting md) {
         if (!p.isString()) {
            return null;
         }

         String s = p.getAsString();
         for (int i = 0; i < md.modes.length; i++) {
            if (md.modes[i].equals(s)) {
               return i;
            }
         }

         return null;
      } else if (st instanceof StringSetting ss) {
         if (ss.secret || !p.isString()) {
            return null;
         }

         String s = p.getAsString();
         StringBuilder b = new StringBuilder(Math.min(s.length(), ss.maxLength));
         for (int i = 0; i < s.length() && b.length() < ss.maxLength; i++) {
            char c = s.charAt(i);
            if (c >= ' ' && c != 127) {
               b.append(c);
            }
         }

         return b.toString();
      } else {
         return null;
      }
   }

   private static void apply(Setting st, Object v) {
      if (st instanceof BoolSetting b) {
         b.set((Boolean)v);
      } else if (st instanceof NumberSetting n) {
         n.set((Double)v);
      } else if (st instanceof ColorSetting c) {
         c.set((Integer)v);
      } else if (st instanceof ModeSetting md) {
         md.setIndex((Integer)v);
      } else if (st instanceof StringSetting s) {
         s.set((String)v);
      }
   }

   private static byte[] gunzip(byte[] data, int limit) throws Exception {
      try (InputStream in = new GZIPInputStream(new ByteArrayInputStream(data), 4096)) {
         ByteArrayOutputStream out = new ByteArrayOutputStream(Math.min(limit, data.length * 6 + 64));
         byte[] buf = new byte[4096];
         int total = 0;
         int n;
         while ((n = in.read(buf)) > 0) {
            total += n;
            if (total > limit) {
               return null;
            }

            out.write(buf, 0, n);
         }

         return out.toByteArray();
      }
   }
}
