package org.telegram.messenger.x5vpn;

import android.content.Context;
import android.util.Base64;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Aura's {@code com.tele.auravpn.WarpRegistrar}, ported: ask Cloudflare for a WARP device, once.
 *
 * <p>Copied from {@code WarpRegistrar.java} in the inspected APK, with the literals kept as they are:
 * <pre>MASQUE_API = "/v0a4471/reg"
 * MASQUE_HEADERS = { "User-Agent": "WARP for Android",
 *                    "CF-Client-Version": "a-6.35-4471",
 *                    "Content-Type": "application/json; charset=UTF-8" }
 * body = { install_id:"", fcm_token:"", tos:&lt;Instant&gt;, type:"Android", model:"PC",
 *          locale:"en_US", warp_enabled:true, key:&lt;base64 public key&gt; }</pre>
 * (the {@code registerWarp()} variant adds {@code serial_number}/{@code key_type}/{@code tunnel_type}
 * and uses {@code User-Agent: insomnia/13.0.2}; both hit the same endpoint family). The reason for
 * the version string is that Cloudflare's registration API is versioned by client release — and
 * {@code v0a4471} is what the core in this build already knows: a literal scan of
 * {@code lib/arm64-v8a/libhiddifycore.so} finds {@code api.cloudflareclient.com} and {@code v0a4471},
 * which is why this is "the same server", not a new one.
 *
 * <p><b>What this buys, precisely.</b> {@code v2/config/warp.go:159-161} returns the caller's
 * {@code WireguardConfig} unchanged when {@code PrivateKey != ""} — i.e. supplying a stored account
 * makes the core skip registration on every connect. Without it, build #16 re-registered a device for
 * every single press of "connect", which is the multi-second wait she measured
 * ("يتصل بس يتأخر يعني 10 ثواني") while Aura is up in under 3.
 *
 * <p>Failure is not fatal anywhere: every problem returns null, and the caller then behaves exactly
 * as #16 did. This can only make a connect faster, never able to break one.
 */
public final class X5WarpRegistrar {

    private X5WarpRegistrar() {}

    private static final String REG = "https://api.cloudflareclient.com/v0a4471/reg";
    private static final String UA = "WARP for Android";
    private static final String CF_VERSION = "a-6.35-4471";

    private static volatile boolean warming;

    /**
     * Register once, in the background, and store the result. Safe to call from anywhere and as often
     * as anything: a second call while one is running does nothing. Called both when the switch is
     * turned on ({@code X5Vpn.startNow}) and when the service starts without an account, so that the
     * first press of "connect" is already warm and every later one needs no signup round trip.
     */
    public static void warmUp(Context context) {
        if (warming || X5WarpAccount.load(context) != null) {
            return;
        }
        warming = true;
        final Context c = context.getApplicationContext();
        Thread t = new Thread(() -> {
            try {
                X5WarpAccount a = register(c);
                if (a == null) {
                    android.util.Log.i("X5Vpn", "WARP account registration failed; the core will register itself");
                    return;
                }
                X5WarpAccount.save(c, a);
                android.util.Log.i("X5Vpn", "WARP account stored (" + a.localAddressIpv4 + ")");
            } finally {
                warming = false;
            }
        }, "x5-warm-account");
        t.setDaemon(true);
        t.start();
    }

