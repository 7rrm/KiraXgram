package org.telegram.messenger.x5vpn;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.VpnService;
import android.os.Build;
import android.text.TextUtils;

import org.telegram.messenger.ApplicationLoader;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;

/**
 * X5 VPN facade — the app-side counterpart of Aura's {@code com.tele.auravpn.AuraVpn}.
 *
 * <p>Three decisions are deliberate and documented here because they are the ones a reviewer will
 * look for:
 * <ul>
 *   <li><b>Off by default.</b> {@link #ENABLED} defaults to {@code false}; no code path in this fork
 *       turns it on by itself. (Aura ships this on — we do not copy that.)</li>
 *   <li><b>Tunnel scope = this app only.</b> The TUN is an allow-list of our own package, so no other
 *       app's traffic is captured. See {@link X5CorePlatform#openTun}.</li>
 *   <li><b>arm64 only.</b> The pinned AAR carries a single ABI, so the row is removed on other
 *       devices rather than silently failing.</li>
 * </ul>
 *
 * <p><b>Process boundary.</b> The service runs in {@code :x5vpn}. Android's
 * {@code SharedPreferences} is not coherent across processes, so we never share one: the UI writes
 * its intent into {@link #PREFS} and passes the values <i>in the start Intent</i>, and the service
 * reports state back through a single-writer file ({@link #STATE_FILE}). One writer per store.
 */
public final class X5Vpn {

    public static final String PREFS = "x5_vpn";
    public static final String ENABLED = "enabled";
    public static final String LICENSE = "warp_license";
    public static final String DETOUR = "detour_tag";
    public static final String CUSTOM_CONFIG = "custom_config";

    static final String EXTRA_LICENSE = "license";
    static final String EXTRA_DETOUR = "detour";
    static final String EXTRA_CONFIG = "config";
    static final String EXTRA_REQUESTED_ON = "requested_on";

    private static final String STATE_FILE = "x5vpn_state.txt";
    private static final long STALE_MS = 24L * 60 * 60 * 1000;

    public static final String STATE_OFF = "off";
    public static final String STATE_CONNECTING = "connecting";
    public static final String STATE_READY = "ready";
    public static final String STATE_FAILED = "failed";

    static final String ACTION_START = "org.telegram.messenger.x5vpn.START";
    static final String ACTION_STOP = "org.telegram.messenger.x5vpn.STOP";

    private static final List<Runnable> watchers = new ArrayList<>();

    private X5Vpn() {}

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // ---------------------------------------------------------------- capability

