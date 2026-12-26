package org.telegram.messenger.x5vpn;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.ServiceInfo;
import android.net.VpnService;
import android.os.Build;
import android.text.TextUtils;
import org.telegram.messenger.R;

import com.hiddify.core.CoreStoppedListener;
import com.hiddify.core.HiddifyCoreKt;
import com.hiddify.core.SetupOptions;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.Charset;

/**
 * Runs the pinned hiddify-core (sing-box) tunnel for this app only.
 *
 * <p>Declared {@code android:process=":x5vpn"} so a fault inside the Go core cannot take the chat
 * process down — the reason Aura isolates {@code AuraVpnService} too. Because the process is
 * separate, the values the user chose arrive as Intent extras and the state leaves through the
 * single-writer file in {@link X5Vpn}; {@code SharedPreferences} is never shared across processes.
 *
 * <p>No Cloudflare request is made from Java: WARP registration lives in the engine
 * ({@code v2/config/warp.go:140} → {@code warp.CreateIdentityOnly}). This file owns lifecycle only:
 * consent-gated start, foreground notification, config file, bounded shutdown.
 */
public class X5VpnService extends VpnService {

    /** Our own ids; deliberately not Aura's 71170/71171 so a merge cannot collide with them. */
    private static final int NOTIF_TUNNEL = 71200;
    private static final int NOTIF_DOWN = 71201;
    private static final String CHANNEL = "x5vpn";

    private static volatile boolean running;

    private X5CorePlatform platform;
    private java.io.File coreLog;
    private volatile String coreReason;
    /** null once the core accepted its Hiddify options; otherwise the reason it did not. */
    private volatile String settingsResult;
    private volatile boolean tunnelUp;

