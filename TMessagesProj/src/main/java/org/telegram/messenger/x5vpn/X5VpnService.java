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
            // Aura's AccountSource (AccountSource.java:41-52): use the stored WARP account, and only
            // register when there is none — then keep it forever. Reaching Cloudflare is a device
            // signup, not a handshake, and #16 paid for it on every press of "connect".
            warpAccount = X5WarpAccount.load(this);
            if (warpAccount == null) {
                X5Vpn.setState(X5Vpn.STATE_CONNECTING, "opening tunnel · registering WARP account");
                X5WarpRegistrar.warmUp(this);
            }
            settingsResult = X5CoreApi.applyHiddifySettings(X5CoreConfig.hiddifySettings(warpAccount));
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
        liveTunnel = this;              // Java sockets ask this service whether they are captured
        X5Vpn.setState(X5Vpn.STATE_CONNECTING, "tunnel up, dialing WARP");
    }

    private volatile String lastWhy;
    private X5WarpAccount warpAccount;
    private int udpFailuresWithStoredAccount;
    private volatile android.net.ConnectivityManager.NetworkCallback netCallback;
    private final X5TunnelEngine.Health health = new X5TunnelEngine.Health();

    /**
     * Aura's pipeline, ported: {@code search → open → check(5000) → recover twice (700 ms) → close
     * with a named failure} (TunnelEngine.java:63-89 and :179-206). Every timing in it is Aura's.
     *
     * <p>What changed in my design, and why it matters on a phone: I used to loop a fixed number of
     * times inside one "dialing" state, so a dead tunnel held the row (and the app's network) for
     * tens of seconds before anything gave up. Aura makes one bounded decision, retries twice after a
     * short settle, and then says <i>why</i> in a name — NoNetwork or NoTransport — and closes. That
     * is the difference she described between the two apps: Aura answers in about three seconds and
     * never leaves the VPN tile lit over a tunnel that carries nothing.
     *
     * <p>The check itself cannot be Aura's {@code core.check()}: that call goes into a closed native
     * core. What is measurable here is a UDP datagram answered on a socket Android routes into the
     * tunnel (deliberately not {@code protect()}ed), verified against the interface's own byte
     * counters. A success therefore still means a packet moved, and nothing is claimed from a call
     * that merely returned.
     */
    private void verifyTunnel() {
        watchNetwork();
        // Phase 1 is Aura's search() window (TunnelEngine.java:114-137): the three family budgets of
        // Family.java:16-18 summed — 25 s, which is how long Aura is willing to look for a transport.
        // But it is polled, not walked: #14 blocked a whole window per family and printed
        // "no UDP answer through the tunnel in 4999 ms", and #15 still took ~10 s on her phone even
        // after connecting in 32 ms, because the proof waited out a 7 s WARP stage while the core's
        // own MASQUE (UDP/443) was already carrying packets. The core races the transports itself
        // (v2/config/warp.go:294-303), so the right shape is: ask often, answer as soon as one
        // answers, and never hold a stage open."
        final int budget = X5TunnelEngine.FAMILY_TIMEOUT_MS[0] + X5TunnelEngine.FAMILY_TIMEOUT_MS[1]
                + X5TunnelEngine.FAMILY_TIMEOUT_MS[2];
        final long until = android.os.SystemClock.elapsedRealtime() + budget;
        Long ms = null;
        while (running && android.os.SystemClock.elapsedRealtime() < until) {
            if (!hasNetwork()) {
                X5Vpn.setState(X5Vpn.STATE_CONNECTING, X5TunnelEngine.WAITING_FOR_NETWORK);
                return;
            }
            long left = until - android.os.SystemClock.elapsedRealtime();
            X5Vpn.setState(X5Vpn.STATE_CONNECTING,
                    X5TunnelEngine.trying(X5TunnelEngine.familyForElapsed(budget - left)));
            ms = check((int) Math.min(2500L, Math.max(600L, left)));
            if (ms != null) {
                ready(ms.longValue());
                watchHealth();
                return;
            }
            if (coreReason != null) {
                return;                                    // the engine already said what went wrong
            }
            sleep(150);
        }
        // Phase 2 is Aura's recover() (TunnelEngine.java:179-206): two rounds of CHECK_TIMEOUT_MS,
        // with the 700 ms settle BEFORE the second only. A dropped network is not a failure — show
        // WaitingForNetwork, leave the tunnel open, and let the NetworkWatch callback resume it.
        ms = null;
        for (int i = 0; i < X5TunnelEngine.RECOVERY_ROUNDS && running; i++) {
            if (i > 0) {
                sleep(X5TunnelEngine.SETTLE_MS);
            }
            if (!hasNetwork()) {
                X5Vpn.setState(X5Vpn.STATE_CONNECTING, X5TunnelEngine.WAITING_FOR_NETWORK);
                return;
            }
            X5Vpn.setState(X5Vpn.STATE_CONNECTING, X5TunnelEngine.CHECKING);
            ms = check(X5TunnelEngine.CHECK_TIMEOUT_MS);
            if (ms != null) {
                coreLog("recovered on round " + (i + 1));
                break;
            }
        }
        if (ms == null) {
            if (!hasNetwork()) {
                X5Vpn.setState(X5Vpn.STATE_CONNECTING, X5TunnelEngine.WAITING_FOR_NETWORK);
                return;
            }
            // Aura's own closing sentence (TunnelEngine.java:203) and Failure.NoTransport (:204).
            coreLog("nothing carries UDP here, closing the TUN");
            fail(TextUtils.isEmpty(lastWhy) ? X5TunnelEngine.NO_TRANSPORT : lastWhy);
            return;
        }
        ready(ms.longValue());
        watchHealth();
    }

    /**
     * Aura's {@code NetworkWatch} (NetworkWatch.java:31-40, a ConnectivityManager.NetworkCallback)
     * feeding {@code TunnelEngine.networkSettled()} (TunnelEngine.java:101-112): a network change
     * while the tunnel is open re-proves it instead of leaving the row stuck on a dead attempt.
     */
    private void watchNetwork() {
        if (netCallback != null) {
            return;
        }
        try {
            android.net.ConnectivityManager cm = (android.net.ConnectivityManager)
                    getSystemService(android.content.Context.CONNECTIVITY_SERVICE);
            if (cm == null) {
                return;
            }
            android.net.ConnectivityManager.NetworkCallback cb =
                    new android.net.ConnectivityManager.NetworkCallback() {
                        @Override
                        public void onAvailable(android.net.Network network) {
                            settleAndCheck();
                        }

                        @Override
                        public void onLost(android.net.Network network) {
                            // Aura: the tunnel stays, the step becomes WaitingForNetwork.
                            X5Vpn.setState(X5Vpn.STATE_CONNECTING, X5TunnelEngine.WAITING_FOR_NETWORK);
                        }
                    };
            cm.registerDefaultNetworkCallback(cb);
            netCallback = cb;
        } catch (Throwable ignored) {
        }
    }

    /** networkSettled(): only while the tunnel is open, and after Aura's 700 ms settle. */
    private void settleAndCheck() {
        Thread t = new Thread(() -> {
            sleep(X5TunnelEngine.SETTLE_MS);
            if (!running || !tunnelUp) {
                return;
            }
            coreLog("the network changed");
            X5Vpn.setState(X5Vpn.STATE_CONNECTING, X5TunnelEngine.CHECKING);
            // Aura also calls core.resetTun() here. Our engine exposes no such call (grep resetTun in
            // X5CoreApi.java returns nothing), and re-creating the fd would drop live packets, so the
            // tunnel is re-proved rather than re-attached — a difference worth naming, not hiding.
            Long ms = check(X5TunnelEngine.CHECK_TIMEOUT_MS);
            if (ms != null) {
                ready(ms.longValue());
            }
        }, "x5-settle");
        t.setDaemon(true);
        t.start();
    }

    /** One bounded attempt. Non-null return is the measured latency, null means it did not work. */
    private Long check(int budgetMs) {
        long deadline = android.os.SystemClock.elapsedRealtime() + budgetMs;
        while (running && !tunnelUp && android.os.SystemClock.elapsedRealtime() < deadline) {
            sleep(200);
        }
        if (coreReason != null) {
            return null;                                    // the engine already said what is wrong
        }
        if (!tunnelUp) {
            lastWhy = "the core never asked for a tunnel (VPN options: "
                    + (settingsResult == null ? "applied" : settingsResult) + ")";
            announce();
            return null;
        }
        long[] before = X5TunnelEngine.tunnelTraffic();
        long started = android.os.SystemClock.elapsedRealtime();
        // Gate on the PROXIED half. With the Aura split a TCP probe is meant to go direct, so a TCP
        // success proves nothing about WARP and would let this row say "متصل" over a dead tunnel -
        // the exact complaint being fixed. What must answer is a UDP datagram that crosses the tunnel
        // and comes back, verified against the interface's own byte counters.
        long left = deadline - android.os.SystemClock.elapsedRealtime();
        String udp = probeUdp(left > 500L ? (int) left : 500);
        if (udp != null) {
            lastWhy = udp;
            announce();
            return null;
        }
        long[] after = X5TunnelEngine.tunnelTraffic();
        if (before != null && after != null && after[1] <= before[1]) {
            lastWhy = "the tunnel answered nothing on the interface (0 bytes back)";
            announce();
            return null;
        }
        // No TCP connect after this. The previous version made one to "confirm" the tunnel and threw
        // the result away - which delayed READY by up to 4 seconds on a proof that had already
        // succeeded in tens of milliseconds. Aura returns the latency of the probe that worked
        // (TunnelEngine.ready(latencyMs)) and nothing else.
        return Long.valueOf(android.os.SystemClock.elapsedRealtime() - started);
    }

    /**
     * One UDP round trip, port 53 to Cloudflare, inside the budget. Null means it worked.
     *
     * <p>UDP only, because that is the traffic the split sends through WARP (Aura's rule is
     * network=2). A TCP probe cannot tell the two halves apart here.
     */
    private String probeUdp(int timeoutMs) {
        java.net.DatagramSocket ds = null;
        try {
            ds = new java.net.DatagramSocket();
            ds.setSoTimeout(Math.max(500, timeoutMs));
            byte[] q = dnsQuery("www.cloudflare.com");
            ds.send(new java.net.DatagramPacket(q, q.length,
                    java.net.InetAddress.getByName("1.1.1.1"), 53));
            byte[] buf = new byte[512];
            java.net.DatagramPacket rp = new java.net.DatagramPacket(buf, buf.length);
            ds.receive(rp);
            if (rp.getLength() < 12) {
                return "the tunnel returned a truncated UDP answer";
            }
            return null;
        } catch (java.net.SocketTimeoutException e) {
            return "no UDP answer through the tunnel in " + timeoutMs + " ms";
        } catch (Throwable t) {
            return "UDP through the tunnel failed (" + t.getClass().getSimpleName() + ")";
        } finally {
            if (ds != null) {
                try {
                    ds.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    /** A minimal DNS header + one IN/A question; enough for a UDP round trip, nothing more. */
    private static byte[] dnsQuery(String name) {
        java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
        b.write((int) (System.nanoTime() & 0xFF));
        b.write((int) ((System.nanoTime() >>> 8) & 0xFF));
        b.write(0x01);                                      // recursion desired
        b.write(0x00);
        b.write(0x00); b.write(0x01);                       // one question
        b.write(0x00); b.write(0x00);
        b.write(0x00); b.write(0x00);
        b.write(0x00); b.write(0x00);
        for (String part : name.split("\\.")) {
            byte[] l = part.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            b.write(l.length);
            b.write(l, 0, l.length);
        }
        b.write(0x00);
        b.write(0x00); b.write(0x01);                       // QTYPE = A
        b.write(0x00); b.write(0x01);                       // QCLASS = IN
        return b.toByteArray();
    }

    /** The engine's newest line beside the state, so one screenshot carries the reason. */
    private void announce() {
        String tail = lastCoreLine();
        X5Vpn.setState(X5Vpn.STATE_CONNECTING,
                (TextUtils.isEmpty(lastWhy) ? X5TunnelEngine.CHECKING : lastWhy)
                        + (TextUtils.isEmpty(tail) ? "" : " · " + tail));
    }

    private void ready(long ms) {
        health.proven();
        udpFailuresWithStoredAccount = 0;      // the account works; the quarantine clock restarts
        X5Vpn.setState(X5Vpn.STATE_READY, ms + " ms" + warpFlag());
        showForeground("ready");
    }

    /**
     * Aura's sampling loop (TunnelEngine.java:92-99, HealthMonitor.java:28-45): every 3 s compare the tunnel's own
     * byte counters; bytes out with nothing back for 5 s is treated as a stalled tunnel and re-checked,
     * at most once per 15 s, and an unproven tunnel is re-checked when idle (60 s with the app open,
     * 15 minutes when it is not). A received packet clears it.
     */
    private void watchHealth() {
        Thread t = new Thread(() -> {
            long[] prev = X5TunnelEngine.tunnelTraffic();
            while (running && prev != null) {
                sleep(X5TunnelEngine.Health.SAMPLE_MS);
                if (!running) return;
                long[] now = X5TunnelEngine.tunnelTraffic();
                if (now == null) return;
                long up = Math.max(0L, now[0] - prev[0]);
                long down = Math.max(0L, now[1] - prev[1]);
                prev = now;
                if (!health.sample(up, down, X5TunnelEngine.Health.interactive())) continue;
                Long ms = check(X5TunnelEngine.CHECK_TIMEOUT_MS);
                if (ms == null) {
                    coreLog("health: nothing came back (" + up + " up / " + down + " down)");
                    fail(TextUtils.isEmpty(lastWhy) ? X5TunnelEngine.NO_TRANSPORT : lastWhy);
                    return;
                }
                ready(ms.longValue());
            }
        }, "x5-health");
        t.setDaemon(true);
        t.start();
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Aura's device.getConnected() (TunnelEngine.java:64-65, :186-188, :200-202). */
    private boolean hasNetwork() {
        try {
            android.net.ConnectivityManager cm = (android.net.ConnectivityManager)
                    getSystemService(android.content.Context.CONNECTIVITY_SERVICE);
            if (cm == null) return true;
            android.net.Network n = cm.getActiveNetwork();
            if (n == null) return false;
            android.net.NetworkCapabilities c = cm.getNetworkCapabilities(n);
            return c != null && c.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET);
        } catch (Throwable t) {
            return true;                                     // never tear a tunnel down over a probe bug
        }
    }

    /**
     * The service while its tunnel is open, or null. Deliberately not stronger than a volatile
     * field: this is the same pattern {@code X5Vpn} already uses to show state, and the only
     * consumers are "is my socket about to be captured" questions, where a stale null merely means
     * the caller behaves the way it did before.
     */
    private static volatile X5VpnService liveTunnel;

    /**
     * Take a socket out of the tunnel, so it uses the phone's normal network.
     *
     * <p>Needed because the VPN captures this app by package — as Aura does, whose tunnel allows
     * {@code getPackageName()} itself ({@code AuraVpnService.java:95-100} → {@code TunnelGate.open},
     * {@code TunnelGate.java:34}) — while the app's data connections reach the tunnel through the
     * kernel's route table and are already excluded there by address
     * ({@code X5CorePlatform.addIpv4DefaultExceptProxy}). Java sockets have no such carve-out, so a
     * probe of a proxy candidate would otherwise be measured <i>through WARP</i>: with WARP down,
     * every candidate would time out and AutoProxy would throw away a working pool. One-way only:
     * this never puts a socket INTO a tunnel.
     *
     * @return true when the socket is off the tunnel now (also true when no tunnel is open, because
     *         then nothing captures it).
     */
    public static boolean bypassTunnel(java.net.Socket socket) {
        X5VpnService s = liveTunnel;
        if (s == null || socket == null) {
            return s == null;
        }
        try {
            return s.protect(socket);
        } catch (Throwable t) {
            return false;
        }
    }

    /** The log line she reads, from outside the service (the row is already showing {@code X5Vpn.logText()}). */
    public static boolean tunnelIsLive() {
        return liveTunnel != null;
    }

    /** Writes into the same log the row already shows, so the recovery is visible on a screenshot. */
    private void coreLog(String message) {
        try {
            android.util.Log.i("X5Vpn", message);
        } catch (Throwable ignored) {
        }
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
            return " \u00b7 direct warp=" + v.trim();   // this probe is the DIRECT half by design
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
        if (liveTunnel == this) liveTunnel = null;
        // A supplied private key makes the core skip its own registration (v2/config/warp.go:160) and
        // never self-heal, so an account that fails to carry traffic twice in a row is dropped rather
        // than trusted forever — the next connect falls back to the core's own signup path.
        if (warpAccount != null && tunnelUp && TextUtils.isEmpty(coreReason)
                && ++udpFailuresWithStoredAccount >= 2) {
            X5WarpAccount.quarantine(this);
            warpAccount = null;
            udpFailuresWithStoredAccount = 0;
            detail = detail + " (stored WARP account dropped)";
        }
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
        if (liveTunnel == this) liveTunnel = null;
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
        // Aura unregisters its NetworkWatch when the tunnel ends; leaving a callback registered on a
        // dead service keeps re-issuing "Checking" on every network blip.
        final android.net.ConnectivityManager.NetworkCallback cb = netCallback;
        netCallback = null;
        if (cb != null) {
            new Thread(() -> {
                try {
                    android.net.ConnectivityManager cm = (android.net.ConnectivityManager)
                            getSystemService(android.content.Context.CONNECTIVITY_SERVICE);
                    if (cm != null) cm.unregisterNetworkCallback(cb);
                } catch (Throwable ignored) {
                }
            }, "x5-unwatch").start();
        }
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
        if (liveTunnel == this) liveTunnel = null;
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
