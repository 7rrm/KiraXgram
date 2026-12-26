package org.telegram.messenger.x5vpn;

import java.io.File;
import java.io.FileInputStream;

/**
 * Aura's tunnel orchestration, ported from {@code com.tele.auravpn} — this is the part that decides
 * how fast the VPN comes up and when it admits it will not.
 *
 * <p><b>Why this file exists.</b> My own service opened the tunnel first and only then tried to
 * reach WARP, and waited in a fixed loop (twelve rounds, then four). Aura does the opposite and is
 * bounded everywhere: {@code TunnelEngine.start()} (sel/sources/com/tele/auravpn/TunnelEngine.java:63-89)
 * runs {@code search()} — which proves a transport carries UDP — <i>before</i>
 * {@code device.openTun()}, then {@code core.attachTun(fd)}, {@code use(transport)} and a single
 * {@code check()}. Its constants, verbatim from the same file (lines 18-20):
 * <pre>CHECK_TIMEOUT_MS = 5000; RECOVERY_ROUNDS = 2; SETTLE_MS = 700;</pre>
 * and from {@code Family.java:16-18}:
 * <pre>WARP = 7000 ms timeout, 250 ms stagger;  MASQUE_H3 = 8000/250;  MASQUE_H2 = 10000/400;</pre>
 * That is the whole of why Aura reports "متصل" in a couple of seconds and gives up with a named
 * reason when there is nothing, while my build spun at "dialing WARP (n/12)".
 *
 * <p><b>What is the same and what is not.</b> The state machine, the steps, the failure names, the
 * timeouts and the sampling rule are copied. The transport probe cannot be copied: Aura asks its
 * closed native core to do it ({@code core.check(5000)} over {@code CoreApi.invoke(String)}, and the
 * xray config lives inside {@code libgojni.so}). Here the equivalent is measured on the platform's
 * own counters and on a name resolution plus a TCP connect that must cross the fd, so "ready" still
 * means a packet moved — nothing is declared connected because a call returned.
 */
public final class X5TunnelEngine {

    private X5TunnelEngine() {}

    /** Aura's {@code Step} (Step.java:13, :40, and the Opening/Checking/WaitingForNetwork classes): the pipeline the user is allowed to see. */
    public static final String REGISTERING = "Registering";
    public static final String TRYING = "Trying";
    public static final String OPENING = "Opening";
    public static final String CHECKING = "Checking";
    public static final String WAITING_FOR_NETWORK = "WaitingForNetwork";

    /** Aura's {@code Failure} cases that end a connect (Failure.java, used at TunnelEngine.java:65, 76, 79, 204). */
    public static final String NO_NETWORK = "NoNetwork";
    public static final String NO_TRANSPORT = "NoTransport";

    /** TunnelEngine.java:18 — the budget of the single proof after the TUN is attached. */
    public static final int CHECK_TIMEOUT_MS = 5000;

    /**
     * Family.java:16-18, verbatim: the three transports Aura races, each with its own budget.
     * <pre>WARP = new Family("WARP", 0, "WARP", 7000, 250);
     *  MASQUE_H3 = new Family("MASQUE_H3", 1, "MASQUE H3", 8000, 250);
     *  MASQUE_H2 = new Family("MASQUE_H2", 2, "MASQUE H2", 10000, 400);</pre>
     *
     * <p><b>Why the proof gets these numbers and not 5000.</b> Build #14 printed
     * "no UDP answer through the tunnel in 4999 ms" on her phone (screenshot, 13:15). 5000 ms is
     * Aura's budget for re-proving a tunnel that has ALREADY been carried by a proven transport;
     * the first dial in Aura runs inside {@code search()} with 7000/8000/10000 per family, because
     * a WARP endpoint has to register with Cloudflare and complete a handshake before a single
     * packet moves — and because MASQUE (WireGuard inside HTTP/3 to speed.cloudflare.com:443,
     * {@code Transports.java:135-160}) is the transport that survives networks which drop
     * WireGuard's UDP/2408, and it is tried SECOND. Cutting it to 5 s guaranteed the row said
     * "nothing carries UDP" while the transport that would have carried it was still dialing.
     */
    public static final int[] FAMILY_TIMEOUT_MS = {7000, 8000, 10000};
    public static final String[] FAMILY_NAMES = {"WARP", "MASQUE H3", "MASQUE H2"};

    /** Step.Trying(family) — the step name Aura shows while a family is being probed (Step.java:40). */
    public static String trying(String family) {
        return TRYING + " " + family;
    }

    /**
     * Which of Aura's family names to show at {@code elapsedMs} into the window, using the same three
     * budgets (:16-18) as boundaries.
     *
     * <p>Read this for what it is: a <b>label on a shared dial</b>, not a per-family attempt. Our core
     * races WireGuard and MASQUE inside itself (v2/config/warp.go:294-303 turns MASQUE on with a data
     * check in "auto" mode) and never tells Java which one it is on, while the old code blocked a full
     * 7000 ms on "WARP" before the label could change — which is why the connect took ~10 s on a
     * network where MASQUE answers in ~2. The proof is now polled, so READY arrives the moment a
     * packet does; the names only say how long it has been trying.
     */
    public static String familyForElapsed(long elapsedMs) {
        long t = elapsedMs;
        if (t < FAMILY_TIMEOUT_MS[0]) {
            return FAMILY_NAMES[0];
        }
        if (t < FAMILY_TIMEOUT_MS[0] + FAMILY_TIMEOUT_MS[1]) {
            return FAMILY_NAMES[1];
        }
        return FAMILY_NAMES[2];
    }
    /** TunnelEngine.java:19 */
    public static final int RECOVERY_ROUNDS = 2;
    /** TunnelEngine.java:20 — how long Aura waits for the network to settle before retrying. */
    public static final long SETTLE_MS = 700;

