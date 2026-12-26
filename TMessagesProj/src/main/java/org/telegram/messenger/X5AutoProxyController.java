/*
 * Transplanted VERBATIM from the Aura APK the user asked to be matched
 * (/home/user/inspect/aura), decompiled with jadx; class names carry an X5 prefix and nothing else
 * is rewritten but the four lines marked below. Package stays org.telegram.messenger — the class
 * has always lived there in Aura, and every unqualified reference in it (AndroidUtilities,
 * SharedConfig, Utilities, NotificationCenter, VoIPService, StarsController) resolves here too.
 *
 * Source classes: org.telegram.messenger.AutoProxyController (aura d10/AutoProxyController.java, 2,423 lines)
 * Adaptations, each with its proof:
 *   AyuMessagesController$.ExternalSyntheticLambda3 -> (a,b)->a+b (it is only Integer::sum in map.merge); j$.io.DesugarInputStream/InputStreamRetargetInterface -> plain FilterInputStream + transferToImpl; AuraVpn.owns/AuraVpn.underlying -> X5VpnNet, ported from sel/sources/com/tele/auravpn/AuraVpn.java; StarsController.PAID_MESSAGES_TIMEOUT/REACTIONS_TIMEOUT kept: this fork has them (StarsController.java:4237, 1802)
 * Behaviour changed on purpose, because the user asked for it switched off by default:
 *   isEnabled() reads its preference with a default of FALSE (Aura ships it TRUE).
 *   The preference files are "x5_auto_proxy" / "x5_auto_proxy_lists", so no state of any other app
 *   can be picked up, and a manual proxy is still never touched: updateRouteFlag() clears the
 *   route as soon as SharedConfig.isProxyEnabled() (line 373 in Aura's controller).
 *
 * License: Aura's AutoProxy descends from Telegram (GPL-2.0) and the MTProto proxy code it calls;
 * recorded in THIRD_PARTY_LICENSES.md along with hiddify-core (GPL-3.0) and sing-box.
 */
package org.telegram.messenger;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.RouteInfo;
import android.net.TrafficStats;
import android.net.Uri;
import android.os.PowerManager;
import android.os.Process;
import android.os.SystemClock;
import android.telephony.TelephonyManager;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TimeZone;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.zip.GZIPInputStream;
import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.voip.VoIPService;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.RequestTimeDelegate;
import org.telegram.ui.Stars.StarsController;
import org.telegram.utils.proxy.ProxySettings;

