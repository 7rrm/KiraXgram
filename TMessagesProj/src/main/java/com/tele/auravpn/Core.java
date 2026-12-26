package com.tele.auravpn;

import android.content.Context;
import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Semaphore;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Kotlin-side wrapper around the native JSON core. Every operation is a
 * {@code call(cmd, args)}; the reply envelope is unwrapped here, failures
 * becoming {@link CoreException}.
 *
 * <p>Command surface (Go side, libgojni):
 * <pre>
 * core.init {logDir}            core.start {resolvers, ipv6}
 * core.stop                     core.select {candidates, timeoutMs, staggerMs}
 * core.check {timeoutMs}        core.attachTun {fd, mtu}
 * core.resetTun                 core.interrupt
 * core.traffic                  -&gt; {udpUp, udpDown, directUp, directDown}
 * warp.keypair                  -&gt; {publicKey, privateKey}
 * warp.request {method, path, headers, body} -&gt; {status, route, body}
 * log.append {message}
 * </pre>
 */
public final class Core {
    private static volatile Core instance;

    /** Single-owner lock: only one tunnel may own the core at a time. */
    public static final OwnerLock owner = new OwnerLock();

    private final com.tele.auravpn.core.api.Core core;
    private final com.tele.auravpn.core.api.Protector protector = fd -> {
        try {
            return Core.this.protectFd(fd);
        } catch (Throwable unused) {
            return false;
        }
    };
    private volatile ProtectorListener listener;

    public interface ProtectorListener {
        boolean protect(int fd);
    }

    public static final class OwnerLock {
        private final Semaphore semaphore = new Semaphore(1, true);

        public void acquire() {
            try {
                this.semaphore.acquire();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        public void release() {
            this.semaphore.release();
        }
    }

    /** A transport chosen by core.select, with its measured latency. */
    public static final class Selected {
        public final Transport transport;
        public final long latencyMs;

        public Selected(Transport transport, long latencyMs) {
            this.transport = transport;
            this.latencyMs = latencyMs;
        }
    }

    /** Traffic counters reported by the core. */
    public static final class Traffic {
        public long udpUp;
        public long udpDown;
        public long directUp;
        public long directDown;

        /** Bytes moved through the direct (protected) path. */
        public long total() {
            return this.directUp + this.directDown;
        }
    }

    private Core(com.tele.auravpn.core.api.Core core) {
        this.core = core;
        this.core.setProtector(this.protector);
    }

    public static Core get(Context context) throws Exception {
        Core local = instance;
        if (local == null) {
            synchronized (Core.class) {
                local = instance;
                if (local == null) {
                    com.tele.auravpn.core.api.Core apiCore = com.tele.auravpn.core.api.Api.newCore();
                    if (apiCore == null) {
                        throw new Exception("native core unavailable");
                    }
                    local = new Core(apiCore);
                    instance = local;
                    File logDir = new File(context.getFilesDir(), "auravpn");
                    //noinspection ResultOfMethodCallIgnored
                    logDir.mkdirs();
                    local.call("core.init", new JSONObject().put("logDir", logDir.getAbsolutePath()));
                }
            }
        }
        return local;
    }

    public void protectWith(ProtectorListener listener) {
        this.listener = listener;
    }

    private boolean protectFd(int fd) {
        ProtectorListener current = this.listener;
        return current != null && current.protect(fd);
    }

    public JSONObject call(String cmd, JSONObject args) throws CoreException {
        try {
            JSONObject req = new JSONObject().put("method", cmd).put("params", args == null ? new JSONObject() : args);
            JSONObject resp = new JSONObject(this.core.invoke(req.toString()));
            if (!resp.optBoolean("success", false)) {
                String error = resp.optString("error", "core request failed");
                org.telegram.messenger.FileLog.d("AuraVpn core." + cmd + " failed: " + error);
                throw new CoreException(error);
            }
            JSONObject data = resp.optJSONObject("data");
            return data == null ? new JSONObject() : data;
        } catch (CoreException e) {
            throw e;
        } catch (Exception e) {
            throw new CoreException(e.getMessage() == null ? "core call failed" : e.getMessage());
        }
    }

    public void log(String message) {
        try {
            call("log.append", new JSONObject().put("message", message));
        } catch (Throwable unused) {
            // Logging must never break the tunnel.
        }
    }

    public void start(boolean ipv6) throws CoreException, JSONException {
        JSONArray resolvers = new JSONArray();
        for (String resolver : TunSpec.INSTANCE.getRESOLVERS()) {
            resolvers.put(resolver);
        }
        call("core.start", new JSONObject().put("resolvers", resolvers).put("ipv6", ipv6));
    }

    public void stop() {
        try {
            call("core.stop", new JSONObject());
        } catch (Throwable unused) {
        }
    }

    /** Picks the fastest reachable transport; null when none answered. */
    public Selected select(List<Transport> candidates, int timeoutMs, int staggerMs) throws CoreException, JSONException {
        JSONArray arr = new JSONArray();
        for (Transport transport : candidates) {
            arr.put(transport.toJson());
        }
        JSONObject data = call("core.select", new JSONObject()
                .put("candidates", arr)
                .put("timeoutMs", timeoutMs)
                .put("staggerMs", staggerMs));
        String active = data.optString("active", null);
        if (active == null || active.isEmpty() || "null".equals(active)) {
            return null;
        }
        for (Transport transport : candidates) {
            if (transport.getKey().equals(active)) {
                return new Selected(transport, data.optLong("latencyMs", -1));
            }
        }
        return null;
    }

    /** End-to-end latency through the attached tunnel; throws when it failed. */
    public long check(int timeoutMs) throws CoreException, JSONException {
        JSONObject data = call("core.check", new JSONObject().put("timeoutMs", timeoutMs));
        long latency = data.optLong("latencyMs", -1);
        if (latency < 0) {
            throw new CoreException("UDP check failed");
        }
        return latency;
    }

    public void attachTun(int fd) throws CoreException, JSONException {
        call("core.attachTun", new JSONObject().put("fd", fd).put("mtu", TunSpec.MTU));
    }

    public void resetTun() throws CoreException {
        call("core.resetTun", new JSONObject());
    }

    /** Interrupts a select/check/warp.request call in flight. */
    public void interrupt() {
        try {
            call("core.interrupt", new JSONObject());
        } catch (Throwable unused) {
        }
    }

    public Traffic traffic() throws CoreException {
        JSONObject data = call("core.traffic", new JSONObject());
        Traffic traffic = new Traffic();
        traffic.udpUp = data.optLong("udpUp", 0);
        traffic.udpDown = data.optLong("udpDown", 0);
        traffic.directUp = data.optLong("directUp", 0);
        traffic.directDown = data.optLong("directDown", 0);
        return traffic;
    }

    /** Fresh Curve25519 keypair as {publicKey, privateKey} (base64). */
    public JSONObject warpKeypair() throws CoreException {
        return call("warp.keypair", new JSONObject());
    }

    /**
     * HTTP request performed by the core (so it leaves directly, bypassing
     * the tunnel). Reply: {status, route, body} with body a JSON string.
     */
    public JSONObject warpRequest(String method, String path, Map<String, String> headers, JSONObject body) throws CoreException, JSONException {
        JSONObject headersJson = new JSONObject();
        if (headers != null) {
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                headersJson.put(entry.getKey(), entry.getValue());
            }
        }
        JSONObject data = call("warp.request", new JSONObject()
                .put("method", method)
                .put("path", path)
                .put("headers", headersJson)
                .put("body", body == null ? "" : body.toString()));
        return data;
    }
}