    /**
     * Aura's HealthMonitor (HealthMonitor.java:11-15), constants verbatim:
     * <pre>SAMPLE_MS = 3000; UNANSWERED_MS = 5000; ASK_AGAIN_MS = 15000;
     *  IDLE_MS = 60000 (interactive); IDLE_ASLEEP_MS = 900000;</pre>
     * Its rule is worth reading, not just copying ({@code sample()}, HealthMonitor.java:43-44) — it returns true (re-check the
     * tunnel) when bytes went <i>out</i> and none came back for {@code UNANSWERED_MS}, but never more
     * often than {@code ASK_AGAIN_MS}; and it re-asks on a timer once the tunnel has not been proven
     * for an idle window. A received packet always clears the suspicion ({@code proven()}).
     */
    public static final class Health {
        public static final long SAMPLE_MS = 3000L;
        public static final long UNANSWERED_MS = 5000L;
        public static final long ASK_AGAIN_MS = 15000L;
        public static final long IDLE_MS = 60000L;
        public static final long IDLE_ASLEEP_MS = 900000L;

        private long provenAt = System.currentTimeMillis();
        private long askedAt = Long.MIN_VALUE / 2;      // Aura: -4611686018427387904L, i.e. "never"
        private Long unansweredSince;

        public void proven() {
            provenAt = System.currentTimeMillis();
            unansweredSince = null;
        }

        /** @return true when the tunnel must be checked again — Aura's own condition, line for line. */
        public boolean sample(long up, long down, boolean interactive) {
            long now = System.currentTimeMillis();
            if (down > 0) {
                proven();
                return false;
            }
            if (up > 0 && unansweredSince == null) {
                unansweredSince = Long.valueOf(now);
            }
            boolean stuck = unansweredSince != null
                    && now - unansweredSince.longValue() >= UNANSWERED_MS
                    && now - askedAt >= ASK_AGAIN_MS;
            boolean idle = now - provenAt >= (interactive ? IDLE_MS : IDLE_ASLEEP_MS);
            if (!stuck && !idle) {
                return false;
            }
            askedAt = now;
            return true;
        }

        /** True when the user is holding the phone — Aura reads this from the screen state. */
        public static boolean interactive() {
            try {
                android.app.ActivityManager am = (android.app.ActivityManager)
                        org.telegram.messenger.ApplicationLoader.applicationContext
                                .getSystemService(android.content.Context.ACTIVITY_SERVICE);
                if (am == null) return true;
                java.util.List<android.app.ActivityManager.RunningAppProcessInfo> ps =
                        am.getRunningAppProcesses();
                if (ps == null) return true;
                String pkg = org.telegram.messenger.ApplicationLoader.applicationContext.getPackageName();
                for (android.app.ActivityManager.RunningAppProcessInfo p : ps) {
                    if (p != null && pkg.equals(p.processName)) {
                        return p.importance <= android.app.ActivityManager.RunningAppProcessInfo
                                .IMPORTANCE_FOREGROUND;
                    }
                }
            } catch (Throwable ignored) {
            }
            return true;
        }
    }

    /**
     * Bytes that crossed the tunnel interface, from the kernel. This is the substitute for Aura's
     * {@code core.traffic()} ({@code Traffic(udpUp, udpDown)}): the engine we ship does not report a
     * per-outbound counter to Java, but the interface the VPN created does, and it is readable by the
     * owning uid — no root, no log parsing.
     *
     * @return {tx, rx} in bytes, or null when no tunnel interface is up (called before the fd exists).
     */
    public static long[] tunnelTraffic() {
        try {
            java.util.Enumeration<java.net.NetworkInterface> ifs =
                    java.net.NetworkInterface.getNetworkInterfaces();
            while (ifs != null && ifs.hasMoreElements()) {
                java.net.NetworkInterface nif = ifs.nextElement();
                if (nif == null) continue;
                String name = nif.getName();
                if (name == null || !name.startsWith("tun") || !nif.isUp() || nif.isLoopback()) {
                    continue;
                }
                long tx = readCounter("/sys/class/net/" + name + "/statistics/tx_bytes");
                long rx = readCounter("/sys/class/net/" + name + "/statistics/rx_bytes");
                if (tx >= 0 || rx >= 0) {
                    return new long[]{Math.max(tx, 0L), Math.max(rx, 0L)};
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static long readCounter(String path) {
        File f = new File(path);
        if (!f.isFile()) return -1L;
        byte[] buf = new byte[32];
        try (FileInputStream in = new FileInputStream(f)) {
            int n = in.read(buf);
            if (n <= 0) return -1L;
            return Long.parseLong(new String(buf, 0, n).trim());
        } catch (Throwable ignored) {
            return -1L;
        }
    }
}
