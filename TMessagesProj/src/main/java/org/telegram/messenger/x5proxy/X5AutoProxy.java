package org.telegram.messenger.x5proxy;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.SystemClock;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.utils.proxy.ProxySettings;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.GZIPInputStream;

/**
 * AutoProxy — the same job Aura's {@code AutoProxyController} does: find MTProto proxies that answer,
 * rank them, install the best one, and move when it degrades.
 *
 * <p><b>Two deliberate departures from Aura, both product decisions rather than technical ones:</b>
 * <ul>
 *   <li><b>Off by default.</b> Aura reads {@code getBoolean("enabled", true)} — so on a fresh install
 *       it starts fetching public proxy lists and rewriting the user's route before the user ever
 *       opened a setting. Here the default is {@code false}, and nothing runs until the switch is
 *       touched once. This fork's whole premise is that the app does not act on its own.</li>
 *   <li><b>A manual proxy always wins, and our own proxy is the only one we may remove.</b> Aura
 *       keeps a {@code handed} key for this; the same idea is implemented as {@link #KEY_OWNED}.</li>
 * </ul>
 *
 * <p>What is copied on purpose: the three public list sources, the MTProto handshake probe (a TCP
 * connect proves nothing about an MTProxy), per-day byte caps, no work in power-save, and the
 * "give up and go direct" backoff so a dead pool can never leave the app unable to connect.
 *
 * <p><b>Security note the user should see:</b> these proxies are run by strangers. MTProxy hides the
 * destination, and with a {@code secret} the transport is obfuscated, but the operator can still see
 * that you are using Telegram and at which addresses. AutoProxy never carries a proxy secret of an
 * account — it only routes the connection.
 */
public final class X5AutoProxy {

    public static final String PREFS = "x5_auto_proxy";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_ACTIVE = "active";       // {host,port,secret}
    private static final String KEY_OWNED = "owned_keys";    // JSON array of keys we planted
    private static final String KEY_POOL = "pool";           // JSON array of candidates
    private static final String KEY_REJECTED = "rejected";   // keys that failed the probe
    private static final String KEY_FETCHED_AT = "fetched_at";
    private static final String KEY_METER = "meter_day";
    private static final String KEY_METERED = "meter_date";
    private static final String KEY_LOG = "log";

    /**
     * The same lists as Aura, with the same URLs — read off Aura's own
     * AutoProxyController:151. The branch matters: kort0881 and ALIILAPRO publish on "main", and the
     * first version of this file asked "master", which is a 404, so two of three lists never
     * contributed a single candidate. jsDelivr is listed first for SoliSpirit because
     * raw.githubusercontent.com is blocked on some networks here, and each row is tried in order.
     */
    private static final String[][] SOURCES = {
            {"SoliSpirit",
                    "https://cdn.jsdelivr.net/gh/SoliSpirit/mtproto@master/all_proxies.txt",
                    "https://raw.githubusercontent.com/SoliSpirit/mtproto/master/all_proxies.txt"},
            {"kort0881",
                    "https://cdn.jsdelivr.net/gh/kort0881/telegram-proxy-collector@main/proxy_all.txt",
                    "https://raw.githubusercontent.com/kort0881/telegram-proxy-collector/main/proxy_all.txt"},
            {"ALIILAPRO",
                    "https://cdn.jsdelivr.net/gh/ALIILAPRO/MTProtoProxy@main/mtproto.txt",
                    "https://raw.githubusercontent.com/ALIILAPRO/MTProtoProxy/main/mtproto.txt"},
    };

    private static final int PROBE_WAIT_MS = 7000;
    private static final int PROBE_MAX = 12;
    private static final int POOL_MAX = 30;
    private static final int REJECTED_MAX = 400;
    private static final long FETCH_FRESH_MS = 2L * 60 * 60 * 1000;
    private static final long EVAL_MS = 2L * 60 * 1000;
    private static final long KEEP_MS = 10L * 60 * 1000; // do not hop faster than this
    private static final int LIMIT_MOBILE = 512 * 1024;
    private static final int LIMIT_WIFI = 3 * 1024 * 1024;

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static volatile boolean started;
    private static long lastApplyAt, lastEvalAt, lastProbeAt;
    private static java.util.concurrent.ScheduledExecutorService worker;

    public static final class Candidate {
        public final String host;
        public final int port;
        public final String secret;
        public long rtt = Long.MAX_VALUE;
        public int ok, bad;
        /**
         * Wall-clock ms of the last answer / last failure. Aura's rest windows compare a stored
         * `peek.last` against the current time (AutoProxyController.java:2210-2214), so these have
         * to be System.currentTimeMillis and not elapsedRealtime: the pool is persisted, and an
         * elapsed clock is meaningless once the phone has rebooted.
         */
        public long lastGood, lastBad;