    /** @return a stored-ready account, or null (no network, old API, refused, timed out). */
    public static X5WarpAccount register(Context context) {
        if (X5VpnService.tunnelIsLive()) {
            // Registering through our own dead-or-dialing tunnel would hang on the very thing we are
            // trying to make fast. Re-registration happens on the next connect attempt while offline.
            return null;
        }
        HttpURLConnection c = null;
        try {
            String[] keys = curve25519();
            if (keys == null) {
                return null;
            }
            String tos = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).format(
                    new Date());
            tos = tos.replace("Z", "+00:00");          // Aura sends an java.time.Instant: offset form
            JSONObject body = new JSONObject();
            body.put("install_id", "");
            body.put("fcm_token", "");
            body.put("tos", tos);
            body.put("type", "Android");
            body.put("model", android.os.Build.MODEL == null ? "PC" : android.os.Build.MODEL);
            body.put("locale", "en_US");
            body.put("warp_enabled", true);
            body.put("key", keys[0]);

            c = (HttpURLConnection) new URL(REG).openConnection();
            c.setRequestMethod("POST");
            c.setConnectTimeout(4000);
            c.setReadTimeout(6000);
            c.setDoOutput(true);
            c.setRequestProperty("User-Agent", UA);
            c.setRequestProperty("CF-Client-Version", CF_VERSION);
            c.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            byte[] out = body.toString().getBytes("UTF-8");
            try (OutputStream os = c.getOutputStream()) {
                os.write(out);
            }
            int code = c.getResponseCode();
            if (code != 200) {
                return null;
            }
            StringBuilder sb = new StringBuilder();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(
                    c.getInputStream(), "UTF-8"))) {
                String line;
                while ((line = r.readLine()) != null) {
                    sb.append(line);
                }
            }
            return parse(sb.toString(), keys[1]);
        } catch (Throwable t) {
            return null;
        } finally {
            if (c != null) {
                try {
                    c.disconnect();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** The response's {@code config.interface} + {@code config.peers[0]} — the four engine fields. */
    private static X5WarpAccount parse(String json, String fallbackPrivateKey) {
        try {
            JSONObject config = new JSONObject(json).optJSONObject("config");
            if (config == null) {
                return null;
            }
            JSONObject iface = config.optJSONObject("interface");
            JSONObject peer = config.optJSONArray("peers") == null
                    ? null : config.optJSONArray("peers").optJSONObject(0);
            if (iface == null || peer == null) {
                return null;
            }
            JSONObject addrs = iface.optJSONObject("addresses");
            X5WarpAccount a = new X5WarpAccount();
            String priv = iface.optString("private_key", "");
            a.privateKey = priv.length() > 0 ? priv : fallbackPrivateKey;
            a.peerPublicKey = peer.optString("public_key", "");
            a.localAddressIpv4 = addrs == null ? "" : addrs.optString("v4", "");
            a.localAddressIpv6 = addrs == null ? "" : addrs.optString("v6", "");
            a.registeredAt = System.currentTimeMillis();
            return X5WarpAccount.usable(a) ? a : null;
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * A curve25519 key pair as two base64 strings — {public, private}.
     *
     * <p>JCA returns DER wrappers, not raw keys. Measured on a real JVM in this session rather than
     * assumed (my first guess at the wrapper length was wrong, which is why it was measured):
     * <pre>public  DER = 46 bytes = 302c300706032b656e0500032100 || raw32
     * private DER = 48 bytes = 302e020100300706032b656e05000420 || raw32</pre>
     * so the last 32 bytes of each {@code getEncoded()} are the key material, and rebuilding both
     * peers from only those bytes produced the same X25519 shared secret as the untouched pair —
     * base64(raw32) is what Cloudflare's "key" field wants. The header itself varies by provider
     * (this one carries a NULL parameter), which is exactly why the code takes a suffix instead of
     * skipping a fixed prefix. API 30 introduced {@code X25519}; before that this returns null and
     * the core registers on its own, as in #16.
     */
    private static String[] curve25519() {
        if (android.os.Build.VERSION.SDK_INT < 30) {
            return null;
        }
        // "X25519" is the API 30 name; "XDH" is the same thing under its generic label. No explicit
        // initialize(): both providers accept only 253 bits and their default is already that, so
        // passing a size here is a way to fail for no reason.
        for (String algorithm : new String[]{"X25519", "XDH"}) {
            try {
                // No initialize(): android.jar exposes only initialize(int)/(AlgorithmParameterSpec),
                // and both providers already default to curve25519's 253 bits.
                KeyPairGenerator g = KeyPairGenerator.getInstance(algorithm);
                KeyPair kp = g.generateKeyPair();
                byte[] pub = kp.getPublic().getEncoded();
                byte[] priv = kp.getPrivate().getEncoded();
                if (pub.length < 32 || priv.length < 32) {
                    continue;
                }
                return new String[]{
                        Base64.encodeToString(last32(pub), Base64.NO_WRAP),
                        Base64.encodeToString(last32(priv), Base64.NO_WRAP)};
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static byte[] last32(byte[] der) {
        byte[] out = new byte[32];
        System.arraycopy(der, der.length - 32, out, 0, 32);
        return out;
    }
}
