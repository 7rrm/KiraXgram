package org.telegram.messenger.x5vpn;

import android.content.Context;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

/**
 * Aura's cached WARP account, ported from {@code com.tele.auravpn.AccountStore} +
 * {@code AccountSource}.
 *
 * <p><b>Why this file exists — the measured reason.</b> In the core we ship
 * (hiddify-core@aabc19ac, {@code v2/config/warp.go:159-184}) the WARP keys come from this function:
 * <pre>func getOrGenerateWarpLocallyIfNeeded(o *WarpOptions) WarpWireguardConfig {
 *     if o.WireguardConfig.PrivateKey != "" { return o.WireguardConfig }   // no registration
 *     dbWarpOptions, err := table.Get[WarpOptions](o.Id)                   // lookup by id
 *     if err == nil &amp;&amp; dbWarpOptions.WireguardConfig.PrivateKey != "" { return ... }
 *     ... GenerateWarpInfo(license, ...)                                   // register with Cloudflare
 *     table.UpdateInsert(o)</pre>
 * Build #16 sent {@code warp:{enable,mode}} with <b>no id and no config</b>, so every single connect
 * took the last branch: a fresh device registration against Cloudflare, every time. Aura does not do
 * that: {@code AccountSource.warp()} (AccountSource.java:41-52) loads the account from storage and
 * only calls {@code registrar.registerWarp()} when storage is empty, then saves it — and the account
 * never expires. That is what "أقل من ٣ ثواني" is made of: the tunnel is a handshake, not a signup.
 *
 * <p>Storage: {@code getNoBackupFilesDir()/x5_warp_account.json}, the same directory the core already
 * uses as its own base path ({@code X5VpnService:91}), so the account survives reboots and updates.
 * Aura's keystore-encrypted scheme exists in their source but is marked {@code @Deprecated} there
 * (AccountStore.java:29-34), so this port writes plain app-private JSON with the owner-only file mode
 * set — fewer moving parts, and it holds a device identity, not a credential of hers.
 */
public final class X5WarpAccount {

    X5WarpAccount() {}   // package-private: X5WarpRegistrar builds one from the Cloudflare response

    /** The four values the engine needs; {@code client_id} is omitted deliberately (see below). */
    public String privateKey;        // base64, 32 bytes
    public String peerPublicKey;     // base64, from Cloudflare's config.peers[0].public_key
    public String localAddressIpv4;  // bare address, no prefix: warp.go adds "/24" itself
    public String localAddressIpv6;  // bare address: warp.go adds "/128"
    public long registeredAt;

    private static final String FILE = "x5_warp_account.json";

    /** The stored account, or null. Never throws: a broken file is simply "no account". */
    public static synchronized X5WarpAccount load(Context context) {
        File f = file(context);
        if (f == null || !f.isFile()) {
            return null;
        }
        try {
            StringBuilder sb = new StringBuilder();
            char[] buf = new char[2048];
            try (InputStreamReader r = new InputStreamReader(new FileInputStream(f),
                    StandardCharsets.UTF_8)) {
                int n;
                while ((n = r.read(buf)) > 0) {
                    sb.append(buf, 0, n);
                }
            }
            JSONObject o = new JSONObject(sb.toString());
            X5WarpAccount a = new X5WarpAccount();
            a.privateKey = o.optString("private_key", "");
            a.peerPublicKey = o.optString("peer_public_key", "");
            a.localAddressIpv4 = o.optString("local_address_ipv4", "");
            a.localAddressIpv6 = o.optString("local_address_ipv6", "");
            a.registeredAt = o.optLong("registered_at", 0L);
            return usable(a) ? a : null;
        } catch (Throwable t) {
            return null;
        }
    }

    public static synchronized void save(Context context, X5WarpAccount a) {
        File f = file(context);
        if (f == null || !usable(a)) {
            return;
        }
        try {
            JSONObject o = new JSONObject();
            o.put("private_key", a.privateKey);
            o.put("peer_public_key", a.peerPublicKey);
            o.put("local_address_ipv4", a.localAddressIpv4);
            o.put("local_address_ipv6", a.localAddressIpv6);
            o.put("registered_at", a.registeredAt != 0L ? a.registeredAt
                    : System.currentTimeMillis());
            try (OutputStreamWriter w = new OutputStreamWriter(new FileOutputStream(f),
                    StandardCharsets.UTF_8)) {
                w.write(o.toString());
            }
            //noinspection ResultOfMethodCallIgnored
            f.setReadable(false, false);
            //noinspection ResultOfMethodCallIgnored
            f.setWritable(false, false);
            //noinspection ResultOfMethodCallIgnored
            f.setReadable(true, true);
            //noinspection ResultOfMethodCallIgnored
            f.setWritable(true, true);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Forget a stored account. Called by {@code X5VpnService} after repeated connects that failed
     * while using it: an account that cannot handShake is worse than no account, because supplying
     * one makes the core skip its own registration (warp.go:160) and never self-heal.
     */
    public static synchronized void quarantine(Context context) {
        File f = file(context);
        if (f != null && f.isFile()) {
            //noinspection ResultOfMethodCallIgnored
            f.delete();
        }
    }

    /** All four fields, and the keys look like base64 of a 32-byte curve25519 value. */
    public static boolean usable(X5WarpAccount a) {
        return a != null && notEmpty(a.privateKey) && notEmpty(a.peerPublicKey)
                && (notEmpty(a.localAddressIpv4) || notEmpty(a.localAddressIpv6));
    }

    /**
     * The object the engine reads: {@code v2/config/warp_account.go:12-18}.
     *
     * <p><b>The names are hyphenated, and that is not a detail.</b> The protobuf in
     * {@code hiddify_options.proto:153-157} calls these {@code private_key},
     * {@code local_address_ipv4}… but the Go struct that the JSON is actually unmarshalled into uses
     * {@code json:"private-key"}, {@code json:"local-address-ipv4"}, {@code "local-address-ipv6"},
     * {@code "peer-public-key"}, {@code "client-id"}. Sending the proto spelling would be accepted
     * silently and ignored — the classic way this feature used to report success while doing nothing.
     *
     * <p>{@code client-id} is left out on purpose: {@code warp.go:44-47} base64-decodes it and falls
     * back to {@code []byte{0,0,0}} when it is shorter than 2 bytes, and Aura's own WireGuard peer
     * uses {@code reserved: [0,0,0]} ({@code Transports.wireGuard}). Same result, one less thing to
     * get wrong.
     */
    public JSONObject toEngineConfig() {
        JSONObject o = new JSONObject();
        try {
            o.put("private-key", privateKey);
            o.put("peer-public-key", peerPublicKey);
            if (notEmpty(localAddressIpv4)) {
                o.put("local-address-ipv4", localAddressIpv4);
            }
            if (notEmpty(localAddressIpv6)) {
                o.put("local-address-ipv6", localAddressIpv6);
            }
        } catch (Throwable ignored) {
            return null;
        }
        return o;
    }

    private static boolean notEmpty(String s) {
        return s != null && s.length() > 0;
    }

    private static File file(Context context) {
        try {
            File dir = context.getNoBackupFilesDir();
            return dir == null ? null : new File(dir, FILE);
        } catch (Throwable t) {
            return null;
        }
    }
}