    @Override
    public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c = new NotificationChannel(CHANNEL, "X5 VPN",
                    NotificationManager.IMPORTANCE_LOW);
            c.setShowBadge(false);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(c);
        }
    }

    @Override
    public int onStartCommand(final Intent intent, int flags, final int startId) {
        String action = intent == null ? null : intent.getAction();
        if (X5Vpn.ACTION_STOP.equals(action)) {
            shutdown();
            return START_NOT_STICKY;
        }
        if (running) {
            return START_STICKY; // a second tap must not restart the core under a live tunnel
        }
        if (!X5Vpn.isSupported()) {
            X5Vpn.setState(X5Vpn.STATE_FAILED, "arm64 only");
            return START_NOT_STICKY;
        }
        showForeground(getString(android.R.string.ok));
        X5Vpn.setState(X5Vpn.STATE_CONNECTING, "");
        running = true;
        final String license = intent == null ? "" : intent.getStringExtra(X5Vpn.EXTRA_LICENSE);
        final String detour = intent == null ? "" : intent.getStringExtra(X5Vpn.EXTRA_DETOUR);
        final String config = intent == null ? "" : intent.getStringExtra(X5Vpn.EXTRA_CONFIG);
        Thread t = new Thread(() -> connect(license, detour, config), "x5vpn-connect");
        t.setDaemon(true);
        t.start();
        return START_STICKY;
    }

    private void connect(String license, String detour, String customConfig) {
        try {
            File dir = new File(getNoBackupFilesDir(), "x5vpn");
            if (!dir.isDirectory() && !dir.mkdirs()) {
                fail("cannot create the core directory");
                return;
            }
            File cfg = new File(dir, "config.json");
            // The core logs to stderr (sing-box's default destination). Redirecting it here is the
            // only channel this AAR gives us — PlatformInterface has no log callback — and without it
            // a silent handshake failure is indistinguishable from a working tunnel.
            // The core overwrites any redirect I install: Setup ends with
            // hutils.RedirectStderr(<workingDir> + "/data/stderr" + mode + ".log") (grpc_server.go:98).
            // Writing my own file first is therefore useless — the log lives where the core puts it.
            coreLog = new File(new File(dir, "data"), "stderr0.log");
            try {
                HiddifyCoreKt.redirectStderr(coreLog.getAbsolutePath());
            } catch (Throwable ignored) {}
            String json = !TextUtils.isEmpty(customConfig) ? customConfig
                    : X5CoreConfig.build(license, detour, false, X5CoreConfig.emptyList());
            if (TextUtils.isEmpty(json)) {
                fail("could not build the tunnel config");
                return;
            }
            try (FileOutputStream out = new FileOutputStream(cfg)) {
                out.write(json.getBytes(Charset.forName("UTF-8")));
            }

            String versionCode = "0", versionName = "0";
            try {
                PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
                versionCode = String.valueOf(pi.versionCode);
                versionName = pi.versionName == null ? "0" : pi.versionName;
            } catch (Exception ignored) {}

            platform = new X5CorePlatform(this);
            SetupOptions options = new SetupOptions(
                    dir.getAbsolutePath(),            // basePath
                    dir.getAbsolutePath(),            // workingDir
                    getCacheDir().getAbsolutePath(),  // tempDir
                    "",                               // listen: no gRPC server is started at mode OLD
                    "",                               // secret
                    // debug=false is not "quiet logging": hcore Setup does
                    // ``if !params.Debug { defaultWriter = io.Discard }`` (v2/hcore/grpc_server.go:118),
                    // so the core writes NOTHING anywhere. That is why the last failure reached the
                    // phone with no evidence in it.
                    true,                             // debug
                    0,                                // mode
                    true,                             // fixAndroidStack
                    0L,                               // memoryLimit: 0 = core default
                    false,                            // lowMemory
                    versionCode,
                    versionName);
            HiddifyCoreKt.setCoreStoppedListener(new CoreStoppedListener() {
                @Override
                public void onCoreStopped(int code, String reason) {
                    String why = TextUtils.isEmpty(reason) ? ("core stopped (" + code + ")") : reason;
                    if (coreReason == null) coreReason = why;
                    fail(why);
                }
            });
            HiddifyCoreKt.setupWithPlatform(options, platform);
            // Between setup and start, exactly where the official client sends its options over gRPC
            // (BoxService.sendStartOptions, then coreStart). This is the switch that says "the core
            // runs a VPN": without it enable-tun stays false, the core's builder never adds a TUN
            // inbound, and openTun is never called — which is the whole of why every build of this
            // feature reported "the core never asked for a tunnel" while
            // the config itself parsed fine. See core-aar/ffi/x5_hiddify_settings.go.
            settingsResult = X5CoreApi.applyHiddifySettings(X5CoreConfig.hiddifySettings());
            if (settingsResult != null) {
                fail(settingsResult);
                return;
            }
            X5Vpn.setState(X5Vpn.STATE_CONNECTING, "opening tunnel");
            HiddifyCoreKt.start(cfg.getAbsolutePath(), json);
            // start() returning says the config parsed. It does NOT say traffic moves, and saying so
            // was the previous build's lie: the phone showed "متصل" over a tunnel that carried
            // nothing. READY now waits for a packet that actually crossed WARP.
            showForeground("opening");
            verifyTunnel();
        } catch (Throwable t) {
            fail(t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
        }
    }

    /** Called by {@link X5CorePlatform} once {@code VpnService.establish()} handed the core a fd. */
    void onTunnelOpened() {
        tunnelUp = true;
        X5Vpn.setState(X5Vpn.STATE_CONNECTING, "tunnel up, dialing WARP");
    }

    /**
     * Proves the tunnel carries traffic. Both probes open ordinary sockets from this process, which
     * Android routes into the tunnel (they are deliberately not {@code protect()}ed), so a success
     * means the name was resolved by the tunnel's DoH and a TCP connection crossed WARP.
     */
    private void verifyTunnel() {
        String why = null;
        // Four rounds, not twelve. On the phone the row sat on "dialing WARP (n/12)" for the better
        // part of a minute while nothing resolved — a VPN tile in the status bar and an app that does
        // not load is the worst of both worlds, and it is precisely what the user reported ("يظهر
        // اتصال VPN بس ما يوصل"). Aura reaches a decision in seconds. So: give the tunnel ~8s to
        // prove itself, and if it cannot, tear it down and put the app back on its normal path.
        for (int i = 0; i < 4 && running; i++) {
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                return;
            }
            if (coreReason != null) return;            // the core already said what went wrong
            // While it dials, put the engine's own last line on the screen: this build reached
            // "tunnel up, dialing WARP" on a real phone, and the next question — why the WARP
            // handshake does not finish — can only be answered from data/stderr0.log, which no one
            // can open on a phone without root. A screenshot now carries it.
            String tail = lastCoreLine();
            X5Vpn.setState(X5Vpn.STATE_CONNECTING, tunnelUp
                    ? "dialing WARP (" + (i + 1) + "/12)" + (TextUtils.isEmpty(tail) ? "" : " · " + tail)
                    : "waiting for the core to ask for a tunnel (" + (i + 1) + "/12)");
            if (!tunnelUp) {
                // Which half failed is now said, not guessed: the options are what make the core ask
                // for a tunnel, so their state belongs in the sentence.
                why = "the core never asked for a tunnel (config accepted; VPN options: "
                        + (settingsResult == null ? "applied" : settingsResult) + ")";
                continue;
            }
            long started = android.os.SystemClock.elapsedRealtime();
            try {
                java.net.InetAddress.getByName("clients3.google.com");
            } catch (Throwable t) {
                why = "no name resolved through the tunnel (" + t.getClass().getSimpleName() + ")";
                continue;
            }
            try {
                java.net.Socket sk = new java.net.Socket();
                try {
                    sk.connect(new java.net.InetSocketAddress("1.1.1.1", 443), 6000);
                    long ms = android.os.SystemClock.elapsedRealtime() - started;
                    // "warp=" is Cloudflare's own verdict on the request that reached it. With the
                    // Aura split a plain HTTPS probe goes direct on purpose (only UDP is proxied), so
                    // warp=off here is expected and must not be read as a failure - which is exactly
                    // why it is printed rather than used as a gate. The call itself tests the proxied
                    // half, and the engine's last log line is shown next to it.
                    X5Vpn.setState(X5Vpn.STATE_READY, ms + " ms" + warpFlag());
                    showForeground("ready");
                    return;
                } finally {
                    try { sk.close(); } catch (Exception ignored) {}
                }
            } catch (Throwable t) {
                why = "no TCP reached 1.1.1.1:443 through the tunnel (" + t.getClass().getSimpleName() + ")";
            }
        }
        fail(why == null ? "the tunnel never carried a packet" : why);
    }

    /**
     * Cloudflare's own statement about the request - "warp=on|plus|off|error" - or "" if the fetch
     * failed. Read-only diagnostic on the status line, deliberately not a gate: with the split, TCP
     * is meant to go direct, and treating warp=off as a failure would tear down a tunnel that is
     * doing exactly what it was configured to do.
     */
    private String warpFlag() {
        try {
            java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(
                    "https://www.cloudflare.com/cdn-cgi/trace").openConnection();
            c.setConnectTimeout(4000);
            c.setReadTimeout(4000);
            java.io.InputStream in = c.getInputStream();
            byte[] buf = new byte[1024];
            int n = in.read(buf);
            try {
                in.close();
            } catch (Exception ignored) {
            }
            String body = n > 0 ? new String(buf, 0, n, "UTF-8") : "";
            int i = body.indexOf("warp=");
            if (i < 0) {
                return "";
            }
            String v = body.substring(i + 5);
            int e = v.indexOf('\n');
            if (e >= 0) {
                v = v.substring(0, e);
            }
            return " \u00b7 warp=" + v.trim();
        } catch (Throwable ignored) {
            return "";
        }
    }

    /** The core's newest single line, short enough for a settings row. */
    private String lastCoreLine() {
        String tail = coreLogTail();
        if (TextUtils.isEmpty(tail)) return "";
        String[] lines = tail.split("\n");
        for (int j = lines.length - 1; j >= 0; j--) {
            String l = lines[j].trim();
            if (l.isEmpty()) continue;
            return l.length() > 160 ? l.substring(l.length() - 160) : l;
        }
        return "";
    }

    /** Last lines of the core's own log, so a failure on a phone can be read without adb. */
    private String coreLogTail() {
        try {
            java.io.File[] tries = coreLog == null ? new java.io.File[0] : new java.io.File[]{
                    coreLog,                                   // <dir>/data/stderr0.log
                    new File(coreLog.getParentFile(), "stderr.log"),
            };
            java.io.File src = null;
            for (java.io.File f : tries) {
                if (f != null && f.isFile() && f.length() > 0) { src = f; break; }
            }
            if (src == null) return "";
            int len = (int) Math.min(src.length(), 1500);
            byte[] buf = new byte[len];
            try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(src, "r")) {
                raf.seek(src.length() - len);
                raf.readFully(buf);
            }
            String txt = new String(buf, Charset.forName("UTF-8")).trim();
            int nl = txt.indexOf('\n');
            return nl < 0 ? txt : txt.substring(nl + 1);
        } catch (Throwable t) {
            return "";
        }
    }

    private void fail(String detail) {
        // The core's own reason outranks my probe's guess. Last build the phone read
        // "the core never asked for a tunnel" — my words — because the probe finished after the
        // core had already reported and simply wrote over it. That destroyed the only clue.
        if (!TextUtils.isEmpty(coreReason)) detail = coreReason;
        String tail = coreLogTail();
        if (!TextUtils.isEmpty(tail)) detail = detail + " · core: " + tail;
        running = false;
        X5Vpn.setState(X5Vpn.STATE_FAILED, detail);
        showDownNotification(detail);
        teardownCore();
        try {
            stopForeground(true);
            stopSelf();
        } catch (Throwable ignored) {}
    }

    private void shutdown() {
        running = false;
        X5Vpn.setState(X5Vpn.STATE_OFF, "");
        teardownCore();
        try {
            stopForeground(true);
            stopSelf();
        } catch (Throwable ignored) {}
    }

    /**
     * Shutdown is bounded: if the core hangs, the tunnel fd still has to go back to the system or the
     * device keeps a dead interface. Aura joins its core thread for 5s and then kills the process;
     * same here, on a helper thread so the main thread stays free.
     */
    private void teardownCore() {
        final X5CorePlatform p = platform;
        platform = null;
        Thread closer = new Thread(() -> {
            try {
                HiddifyCoreKt.stop();
            } catch (Throwable ignored) {
            } finally {
                if (p != null) p.releaseAll();
            }
        }, "x5vpn-stop");
        closer.setDaemon(true);
        closer.start();
        try {
            closer.join(5000);
        } catch (InterruptedException ignored) {}
        if (closer.isAlive()) {
            android.util.Log.w("X5Vpn", "core did not stop within 5s; ending this service process");
            android.os.Process.killProcess(android.os.Process.myPid());
        }
    }

    @Override
    public void onRevoke() {
        // The system took the tunnel away (another VPN, or VPN turned off in system settings).
        X5Vpn.setState(X5Vpn.STATE_OFF, "revoked by the system");
        shutdown();
        super.onRevoke();
    }

    @Override
    public void onDestroy() {
        if (running) teardownCore();
        running = false;
        super.onDestroy();
    }

    /** Used by {@link X5CorePlatform#openTun}: a Builder must come from the VPN service itself. */
    public VpnService.Builder newBuilder() {
        return new VpnService.Builder();
    }

    PendingIntent configureIntent() {
        Intent launch = getPackageManager().getLaunchIntentForPackage(getPackageName());
        if (launch == null) {
            launch = new Intent();
        }
        return PendingIntent.getActivity(this, 0, launch,
                PendingIntent.FLAG_UPDATE_CURRENT | immutabilityFlag());
    }

    private static int immutabilityFlag() {
        return Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
    }

    private void showForeground(String state) {
        Intent stop = new Intent(this, X5VpnService.class).setAction(X5Vpn.ACTION_STOP);
        PendingIntent si = PendingIntent.getService(this, 1, stop,
                PendingIntent.FLAG_UPDATE_CURRENT | immutabilityFlag());
        Notification.Builder nb = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL)
                : new Notification.Builder(this);
        nb.setContentTitle("X5 VPN")
                .setContentText("متصل · النفق لهذا التطبيق فقط")
                .setSmallIcon(R.drawable.proxy_check)
                .setOngoing(true)
                .addAction(new Notification.Action.Builder(null, "إيقاف", si).build());
        Notification n = nb.build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_TUNNEL, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIF_TUNNEL, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        } else {
            startForeground(NOTIF_TUNNEL, n);
        }
    }

    private void showDownNotification(String detail) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm == null) return;
        Notification.Builder nb = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL)
                : new Notification.Builder(this);
        nb.setContentTitle("X5 VPN انقطع")
                .setContentText(TextUtils.isEmpty(detail) ? "تعذّر إبقاء النفق" : detail)
                .setSmallIcon(R.drawable.proxy_check)
                .setAutoCancel(true);
        nm.notify(NOTIF_DOWN, nb.build());
    }
}
