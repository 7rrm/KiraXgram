package com.tele.auravpn;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.SecureRandom;
import java.security.spec.ECGenParameterSpec;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Registers Cloudflare accounts through the native core's own HTTP channel
 * (warp.request), which always leaves directly:
 * <ul>
 *   <li>WARP: POST /v0a4005/reg with a fresh Curve25519 keypair.</li>
 *   <li>MASQUE: POST /v0a4471/reg (wireguard placeholder), then PATCH the
 *       registration with a real secp256r1 key and tunnel_type=masque.</li>
 * </ul>
 */
public final class WarpRegistrar {
    private static final String MASQUE_API = "/v0a4471/reg";
    private static final Map<String, String> MASQUE_HEADERS = new LinkedHashMap<>();

    static {
        MASQUE_HEADERS.put("User-Agent", "WARP for Android");
        MASQUE_HEADERS.put("CF-Client-Version", "a-6.35-4471");
        MASQUE_HEADERS.put("Content-Type", "application/json; charset=UTF-8");
    }

    private final Core core;
    private final Supplier<Instant> now;

    public WarpRegistrar(Core core) {
        this(core, Instant::now);
    }

    public WarpRegistrar(Core core, Supplier<Instant> now) {
        this.core = core;
        this.now = now;
    }

    public WarpAccount registerWarp() throws RegistrationException {
        JSONObject keypair;
        try {
            keypair = this.core.call("warp.keypair", new JSONObject());
        } catch (CoreException e) {
            throw new RegistrationException("Could not reach Cloudflare WARP: " + e.getMessage(), e);
        }
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("User-Agent", "insomnia/13.0.2");
        headers.put("Content-Type", "application/json");
        JSONObject body;
        try {
            body = new JSONObject()
                    .put("install_id", "")
                    .put("fcm_token", "")
                    .put("tos", this.now.get().toString())
                    .put("type", "Android")
                    .put("model", "PC")
                    .put("locale", "en_US")
                    .put("warp_enabled", true)
                    .put("key", keypair.optString("publicKey", ""));
        } catch (JSONException e) {
            throw new RegistrationException("Unexpected response from Cloudflare WARP", e);
        }
        JSONObject config = request("POST", "/v0a4005/reg", headers, body).optJSONObject("config");
        if (config == null) {
            throw new RegistrationException("Unexpected response from Cloudflare WARP");
        }
        try {
            JSONObject peer = config.getJSONArray("peers").getJSONObject(0);
            String privateKey = keypair.getString("privateKey");
            String peerPublicKey = peer.getString("public_key");
            String ipv6 = config.getJSONObject("interface").getJSONObject("addresses").getString("v6");
            return new WarpAccount(privateKey, peerPublicKey, ipv6, offeredEndpoints(peer.getJSONObject("endpoint"), 2408));
        } catch (JSONException e) {
            throw new RegistrationException("Unexpected response from Cloudflare WARP", e);
        }
    }