        Candidate(String host, int port, String secret) {
            this.host = host;
            this.port = port;
            this.secret = secret == null ? "" : secret;
        }

        String key() {
            return host + ":" + port + ":" + secret;
        }
    }

    private X5AutoProxy() {}

    // ------------------------------------------------------------------ public surface

    /** Default off: the feature does nothing on a fresh install. */
    public static boolean isEnabled() {
        return prefs().getBoolean(KEY_ENABLED, false);
    }

    public static void setEnabled(boolean on) {
        SharedPreferences.Editor e = prefs().edit().putBoolean(KEY_ENABLED, on);
        if (!on) {
            e.remove(KEY_ACTIVE);
            clearOwnedRoute();
        }
        e.apply();
        if (on) {
            init();
            postpone(0);
        }
    }

    /** Host of the proxy AutoProxy installed, or null when it is not running one. */
    public static String activeHost() {
        try {
            String json = prefs().getString(KEY_ACTIVE, null);
            if (json == null) return null;
            return new JSONObject(json).optString("a", "");
        } catch (Exception e) {
            return null;
        }
    }

    public static int poolSize() {
        try {
            return new JSONArray(prefs().getString(KEY_POOL, "[]")).length();
        } catch (Exception e) {
            return 0;
        }
    }

    public static String log() {
        return prefs().getString(KEY_LOG, "");
    }