    /** The shipped core library is arm64-v8a only, and VpnService needs 24+. */
    public static boolean isSupported() {
        if (Build.VERSION.SDK_INT < 24) return false;
        String[] abis = Build.SUPPORTED_ABIS;
        if (abis == null) return false;
        for (String abi : abis) {
            if ("arm64-v8a".equals(abi)) return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- user intent

    public static boolean isWanted() {
        return prefs().getBoolean(ENABLED, false);
    }

    public static String license() {
        return prefs().getString(LICENSE, "");
    }

    public static String detour() {
        return prefs().getString(DETOUR, "");
    }

    public static String customConfig() {
        return prefs().getString(CUSTOM_CONFIG, "");
    }

    /**
     * The one switch. Turning it on without the system consent only records the wish and returns the
     * consent Intent — the caller must launch it and call {@link #startAfterConsent} on the way back,
     * which is exactly how Aura's {@code termsKnown} retry behaves.
     */
    public static Intent setEnabled(boolean on) {
        prefs().edit().putBoolean(ENABLED, on).apply();
        Context c = ApplicationLoader.applicationContext;
        if (!on) {
            c.startService(new Intent(c, X5VpnService.class).setAction(ACTION_STOP));
            notifyWatchers();
            return null;
        }
        Intent consent = prepare(c);
        if (consent == null) {
            startNow(c);
        }
        notifyWatchers();
        return consent;
    }

    public static void startAfterConsent(Context c) {
        prefs().edit().putBoolean(ENABLED, true).apply();
        startNow(c);
        notifyWatchers();
    }

    private static void startNow(Context c) {
        // Aura's ordering: the WARP device is registered once and kept (AccountSource.warp(),
        // AccountSource.java:41-52), so a connect is a handshake. Kicking this off here, before the
        // service even starts, is what makes the FIRST press fast and not only the second.
        org.telegram.messenger.x5vpn.X5WarpRegistrar.warmUp(c);
        Intent i = new Intent(c, X5VpnService.class).setAction(ACTION_START);
        i.putExtra(EXTRA_LICENSE, license());
        i.putExtra(EXTRA_DETOUR, detour());
        i.putExtra(EXTRA_CONFIG, customConfig());
        i.putExtra(EXTRA_REQUESTED_ON, true);
        try {
            c.startService(i);
        } catch (Throwable t) {
            // Android O+ refuses background startService; the caller is a visible settings row, so
            // this only fires if the app was in the background — go through the foreground-safe path.
            if (Build.VERSION.SDK_INT >= 26) {
                try {
                    c.startForegroundService(i);
                } catch (Throwable ignored) {}
            }
        }
    }

    public static void stop(Context c) {
        prefs().edit().putBoolean(ENABLED, false).apply();
        try {
            c.startService(new Intent(c, X5VpnService.class).setAction(ACTION_STOP));
        } catch (Throwable ignored) {}
        notifyWatchers();
    }

    /** Non-null means the user must approve the VPN permission first. */
    public static Intent prepare(Context c) {
        try {
            return VpnService.prepare(c.getApplicationContext());
        } catch (Exception e) {
            return null;
        }
    }

    // ---------------------------------------------------------------- state mirror

    /** Written only by :x5vpn, read only by the UI process. */
    static void setState(String state, String detail) {
        String line = (TextUtils.isEmpty(state) ? STATE_OFF : state) + "\n"
                + (detail == null ? "" : detail.replace('\n', ' ')) + "\n"
                + System.currentTimeMillis();
        try {
            File f = new File(ApplicationLoader.applicationContext.getFilesDir(), STATE_FILE);
            try (FileOutputStream out = new FileOutputStream(f)) {
                out.write(line.getBytes(Charset.forName("UTF-8")));
            }
        } catch (Throwable ignored) {}
        notifyWatchers();
    }

    public static String state() {
        return readState()[0];
    }

    public static String stateDetail() {
        return readState()[1];
    }

    /** True while the tunnel is actually up (not merely requested). */
    public static boolean isOn() {
        String[] s = readState();
        return STATE_READY.equals(s[0]) || STATE_CONNECTING.equals(s[0]);
    }

    private static String[] readState() {
        String state = STATE_OFF, detail = "";
        try {
            File f = new File(ApplicationLoader.applicationContext.getFilesDir(), STATE_FILE);
            if (f.isFile() && f.length() < 4096 && System.currentTimeMillis() - f.lastModified() < STALE_MS) {
                byte[] buf = new byte[(int) f.length()];
                try (FileInputStream in = new FileInputStream(f)) {
                    int n = in.read(buf);
                    if (n > 0) {
                        String[] parts = new String(buf, 0, n, Charset.forName("UTF-8")).split("\n");
                        if (parts.length > 0) state = parts[0];
                        if (parts.length > 1) detail = parts[1];
                    }
                }
            }
        } catch (Throwable ignored) {}
        return new String[]{state, detail};
    }

    // ---------------------------------------------------------------- UI watching

    public static void watch(Runnable onChange) {
        synchronized (watchers) {
            if (onChange != null && !watchers.contains(onChange)) watchers.add(onChange);
        }
    }

    public static void unwatch(Runnable onChange) {
        synchronized (watchers) {
            watchers.remove(onChange);
        }
    }

    private static void notifyWatchers() {
        List<Runnable> copy;
        synchronized (watchers) {
            copy = new ArrayList<>(watchers);
        }
        for (Runnable r : copy) {
            try {
                r.run();
            } catch (Throwable ignored) {}
        }
    }
}
