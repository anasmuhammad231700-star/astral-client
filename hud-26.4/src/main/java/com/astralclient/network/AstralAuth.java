package com.astralclient.network;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

/**
 * Proves to the Astral server who the player is without ever sending the Minecraft token.
 * Uses the Mojang-signed player certificate (the same one chat signing uses): the server checks
 * Mojang's signature on the certificate, then our signature made with its private key.
 * (Microsoft blocks token checks coming from Cloudflare, so the old Bearer token could never be verified.)
 */
public final class AstralAuth {
    private static String certFor;
    private static PrivateKey priv;
    private static String pubB64;
    private static String psigB64;
    private static long expMs;
    private static long refreshAt;

    private AstralAuth() {
    }

    public static synchronized void reset() {
        certFor = null;
        priv = null;
    }

    /** Called off the game thread. Returns the value for "Authorization: Bearer ...", or null. */
    public static synchronized String token(String mcToken, UUID uuid, String name) {
        try {
            if (mcToken == null || uuid == null) {
                return null;
            }
            long now = System.currentTimeMillis();
            String who = uuid + "|" + mcToken.hashCode();
            if (priv == null || !who.equals(certFor) || now > refreshAt || now > expMs - 60_000L) {
                if (!fetchCert(mcToken)) {
                    return null;
                }
                certFor = who;
            }
            String u = uuid.toString().replace("-", "").toLowerCase();
            long ts = System.currentTimeMillis();
            Signature s = Signature.getInstance("SHA256withRSA");
            s.initSign(priv);
            s.update(("astral1|" + u + "|" + ts).getBytes(StandardCharsets.UTF_8));
            JsonObject o = new JsonObject();
            o.addProperty("uuid", u);
            o.addProperty("name", name == null ? "" : name);
            o.addProperty("exp", expMs);
            o.addProperty("ts", ts);
            o.addProperty("pub", pubB64);
            o.addProperty("psig", psigB64);
            o.addProperty("sig", Base64.getEncoder().encodeToString(s.sign()));
            return "astral1." + Base64.getEncoder().encodeToString(o.toString().getBytes(StandardCharsets.UTF_8));
        } catch (Throwable t) {
            return null;
        }
    }

    private static String pemBody(String pem) {
        return pem.replaceAll("-----[A-Z ]+-----", "").replaceAll("\\s", "");
    }

    private static boolean fetchCert(String mcToken) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL("https://api.minecraftservices.com/player/certificates").openConnection();
        c.setRequestMethod("POST");
        c.setConnectTimeout(5000);
        c.setReadTimeout(8000);
        c.setRequestProperty("Authorization", "Bearer " + mcToken);
        c.setRequestProperty("Content-Type", "application/json");
        c.setRequestProperty("User-Agent", "AstralClient");
        c.setDoOutput(true);
        OutputStream os = c.getOutputStream();
        os.write("{}".getBytes(StandardCharsets.UTF_8));
        os.close();
        if (c.getResponseCode() != 200) {
            c.disconnect();
            return false;
        }
        InputStream in = c.getInputStream();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
        }
        in.close();
        JsonObject o = new JsonParser().parse(new String(out.toByteArray(), StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject kp = o.getAsJsonObject("keyPair");
        byte[] pk = Base64.getMimeDecoder().decode(pemBody(kp.get("privateKey").getAsString()));
        priv = KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(pk));
        pubB64 = pemBody(kp.get("publicKey").getAsString());
        psigB64 = o.get("publicKeySignatureV2").getAsString().replaceAll("\\s", "");
        expMs = Instant.parse(o.get("expiresAt").getAsString()).toEpochMilli();
        long r = o.has("refreshedAfter") ? Instant.parse(o.get("refreshedAfter").getAsString()).toEpochMilli() : expMs - 3600_000L;
        refreshAt = Math.min(r, expMs - 60_000L);
        return true;
    }
}