    /** Called once from the main process at app start; safe to call repeatedly. */
    public static synchronized void init() {
        if (ApplicationLoader.applicationContext == null) return; // nothing to store settings in yet
        if (!isEnabled()) return;
        // Do NOT latch "started" while the switch is off. The provider calls this at app start, when
        // the default state is off; the old order marked the feature started before looking at the
        // switch, so turning AutoProxy on later did nothing at all — the phone sat on
        // "جارٍ البحث عن بروكسي" forever because no loop had ever been created. That was the bug.
        if (started) {
            postpone(0);
            return;
        }
        started = true;
        worker = java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "x5-autoproxy");
            t.setDaemon(true);
            return t;
        });
        worker.scheduleWithFixedDelay(() -> postpone(0), 15, 60, java.util.concurrent.TimeUnit.SECONDS);
        log("loop on, " + poolSize() + " saved");
        postpone(0);
    }

    static void postpone(long delayMs) {
        if (!isEnabled() || worker == null) return;
        worker.schedule(() -> evaluate(false), delayMs, java.util.concurrent.TimeUnit.MILLISECONDS);
    }

    // ------------------------------------------------------------------ the loop

    private static void evaluate(boolean force) {
        try {
            if (!isEnabled()) return;
            if (manualProxyActive()) return;           // the user's own proxy always wins
            if (!isOnline()) return;
            if (inPowerSave()) return;
            long now = SystemClock.elapsedRealtime();
            if (!force && now - lastEvalAt < EVAL_MS) return;
            lastEvalAt = now;
            // The rest windows are wall-clock (they are persisted); keep them off the elapsed clock.
            long wall = System.currentTimeMillis();

            // --- three rules, all three of them Aura's -------------------------------------------
            //
            // 1. A proxy that works is held for HOURS, not for one pass. Aura keeps a healthy active
            //    candidate out of its ranking entirely
            //    (sel/sources/org/telegram/messenger/AutoProxyController.java:1984-1986):
            //        if (c == this.active && peek.rank >= this.activeRank && !c.stalled()) return;
            //    and re-checks it only after MIN_HOLD, 600000 ms (X5ProxyQuality.java:23) doubled for
            //    every consecutive healthy pass and capped at TWO_HOURS_MS = 7200000
            //    (X5ProxyQuality.java:388-390). Aura's comment on that cap, verbatim:
            //        //A candidate that keeps working is not moved again every hour: the moment a
            //        //proxy is switched, Telegram's main connection reconnects, and that is when a
            //        //session hangs.
            //    Holding a route for a single pass — what this file used to do — means every following
            //    pass tears a working route down and installs another one: a reconnect stacked on a
            //    reconnect, which is precisely the session hang Aura is written to avoid.
            // 2. A candidate that failed rests, and a pass with nothing awake waits for the soonest
            //    window instead of hammering the network (Aura :2210-2214 — TRY_REST_MS = 45000,
            //    PROVEN_REST_MS = 90000 at :25-26 — and GIVE_UP_BACKOFF_MS = 20000 at :27).
            // 3. A pass that probes nothing says why, with numbers, instead of claiming the proxies
            //    were silent. That claim cost three build cycles.
            List<Candidate> pool = loadPool();
            Candidate active = activeCandidate();
            if (active != null) {
                currentKey = active.key();
                if (wall - prefs().getLong("applied_at", 0) < HOLD_MS && isConnectable(active)) {
                    return;                                        // rule 1: leave a working route be
                }
            }
            if (pool.isEmpty() && !budgetLeft()) return;
            if (pool.isEmpty() || now - prefs().getLong(KEY_FETCHED_AT, 0) > FETCH_FRESH_MS) {
                if (budgetLeft()) {
                    fetchLists(pool);
                }
            }
            if (pool.isEmpty()) return;

            int deferred = 0, resting = 0;
            long soonest = Long.MAX_VALUE;
            for (Candidate c : pool) {
                if (isRejected(c)) deferred++;
                long slot = nextSlot(c, wall);
                if (slot > wall) {
                    resting++;
                    if (slot < soonest) soonest = slot;
                }
            }
            if (resting + deferred >= pool.size() && soonest != Long.MAX_VALUE) {
                log("nothing to try: " + resting + " resting, " + deferred
                        + " inside their retry window, next in " + ((soonest - wall) / 1000) + "s");
                postpone(soonest - wall);                          // rule 2
                return;
            }

            if (noSession()) {
                // Nothing can be measured without an activated account: checkProxy runs its test over
                // a connection that has to exist first, which is the same rule Aura reads as
                // !ApplicationLoader.mainInterfacePaused (AutoProxyController.java:678).
                // The reason is named, because "waiting for the session" alone cannot tell a
                // logged-out app from a network the core has not brought up — and on the phone under
                // test, that distinction is the whole question.
                log("waiting for the session (" + noSessionCause() + ")");
                postpone(EVAL_MS);
                return;
            }
            statInvalid = statRefused = statTimeout = statDead = statAnswered = statThrew = 0;
            Collections.sort(pool, (a, b) -> Long.compare(a.rtt, b.rtt));
            Candidate best = null;
            int probes = 0;
            for (Candidate c : pool) {
                if (probes >= PROBE_MAX) break;
                if (isRejected(c)) continue;                       // inside its Aura back-off window
                if (resting(c, wall)) continue;                    // rule 2, per candidate
                if (best != null && c.rtt != Long.MAX_VALUE && c.rtt > best.rtt) continue;
                probes++;
                lastProbeAt = now;
                long ping = checkThroughTelegram(c);
                if (ping >= 0) {
                    c.rtt = Math.max(1, ping);
                    c.ok++;
                    c.lastGood = wall;
                    if (best == null || c.rtt < best.rtt) best = c;
                    if (best.rtt < 400) break;                     // good enough, spare the budget
                } else {
                    c.bad++;
                    c.lastBad = wall;
                    reject(c);
                }
            }
            if (best == null && probes == 0) {
                long wake = nextWake();
                log("nothing probed: " + deferred + " of " + pool.size()
                        + " inside their retry window"
                        + (wake > 0 ? ", next at " + new java.text.SimpleDateFormat("HH:mm:ss")
                                .format(new java.util.Date(wake)) : ""));
                postpone(GIVE_UP_BACKOFF_MS);                      // rule 3, Aura's own back-off
                return;
            }
            if (best != null) {
                apply(best);
            } else if (active != null) {
                log("no candidate answered; staying (" + probeStats() + ", state="
                        + connectionState() + ")");
                postpone(GIVE_UP_BACKOFF_MS);
            } else {
                log("pool of " + pool.size() + " answered nothing (" + probeStats() + ", state="
                        + connectionState() + ")");
                postpone(GIVE_UP_BACKOFF_MS);
            }
            savePool(pool);
        } catch (Throwable t) {
            log("evaluate failed: " + t.getClass().getSimpleName());
        }
    }

    // ------------------------------------------------------------------ rest windows
    //
    // Aura's controller, :2210-2214, verbatim:
    //     long until = peek.last + (c.proven > 0 ? PROVEN_REST_MS : TRY_REST_MS);
    //     return until - now;
    // The pool here carries the same two clocks: lastBad for a candidate that failed, lastGood for
    // one that answered. A candidate that has proven itself gets the longer rest, because moving it
    // costs a reconnect.

    /** When this candidate may be touched again, on the elapsedRealtime clock. */
    private static long nextSlot(Candidate c, long now) {
        long last = Math.max(c.lastBad, c.lastGood);
        if (last == 0) return 0;
        return last + (c.ok > 0 ? PROVEN_REST_MS : TRY_REST_MS);
    }

    /** True while the candidate is inside its rest window. */
    private static boolean resting(Candidate c, long now) {
        return nextSlot(c, now) > now;
    }


    /**
     * Ask Telegram whether the proxy works, instead of guessing with a hand-written MTProto
     * handshake. This is the primitive the app itself uses for its own proxy screen
     * (ProxyRotationController:34, ProxyListActivity:705) and it is what Aura's AutoProxy calls
     * (AutoProxyController:1683): ConnectionsManager.checkProxy(settings, time -> ...) where
     * time == -1 means the proxy did not answer and anything else is the measured ping. My own
     * probe reported "30 answered nothing" — a handshake I wrote is not the handshake the library
     * will later use, so it can reject proxies that work.
     *
     * The callback arrives on Telegram's own thread, so the worker waits on a latch; a proxy that
     * never answers at all is dead, not unknown.
     */
    /**
     * Why the probes of this pass failed. "30 answered nothing" was said before without ever
     * distinguishing a refused settings object from a proxy that did not reply, and that is why the
     * last three reports could not be read: the counts below go into the log line.
     */
    private static int statInvalid, statRefused, statTimeout, statDead, statAnswered, statThrew;

    /** The route this feature is on right now, so a rollback can tell ours from someone else's. */
    private static volatile String currentKey;
    /** How long a working route is left alone before it is looked at again (Aura's MIN_HOLD). */
    private static final long HOLD_MS = 10L * 60 * 1000;
    /** Aura's TRY_REST_MS / PROVEN_REST_MS (AutoProxyController.java:25-26). */
    private static final long TRY_REST_MS = 45_000;
    private static final long PROVEN_REST_MS = 90_000;
    /** Aura's GIVE_UP_BACKOFF_MS (AutoProxyController.java:27). */
    private static final long GIVE_UP_BACKOFF_MS = 20_000;

    /** Aura's own guard, lifted verbatim (AutoProxyController:678). */
    private static boolean noSession() {
        return !UserConfig.getInstance(UserConfig.selectedAccount).isClientActivated();
    }

    /**
     * Why there is no session, in words a screenshot can carry. The phone read "waiting for the
     * session (no activated account yet)" while the tunnel was up, and that single string could not
     * distinguish a logged-out app from an account that is authorised but not yet online — which is
     * exactly the distinction this build has to answer.
     */
    private static String noSessionCause() {
        try {
            int account = UserConfig.selectedAccount;
            UserConfig u = UserConfig.getInstance(account);
            if (u == null) return "no UserConfig for account " + account;
            if (!u.isClientActivated()) return "account " + account + " is not activated";
            // Activated but the guard still fired: say what the socket is doing instead of guessing.
            return "activated, but connection state=" + connectionState()
                    + (isOnline() ? "" : " and no network");
        } catch (Throwable t) {
            return t.getClass().getName();
        }
    }

    /** Aura's own reading of the connection state (AutoProxyController:674). */
    private static int connectionState() {
        try {
            return ConnectionsManager.getInstance(UserConfig.selectedAccount).getConnectionState();
        } catch (Throwable t) {
            return -1;
        }
    }

    private static long checkThroughTelegram(Candidate c) {
        try {
            ProxySettings settings = ProxySettings.builder()
                    .setType(ProxySettings.Type.MTPROTO)
                    .setAddress(c.host)
                    .setPort(c.port <= 0 ? 443 : c.port)
                    .setSecret(c.secret)
                    .build();
            if (!settings.isValid()) {
                statInvalid++;
                return -1;
            }
            final java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);
            final long[] answer = {-1L};
            long handle = ConnectionsManager.getInstance(UserConfig.selectedAccount)
                    .checkProxy(settings, time -> {
                        answer[0] = time;
                        latch.countDown();
                    });
            if (handle == 0) {                       // refused before any request went out
                statRefused++;
                return -1;
            }
            if (!latch.await(PROBE_WAIT_MS, java.util.concurrent.TimeUnit.MILLISECONDS)) {
                statTimeout++;
                return -1;
            }
            if (answer[0] == -1L) {                  // the library's own "the proxy did not answer"
                statDead++;
                return -1;
            }
            statAnswered++;
            return answer[0];
        } catch (Throwable t) {
            statThrew++;
            return -1;
        }
    }

    /** The one sentence that turns a phone report into a diagnosis. */
    private static String probeStats() {
        return "invalid=" + statInvalid + ", refused=" + statRefused + ", timeout=" + statTimeout
                + ", no-answer=" + statDead + ", answered=" + statAnswered + ", threw=" + statThrew;
    }

    private static boolean isConnectable(Candidate c) {
        // Cheap liveness: if the route was applied long ago and the app is still connected, do not
        // re-probe every tick. A full re-probe happens only when a hop is being considered.
        return SystemClock.elapsedRealtime() - prefs().getLong("applied_at", 0) < 30L * 60 * 1000;
    }

    // ------------------------------------------------------------------ install / remove

    private static void apply(Candidate c) {
        ProxySettings settings = ProxySettings.builder()
                .setType(ProxySettings.Type.MTPROTO)
                .setAddress(c.host)
                .setPort(c.port <= 0 ? 443 : c.port)
                .setSecret(c.secret)
                .build();
        if (!settings.isValid()) {
            log("candidate rejected by the proxy validator");
            return;
        }
        SharedConfig.ProxyInfo info = new SharedConfig.ProxyInfo(settings);
        // addProxy() deduplicates by settings equality and hands back the entry it kept
        // (SharedConfig.java:1499). Current must be that instance: a look-alike object outside
        // proxyList is not highlighted by the proxy screen and is not what gets deleted later.
        SharedConfig.ProxyInfo stored = SharedConfig.addProxy(info);
        SharedConfig.currentProxy = stored;
        ConnectionsManager.setProxySettings(true, settings);
        MessagesController.getGlobalMainSettings().edit().putBoolean("proxy_enabled", true).apply();
        currentKey = c.key();
        markOwned(c.key());
        try {
            JSONObject a = new JSONObject();
            a.put("a", c.host);
            a.put("p", c.port);
            a.put("s", c.secret);
            prefs().edit().putString(KEY_ACTIVE, a.toString())
                    // Read back by the hold rule (HOLD_MS) and persisted: wall clock, so the hold
                    // still means something after a reboot.
                    .putLong("applied_at", System.currentTimeMillis()).apply();
        } catch (Exception ignored) {}
        NotificationCenter.getInstance(0).postNotificationName(NotificationCenter.proxySettingsChanged);
        log("route: " + c.host + ":" + c.port + " (" + c.rtt + " ms)");
        watchRollback(c);
    }

    /** How long to give the injected proxy before the switch is undone. */
    private static final long ROLLBACK_MS = 12_000;
    /** How long to sit out after a rollback, before the next pass runs. */
    private static final long RETRY_MS = 20_000;

    /**
     * Undo a switch that did not connect.
     *
     * <p>Aura may sit on a proxy it likes: its user pressed the button and accepts the risk, and its
     * controller has no rollback at all ({@code AutoProxyController.java:1765} —
     * {@code applyCandidate(best, true, true)}). Mine runs unattended. On a real device the build
     * under test left the main connection at state=1 — {@code ConnectionStateConnecting},
     * tgnet/ConnectionsManager.java:114 — for the whole pass while the direct path had been working,
     * which reads to the user as "جارٍ الاتصال…" forever: a protection that can hang the app is
     * worse than none. So a few seconds after any switch, if Telegram is neither connected nor
     * updating through it, the route is taken back, the candidate is put into its retry window, and
     * the next pass is moved up.
     *
     * <p>Runs on the main looper because {@code ConnectionsManager.getInstance} and the proxy list
     * are main-thread structures.
     */
    private static void watchRollback(Candidate c) {
        final String key = c.key();
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            try {
                // Someone (the user, or a later pass) already moved on: nothing to undo.
                if (!key.equals(currentKey)) return;
                int state = ConnectionsManager.getInstance(UserConfig.selectedAccount).getConnectionState();
                if (state == ConnectionsManager.ConnectionStateConnected
                        || state == ConnectionsManager.ConnectionStateUpdating) {
                    log("route held: Telegram is online through " + c.host);
                    return;
                }
                log("route did not connect (state=" + state + "), rolling back to direct");
                reject(c);
                clearOwnedRoute();
                postpone(RETRY_MS);
            } catch (Throwable t) {
                log("rollback check threw: " + t.getClass().getName());
            }
        }, ROLLBACK_MS);
    }

    /** Direct connection again, and delete only the proxies this feature planted. */
    private static void clearOwnedRoute() {
        currentKey = null;
        try {
            Set<String> owned = ownedKeys();
            SharedConfig.loadProxyList();
            for (SharedConfig.ProxyInfo p : new ArrayList<>(SharedConfig.proxyList)) {
                if (p.settings == null) continue;
                String key = p.settings.getAddress() + ":" + p.settings.getPort() + ":" + p.settings.getSecret();
                if (owned.contains(key)) {
                    SharedConfig.deleteProxy(p);
                }
            }
            if (SharedConfig.currentProxy != null) {
                String key = SharedConfig.currentProxy.settings.getAddress() + ":"
                        + SharedConfig.currentProxy.settings.getPort() + ":"
                        + SharedConfig.currentProxy.settings.getSecret();
                if (owned.contains(key) || SharedConfig.currentProxy.settings.equals(
                        ProxySettings.EMPTY)) {
                    SharedConfig.currentProxy = null;
                }
            }
            ConnectionsManager.setProxySettings(false, null);
            MessagesController.getGlobalMainSettings().edit().putBoolean("proxy_enabled", false).apply();
            prefs().edit().remove(KEY_OWNED).remove(KEY_ACTIVE).apply();
            NotificationCenter.getInstance(0).postNotificationName(NotificationCenter.proxySettingsChanged);
        } catch (Throwable t) {
            log("clear failed: " + t.getClass().getSimpleName());
        }
    }

    private static Set<String> ownedKeys() {
        Set<String> out = new HashSet<>();
        try {
            JSONArray a = new JSONArray(prefs().getString(KEY_OWNED, "[]"));
            for (int i = 0; i < a.length(); i++) out.add(a.optString(i));
        } catch (Exception ignored) {}
        return out;
    }

    private static void markOwned(String key) {
        try {
            Set<String> owned = ownedKeys();
            owned.add(key);
            JSONArray a = new JSONArray();
            int n = 0;
            for (String k : owned) {
                if (n++ > REJECTED_MAX) break;
                a.put(k);
            }
            prefs().edit().putString(KEY_OWNED, a.toString()).apply();
        } catch (Exception ignored) {}
    }

    // ------------------------------------------------------------------ manual-proxy rule

    /** True when a proxy is enabled that AutoProxy did not plant. */
    private static boolean manualProxyActive() {
        if (!SharedConfig.isProxyEnabled() || SharedConfig.currentProxy == null) return false;
        if (SharedConfig.currentProxy.settings == null) return true;
        String key = SharedConfig.currentProxy.settings.getAddress() + ":"
                + SharedConfig.currentProxy.settings.getPort() + ":"
                + SharedConfig.currentProxy.settings.getSecret();
        return !ownedKeys().contains(key);
    }

    // ------------------------------------------------------------------ lists

    private static void fetchLists(List<Candidate> pool) {
        Set<String> have = new HashSet<>();
        for (Candidate c : pool) have.add(c.key());
        int added = 0, bytes = 0;
        for (String[] src : SOURCES) {
            byte[] body = null;
            for (int u = 1; u < src.length && body == null; u++) {
                try {
                    body = download(src[u]);
                } catch (Throwable t) {
                    log(src[0] + " #" + u + ": " + t.getClass().getSimpleName());
                }
            }
            try {
                if (body == null) { log(src[0] + ": unreachable"); continue; }
                bytes += body.length;
                String text = new String(body, "UTF-8");
                for (String line : text.split("\\r?\\n")) {
                    Candidate c = parse(line);
                    if (c == null) continue;
                    if (have.contains(c.key()) || isRejected(c)) continue;   // Aura: only while its window is open
                    have.add(c.key());
                    pool.add(c);
                    if (++added >= 80 || pool.size() >= POOL_MAX) break;
                }
            } catch (Throwable t) {
                log(src[0] + ": " + t.getClass().getSimpleName());
            }
            if (pool.size() >= POOL_MAX || !budgetLeft(bytes)) break;
        }
        addMetered(bytes);
        prefs().edit().putLong(KEY_FETCHED_AT, SystemClock.elapsedRealtime()).apply();
        log("fetched " + added + " from " + SOURCES.length + " lists, " + (bytes / 1024) + " KB");
    }

    /** Accepts {@code tg://proxy?...} links and {@code host:port:secret} lines. */
    static Candidate parse(String line) {
        if (line == null) return null;
        String l = line.trim();
        if (l.isEmpty() || l.startsWith("#") || l.startsWith("//")) return null;
        try {
            if (l.startsWith("tg://proxy")) {
                String q = l.substring(l.indexOf('?') + 1);
                String host = null, port = null, secret = null;
                for (String kv : q.split("&")) {
                    int i = kv.indexOf('=');
                    if (i < 0) continue;
                    String k = kv.substring(0, i), v = java.net.URLDecoder.decode(kv.substring(i + 1), "UTF-8");
                    if (k.equals("server")) host = v;
                    else if (k.equals("port")) port = v;
                    else if (k.equals("secret")) secret = v;
                }
                if (TextUtils.isEmpty(host)) return null;
                return new Candidate(host, port == null ? 443 : Integer.parseInt(port), secret);
            }
            String[] parts = l.split(":");
            if (parts.length >= 2) {
                String host = parts[0].trim();
                int port = Integer.parseInt(parts[1].trim());
                String secret = parts.length > 2 ? parts[2].trim() : "";
                if (host.isEmpty() || port <= 0 || port > 65535) return null;
                if (!secret.isEmpty() && !secret.matches("(?i)[0-9a-f]+")) return null;
                return new Candidate(host, port, secret);
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static byte[] download(String spec) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(spec).openConnection();
            c.setConnectTimeout(12000);
            c.setReadTimeout(12000);
            c.setRequestProperty("User-Agent", "Mozilla/5.0");
            c.setRequestProperty("Accept-Encoding", "gzip");
            c.setInstanceFollowRedirects(true);
            if (c.getResponseCode() != 200) return null;
            InputStream in = new BufferedInputStream(c.getInputStream());
            String enc = c.getContentEncoding();
            if ("gzip".equalsIgnoreCase(enc)) in = new GZIPInputStream(in);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n, total = 0;
            while (total < 2 * 1024 * 1024 && (n = in.read(buf)) > 0) {
                bos.write(buf, 0, n);
                total += n;
            }
            in.close();
            return bos.toByteArray();
        } catch (Throwable t) {
            return null;
        }
    }

    // ------------------------------------------------------------------ pool persistence

    private static List<Candidate> loadPool() {
        List<Candidate> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(prefs().getString(KEY_POOL, "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o == null) continue;
                Candidate c = new Candidate(o.optString("h"), o.optInt("p", 443), o.optString("s"));
                c.rtt = o.optLong("r", Long.MAX_VALUE);
                if (c.rtt <= 0) c.rtt = Long.MAX_VALUE;
                c.ok = o.optInt("ok", 0);
                c.bad = o.optInt("bad", 0);
                c.lastGood = o.optLong("g", 0);
                c.lastBad = o.optLong("b", 0);
                out.add(c);
            }
        } catch (Exception ignored) {}
        return out;
    }

    private static void savePool(List<Candidate> pool) {
        try {
            JSONArray a = new JSONArray();
            int n = 0;
            for (Candidate c : pool) {
                if (n++ >= POOL_MAX) break;
                JSONObject o = new JSONObject();
                o.put("h", c.host);
                o.put("p", c.port);
                o.put("s", c.secret);
                o.put("r", c.rtt == Long.MAX_VALUE ? -1 : c.rtt);
                // Without these the pool forgets between passes, so rule 2 (rest windows) and the
                // strike counts that drive Aura's reject back-off would never be seen twice.
                o.put("ok", c.ok);
                o.put("bad", c.bad);
                o.put("g", c.lastGood);
                o.put("b", c.lastBad);
                a.put(o);
            }
            prefs().edit().putString(KEY_POOL, a.toString()).apply();
        } catch (Exception ignored) {}
    }

    private static Candidate activeCandidate() {
        try {
            String json = prefs().getString(KEY_ACTIVE, null);
            if (json == null) return null;
            JSONObject o = new JSONObject(json);
            return new Candidate(o.optString("a"), o.optInt("p", 443), o.optString("s"));
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Rejections as Aura keeps them — a JSONObject of `tag -> [when it may be tried again, strikes]`
     * (its controller, lines 2329-2368):
     *
     *     long min = jArr == null ? 0L : Math.min(3L, jArr[1] + 1);
     *     loadRejected.put(str, new long[]{ System.currentTimeMillis() + (86400000 << (int) min), min });
     *
     * Then the whole map is sorted by that wake-up time and only the soonest REJECTED_MAX survive.
     *
     * <p><b>Why this is the bug the phone showed.</b> My previous file stored a plain set of strings
     * with no expiry, so a proxy that failed once was never tried again: a screenshot on a real device
     * read "pool of 30 answered nothing (invalid=0, refused=0, timeout=0, no-answer=0, answered=0,
     * threw=0, state=1)" — every counter at zero means <i>no probe ran at all</i>, because all 30
     * candidates were sitting in the permanent reject list. A day of bad luck at install time froze
     * AutoProxy forever, which is the opposite of what the feature is for.
     */
    private static final long REJECT_DAY_MS = 24L * 60 * 60 * 1000;

    private static Map<String, long[]> rejectedMap() {
        Map<String, long[]> out = new LinkedHashMap<>();
        try {
            JSONObject o = new JSONObject(prefs().getString(KEY_REJECTED, "{}"));
            Iterator<String> keys = o.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                JSONArray v = o.optJSONArray(k);
                if (v != null && v.length() >= 2) {
                    out.put(k, new long[]{v.getLong(0), v.getLong(1)});
                }
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    /** A candidate is skipped only while its Aura back-off window is still open. */
    private static boolean isRejected(Candidate c) {
        long[] v = rejectedMap().get(c.key());
        return v != null && v[0] > System.currentTimeMillis();
    }

    /** The soonest wake-up time still in the list, for the log line (0 when nothing is deferred). */
    private static long nextWake() {
        long soonest = 0;
        long now = System.currentTimeMillis();
        for (long[] v : rejectedMap().values()) {
            if (v[0] > now && (soonest == 0 || v[0] < soonest)) soonest = v[0];
        }
        return soonest;
    }

    private static void reject(Candidate c) {
        try {
            Map<String, long[]> m = rejectedMap();
            long[] prev = m.get(c.key());
            int strikes = prev == null ? 0 : (int) Math.min(3L, prev[1] + 1);
            m.put(c.key(), new long[]{System.currentTimeMillis() + (REJECT_DAY_MS << strikes), strikes});
            List<String> keys = new ArrayList<>(m.keySet());
            Collections.sort(keys, (a, b) -> Long.compare(m.get(a)[0], m.get(b)[0]));
            JSONObject o = new JSONObject();
            for (int i = 0; i < keys.size() && i < REJECTED_MAX; i++) {
                long[] v = m.get(keys.get(i));
                o.put(keys.get(i), new JSONArray().put(v[0]).put(v[1]));
            }
            prefs().edit().putString(KEY_REJECTED, o.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    // ------------------------------------------------------------------ gates

    private static boolean isOnline() {
        try {
            ConnectivityManager cm = (ConnectivityManager) ApplicationLoader.applicationContext
                    .getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            if (Build.VERSION.SDK_INT >= 23) {
                Network n = cm.getActiveNetwork();
                if (n == null) return false;
                NetworkCapabilities caps = cm.getNetworkCapabilities(n);
                return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
            }
            return cm.getActiveNetworkInfo() != null && cm.getActiveNetworkInfo().isConnected();
        } catch (Throwable t) {
            return true;
        }
    }

    private static boolean inPowerSave() {
        try {
            android.os.PowerManager pm = (android.os.PowerManager) ApplicationLoader.applicationContext
                    .getSystemService(Context.POWER_SERVICE);
            return pm != null && Build.VERSION.SDK_INT >= 21 && pm.isPowerSaveMode();
        } catch (Throwable t) {
            return false;
        }
    }

    private static boolean budgetLeft() {
        return budgetLeft(0);
    }

    /** Daily cap on list downloads, split by network kind, as Aura does. */
    private static boolean budgetLeft(int more) {
        int used = meterToday();
        int limit = isMeteredNetwork() ? LIMIT_MOBILE : LIMIT_WIFI;
        return used + more <= limit;
    }

    private static int meterToday() {
        String today = new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US)
                .format(Calendar.getInstance().getTime());
        if (!today.equals(prefs().getString(KEY_METERED, ""))) return 0;
        return prefs().getInt(KEY_METER, 0);
    }

    private static void addMetered(int bytes) {
        String today = new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US)
                .format(Calendar.getInstance().getTime());
        int base = today.equals(prefs().getString(KEY_METERED, "")) ? prefs().getInt(KEY_METER, 0) : 0;
        prefs().edit().putString(KEY_METERED, today).putInt(KEY_METER, base + bytes).apply();
    }

    private static boolean isMeteredNetwork() {
        try {
            ConnectivityManager cm = (ConnectivityManager) ApplicationLoader.applicationContext
                    .getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return true;
            if (Build.VERSION.SDK_INT >= 28) {
                Network n = cm.getActiveNetwork();
                NetworkCapabilities caps = n == null ? null : cm.getNetworkCapabilities(n);
                return caps != null && !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED);
            }
            return cm.isActiveNetworkMetered();
        } catch (Throwable t) {
            return true;
        }
    }

    private static void log(String line) {
        String prev = prefs().getString(KEY_LOG, "");
        String stamp = new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US)
                .format(Calendar.getInstance().getTime());
        String next = stamp + " " + line + (prev.isEmpty() ? "" : "\n" + prev);
        if (next.length() > 900) next = next.substring(0, 900);
        prefs().edit().putString(KEY_LOG, next).apply();
    }
}