/* loaded from: /home/user/inspect/aura/seldex/classes10.dex */
public class X5AutoProxyController implements NotificationCenter.NotificationCenterDelegate {
    private static final long ASLEEP_CHECK_MS = 600000;
    private static final long BACKUP_MS = 2700000;
    private static final int BATTERY_FLOOR = 20;
    private static final double CRAWL_KBPS = 60.0d;
    private static final int CRAWL_SAMPLES = 4;
    private static final int EVENTS_MAX = 20;
    private static final int FETCH_TIMEOUT_MS = 12000;
    private static final long GIVE_UP_BACKOFF_MS = 20000;
    private static final long HOUR = 3600000;
    private static final String KEY_ACTIVE = "active";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_EVENTS = "events";
    private static final String KEY_FAILURE = "last_failure";
    private static final String KEY_FETCHED_AT = "fetched_at";
    private static final String KEY_HANDED = "handed";
    private static final String KEY_LEGACY_OWNED = "owned_keys";
    private static final String KEY_POOL = "pool";
    private static final String KEY_REJECTED = "rejected";
    private static final String KEY_RESUME_OWN = "resume_own";
    private static final String KEY_SOURCES = "source_stats";
    private static final long LIMIT_MOBILE = 512000;
    private static final long LIMIT_WIFI = 3072000;
    private static final long LOGIN_STALL_MS = 1500;
    private static final long LOGIN_TRY_TIMEOUT_MS = 4000;
    private static final int MAX_LIST_BYTES = 2097152;
    private static final String METER_CHECKS = "meter_checks";
    private static final String METER_DAY = "meter_day";
    private static final String METER_LISTS = "meter_lists";
    private static final String METER_TODAY_MOBILE = "meter_today_mobile";
    private static final String METER_TODAY_WIFI = "meter_today_wifi";
    private static final long MINUTE = 60000;
    private static final long MONITOR_INTERVAL_MS = 180000;
    private static final int NETWORKS_KEPT = 5;
    private static final int PER_HOST = 2;
    private static final int POOL_HEALTHY = 5;
    private static final int POOL_MAX = 30;
    private static final String PREFS = "x5_auto_proxy";
    private static final String PREFS_CACHE = "x5_auto_proxy_lists";
    private static final long RECHECK_MS = 25000;
    private static final int REJECTED_MAX = 400;
    private static final long SAMPLE_MS = 10000;
    private static final long STALL_AFTER_PAUSE_MS = 9000;
    private static final long STALL_BEFORE_START_MS = 4000;
    private static final long STATE_SETTLE_MS = 500;
    private static final String TAG = "AutoProxy";
    private static final long TRY_TIMEOUT_MS = 6000;
    private static final long VERIFY_TIMEOUT_MS = 8000;
    private static final long WARM_MS = 900000;
    private static final ThreadPoolExecutor WORKERS;
    private static volatile boolean routeActive;
    private Candidate active;
    private boolean asked;
    private long asleepUntil;
    private long backoffUntil;
    private String betterKey;
    private int betterRow;
    private int calmChecks;
    private boolean contender;
    private int crawlSamples;
    private int degradedRow;
    private boolean discoveredThisSearch;
    private Discovery discovery;
    private int generation;
    private boolean initialized;
    private long lastPausedAt;
    private long lastSampleAt;
    private long lastSwitchAt;
    private int loadsBefore;
    private long lostAt;
    private Candidate movedFrom;
    private boolean poolLoaded;
    private double recentKbps;
    private int searchFails;
    private int seekFails;
    private boolean stallScheduled;
    private Candidate trial;
    private int uploadsBefore;
    private boolean wasConnected;
    private boolean wasPaused;
    private Why why;
    private static final X5AutoProxyController INSTANCE = new X5AutoProxyController();
    private static final String[] KEYS_GONE = {"auto_select", "saver", "priority", "limit_wifi_kb", "limit_mobile_kb", "battery_floor"};
    private static final String[][] SOURCES = {new String[]{"SoliSpirit", "https://cdn.jsdelivr.net/gh/SoliSpirit/mtproto@master/all_proxies.txt", "https://raw.githubusercontent.com/SoliSpirit/mtproto/master/all_proxies.txt"}, new String[]{"kort0881", "https://raw.githubusercontent.com/kort0881/telegram-proxy-collector/main/proxy_all.txt"}, new String[]{"ALIILAPRO", "https://raw.githubusercontent.com/ALIILAPRO/MTProtoProxy/main/mtproto.txt"}};
    private static final X5ProxyQuality.Weights WEIGHTS = X5ProxyQuality.Weights.BALANCED;
    private static final X5ProxyQuality.Stats EMPTY = new X5ProxyQuality.Stats();
    private final List<Candidate> pool = new ArrayList();
    private final ArrayDeque<Candidate> queue = new ArrayDeque<>();
    private final Runnable stallCheck = new Runnable() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda7
        @Override // java.lang.Runnable
        public final void run() {
            X5AutoProxyController.this.onStallTimer();
        }
    };
    private final Runnable tryDeadline = new Runnable() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda8
        @Override // java.lang.Runnable
        public final void run() {
            X5AutoProxyController.this.onTryDeadline();
        }
    };
    private final Runnable monitorTick = new Runnable() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda9
        @Override // java.lang.Runnable
        public final void run() {
            X5AutoProxyController.this.onMonitorTimer();
        }
    };
    private final Runnable sampleTick = new Runnable() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda10
        @Override // java.lang.Runnable
        public final void run() {
            X5AutoProxyController.this.onSample();
        }
    };
    private final Runnable saveTask = new Runnable() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda12
        @Override // java.lang.Runnable
        public final void run() {
            X5AutoProxyController.this.saveNow();
        }
    };
    private final Runnable dropCheck = new Runnable() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda13
        @Override // java.lang.Runnable
        public final void run() {
            X5AutoProxyController.this.onDropCheck();
        }
    };
    private final Runnable networkRecheck = new Runnable() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda14
        @Override // java.lang.Runnable
        public final void run() {
            X5AutoProxyController.this.onNetworkSettled();
        }
    };
    private final Runnable retry = new Runnable() { @Override public void run() { X5AutoProxyController.this.evaluate(); } };
    private Phase phase = Phase.IDLE;
    private final ArrayDeque<Long> moves = new ArrayDeque<>();
    private long lastRx = -1;
    private long lastTx = -1;
    private String network = "";
    private final ArrayDeque<Candidate> choices = new ArrayDeque<>();
    private final Map<String, long[]> newlyRejected = new HashMap();
    private final Runnable saveRejected = new Runnable() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda16
        @Override // java.lang.Runnable
        public final void run() {
            X5AutoProxyController.this.lambda$new$20();
        }
    };

    private enum Phase {
        IDLE,
        SEARCHING,
        VERIFYING,
        TRYING
    }

    /* JADX INFO: Access modifiers changed from: private */
    enum Why {
        STARTED,
        STALLED,
        FAILING,
        DEGRADED,
        BETTER,
        SLOW,
        RETURNED,
        DIRECT
    }

    private static boolean isConnected(int state) {
        return state == 3 || state == 5;
    }

    private static boolean isStalled(int state) {
        return state == 1 || state == 4;
    }

    static {
        ThreadPoolExecutor threadPoolExecutor = new ThreadPoolExecutor(12, 12, 15L, TimeUnit.SECONDS, new LinkedBlockingQueue());
        WORKERS = threadPoolExecutor;
        threadPoolExecutor.allowCoreThreadTimeOut(true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void log(String message) {
        if (BuildVars.LOGS_ENABLED || Log.isLoggable(TAG, 3)) {
            Log.i(TAG, message);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class Candidate {
        final String address;
        final int kind;
        final int port;
        int proven;
        final String secret;
        long verifiedAt;
        int source = -1;
        final LinkedHashMap<String, X5ProxyQuality.Stats> networks = new LinkedHashMap<>();

        Candidate(String address, int port, String secret) {
            this.address = address;
            this.port = port;
            this.secret = secret;
            this.kind = X5MtProxyProbe.kind(X5MtProxyProbe.decodeSecret(secret));
        }

        String key() {
            return X5AutoProxyController.keyOf(this.address, this.port, this.secret);
        }

        String tag() {
            return X5AutoProxyController.hash(key());
        }

        X5ProxyQuality.Stats stats(String network) {
            X5ProxyQuality.Stats remove = this.networks.remove(network);
            if (remove == null) {
                remove = new X5ProxyQuality.Stats();
            }
            this.networks.put(network, remove);
            if (this.networks.size() > 5) {
                LinkedHashMap<String, X5ProxyQuality.Stats> linkedHashMap = this.networks;
                linkedHashMap.remove(linkedHashMap.keySet().iterator().next());
            }
            return remove;
        }

        X5ProxyQuality.Stats peek(String network) {
            X5ProxyQuality.Stats stats = this.networks.get(network);
            return stats == null ? X5AutoProxyController.EMPTY : stats;
        }

        double rank(String network) {
            double d;
            X5ProxyQuality.Stats peek = peek(network);
            if (peek.historySize > 0) {
                d = peek.score(X5AutoProxyController.WEIGHTS).rank() - (Math.min(peek.failRow, 4) * 15);
            } else {
                d = -60.0d;
                for (X5ProxyQuality.Stats stats : this.networks.values()) {
                    if (stats.historySize > 0) {
                        d = Math.max(d, stats.score(X5AutoProxyController.WEIGHTS).rank() - 25.0d);
                    }
                }
            }
            int i = this.kind;
            int i2 = 2;
            if (i == 2) {
                i2 = 0;
            } else if (i != 1) {
                i2 = 5;
            }
            return (d - i2) + Math.min(this.proven, 5);
        }

        JSONObject toJson() throws Exception {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("a", this.address);
            jSONObject.put("p", this.port);
            jSONObject.put("s", this.secret);
            jSONObject.put("v", this.proven);
            jSONObject.put("c", this.source);
            jSONObject.put("e", this.verifiedAt);
            JSONObject jSONObject2 = new JSONObject();
            for (Map.Entry<String, X5ProxyQuality.Stats> entry : this.networks.entrySet()) {
                jSONObject2.put(entry.getKey(), entry.getValue().pack());
            }
            jSONObject.put("n", jSONObject2);
            return jSONObject;
        }

        static Candidate fromJson(JSONObject o) throws Exception {
            Candidate candidate = new Candidate(o.getString("a"), o.getInt("p"), o.getString("s"));
            candidate.proven = o.optInt("v", 0);
            candidate.source = o.optInt("c", -1);
            candidate.verifiedAt = o.optLong("e", 0L);
            JSONObject optJSONObject = o.optJSONObject("n");
            if (optJSONObject != null) {
                Iterator<String> keys = optJSONObject.keys();
                while (keys.hasNext()) {
                    String next = keys.next();
                    candidate.networks.put(next, X5ProxyQuality.Stats.unpack(optJSONObject.getString(next)));
                }
            }
            return candidate;
        }
    }

    public static void init() {
        final X5AutoProxyController autoProxyController = INSTANCE;
        Objects.requireNonNull(autoProxyController);
        AndroidUtilities.runOnUIThread(new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                autoProxyController.initInternal();
            }
        });
    }

    public static boolean isEnabled() {
        return prefs().getBoolean(KEY_ENABLED, false);
    }

    public static boolean isRouteActive() {
        return routeActive;
    }

    private void updateRouteFlag() {
        routeActive = (this.active == null || !isEnabled() || SharedConfig.isProxyEnabled()) ? false : true;
    }

    public static void setEnabled(boolean enabled) {
        if (enabled) {
            INSTANCE.turnOn();
        } else {
            INSTANCE.turnOff();
        }
    }

    private void turnOn() {
        Candidate candidate;
        log("switched on");
        stopWork();
        SharedConfig.loadProxyList();
        SharedPreferences globalMainSettings = MessagesController.getGlobalMainSettings();
        SharedConfig.ProxyInfo proxyInfo = SharedConfig.currentProxy;
        boolean isProxyEnabled = SharedConfig.isProxyEnabled();
        boolean z = isProxyEnabled && isConnected(state());
        if (isProxyEnabled) {
            globalMainSettings.edit().putBoolean("proxy_enabled", false).commit();
        }
        String string = prefs().getString(KEY_HANDED, null);
        if (string != null) {
            Iterator it = new ArrayList(SharedConfig.proxyList).iterator();
            candidate = null;
            while (it.hasNext()) {
                SharedConfig.ProxyInfo proxyInfo2 = (SharedConfig.ProxyInfo) it.next();
                ProxySettings proxySettings = proxyInfo2.settings;
                if (proxySettings.getType() == ProxySettings.Type.MTPROTO && string.equals(keyOf(proxySettings.getAddress(), proxySettings.getPort(), proxySettings.getSecret()))) {
                    if (isProxyEnabled && proxyInfo2 == proxyInfo) {
                        candidate = adopt(new Candidate(proxySettings.getAddress(), proxySettings.getPort(), proxySettings.getSecret()));
                    }
                    SharedConfig.deleteProxy(proxyInfo2);
                }
            }
        } else {
            candidate = null;
        }
        boolean z2 = z && candidate == null;
        if (z2 && proxyInfo.settings.getType() == ProxySettings.Type.MTPROTO && X5MtProxyProbe.decodeSecret(proxyInfo.settings.getSecret()) != null) {
            candidate = adopt(new Candidate(proxyInfo.settings.getAddress(), proxyInfo.settings.getPort(), proxyInfo.settings.getSecret()));
        }
        prefs().edit().putBoolean(KEY_ENABLED, true).remove(KEY_HANDED).putBoolean(KEY_RESUME_OWN, z2).commit();
        this.network = currentNetwork();
        this.backoffUntil = 0L;
        this.searchFails = 0;
        this.seekFails = 0;
        this.asked = true;
        this.wasConnected = false;
        this.active = null;
        startTicks();
        if (candidate != null) {
            this.asked = false;
            applyNative(candidate);
        } else if (isProxyEnabled) {
            ConnectionsManager.setProxySettings(false, null);
        }
        updateRouteFlag();
        if (isProxyEnabled) {
            NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.proxySettingsChanged);
        }
        evaluate();
    }

    private void turnOff() {
        String str;
        SharedConfig.ProxyInfo proxyInfo;
        Candidate candidate = this.phase == Phase.TRYING ? this.why == Why.STALLED ? null : this.movedFrom : this.active;
        if (candidate != null && candidate.proven == 0 && candidate.peek(this.network).lastOk == 0) {
            candidate = null;
        }
        boolean z = prefs().getBoolean(KEY_RESUME_OWN, false);
        shutDown();
        if (SharedConfig.isProxyEnabled()) {
            return;
        }
        SharedConfig.loadProxyList();
        SharedConfig.ProxyInfo proxyInfo2 = z ? SharedConfig.currentProxy : null;
        if (proxyInfo2 != null && candidate != null) {
            String keyOf = keyOf(proxyInfo2.settings.getAddress(), proxyInfo2.settings.getPort(), proxyInfo2.settings.getSecret());
            Iterator<Candidate> it = this.pool.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                Candidate next = it.next();
                if (next.key().equals(keyOf) && next.peek(this.network).failRow > 0) {
                    proxyInfo2 = null;
                    break;
                }
            }
        }
        StringBuilder sb = new StringBuilder("switched off, ");
        if (proxyInfo2 != null) {
            str = "back to the user's own proxy";
        } else if (candidate != null) {
            str = "handing over " + candidate.tag();
        } else {
            str = "direct";
        }
        sb.append(str);
        log(sb.toString());
        if (proxyInfo2 == null && candidate != null && (proxyInfo2 = SharedConfig.addProxy((proxyInfo = new SharedConfig.ProxyInfo(settingsOf(candidate))))) == proxyInfo) {
            prefs().edit().putString(KEY_HANDED, candidate.key()).commit();
        }
        if (proxyInfo2 == null) {
            ConnectionsManager.setProxySettings(false, null);
            return;
        }
        SharedPreferences.Editor edit = MessagesController.getGlobalMainSettings().edit();
        proxyInfo2.settings.toSharedPreferences(edit);
        edit.putBoolean("proxy_enabled", true).commit();
        SharedConfig.currentProxy = proxyInfo2;
        ConnectionsManager.setProxySettings(true, proxyInfo2.settings);
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.proxySettingsChanged);
    }

    private void shutDown() {
        prefs().edit().putBoolean(KEY_ENABLED, false).remove(KEY_RESUME_OWN).remove(KEY_ACTIVE).commit();
        stopWork();
        Runnable[] runnableArr = {this.sampleTick, this.monitorTick, this.dropCheck, this.networkRecheck, this.retry};
        for (int i = 0; i < 5; i++) {
            AndroidUtilities.cancelRunOnUIThread(runnableArr[i]);
        }
        this.asked = false;
        this.active = null;
        this.wasConnected = false;
        this.lostAt = 0L;
        updateRouteFlag();
    }

    private void startTicks() {
        long elapsedRealtime = SystemClock.elapsedRealtime();
        this.lastSwitchAt = elapsedRealtime;
        this.lastSampleAt = elapsedRealtime;
        this.lastRx = -1L;
        AndroidUtilities.cancelRunOnUIThread(this.sampleTick);
        AndroidUtilities.runOnUIThread(this.sampleTick, SAMPLE_MS);
        scheduleMonitor(120000L);
    }

    public static void onProxyApplied(final boolean on) {
        AndroidUtilities.runOnUIThread(new Runnable() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda21
            @Override // java.lang.Runnable
            public final void run() {
                X5AutoProxyController.INSTANCE.reconcile(!on);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reconcile(boolean cleared) {
        Candidate candidate;
        if (this.initialized && isEnabled()) {
            if (SharedConfig.isProxyEnabled()) {
                log("the user turned on a proxy by hand: switching off");
                shutDown();
            } else {
                if (!cleared || (candidate = this.active) == null) {
                    return;
                }
                ConnectionsManager.setProxySettings(true, settingsOf(candidate));
            }
        }
    }

    private static boolean wanted() {
        return isEnabled() && prefs().contains(KEY_ENABLED);
    }

    private static boolean isDataSaving() {
        try {
            Context context = ApplicationLoader.applicationContext;
            PowerManager powerManager = (PowerManager) context.getSystemService("power");
            ConnectivityManager connectivityManager = (ConnectivityManager) context.getSystemService("connectivity");
            if (powerManager == null || !powerManager.isPowerSaveMode()) {
                if (connectivityManager == null) {
                    return false;
                }
                if (connectivityManager.getRestrictBackgroundStatus() != 3) {
                    return false;
                }
            }
            return true;
        } catch (Throwable unused) {
            return false;
        }
    }

    public static String[] startupProxy() {
        String string;
        try {
            if (!isEnabled() || (string = prefs().getString(KEY_ACTIVE, null)) == null) {
                return null;
            }
            JSONObject jSONObject = new JSONObject(string);
            return new String[]{jSONObject.getString("a"), String.valueOf(jSONObject.getInt("p")), jSONObject.getString("s")};
        } catch (Throwable unused) {
            return null;
        }
    }

    // ------------------------------------------------------------------ read-only UI surface
    //
    // Not part of Aura's controller: its status lives in Logcat, which nobody can open on a phone
    // without root, while this feature's Arabic preference row has to show the same information.
    // These four methods only read the SharedPreferences the controller itself writes - no new
    // state, no locks, safe from the UI thread.

    /** The proxy the controller is standing on right now, or null. */
    public static String activeHost() {
        try {
            JSONObject o = new JSONObject(prefs().getString(KEY_ACTIVE, ""));
            return o.optString("a", "");
        } catch (Exception e) {
            return "";
        }
    }

    /** How many candidates are currently in the pool. */
    public static int poolSize() {
        try {
            return new JSONArray(prefs().getString(KEY_POOL, "[]")).length();
        } catch (Exception e) {
            return 0;
        }
    }

    /** The last thing the controller decided, newest first: route moves and the last failure. */
    public static String logText() {
        StringBuilder sb = new StringBuilder();
        try {
            String failure = prefs().getString(KEY_FAILURE, "");
            if (failure != null && failure.length() > 0) {
                sb.append("failure ").append(failure).append('\n');
            }
            JSONArray events = new JSONArray(prefs().getString(KEY_EVENTS, "[]"));
            for (int i = events.length() - 1; i >= 0 && i >= events.length() - 4; i--) {
                JSONObject e = events.optJSONObject(i);
                if (e == null) continue;
                sb.append(e.optString("w")).append(" ").append(e.optString("f")).append(" -> ")
                        .append(e.optString("t")).append('\n');
            }
        } catch (Exception ignored) {
        }
        return sb.toString();
    }

    /** Whether the controller currently owns the app's route. */
    public static boolean routeActive() {
        try {
            return isRouteActive();
        } catch (Exception e) {
            return false;
        }
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, 0);
    }

    private static ProxySettings settingsOf(Candidate c) {
        return ProxySettings.builder().setType(ProxySettings.Type.MTPROTO).setAddress(c.address).setPort(c.port).setSecret(c.secret).build();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String keyOf(String address, int port, String secret) {
        return address.toLowerCase(Locale.ROOT) + ":" + port + ":" + secret;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String hash(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 6; i++) {
                sb.append(String.format(Locale.US, "%02x", Byte.valueOf(digest[i])));
            }
            return sb.toString();
        } catch (Exception unused) {
            return Integer.toHexString(text.hashCode());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initInternal() {
        // Deviation from Aura, deliberate and declared. Aura posts initInternal() straight onto the
        // UI thread with no guard (its init(), AutoProxyController.java:365-373); a throw inside it
        // would crash Telegram at startup over an optional network helper. Here the whole body runs
        // under one catch, so a failure leaves AutoProxy off instead of taking the app with it.
        try {
        // Must run before anything reads this preference file. See retireLegacyShapes().
        retireLegacyShapes();
        if (this.initialized) {
            return;
        }
        this.initialized = true;
        this.network = currentNetwork();
        loadPool();
        migrateVisibleProxy();
        SharedPreferences.Editor edit = prefs().edit();
        for (String str : KEYS_GONE) {
            edit.remove(str);
        }
        edit.apply();
        for (int i = 0; i < 10; i++) {
            NotificationCenter.getInstance(i).addObserver(this, NotificationCenter.didUpdateConnectionState);
        }
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.proxySettingsChanged);
        StringBuilder sb = new StringBuilder("start: ");
        sb.append(isEnabled() ? "on" : "off");
        sb.append(", ");
        sb.append(this.pool.size());
        sb.append(" saved, network ");
        sb.append(this.network);
        log(sb.toString());
        if (isEnabled()) {
            if (SharedConfig.isProxyEnabled()) {
                reconcile(false);
                return;
            }
            Candidate loadActive = loadActive();
            if (loadActive != null) {
                this.active = adopt(loadActive);
            }
            updateRouteFlag();
            startTicks();
            evaluate();
        }
    
        } catch (Throwable t) {
            log("init failed: " + t.getClass().getName() + ": " + t.getMessage());
        }}

    /** The legacy `owned_keys` written as a JSON array by x5proxy/X5AutoProxy. */
    /**
     * Drop the keys the superseded implementation (x5proxy/X5AutoProxy, up to 71656dd) wrote under
     * the same names but in different shapes, so this controller never has to guess which writer a
     * value came from.
     *
     * <p>Both builds share the preference file "x5_auto_proxy" and the key names "pool" and
     * "rejected". Old pool entries are <code>{h,p,s,r}</code> where Aura's are
     * <code>{a,p,s,v,c,e,networks}</code>: read by Aura's loader an old entry becomes a candidate
     * with an empty address, which is then probed and ranked as if it were real. The old "rejected"
     * is a JSON array of keys, Aura's is an object of tag to [wake-up, strikes], so its JSONObject
     * loader throws and the catch hands back an empty map.
     *
     * <p>Deleting them is the cheap correct answer: the pool refills from the list sources on the
     * first pass, which is seconds. The user's own switch ("enabled") is left alone, so an
     * update-install does not turn the feature off underneath her.
     */
    private static void retireLegacyShapes() {
        try {
            SharedPreferences p = prefs();
            // The same collision exists for any key the superseded build wrote with a different
            // boxed type, and getLong/getStringSet throw instead of returning the default. Both
            // known cases are handled here once, at init, so no later code path can crash on them:
            // "meter_day" (int, see longPref) and "owned_keys" (String vs StringSet, see
            // migrateVisibleProxy).
            Object meter = p.getAll().get(METER_DAY);
            if (meter != null && !(meter instanceof Long)) {
                p.edit().remove(METER_DAY).apply();
            }
            String pool = p.getString(KEY_POOL, "");
            String rejected = p.getString(KEY_REJECTED, "");
            boolean legacyPool = pool.startsWith("[") && pool.contains("\"h\"") && !pool.contains("\"a\"");
            boolean legacyRejected = rejected.startsWith("[");
            if (!legacyPool && !legacyRejected) {
                return;
            }
            SharedPreferences.Editor e = p.edit();
            if (legacyPool) {
                e.remove(KEY_POOL);
            }
            if (legacyRejected) {
                e.remove(KEY_REJECTED);
            }
            // Without a fresh stamp the first pass goes straight back to the list sources.
            e.remove(KEY_FETCHED_AT);
            e.apply();
            log("cleared legacy pool/rejected written by the previous implementation");
        } catch (Exception ignored) {
        }
    }

    private static Set<String> readLegacyOwned(String json) {
        Set<String> out = new HashSet<>();
        try {
            JSONArray a = new JSONArray(json);
            for (int i = 0; i < a.length(); i++) {
                String v = a.optString(i);
                if (v != null && v.length() > 0) out.add(v);
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private void migrateVisibleProxy() {
        // Reads the legacy key both ways on purpose. Aura wrote it as a StringSet, and the build this
        // update replaces (x5proxy/X5AutoProxy, up to 71656dd) wrote the SAME key name as a JSON
        // array String. getStringSet() on a String value throws ClassCastException - uncaught here it
        // would take init() down on every device that has run the earlier build, i.e. on update.
        Set<String> stringSet;
        try {
            Object stored = prefs().getString(KEY_LEGACY_OWNED, null) == null
                    ? prefs().getStringSet(KEY_LEGACY_OWNED, Collections.<String>emptySet())
                    : readLegacyOwned(prefs().getString(KEY_LEGACY_OWNED, "[]"));
            stringSet = (Set<String>) stored;
        } catch (ClassCastException cce) {
            try {
                stringSet = prefs().getStringSet(KEY_LEGACY_OWNED, Collections.<String>emptySet());
            } catch (ClassCastException again) {
                prefs().edit().remove(KEY_LEGACY_OWNED).apply();
                return;
            }
        }
        if (stringSet == null || stringSet.isEmpty()) {
            return;
        }
        SharedConfig.loadProxyList();
        boolean isProxyEnabled = SharedConfig.isProxyEnabled();
        SharedConfig.ProxyInfo proxyInfo = SharedConfig.currentProxy;
        Iterator it = new ArrayList(SharedConfig.proxyList).iterator();
        Candidate candidate = null;
        while (it.hasNext()) {
            SharedConfig.ProxyInfo proxyInfo2 = (SharedConfig.ProxyInfo) it.next();
            if (stringSet.contains(keyOf(proxyInfo2.settings.getAddress(), proxyInfo2.settings.getPort(), proxyInfo2.settings.getSecret()))) {
                if (isProxyEnabled && proxyInfo2 == proxyInfo) {
                    candidate = new Candidate(proxyInfo2.settings.getAddress(), proxyInfo2.settings.getPort(), proxyInfo2.settings.getSecret());
                }
                SharedConfig.deleteProxy(proxyInfo2);
            }
        }
        prefs().edit().remove(KEY_LEGACY_OWNED).apply();
        if (candidate != null) {
            saveActive(adopt(candidate));
            ConnectionsManager.setProxySettings(true, settingsOf(candidate));
        }
    }

    private static boolean mayAct() {
        return isEnabled() && !SharedConfig.isProxyEnabled();
    }

    private static int state() {
        return ConnectionsManager.getInstance(UserConfig.selectedAccount).getConnectionState();
    }

    private static boolean noSession() {
        return !UserConfig.getInstance(UserConfig.selectedAccount).isClientActivated();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void evaluate() {
        if (this.initialized) {
            if (!mayAct() || !ApplicationLoader.isNetworkOnline()) {
                cancelStall();
                this.wasConnected = false;
                return;
            }
            int state = state();
            if (isConnected(state)) {
                cancelStall();
                if (this.phase == Phase.TRYING) {
                    long elapsedRealtime = SystemClock.elapsedRealtime() - this.lastSwitchAt;
                    if (STATE_SETTLE_MS - elapsedRealtime > 0) {
                        AndroidUtilities.runOnUIThread(new Runnable() { @Override public void run() { X5AutoProxyController.this.evaluate(); } }, 520 - elapsedRealtime);
                        return;
                    } else {
                        onTrialConnected();
                        return;
                    }
                }
                onConnected();
                return;
            }
            if (!isStalled(state)) {
                cancelStall();
                return;
            }
            if (this.wasConnected) {
                this.wasConnected = false;
                AndroidUtilities.cancelRunOnUIThread(this.dropCheck);
                AndroidUtilities.runOnUIThread(this.dropCheck, StarsController.PAID_MESSAGES_TIMEOUT);
            }
            if (this.phase != Phase.IDLE || this.stallScheduled) {
                return;
            }
            long max = Math.max((this.asked || noSession()) ? LOGIN_STALL_MS : (this.active == null || !recentlyPaused()) ? 4000L : STALL_AFTER_PAUSE_MS, this.backoffUntil - SystemClock.elapsedRealtime());
            this.stallScheduled = true;
            AndroidUtilities.runOnUIThread(this.stallCheck, max);
        }
    }

    private void onConnected() {
        Candidate candidate;
        if (this.wasConnected) {
            return;
        }
        this.wasConnected = true;
        this.searchFails = 0;
        AndroidUtilities.cancelRunOnUIThread(this.dropCheck);
        long j = 0;
        if (this.lostAt > 0 && (candidate = this.active) != null) {
            candidate.stats(this.network).onReconnect(true);
            save();
        }
        this.lostAt = 0L;
        if (this.active == null && wanted()) {
            if (this.asked) {
                j = 300;
            } else if (this.seekFails == 0) {
                j = StarsController.REACTIONS_TIMEOUT;
            }
            scheduleMonitor(j);
            return;
        }
        this.asked = false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onDropCheck() {
        if (!this.wasConnected && this.active != null && this.phase == Phase.IDLE && mayAct() && !recentlyPaused() && ApplicationLoader.isNetworkOnline() && this.network.equals(currentNetwork()) && isStalled(state())) {
            this.lostAt = SystemClock.elapsedRealtime();
            this.active.stats(this.network).onDrop();
            save();
        }
    }

    private boolean recentlyPaused() {
        return ApplicationLoader.mainInterfacePaused || SystemClock.elapsedRealtime() - this.lastPausedAt < GIVE_UP_BACKOFF_MS;
    }

    private void cancelStall() {
        AndroidUtilities.cancelRunOnUIThread(this.stallCheck);
        this.stallScheduled = false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onStallTimer() {
        this.stallScheduled = false;
        if (mayAct() && ApplicationLoader.isNetworkOnline()) {
            if (!isStalled(state())) {
                evaluate();
            } else if (ApplicationLoader.mainInterfacePaused && this.active != null) {
                checkAsleep();
            } else {
                log("connection is stuck, looking for a route");
                startSearch();
            }
        }
    }

    private void checkAsleep() {
        long elapsedRealtime = SystemClock.elapsedRealtime();
        if (this.phase != Phase.IDLE || elapsedRealtime < this.asleepUntil) {
            return;
        }
        this.asleepUntil = elapsedRealtime + 600000;
        final Candidate candidate = this.active;
        this.phase = Phase.VERIFYING;
        new Job(Collections.singletonList(candidate), 1, 1, 1, true, new Utilities.Callback() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda17
            @Override // org.telegram.messenger.Utilities.Callback
            public final void run(Object obj) {
                X5AutoProxyController.this.lambda$checkAsleep$1(candidate, (X5AutoProxyController.Job) obj);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$checkAsleep$1(Candidate candidate, Job job) {
        if (this.phase != Phase.VERIFYING) {
            return;
        }
        this.phase = Phase.IDLE;
        if (job.ok.isEmpty() && mayAct() && this.active == candidate && isStalled(state())) {
            job.commitFailures();
            log("no answer in the background, looking for a route");
            startSearch();
        }
    }

    @Override // org.telegram.messenger.NotificationCenter.NotificationCenterDelegate
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.proxySettingsChanged) {
            reconcile(false);
        } else if (id == NotificationCenter.didUpdateConnectionState && account == UserConfig.selectedAccount) {
            checkNetworkChange();
            evaluate();
        }
    }

    private void checkNetworkChange() {
        if (isEnabled()) {
            String currentNetwork = currentNetwork();
            if (currentNetwork.isEmpty() || currentNetwork.equals(this.network)) {
                return;
            }
            log("network changed: " + currentNetwork);
            this.network = currentNetwork;
            this.generation = this.generation + 1;
            this.discovery = null;
            this.choices.clear();
            this.searchFails = 0;
            this.seekFails = 0;
            this.backoffUntil = 0L;
            cancelStall();
            if (this.phase != Phase.TRYING) {
                this.phase = Phase.IDLE;
            }
            this.lastRx = -1L;
            this.calmChecks = 0;
            this.betterRow = 0;
            this.degradedRow = 0;
            this.lostAt = 0L;
            AndroidUtilities.cancelRunOnUIThread(this.networkRecheck);
            AndroidUtilities.runOnUIThread(this.networkRecheck, 4000L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onNetworkSettled() {
        if (isConnected(state())) {
            if (this.active == null || System.currentTimeMillis() - this.active.peek(this.network).lastOk > 21600000) {
                runMonitor();
            }
        }
    }

    private void stopWork() {
        this.generation++;
        this.phase = Phase.IDLE;
        this.trial = null;
        this.movedFrom = null;
        this.discovery = null;
        this.choices.clear();
        this.queue.clear();
        AndroidUtilities.cancelRunOnUIThread(this.tryDeadline);
        cancelStall();
    }

    private static String currentNetwork() {
        try {
            Context context = ApplicationLoader.applicationContext;
            ConnectivityManager connectivityManager = (ConnectivityManager) context.getSystemService("connectivity");
            String str = null;
            Network activeNetwork = connectivityManager == null ? null : connectivityManager.getActiveNetwork();
            NetworkCapabilities networkCapabilities = activeNetwork == null ? null : connectivityManager.getNetworkCapabilities(activeNetwork);
            if (networkCapabilities != null && networkCapabilities.hasTransport(4) && X5VpnNet.owns(context, networkCapabilities)) {
                activeNetwork = X5VpnNet.underlying(connectivityManager);
                networkCapabilities = activeNetwork == null ? null : connectivityManager.getNetworkCapabilities(activeNetwork);
            }
            String str2 = "";
            if (networkCapabilities == null) {
                return "";
            }
            if (networkCapabilities.hasTransport(4)) {
                return "vpn";
            }
            if (networkCapabilities.hasTransport(0)) {
                TelephonyManager telephonyManager = (TelephonyManager) context.getSystemService("phone");
                if (telephonyManager != null) {
                    str = telephonyManager.getNetworkOperator();
                }
                StringBuilder sb = new StringBuilder("mobile");
                if (str != null) {
                    str2 = str;
                }
                sb.append(str2);
                return sb.toString();
            }
            StringBuilder sb2 = new StringBuilder();
            LinkProperties linkProperties = connectivityManager.getLinkProperties(activeNetwork);
            if (linkProperties != null) {
                for (RouteInfo routeInfo : linkProperties.getRoutes()) {
                    if (routeInfo.isDefaultRoute() && (routeInfo.getGateway() instanceof Inet4Address)) {
                        sb2.append(routeInfo.getGateway().getHostAddress());
                    }
                }
                ArrayList arrayList = new ArrayList();
                for (InetAddress inetAddress : linkProperties.getDnsServers()) {
                    if (inetAddress instanceof Inet4Address) {
                        arrayList.add(inetAddress.getHostAddress());
                    }
                }
                Collections.sort(arrayList);
                sb2.append(arrayList);
                sb2.append(linkProperties.getDomains());
            }
            return "wifi" + hash(sb2.toString());
        } catch (Throwable unused) {
            return "other";
        }
    }

    private static boolean isMetered() {
        try {
            ConnectivityManager connectivityManager = (ConnectivityManager) ApplicationLoader.applicationContext.getSystemService("connectivity");
            if (connectivityManager != null) {
                return connectivityManager.isActiveNetworkMetered();
            }
            return false;
        } catch (Throwable unused) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    final class Job {
        final int born;
        final Utilities.Callback<Job> done;
        final int exchanges;
        boolean finished;
        final String on;
        int running;
        final int target;
        final boolean urgent;
        final ArrayDeque<Candidate> waiting;
        final int width;
        final List<Candidate> ok = new ArrayList();
        private final LinkedHashMap<Candidate, X5MtProxyProbe.Result> failed = new LinkedHashMap<>();
        final Runnable grace = new Runnable() { @Override public void run() { X5AutoProxyController.Job.this.finish(); } };

        Job(List<Candidate> list, int exchanges, int width, int target, boolean urgent, Utilities.Callback<Job> done) {
            this.born = X5AutoProxyController.this.generation;
            this.on = X5AutoProxyController.this.network;
            this.waiting = new ArrayDeque<>(list);
            this.exchanges = exchanges;
            this.width = width;
            this.target = target;
            this.urgent = urgent;
            this.done = done;
        }

        void start() {
            if (this.waiting.isEmpty()) {
                AndroidUtilities.runOnUIThread(new Runnable() { @Override public void run() { X5AutoProxyController.Job.this.finish(); } });
            } else {
                pump();
            }
        }

        private void pump() {
            while (!this.finished && this.running < this.width && !this.waiting.isEmpty()) {
                final Candidate poll = this.waiting.poll();
                this.running++;
                final ConnectionsManager connectionsManager = ConnectionsManager.getInstance(UserConfig.selectedAccount);
                final int currentDatacenterId = connectionsManager.getCurrentDatacenterId();
                X5AutoProxyController.WORKERS.execute(new Runnable() { // from class: org.telegram.messenger.X5AutoProxyController$Job$$ExternalSyntheticLambda3
                    @Override // java.lang.Runnable
                    public final void run() {
                        X5AutoProxyController.Job.this.lambda$pump$1(poll, currentDatacenterId, connectionsManager);
                    }
                });
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$pump$1(final Candidate candidate, int i, ConnectionsManager connectionsManager) {
            String str = candidate.address;
            int i2 = candidate.port;
            String str2 = candidate.secret;
            if (i < 1 || i > 5) {
                i = 2;
            }
            final X5MtProxyProbe.Result run = X5MtProxyProbe.run(str, i2, str2, i, this.exchanges, this.urgent ? 5000 : 7000, connectionsManager.getCurrentTime(), false, new X5MtProxyProbe.HelloBuilder() { // from class: org.telegram.messenger.X5AutoProxyController$Job$$ExternalSyntheticLambda0
                @Override // org.telegram.messenger.X5MtProxyProbe.HelloBuilder
                public final byte[] build(byte[] bArr) {
                    /* Aura's fork added TGLive's native_buildTlsHello; the tglive of THIS fork does
                       not export it (grep of tgnet/ConnectionsManager.java: no native_.*Tls at all).
                       The probe is written for a missing builder — X5MtProxyProbe.java:446 reads
                       "builder == null ? null : builder.build(domain)" and the write at :447 needs
                       "build != null && build.length >= 43" — so returning null here takes exactly
                       the branch the class already has for "no TLS emulation". Nothing is invented:
                       a candidate that needs a fake hello is not measured by this probe, and
                       ConnectionsManager.checkProxy (which the native does understand, secret and
                       all) stays the primitive that decides. */
                    return null;
                }
            });
            AndroidUtilities.runOnUIThread(new Runnable() { // from class: org.telegram.messenger.X5AutoProxyController$Job$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    X5AutoProxyController.Job.this.lambda$pump$0(candidate, run);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        /* renamed from: onResult, reason: merged with bridge method [inline-methods] */
        public void lambda$pump$0(Candidate c, X5MtProxyProbe.Result r) {
            this.running--;
            X5AutoProxyController.meter(false, r.bytes);
            if (this.born != X5AutoProxyController.this.generation || !this.on.equals(X5AutoProxyController.this.network)) {
                this.finished = true;
                return;
            }
            if (r.ok()) {
                c.stats(this.on).onCheck(r, System.currentTimeMillis());
                X5AutoProxyController.log("check " + c.tag() + " ok: connect " + r.connectMs + " tls " + r.handshakeMs + " first " + r.firstAnswerMs + " rtt " + r.rttMs + " jitter " + r.jitterMs + " answers " + r.answered + "/" + r.asked);
                if (!this.finished) {
                    this.ok.add(c);
                    if (this.urgent && this.ok.size() == 1) {
                        AndroidUtilities.runOnUIThread(this.grace, 700L);
                    }
                }
            } else if (!this.finished) {
                X5AutoProxyController.log("check " + c.tag() + " failed: " + r.reason);
                this.failed.put(c, r);
            }
            if (this.finished) {
                X5AutoProxyController.this.save();
            } else if (this.ok.size() >= this.target || (this.waiting.isEmpty() && this.running == 0)) {
                finish();
            } else {
                pump();
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void finish() {
            if (this.finished || this.born != X5AutoProxyController.this.generation) {
                return;
            }
            this.finished = true;
            this.waiting.clear();
            AndroidUtilities.cancelRunOnUIThread(this.grace);
            if (!this.ok.isEmpty()) {
                commitFailures();
            }
            X5AutoProxyController.this.save();
            this.done.run(this);
        }

        void commitFailures() {
            for (Map.Entry<Candidate, X5MtProxyProbe.Result> entry : this.failed.entrySet()) {
                Candidate key = entry.getKey();
                X5ProxyQuality.Stats stats = key.stats(this.on);
                stats.onCheck(entry.getValue(), System.currentTimeMillis());
                if (key == X5AutoProxyController.this.active) {
                    X5AutoProxyController.this.noteFailure(entry.getValue().reason.name());
                }
                int i = key.proven > 0 ? 8 : 4;
                if (!X5AutoProxyController.this.pool.contains(key) || (stats.failRow >= i && key != X5AutoProxyController.this.active)) {
                    X5AutoProxyController.this.pool.remove(key);
                    X5AutoProxyController.this.reject(key);
                }
            }
            this.failed.clear();
        }
    }

    private boolean resting(Candidate c) {
        X5ProxyQuality.Stats peek = c.peek(this.network);
        return peek.failRow > 0 && System.currentTimeMillis() - peek.lastCheck < Math.min(21600000L, 300000 << Math.min(6, peek.failRow));
    }

    private List<Candidate> ranked() {
        ArrayList<Candidate> arrayList = new ArrayList(this.pool);
        final HashMap<Candidate, Double> hashMap = new HashMap<>();
        for (Candidate candidate : arrayList) {
            hashMap.put(candidate, Double.valueOf(candidate.rank(this.network)));
        }
        arrayList.sort(new Comparator() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda24
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                int compare;
                compare = Double.compare(((Double) hashMap.get((X5AutoProxyController.Candidate) obj2)).doubleValue(), ((Double) hashMap.get((X5AutoProxyController.Candidate) obj)).doubleValue());
                return compare;
            }
        });
        return arrayList;
    }

    private Candidate backup(long within) {
        long currentTimeMillis = System.currentTimeMillis();
        for (Candidate candidate : ranked()) {
            X5ProxyQuality.Stats peek = candidate.peek(this.network);
            if (candidate != this.active && peek.failRow == 0 && peek.lastOk > 0 && currentTimeMillis - peek.lastOk < within) {
                return candidate;
            }
        }
        return null;
    }

    private void startSearch() {
        if (this.phase != Phase.IDLE || SystemClock.elapsedRealtime() < this.backoffUntil) {
            return;
        }
        this.discoveredThisSearch = false;
        this.why = Why.STALLED;
        Candidate candidate = this.active;
        this.movedFrom = candidate;
        if (candidate != null && !recentlyPaused()) {
            X5ProxyQuality.Stats stats = this.active.stats(this.network);
            stats.onRealFailure("STALLED", System.currentTimeMillis());
            if (this.lostAt > 0) {
                stats.onReconnect(false);
                this.lostAt = 0L;
            }
            noteFailure("STALLED");
        }
        long currentTimeMillis = System.currentTimeMillis();
        List<Candidate> ranked = ranked();
        this.queue.clear();
        for (Candidate candidate2 : ranked) {
            X5ProxyQuality.Stats peek = candidate2.peek(this.network);
            if (candidate2 != this.active && peek.failRow == 0 && peek.lastOk > 0 && currentTimeMillis - peek.lastOk < WARM_MS && this.queue.size() < 3) {
                this.queue.add(candidate2);
            }
        }
        if (!this.queue.isEmpty()) {
            this.phase = Phase.TRYING;
            tryNext();
        } else {
            checkPoolThenTry(ranked);
        }
    }

    private void checkPoolThenTry(List<Candidate> ranked) {
        this.phase = Phase.SEARCHING;
        ArrayList arrayList = new ArrayList();
        for (Candidate candidate : ranked) {
            if (arrayList.size() < 12 && (candidate == this.active || !resting(candidate))) {
                arrayList.add(candidate);
            }
        }
        new Job(arrayList, 2, 12, 4, true, new Utilities.Callback() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda29
            @Override // org.telegram.messenger.Utilities.Callback
            public final void run(Object obj) {
                X5AutoProxyController.this.lambda$checkPoolThenTry$4((X5AutoProxyController.Job) obj);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$checkPoolThenTry$4(final Job job) {
        if (!job.ok.isEmpty()) {
            tryAll(job.ok);
        } else {
            discover(true, true, new Utilities.Callback() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda28
                @Override // org.telegram.messenger.Utilities.Callback
                public final void run(Object obj) {
                    X5AutoProxyController.this.lambda$checkPoolThenTry$3(job, (List) obj);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$checkPoolThenTry$3(Job job, List list) {
        this.discoveredThisSearch = true;
        if (list == null) {
            giveUp(false);
            return;
        }
        job.commitFailures();
        if (list.isEmpty()) {
            giveUp(true);
        } else {
            tryAll(list);
        }
    }

    private void tryAll(List<Candidate> list) {
        ArrayList arrayList = new ArrayList(list);
        arrayList.sort(new Comparator() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda22
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                int lambda$tryAll$5;
                lambda$tryAll$5 = X5AutoProxyController.this.lambda$tryAll$5((X5AutoProxyController.Candidate) obj, (X5AutoProxyController.Candidate) obj2);
                return lambda$tryAll$5;
            }
        });
        this.queue.clear();
        this.queue.addAll(arrayList);
        this.phase = Phase.TRYING;
        tryNext();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ int lambda$tryAll$5(Candidate candidate, Candidate candidate2) {
        return Double.compare(candidate2.rank(this.network), candidate.rank(this.network));
    }

    private void tryNext() {
        AndroidUtilities.cancelRunOnUIThread(this.tryDeadline);
        if (this.phase != Phase.TRYING) {
            return;
        }
        Candidate poll = this.queue.poll();
        if (poll == null) {
            if (this.why == Why.STARTED) {
                goDirect();
                return;
            } else if (this.discoveredThisSearch) {
                giveUp(true);
                return;
            } else {
                this.why = Why.STALLED;
                checkPoolThenTry(ranked());
                return;
            }
        }
        this.trial = poll;
        log("switching to " + poll.tag());
        applyNative(poll);
        AndroidUtilities.runOnUIThread(this.tryDeadline, noSession() ? 4000L : TRY_TIMEOUT_MS);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onTryDeadline() {
        if (this.phase != Phase.TRYING) {
            return;
        }
        if (isConnected(state())) {
            onTrialConnected();
            return;
        }
        if (!ApplicationLoader.isNetworkOnline()) {
            this.phase = Phase.IDLE;
            this.trial = null;
            this.queue.clear();
            evaluate();
            return;
        }
        if (this.trial != null && !recentlyPaused()) {
            this.trial.stats(this.network).onRealFailure("NO_CONNECTION", System.currentTimeMillis());
            noteFailure("NO_CONNECTION");
            save();
        }
        tryNext();
    }

    private void onTrialConnected() {
        AndroidUtilities.cancelRunOnUIThread(this.tryDeadline);
        this.phase = Phase.IDLE;
        this.backoffUntil = 0L;
        this.wasConnected = true;
        this.lostAt = 0L;
        this.queue.clear();
        if (this.trial != null) {
            long currentTimeMillis = System.currentTimeMillis();
            log("connected through " + this.trial.tag() + " in " + (SystemClock.elapsedRealtime() - this.lastSwitchAt) + " ms");
            Candidate candidate = this.trial;
            candidate.proven = candidate.proven + 1;
            this.trial.verifiedAt = currentTimeMillis;
            this.trial.stats(this.network).onRealSuccess(currentTimeMillis);
            this.trial.stats(this.network).onReconnect(true);
            Candidate candidate2 = this.trial;
            Candidate candidate3 = this.movedFrom;
            Why why = this.why;
            if (candidate2 != candidate3) {
                addEvent(candidate3, candidate2, why);
            } else if (why != Why.STALLED) {
                addEvent(null, this.trial, Why.RETURNED);
            }
        }
        this.trial = null;
        this.movedFrom = null;
        save();
        this.asked = false;
        this.searchFails = 0;
        this.seekFails = 0;
        scheduleMonitor(MINUTE);
    }

    private void giveUp(boolean networkWorks) {
        log("no working route found, will retry later");
        this.phase = Phase.IDLE;
        this.trial = null;
        this.queue.clear();
        if (networkWorks && this.asked && prefs().getBoolean(KEY_RESUME_OWN, false)) {
            log("nothing found, the user's own proxy is all there is");
            turnOff();
            return;
        }
        this.asked = false;
        long min = recentlyPaused() ? 300000L : GIVE_UP_BACKOFF_MS << Math.min(this.searchFails, 4);
        this.searchFails++;
        this.backoffUntil = SystemClock.elapsedRealtime() + min;
        if (networkWorks && this.active != null && !recentlyPaused()) {
            addEvent(this.active, null, Why.DIRECT);
            clearRoute();
            this.seekFails = Math.max(1, this.seekFails);
        }
        save();
        AndroidUtilities.cancelRunOnUIThread(this.retry);
        AndroidUtilities.runOnUIThread(this.retry, min + STATE_SETTLE_MS);
    }

    private void clearRoute() {
        this.active = null;
        this.lastSwitchAt = SystemClock.elapsedRealtime();
        prefs().edit().remove(KEY_ACTIVE).apply();
        ConnectionsManager.setProxySettings(false, null);
        updateRouteFlag();
    }

    private void goDirect() {
        log("back to the direct connection");
        this.phase = Phase.IDLE;
        this.trial = null;
        clearRoute();
        this.wasConnected = false;
        seekFailed();
    }

    private void applyNative(Candidate c) {
        this.lastSwitchAt = SystemClock.elapsedRealtime();
        this.betterRow = 0;
        this.degradedRow = 0;
        this.calmChecks = 0;
        this.betterKey = null;
        this.active = c;
        this.lastRx = -1L;
        this.crawlSamples = 0;
        saveActive(c);
        updateRouteFlag();
        ConnectionsManager.setProxySettings(true, settingsOf(c));
    }

    private void scheduleMonitor(long delay) {
        AndroidUtilities.cancelRunOnUIThread(this.monitorTick);
        if (delay <= 0) {
            delay = MONITOR_INTERVAL_MS << Math.min(3, this.active == null ? this.seekFails : this.calmChecks);
            if (isMetered()) {
                delay *= 2;
            }
            if (isDataSaving()) {
                delay *= 2;
            }
        }
        AndroidUtilities.runOnUIThread(this.monitorTick, Math.min(delay, HOUR));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onMonitorTimer() {
        scheduleMonitor(0L);
        runMonitor();
    }

    private static boolean isBusy() {
        if (VoIPService.getSharedInstance() != null) {
            return true;
        }
        FileLoader fileLoader = FileLoader.getInstance(UserConfig.selectedAccount);
        return (fileLoader.getActiveLoadCount() > 0 && INSTANCE.recentKbps > 20.0d) || fileLoader.getActiveUploadCount() > 0;
    }

    private static boolean batteryLow() {
        try {
            Intent registerReceiver = ApplicationLoader.applicationContext.registerReceiver(null, new IntentFilter("android.intent.action.BATTERY_CHANGED"));
            if (registerReceiver != null && registerReceiver.getIntExtra("plugged", 0) == 0) {
                int intExtra = registerReceiver.getIntExtra("level", -1);
                int intExtra2 = registerReceiver.getIntExtra("scale", 100);
                if (intExtra >= 0) {
                    if ((intExtra * 100) / Math.max(1, intExtra2) < 20) {
                        return true;
                    }
                }
            }
        } catch (Throwable unused) {
        }
        return false;
    }

    private void runMonitor() {
        int i;
        if ((this.active != null || wanted()) && this.phase == Phase.IDLE && mayAct() && !ApplicationLoader.mainInterfacePaused && ApplicationLoader.isNetworkOnline() && isConnected(state())) {
            if (isBusy()) {
                scheduleMonitor(MINUTE);
                return;
            }
            if (!this.asked && (batteryLow() || !budgetLeft())) {
                log("checks paused: battery or daily data limit");
                return;
            }
            if (this.active == null) {
                seek();
                return;
            }
            final long currentTimeMillis = System.currentTimeMillis();
            boolean isMetered = isMetered();
            boolean isDataSaving = isDataSaving();
            final ArrayList arrayList = new ArrayList();
            arrayList.add(this.active);
            Candidate backup = backup(86400000L);
            if (backup != null) {
                if (currentTimeMillis - backup.peek(this.network).lastCheck > (isDataSaving ? 7200000L : this.contender ? 0L : WARM_MS)) {
                    arrayList.add(backup);
                }
            }
            ArrayList arrayList2 = new ArrayList(this.pool);
            arrayList2.removeIf(new Predicate() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda18
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    boolean lambda$runMonitor$6;
                    lambda$runMonitor$6 = X5AutoProxyController.this.lambda$runMonitor$6(arrayList, currentTimeMillis, (X5AutoProxyController.Candidate) obj);
                    return lambda$runMonitor$6;
                }
            });
            arrayList2.sort(new Comparator() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda19
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    int lambda$runMonitor$7;
                    lambda$runMonitor$7 = X5AutoProxyController.this.lambda$runMonitor$7((X5AutoProxyController.Candidate) obj, (X5AutoProxyController.Candidate) obj2);
                    return lambda$runMonitor$7;
                }
            });
            if (isDataSaving) {
                i = 0;
            } else if (isMetered) {
                i = 1;
            } else {
                i = 2;
                if (this.calmChecks < 2) {
                    i = 3;
                }
            }
            for (int i2 = 0; i2 < arrayList2.size() && i2 < i; i2++) {
                arrayList.add((Candidate) arrayList2.get(i2));
            }
            if (arrayList.size() == 1 && this.active.peek(this.network).failRow > 0 && backup != null) {
                arrayList.add(backup);
            }
            new Job(arrayList, 4, 3, ConnectionsManager.DEFAULT_DATACENTER_ID, false, new Utilities.Callback() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda20
                @Override // org.telegram.messenger.Utilities.Callback
                public final void run(Object obj) {
                    X5AutoProxyController.this.evaluateQuality((X5AutoProxyController.Job) obj);
                }
            }).start();
            topUp(currentTimeMillis, isMetered, isDataSaving);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$runMonitor$6(List list, long j, Candidate candidate) {
        return list.contains(candidate) || resting(candidate) || j - candidate.peek(this.network).lastCheck < 1800000;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ int lambda$runMonitor$7(Candidate candidate, Candidate candidate2) {
        return Long.compare(candidate.peek(this.network).lastCheck, candidate2.peek(this.network).lastCheck);
    }

    private void seek() {
        if (noSession()) {
            return;
        }
        log("choosing a first route");
        this.phase = Phase.SEARCHING;
        ArrayList arrayList = new ArrayList();
        for (Candidate candidate : ranked()) {
            if (arrayList.size() < (isMetered() ? 6 : 10) && !resting(candidate)) {
                arrayList.add(candidate);
            }
        }
        final boolean z = this.asked;
        new Job(arrayList, 3, 6, ConnectionsManager.DEFAULT_DATACENTER_ID, false, new Utilities.Callback() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda27
            @Override // org.telegram.messenger.Utilities.Callback
            public final void run(Object obj) {
                X5AutoProxyController.this.lambda$seek$8(z, (X5AutoProxyController.Job) obj);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$seek$8(boolean z, Job job) {
        if (!job.ok.isEmpty()) {
            choose(job.ok);
        } else {
            discover(false, z, new Utilities.Callback() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda26
                @Override // org.telegram.messenger.Utilities.Callback
                public final void run(Object obj) {
                    X5AutoProxyController.this.choose((List) obj);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void choose(List<Candidate> found) {
        if (this.phase != Phase.SEARCHING) {
            return;
        }
        this.phase = Phase.IDLE;
        this.choices.clear();
        if (found != null) {
            ArrayList arrayList = new ArrayList(found);
            arrayList.sort(new Comparator() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda25
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    int lambda$choose$9;
                    lambda$choose$9 = X5AutoProxyController.this.lambda$choose$9((X5AutoProxyController.Candidate) obj, (X5AutoProxyController.Candidate) obj2);
                    return lambda$choose$9;
                }
            });
            this.choices.addAll(arrayList.subList(0, Math.min(3, arrayList.size())));
        }
        chooseNext();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ int lambda$choose$9(Candidate candidate, Candidate candidate2) {
        return Double.compare(candidate2.rank(this.network), candidate.rank(this.network));
    }

    private void chooseNext() {
        Candidate poll = this.choices.poll();
        if (poll == null) {
            seekFailed();
        } else {
            moveTo(poll, Why.STARTED);
        }
    }

    private void seekFailed() {
        this.asked = false;
        this.seekFails = Math.min(this.seekFails + 1, 3);
        log("no route chosen, staying on the direct connection for now");
        scheduleMonitor(0L);
        evaluate();
    }

    private void topUp(long now, boolean metered, boolean saver) {
        long j;
        Iterator<Candidate> it = this.pool.iterator();
        int i = 0;
        while (true) {
            j = 86400000;
            if (!it.hasNext()) {
                break;
            }
            X5ProxyQuality.Stats peek = it.next().peek(this.network);
            if (peek.failRow == 0 && now - peek.lastOk < 86400000) {
                i++;
            }
        }
        long j2 = now - longPref(KEY_FETCHED_AT);
        long j3 = saver ? 86400000L : metered ? 43200000L : 7200000L;
        if (saver) {
            j = 604800000;
        } else if (metered) {
            j = 259200000;
        }
        if (j2 > j || (i < 5 && j2 > j3)) {
            discover(false, false, null);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void evaluateQuality(Job job) {
        String str;
        if (this.active == null || !mayAct() || job.ok.isEmpty() || this.phase != Phase.IDLE) {
            return;
        }
        X5ProxyQuality.Stats stats = this.active.stats(this.network);
        X5ProxyQuality.Weights weights = WEIGHTS;
        X5ProxyQuality.Score score = stats.score(weights);
        boolean isDegraded = X5ProxyQuality.isDegraded(score, stats.usual);
        this.degradedRow = isDegraded ? this.degradedRow + 1 : 0;
        stats.settle(weights);
        Candidate backup = backup(WARM_MS);
        X5ProxyQuality.Score score2 = backup == null ? null : backup.peek(this.network).score(weights);
        if (backup != null && X5ProxyQuality.clearlyBetter(score, score2)) {
            this.betterRow = backup.key().equals(this.betterKey) ? this.betterRow + 1 : 1;
            this.betterKey = backup.key();
        } else {
            this.betterRow = 0;
            this.betterKey = null;
        }
        this.contender = !isDataSaving() && backup != null && score2.coverage < 50 && score2.value >= score.value + 15;
        this.calmChecks = (stats.failRow > 0 || isDegraded || this.contender || this.betterRow > 0) ? 0 : Math.min(this.calmChecks + 1, 6);
        StringBuilder sb = new StringBuilder("quality: now ");
        sb.append(score.value);
        sb.append(" (");
        sb.append(score.coverage);
        sb.append("% known)");
        if (backup == null) {
            str = "";
        } else {
            str = ", best other " + score2.value + " (" + score2.coverage + "%)";
        }
        sb.append(str);
        sb.append(" degraded ");
        sb.append(this.degradedRow);
        sb.append(" better ");
        sb.append(this.betterRow);
        sb.append(", used today ");
        sb.append(usedToday(isMetered()) / 1024);
        sb.append(" KB");
        log(sb.toString());
        save();
        long elapsedRealtime = SystemClock.elapsedRealtime();
        while (!this.moves.isEmpty() && elapsedRealtime - this.moves.peek().longValue() > HOUR) {
            this.moves.poll();
        }
        int i = AnonymousClass2.$SwitchMap$org$telegram$messenger$X5ProxyQuality$Move[X5ProxyQuality.decide(score, stats.failRow, this.degradedRow, this.betterRow, score2, elapsedRealtime - this.lastSwitchAt, X5ProxyQuality.cooldown(this.moves.size()), isBusy()).ordinal()];
        if (i == 1) {
            scheduleMonitor(RECHECK_MS);
            return;
        }
        if (i == 2) {
            moveTo(backup, stats.failRow >= 2 ? Why.FAILING : this.degradedRow >= 3 ? Why.DEGRADED : Why.BETTER);
            return;
        }
        if (i == 3) {
            discover(false, false, null);
            scheduleMonitor(0L);
        } else {
            scheduleMonitor((this.contender || this.betterRow > 0 || this.degradedRow > 0) ? 120000L : 0L);
        }
    }

    /* renamed from: org.telegram.messenger.X5AutoProxyController$2, reason: invalid class name */
    static /* synthetic */ class AnonymousClass2 {
        static final /* synthetic */ int[] $SwitchMap$org$telegram$messenger$X5ProxyQuality$Move;

        static {
            int[] iArr = new int[X5ProxyQuality.Move.values().length];
            $SwitchMap$org$telegram$messenger$X5ProxyQuality$Move = iArr;
            try {
                iArr[X5ProxyQuality.Move.RECHECK.ordinal()] = 1;
            } catch (NoSuchFieldError unused) {
            }
            try {
                $SwitchMap$org$telegram$messenger$X5ProxyQuality$Move[X5ProxyQuality.Move.MOVE.ordinal()] = 2;
            } catch (NoSuchFieldError unused2) {
            }
            try {
                $SwitchMap$org$telegram$messenger$X5ProxyQuality$Move[X5ProxyQuality.Move.SEARCH.ordinal()] = 3;
            } catch (NoSuchFieldError unused3) {
            }
        }
    }

    private void moveTo(final Candidate next, final Why reason) {
        final Candidate candidate;
        if (this.phase != Phase.IDLE || next == null || next == (candidate = this.active)) {
            return;
        }
        final Runnable runnable = new Runnable() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                X5AutoProxyController.this.lambda$moveTo$10(reason, candidate, next);
            }
        };
        if (noSession()) {
            runnable.run();
            return;
        }
        this.phase = Phase.VERIFYING;
        final int i = this.generation;
        final boolean[] zArr = new boolean[1];
        final Utilities.Callback callback = new Utilities.Callback() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda4
            @Override // org.telegram.messenger.Utilities.Callback
            public final void run(Object obj) {
                X5AutoProxyController.this.lambda$moveTo$11(zArr, i, next, runnable, candidate, (Long) obj);
            }
        };
        meter(false, next.kind == 2 ? TRY_TIMEOUT_MS : LOGIN_STALL_MS);
        ConnectionsManager.getInstance(UserConfig.selectedAccount).checkProxy(settingsOf(next), new RequestTimeDelegate() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda5
            public final void run(long j) {
                AndroidUtilities.runOnUIThread(new Runnable() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda30
                    @Override // java.lang.Runnable
                    public final void run() {
                        callback.run(Long.valueOf(j));
                    }
                });
            }
        });
        AndroidUtilities.runOnUIThread(new Runnable() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                callback.run(Long.valueOf(-1L));
            }
        }, VERIFY_TIMEOUT_MS);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$moveTo$10(Why why, Candidate candidate, Candidate candidate2) {
        this.why = why;
        this.movedFrom = candidate;
        if (candidate != null) {
            this.moves.add(Long.valueOf(SystemClock.elapsedRealtime()));
        }
        this.discoveredThisSearch = false;
        this.queue.clear();
        this.queue.add(candidate2);
        if (candidate != null) {
            this.queue.add(candidate);
        }
        this.phase = Phase.TRYING;
        tryNext();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$moveTo$11(boolean[] zArr, int i, Candidate candidate, Runnable runnable, Candidate candidate2, Long l) {
        if (!zArr[0] && i == this.generation && this.phase == Phase.VERIFYING) {
            zArr[0] = true;
            this.phase = Phase.IDLE;
            if (l.longValue() >= 0) {
                candidate.verifiedAt = System.currentTimeMillis();
                runnable.run();
                return;
            }
            log(candidate.tag() + " did not pass the encrypted ping, staying");
            candidate.stats(this.network).onRealFailure("NOT_VERIFIED", System.currentTimeMillis());
            this.betterRow = 0;
            save();
            if (candidate2 == null) {
                chooseNext();
            } else {
                evaluate();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onSample() {
        AndroidUtilities.runOnUIThread(this.sampleTick, SAMPLE_MS);
        long elapsedRealtime = SystemClock.elapsedRealtime();
        long j = elapsedRealtime - this.lastSampleAt;
        this.lastSampleAt = elapsedRealtime;
        if (ApplicationLoader.mainInterfacePaused) {
            this.lastPausedAt = elapsedRealtime;
            this.wasPaused = true;
        } else if (this.wasPaused) {
            this.wasPaused = false;
            if (this.backoffUntil > elapsedRealtime) {
                this.backoffUntil = 0L;
                this.searchFails = 0;
                cancelStall();
                evaluate();
            }
        }
        if (this.active == null || this.phase != Phase.IDLE || !mayAct() || ApplicationLoader.mainInterfacePaused || !isConnected(state())) {
            this.lastRx = -1L;
            this.crawlSamples = 0;
            this.recentKbps = 0.0d;
            return;
        }
        checkNetworkChange();
        X5ProxyQuality.Stats stats = this.active.stats(this.network);
        if (j < 30000) {
            stats.onOnline(j);
        }
        long uidRxBytes = TrafficStats.getUidRxBytes(Process.myUid());
        long uidTxBytes = TrafficStats.getUidTxBytes(Process.myUid());
        FileLoader fileLoader = FileLoader.getInstance(UserConfig.selectedAccount);
        int activeLoadCount = fileLoader.getActiveLoadCount();
        int activeUploadCount = fileLoader.getActiveUploadCount();
        if (uidRxBytes >= 0) {
            if (this.lastRx >= 0 && j > 0) {
                double d = j;
                double d2 = (((uidRxBytes - this.lastRx) * 1000.0d) / d) / 1024.0d;
                double d3 = (((uidTxBytes - this.lastTx) * 1000.0d) / d) / 1024.0d;
                this.recentKbps = d2;
                int i = this.loadsBefore;
                if ((i >= 2 && activeLoadCount >= 2 && d2 > 5.0d) || (i + activeLoadCount > 0 && d2 > 300.0d)) {
                    stats.onDownload(d2);
                }
                if (this.uploadsBefore >= 1 && activeUploadCount >= 1 && d3 > 5.0d) {
                    stats.onUpload(d3);
                }
                int i2 = (this.loadsBefore < 2 || activeLoadCount < 2 || d2 >= CRAWL_KBPS) ? 0 : this.crawlSamples + 1;
                this.crawlSamples = i2;
                if (i2 >= 4) {
                    this.crawlSamples = 0;
                    onCrawl();
                }
            }
        }
        this.lastRx = uidRxBytes;
        this.lastTx = uidTxBytes;
        this.loadsBefore = activeLoadCount;
        this.uploadsBefore = activeUploadCount;
    }

    private void onCrawl() {
        long elapsedRealtime = SystemClock.elapsedRealtime();
        noteFailure("SLOW");
        if (VoIPService.getSharedInstance() != null || elapsedRealtime - this.lastSwitchAt < X5ProxyQuality.cooldown(this.moves.size()) / 2) {
            return;
        }
        double max = Math.max(1.0d, this.active.stats(this.network).down);
        for (Candidate candidate : ranked()) {
            X5ProxyQuality.Stats peek = candidate.peek(this.network);
            if (candidate != this.active && peek.failRow == 0 && System.currentTimeMillis() - peek.lastOk < 21600000 && (peek.down < 0.0d || peek.down > 2.0d * max)) {
                moveTo(candidate, Why.SLOW);
                return;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class Discovery {
        boolean urgent;
        final List<Utilities.Callback<List<Candidate>>> waiting;

        private Discovery() {
            this.waiting = new ArrayList();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class Fetched {
        long bytes;
        final Map<String, Candidate> entries;
        boolean online;

        private Fetched() {
            this.entries = new LinkedHashMap();
        }
    }

    private void discover(boolean urgent, final boolean allowed, Utilities.Callback<List<Candidate>> then) {
        Discovery discovery = this.discovery;
        if (discovery != null) {
            discovery.urgent = urgent | discovery.urgent;
            if (then != null) {
                this.discovery.waiting.add(then);
                return;
            }
            return;
        }
        if ((!allowed && (!budgetLeft() || batteryLow())) || !ApplicationLoader.isNetworkOnline()) {
            if (then != null) {
                then.run(null);
                return;
            }
            return;
        }
        final Discovery discovery2 = new Discovery();
        this.discovery = discovery2;
        discovery2.urgent = urgent;
        if (then != null) {
            discovery2.waiting.add(then);
        }
        final int i = this.generation;
        final JSONObject[] loadSources = loadSources();
        final long currentTimeMillis = System.currentTimeMillis();
        Utilities.globalQueue.postRunnable(new Runnable() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                X5AutoProxyController.this.lambda$discover$17(loadSources, currentTimeMillis, allowed, discovery2, i);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$discover$17(final JSONObject[] jSONObjectArr, final long j, boolean z, final Discovery discovery, final int i) {
        final Fetched fetch = fetch(jSONObjectArr, j, z);
        AndroidUtilities.runOnUIThread(new Runnable() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda23
            @Override // java.lang.Runnable
            public final void run() {
                X5AutoProxyController.this.lambda$discover$16(fetch, jSONObjectArr, discovery, i, j);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$discover$16(Fetched fetched, final JSONObject[] jSONObjectArr, final Discovery discovery, int i, long j) {
        meter(true, fetched.bytes);
        saveSources(jSONObjectArr);
        if (this.discovery == discovery && i == this.generation) {
            if (!fetched.online) {
                endDiscovery(discovery, null);
                return;
            }
            prefs().edit().putLong(KEY_FETCHED_AT, j).apply();
            final List<Candidate> pickNew = pickNew(fetched.entries.values(), jSONObjectArr, discovery.urgent ? 60 : isMetered() ? 16 : 40);
            log("lists: " + fetched.entries.size() + " proxies, checking " + pickNew.size() + " new ones");
            int i2 = 4;
            int i3 = discovery.urgent ? 12 : 4;
            if (!discovery.urgent && !isMetered()) {
                i2 = 8;
            }
            new Job(pickNew, 2, i3, i2, discovery.urgent, new Utilities.Callback() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda31
                @Override // org.telegram.messenger.Utilities.Callback
                public final void run(Object obj) {
                    X5AutoProxyController.this.lambda$discover$15(jSONObjectArr, pickNew, discovery, (X5AutoProxyController.Job) obj);
                }
            }).start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$discover$15(JSONObject[] jSONObjectArr, List list, Discovery discovery, Job job) {
        for (Candidate candidate : job.ok) {
            bump(jSONObjectArr, candidate.source, "ok");
            adopt(candidate);
        }
        Iterator it = list.iterator();
        while (it.hasNext()) {
            Candidate candidate2 = (Candidate) it.next();
            if (candidate2.peek(job.on).historySize > 0) {
                bump(jSONObjectArr, candidate2.source, "tried");
            }
        }
        saveSources(jSONObjectArr);
        trimPool();
        save();
        endDiscovery(discovery, job.ok);
    }

    private void endDiscovery(Discovery d, List<Candidate> found) {
        this.discovery = null;
        Iterator<Utilities.Callback<List<Candidate>>> it = d.waiting.iterator();
        while (it.hasNext()) {
            it.next().run(found);
        }
    }

    private List<Candidate> pickNew(Iterable<Candidate> entries, final JSONObject[] sources, int limit) {
        Map<String, long[]> loadRejected = loadRejected();
        long currentTimeMillis = System.currentTimeMillis();
        HashSet<String> hashSet = new HashSet<>();
        HashMap<String, Integer> hashMap = new HashMap<>();
        for (Candidate candidate : this.pool) {
            hashSet.add(candidate.key());
            hashMap.merge(candidate.address, 1, (Integer a, Integer b) -> a + b);
        }
        List<List> asList = Arrays.asList(new ArrayList(), new ArrayList(), new ArrayList());
        for (Candidate candidate2 : entries) {
            long[] jArr = loadRejected.get(candidate2.tag());
            if (!hashSet.contains(candidate2.key()) && (jArr == null || jArr[0] < currentTimeMillis)) {
                ((List) asList.get(candidate2.kind)).add(candidate2);
            }
        }
        for (List list : asList) {
            Collections.shuffle(list);
            list.sort(new Comparator() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda1
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    int compare;
                    compare = Double.compare(X5AutoProxyController.usefulness(sources, ((X5AutoProxyController.Candidate) obj2).source), X5AutoProxyController.usefulness(sources, ((X5AutoProxyController.Candidate) obj).source));
                    return compare;
                }
            });
        }
        ArrayList arrayList = new ArrayList();
        int[] iArr = {2, 1, 2, 0};
        int[] iArr2 = new int[3];
        int i = 0;
        int i2 = 0;
        while (arrayList.size() < limit && i < 4) {
            int i3 = iArr[i2 % 4];
            boolean z = false;
            while (iArr2[i3] < ((List) asList.get(i3)).size() && !z) {
                List list2 = (List) asList.get(i3);
                int i4 = iArr2[i3];
                iArr2[i3] = i4 + 1;
                Candidate candidate3 = (Candidate) list2.get(i4);
                if (((Integer) hashMap.getOrDefault(candidate3.address, 0)).intValue() < 2) {
                    hashMap.merge(candidate3.address, 1, (Integer a, Integer b) -> a + b);
                    arrayList.add(candidate3);
                    z = true;
                }
            }
            i = z ? 0 : i + 1;
            i2++;
        }
        return arrayList;
    }

    private static double usefulness(JSONObject[] sources, int i) {
        if (i < 0 || i >= sources.length) {
            return 0.0d;
        }
        return (sources[i].optInt("ok") + 1.0d) / (sources[i].optInt("tried") + 3.0d);
    }

    private static void bump(JSONObject[] sources, int i, String key) {
        if (i >= 0) {
            try {
                if (i < sources.length) {
                    JSONObject jSONObject = sources[i];
                    jSONObject.put(key, jSONObject.optInt(key) + 1);
                }
            } catch (Exception unused) {
            }
        }
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r13v3 */
    /**
     * Fetch every list source, once, under the byte budget.
     *
     * <p>Reconstructed, not copied character for character. The APK dump of this method (Aura's
     * <code>AutoProxyController.java:2030-2089</code>) had lost its variable identity: the loop
     * counters appear as <code>i3</code>, <code>i</code>, <code>i6</code> used
     * interchangeably — <code>jArr[i3] = 6000</code>, <code>SOURCES[i4][i3]</code>,
     * <code>put("listed", parse[i])</code>, <code>put("repeat", ... + i)</code> — and the body
     * variable was introduced as <code>AutoProxyControllerIA autoProxyControllerIA = null;</code>,
     * a type that exists nowhere in the APK. That is JADX's known merge of constant indices; the
     * three shapes only make sense as literals 0 and 1:
     *
     * <pre>
     *   long[] budget = new long[1];                 // byte counter, zero at the start
     *   body = download(SOURCES[s][u], budget);      // u starts at 1: [0] is the source name
     *   fetched.bytes += budget[0];
     *   int[] p = parse(body, s, fetched.entries);   // p[0] = listed, p[1] = malformed
     *   ... .put("repeat", <1>);                     // and +1 on the repeat branch
     * </pre>
     *
     * <p>Everything else is kept exactly as Aura behaves: 7 days between retries of a source whose
     * repeat count reached 3 (<code>604800000</code> ms), the <code>asked</code>/<code>failed</code>
     * counters, <code>online</code> set as soon as one list answered, <code>at</code> stamped only
     * on a parsed success, and a source that yields no new entries credited with a repeat so it is
     * not fetched again the same day.
     *
     * @param now  wall-clock ms used both as the "at" stamp and the age reference
     * @param z    reserved (Aura's third parameter; unused by its body)
     */
    private static Fetched fetch(JSONObject[] sources, long now, boolean z) {
        Fetched fetched = new Fetched();
        for (int s = 0; s < SOURCES.length; s++) {
            JSONObject st = sources[s];
            if (st.optInt("repeat") >= 3 && now - st.optLong("at") < 604800000L) {
                continue;
            }
            String body = null;
            for (int u = 1; u < SOURCES[s].length && body == null; u++) {
                long[] budget = new long[1];   // counter: ByteCountingStream adds bytes read
                try {
                    body = download(SOURCES[s][u], budget);
                } catch (Exception e) {
                    log("list " + SOURCES[s][u] + " failed: " + e.getClass().getSimpleName());
                }
                fetched.bytes += budget[0];
            }
            try {
                st.put("asked", st.optInt("asked") + 1);
                if (body == null) {
                    st.put("failed", st.optInt("failed") + 1);
                } else {
                    fetched.online = true;
                    int before = fetched.entries.size();
                    int[] parsed = parse(body, s, fetched.entries);
                    st.put("at", now);
                    st.put("listed", parsed[0]);
                    st.put("malformed", parsed[1]);
                    st.put("repeat", (s <= 0 || fetched.entries.size() != before) ? 1 : st.optInt("repeat") + 1);
                }
            } catch (Exception unused) {
            }
        }
        return fetched;
    }

    private static JSONObject[] loadSources() {
        JSONObject jSONObject;
        int length = SOURCES.length;
        JSONObject[] jSONObjectArr = new JSONObject[length];
        try {
            jSONObject = new JSONObject(prefs().getString(KEY_SOURCES, "{}"));
        } catch (Exception unused) {
            jSONObject = new JSONObject();
        }
        for (int i = 0; i < length; i++) {
            JSONObject optJSONObject = jSONObject.optJSONObject(SOURCES[i][0]);
            if (optJSONObject == null) {
                optJSONObject = new JSONObject();
            }
            jSONObjectArr[i] = optJSONObject;
        }
        return jSONObjectArr;
    }

    private static void saveSources(JSONObject[] sources) {
        try {
            JSONObject jSONObject = new JSONObject();
            for (int i = 0; i < sources.length; i++) {
                jSONObject.put(SOURCES[i][0], sources[i]);
            }
            prefs().edit().putString(KEY_SOURCES, jSONObject.toString()).apply();
        } catch (Exception unused) {
        }
    }

    /**
     * Aura's {@code AutoProxyController$1} (inspect/aura/d10/AutoProxyController.java:2167-2202),
     * ported method for method. It is not a size limit — it counts the bytes that were read into
     * {@code val$bytes[0]}, which is what makes the fetch budget in {@code fetch()} work.
     * The two desugaring members in the dump ({@code implements InputStreamRetargetInterface} and
     * the {@code transferTo} override that just forwarded to {@code DesugarInputStream}) are not
     * copied: the platform InputStream already has transferTo, so the override would only re-add
     * a dependency on Aura's desugaring runtime.
     */
    private static final class ByteCountingStream extends java.io.FilterInputStream {
        private final long[] val$bytes;

        ByteCountingStream(java.io.InputStream in, long[] val$bytes) {
            super(in);
            this.val$bytes = val$bytes;
        }

        @Override // java.io.FilterInputStream, java.io.InputStream
        public int read() throws java.io.IOException {
            int read = super.read();
            if (read >= 0) {
                long[] jArr = this.val$bytes;
                jArr[0] = jArr[0] + 1;
            }
            return read;
        }

        @Override // java.io.FilterInputStream, java.io.InputStream
        public int read(byte[] b, int off, int len) throws java.io.IOException {
            int read = super.read(b, off, len);
            if (read > 0) {
                long[] jArr = this.val$bytes;
                jArr[0] = jArr[0] + read;
            }
            return read;
        }
    }

    private static String download(String url, long[] bytes) throws Exception {
        SharedPreferences sharedPreferences = ApplicationLoader.applicationContext.getSharedPreferences(PREFS_CACHE, 0);
        String str = "tag_" + url.hashCode();
        String str2 = "mod_" + url.hashCode();
        String str3 = "body_" + url.hashCode();
        HttpURLConnection httpURLConnection = (HttpURLConnection) new URL(url).openConnection();
        try {
            httpURLConnection.setConnectTimeout(FETCH_TIMEOUT_MS);
            httpURLConnection.setReadTimeout(FETCH_TIMEOUT_MS);
            httpURLConnection.setRequestProperty("User-Agent", "Mozilla/5.0");
            httpURLConnection.setRequestProperty("Accept-Encoding", "gzip");
            String string = sharedPreferences.getString(str3, null);
            if (string != null) {
                String string2 = sharedPreferences.getString(str, null);
                String string3 = sharedPreferences.getString(str2, null);
                if (string2 != null) {
                    httpURLConnection.setRequestProperty("If-None-Match", string2);
                }
                if (string3 != null) {
                    httpURLConnection.setRequestProperty("If-Modified-Since", string3);
                }
            }
            int responseCode = httpURLConnection.getResponseCode();
            if (responseCode == 304 && string != null) {
                return string;
            }
            if (responseCode != 200) {
                return string;
            }
            FilterInputStream anonymousClass1 = new ByteCountingStream(httpURLConnection.getInputStream(), bytes);
            if ("gzip".equalsIgnoreCase(httpURLConnection.getContentEncoding())) {
                anonymousClass1 = new GZIPInputStream(anonymousClass1);
            }
            try {
                ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                byte[] bArr = new byte[8192];
                while (true) {
                    int read = anonymousClass1.read(bArr);
                    if (read <= 0 || byteArrayOutputStream.size() >= 2097152) {
                        break;
                    }
                    byteArrayOutputStream.write(bArr, 0, read);
                }
                String byteArrayOutputStream2 = byteArrayOutputStream.toString("UTF-8");
                SharedPreferences.Editor edit = sharedPreferences.edit();
                String headerField = httpURLConnection.getHeaderField("ETag");
                String headerField2 = httpURLConnection.getHeaderField("Last-Modified");
                if (headerField != null) {
                    edit.putString(str, headerField);
                } else {
                    edit.remove(str);
                }
                if (headerField2 != null) {
                    edit.putString(str2, headerField2);
                } else {
                    edit.remove(str2);
                }
                edit.putString(str3, byteArrayOutputStream2).apply();
                anonymousClass1.close();
                return byteArrayOutputStream2;
            } finally {
            }
        } finally {
            httpURLConnection.disconnect();
        }
    }

    /* renamed from: org.telegram.messenger.X5AutoProxyController$1, reason: invalid class name */
    class AnonymousClass1 extends FilterInputStream {
        final /* synthetic */ long[] val$bytes;

        /* The desugaring artifact is gone: java.io.InputStream#transferTo exists on the platform, and
           the reader below does its own loop, so nothing had to override it. Counting stays, because
           read()/read(byte[],int,int) are what any copy uses. */

        /* JADX WARN: 'super' call moved to the top of the method (can break code semantics) */
        AnonymousClass1(InputStream in, final long[] val$bytes) {
            super(in);
            this.val$bytes = val$bytes;
        }

        @Override // java.io.FilterInputStream, java.io.InputStream
        public int read() throws IOException {
            int read = super.read();
            if (read >= 0) {
                long[] jArr = this.val$bytes;
                jArr[0] = jArr[0] + 1;
            }
            return read;
        }

        @Override // java.io.FilterInputStream, java.io.InputStream
        public int read(byte[] b, int off, int len) throws IOException {
            int read = super.read(b, off, len);
            if (read > 0) {
                long[] jArr = this.val$bytes;
                jArr[0] = jArr[0] + read;
            }
            return read;
        }
    }

    private static int[] parse(String text, int source, Map<String, Candidate> out) {
        int[] iArr = new int[2];
        for (String str : text.split("[\\r\\n]+")) {
            String trim = str.trim();
            int indexOf = trim.indexOf("proxy?");
            if (indexOf >= 0) {
                Candidate candidate = null;
                try {
                    Uri parse = Uri.parse("https://t.me/" + trim.substring(indexOf));
                    String queryParameter = parse.getQueryParameter("server");
                    String queryParameter2 = parse.getQueryParameter("secret");
                    int intValue = Utilities.parseInt((CharSequence) parse.getQueryParameter("port")).intValue();
                    while (queryParameter != null && queryParameter.endsWith(".")) {
                        queryParameter = queryParameter.substring(0, queryParameter.length() - 1);
                    }
                    if (queryParameter != null && queryParameter.length() <= 253 && queryParameter.matches("[A-Za-z0-9.\\-:_]*[A-Za-z0-9]") && queryParameter.indexOf(46) + queryParameter.indexOf(58) > -2 && intValue > 0 && intValue <= 65535 && X5MtProxyProbe.decodeSecret(queryParameter2) != null) {
                        Candidate candidate2 = new Candidate(queryParameter, intValue, queryParameter2);
                        try {
                            candidate2.source = source;
                        } catch (Exception unused) {
                        }
                        candidate = candidate2;
                    }
                } catch (Exception unused2) {
                }
                if (candidate == null) {
                    iArr[1] = iArr[1] + 1;
                } else {
                    iArr[0] = iArr[0] + 1;
                    out.putIfAbsent(candidate.key(), candidate);
                }
            }
        }
        return iArr;
    }

    private void loadPool() {
        if (this.poolLoaded) {
            return;
        }
        this.poolLoaded = true;
        try {
            JSONArray jSONArray = new JSONArray(prefs().getString(KEY_POOL, "[]"));
            for (int i = 0; i < jSONArray.length(); i++) {
                adopt(Candidate.fromJson(jSONArray.getJSONObject(i)));
            }
        } catch (Exception unused) {
        }
    }

    private Candidate adopt(Candidate c) {
        for (Candidate candidate : this.pool) {
            if (candidate.key().equals(c.key())) {
                return candidate;
            }
        }
        this.pool.add(c);
        return c;
    }

    private void trimPool() {
        List<Candidate> ranked = ranked();
        for (int size = ranked.size() - 1; size >= 0 && this.pool.size() > 30; size--) {
            if (ranked.get(size) != this.active) {
                this.pool.remove(ranked.get(size));
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void save() {
        AndroidUtilities.cancelRunOnUIThread(this.saveTask);
        AndroidUtilities.runOnUIThread(this.saveTask, 1000L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void saveNow() {
        try {
            JSONArray jSONArray = new JSONArray();
            Iterator<Candidate> it = this.pool.iterator();
            while (it.hasNext()) {
                jSONArray.put(it.next().toJson());
            }
            prefs().edit().putString(KEY_POOL, jSONArray.toString()).apply();
        } catch (Exception unused) {
        }
    }

    private static Candidate loadActive() {
        try {
            String string = prefs().getString(KEY_ACTIVE, null);
            if (string == null) {
                return null;
            }
            return Candidate.fromJson(new JSONObject(string));
        } catch (Exception unused) {
            return null;
        }
    }

    private static void saveActive(Candidate c) {
        try {
            prefs().edit().putString(KEY_ACTIVE, c.toJson().toString()).apply();
        } catch (Exception unused) {
        }
    }

    private static Map<String, long[]> loadRejected() {
        HashMap hashMap = new HashMap();
        try {
            JSONObject jSONObject = new JSONObject(prefs().getString(KEY_REJECTED, "{}"));
            Iterator<String> keys = jSONObject.keys();
            while (keys.hasNext()) {
                String next = keys.next();
                JSONArray jSONArray = jSONObject.getJSONArray(next);
                hashMap.put(next, new long[]{jSONArray.getLong(0), jSONArray.getLong(1)});
            }
        } catch (Exception unused) {
        }
        return hashMap;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$20() {
        final Map<String, long[]> loadRejected = loadRejected();
        for (String str : this.newlyRejected.keySet()) {
            long[] jArr = loadRejected.get(str);
            long min = jArr == null ? 0L : Math.min(3L, jArr[1] + 1);
            loadRejected.put(str, new long[]{System.currentTimeMillis() + (86400000 << ((int) min)), min});
        }
        this.newlyRejected.clear();
        ArrayList arrayList = new ArrayList(loadRejected.keySet());
        arrayList.sort(new Comparator() { // from class: org.telegram.messenger.X5AutoProxyController$$ExternalSyntheticLambda11
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                int compare;
                compare = Long.compare(((long[]) loadRejected.get((String) obj2))[0], ((long[]) loadRejected.get((String) obj))[0]);
                return compare;
            }
        });
        try {
            JSONObject jSONObject = new JSONObject();
            for (int i = 0; i < arrayList.size() && i < REJECTED_MAX; i++) {
                long[] jArr2 = loadRejected.get(arrayList.get(i));
                jSONObject.put((String) arrayList.get(i), new JSONArray().put(jArr2[0]).put(jArr2[1]));
            }
            prefs().edit().putString(KEY_REJECTED, jSONObject.toString()).apply();
        } catch (Exception unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reject(Candidate c) {
        this.newlyRejected.put(c.tag(), new long[2]);
        AndroidUtilities.cancelRunOnUIThread(this.saveRejected);
        AndroidUtilities.runOnUIThread(this.saveRejected, STATE_SETTLE_MS);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void noteFailure(String reason) {
        log("failure: " + reason);
        prefs().edit().putString(KEY_FAILURE, System.currentTimeMillis() + "," + reason).apply();
    }

    private void addEvent(Candidate from, Candidate to, Why reason) {
        StringBuilder sb = new StringBuilder("route ");
        sb.append(from == null ? "direct" : from.tag());
        sb.append(" -> ");
        sb.append(to != null ? to.tag() : "direct");
        sb.append(": ");
        sb.append(reason);
        log(sb.toString());
        try {
            JSONArray jSONArray = new JSONArray(prefs().getString(KEY_EVENTS, "[]"));
            JSONArray jSONArray2 = new JSONArray();
            String str = "";
            JSONObject put = new JSONObject().put("t", System.currentTimeMillis()).put("w", reason.name()).put("f", from == null ? "" : from.address);
            if (to != null) {
                str = to.address;
            }
            jSONArray2.put(put.put("n", str));
            for (int i = 0; i < jSONArray.length() && i < 19; i++) {
                jSONArray2.put(jSONArray.get(i));
            }
            prefs().edit().putString(KEY_EVENTS, jSONArray2.toString()).apply();
        } catch (Exception unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void meter(boolean lists, long bytes) {
        SharedPreferences prefs = prefs();
        long j = today();
        boolean z = prefs.getLong(METER_DAY, 0L) != j;
        boolean isMetered = isMetered();
        long j2 = (z ? 0L : prefs.getLong(METER_TODAY_WIFI, 0L)) + (isMetered ? 0L : bytes);
        long j3 = (z ? 0L : prefs.getLong(METER_TODAY_MOBILE, 0L)) + (isMetered ? bytes : 0L);
        String str = lists ? METER_LISTS : METER_CHECKS;
        prefs.edit().putLong(METER_DAY, j).putLong(METER_TODAY_WIFI, j2).putLong(METER_TODAY_MOBILE, j3).putLong(str, prefs.getLong(str, 0L) + bytes).apply();
    }

    /**
     * A long that cannot throw, whatever the file holds under this key.
     *
     * <p><b>This is the crash in her logcat.</b> The captured stack was
     * <pre>java.lang.ClassCastException: java.lang.Integer cannot be cast to java.lang.Long
     *     at android.app.SharedPreferencesImpl.getLong(SharedPreferencesImpl.java:329)
     *     at org.telegram.messenger.&lt;obfuscated&gt;  (SourceFile:13)   <- called from a posted Runnable</pre>
     * The reason is a collision I created myself: builds #1-#13 used the same preference file
     * ("x5_auto_proxy") and wrote their day-counter as an <i>int</i>
     * (x5proxy/X5AutoProxy.java:71 KEY_METER = "meter_day", :893 putInt), while the ported controller
     * reads that same key name as a <i>long</i> (METER_DAY = "meter_day" here, used in meter() and
     * usedToday()). Android stores the boxed class it was given, so getLong("meter_day") throws -
     * inside meter(), which runs on a Runnable posted to the main looper. That kills the process
     * every time the feature accounts a byte, which is why on her phone neither the VPN nor the
     * proxy came up. The key names are Aura's; the file name is already mine, so the fix is to read
     * defensively rather than rename again.
     */
    private static long longPref(String key) {
        try {
            return prefs().getLong(key, 0L);
        } catch (ClassCastException bad) {
            prefs().edit().remove(key).apply();
            log("dropped '" + key + "' written with another type by an older build");
            return 0L;
        }
    }

    private static long today() {
        return (System.currentTimeMillis() + TimeZone.getDefault().getOffset(System.currentTimeMillis())) / 86400000L;
    }

    private static long usedToday(boolean mobile) {
        if (longPref(METER_DAY) != today()) {
            return 0L;
        }
        return longPref(mobile ? METER_TODAY_MOBILE : METER_TODAY_WIFI);
    }

    private static boolean budgetLeft() {
        boolean isMetered = isMetered();
        long j = isMetered ? LIMIT_MOBILE : LIMIT_WIFI;
        long usedToday = usedToday(isMetered);
        if (isDataSaving()) {
            j /= 3;
        }
        return usedToday < j;
    }
}