    public MasqueAccount registerMasque() throws RegistrationException {
        SecureRandom secureRandom = new SecureRandom();
        Map<String, String> headers = new LinkedHashMap<>(MASQUE_HEADERS);
        byte[] keyBytes = new byte[32];
        secureRandom.nextBytes(keyBytes);
        byte[] serial = new byte[8];
        secureRandom.nextBytes(serial);
        StringBuilder serialHex = new StringBuilder();
        for (byte b : serial) {
            serialHex.append(String.format("%02x", b));
        }
        JSONObject body;
        try {
            body = new JSONObject()
                    .put("key", Base64.getEncoder().encodeToString(keyBytes))
                    .put("install_id", "")
                    .put("fcm_token", "")
                    .put("tos", this.now.get().toString())
                    .put("model", "PC")
                    .put("serial_number", serialHex.toString())
                    .put("os_version", "")
                    .put("key_type", "curve25519")
                    .put("tunnel_type", "wireguard")
                    .put("locale", "en_US");
        } catch (JSONException e) {
            throw new RegistrationException("Unexpected response from Cloudflare WARP", e);
        }
        JSONObject registered = request("POST", MASQUE_API, headers, body);
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
            generator.initialize(new ECGenParameterSpec("secp256r1"), secureRandom);
            KeyPair keyPair = generator.generateKeyPair();
            String id = registered.getString("id");
            String token = registered.getString("token");
            Map<String, String> patchHeaders = new LinkedHashMap<>(headers);
            patchHeaders.put("Authorization", "Bearer " + token);
            JSONObject patchBody = new JSONObject()
                    .put("key", Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded()))
                    .put("key_type", "secp256r1")
                    .put("tunnel_type", "masque");
            JSONObject config = request("PATCH", MASQUE_API + "/" + id, patchHeaders, patchBody).optJSONObject("config");
            if (config == null) {
                throw new RegistrationException("Unexpected response from Cloudflare WARP");
            }
            JSONObject addresses = config.getJSONObject("interface").getJSONObject("addresses");
            JSONObject peer = config.getJSONArray("peers").getJSONObject(0);
            String privateKey = Base64.getEncoder().encodeToString(keyPair.getPrivate().getEncoded());
            String peerPublicKey = base64Key(peer.getString("public_key"));
            return new MasqueAccount(privateKey, peerPublicKey, addresses.getString("v4"), addresses.getString("v6"), offeredEndpoints(peer.getJSONObject("endpoint"), 443));
        } catch (RegistrationException e) {
            throw e;
        } catch (Exception e) {
            throw new RegistrationException("Unexpected response from Cloudflare WARP", e);
        }
    }

    private JSONObject request(String method, String path, Map<String, String> headers, JSONObject body) throws RegistrationException {
        JSONObject data;
        try {
            JSONObject headersJson = new JSONObject();
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                headersJson.put(entry.getKey(), entry.getValue());
            }
            data = this.core.call("warp.request", new JSONObject()
                    .put("method", method)
                    .put("path", path)
                    .put("headers", headersJson)
                    .put("body", body.toString()));
        } catch (CoreException e) {
            throw new RegistrationException("Could not reach Cloudflare WARP: " + e.getMessage(), e);
        } catch (JSONException e) {
            throw new RegistrationException("Unexpected response from Cloudflare WARP", e);
        }
        int status = data.optInt("status", 0);
        if (status != 200) {
            throw new RegistrationException("WARP registration failed (HTTP " + status + ")");
        }
        this.core.log("WARP API reached (" + data.optString("route", "") + ")");
        try {
            return new JSONObject(data.getString("body"));
        } catch (JSONException e) {
            throw new RegistrationException("Unexpected response from Cloudflare WARP", e);
        }
    }

    /** Strips PEM armor (----- lines) and joins the base64 body. */
    static String base64Key(String key) {
        StringBuilder out = new StringBuilder();
        for (String line : key.split("\\R")) {
            if (!line.startsWith("-----")) {
                out.append(line.trim());
            }
        }
        return out.toString();
    }

    /**
     * Expands an endpoint object {v4, v6, ports} into "addr:port" strings.
     * IPv6 addresses keep their brackets; the last colon splits host/port,
     * so the host part is taken before the final colon.
     */
    static List<String> offeredEndpoints(JSONObject endpoint, int defaultPort) {
        List<Integer> ports = new ArrayList<>();
        JSONArray portsJson = endpoint.optJSONArray("ports");
        if (portsJson != null && portsJson.length() > 0) {
            for (int i = 0; i < portsJson.length(); i++) {
                ports.add(portsJson.optInt(i, defaultPort));
            }
        } else {
            ports.add(defaultPort);
        }
        List<String> addresses = new ArrayList<>();
        String v4 = endpoint.optString("v4", null);
        String v6 = endpoint.optString("v6", null);
        if (v4 != null && v4.contains(":")) {
            addresses.add(v4);
        }
        if (v6 != null && v6.contains(":")) {
            addresses.add(v6);
        }
        List<String> out = new ArrayList<>();
        for (String address : addresses) {
            String host = address.substring(0, address.lastIndexOf(':'));
            for (int port : ports) {
                out.add(host + ":" + port);
            }
        }
        return out;
    }
}
