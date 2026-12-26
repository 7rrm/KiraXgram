package com.tele.auravpn;

import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Builds the candidate Xray outbounds for each family. WARP prefers the
 * UDP-noise-obfuscated WireGuard variants; MASQUE prefers plain, then
 * obfuscated. Endpoint order comes from registration.
 */
public final class Transports {
    public static final Transports INSTANCE = new Transports();
    private static final String MASQUE_SNI = "speed.cloudflare.com";

    private Transports() {
    }

    public List<Transport> warp(WarpAccount account) throws JSONException {
        List<String> v6 = new ArrayList<>();
        List<String> v4 = new ArrayList<>();
        for (String endpoint : account.getEndpoints()) {
            if (endpoint.startsWith("[")) {
                v6.add(endpoint);
            } else {
                v4.add(endpoint);
            }
        }
        List<Transport> out = new ArrayList<>();
        for (String endpoint : v4.subList(0, Math.min(8, v4.size()))) {
            out.add(wireGuard(account, endpoint, true));
        }
        for (String endpoint : v4.subList(0, Math.min(2, v4.size()))) {
            out.add(wireGuard(account, endpoint, false));
        }
        for (String endpoint : v6.subList(0, Math.min(1, v6.size()))) {
            out.add(wireGuard(account, endpoint, true));
        }
        return out;
    }

    public List<Transport> masqueH3(MasqueAccount account) throws JSONException {
        List<String> v4 = new ArrayList<>();
        for (String endpoint : account.getEndpoints()) {
            if (!endpoint.startsWith("[")) {
                v4.add(endpoint);
            }
        }
        List<Transport> out = new ArrayList<>();
        for (String endpoint : v4.subList(0, Math.min(6, v4.size()))) {
            out.add(masque(account, endpoint, true, false));
        }
        for (String endpoint : v4.subList(0, Math.min(2, v4.size()))) {
            out.add(masque(account, endpoint, true, true));
        }
        return out;
    }

    public List<Transport> masqueH2(MasqueAccount account) throws JSONException {
        List<String> v4 = new ArrayList<>();
        for (String endpoint : account.getEndpoints()) {
            if (!endpoint.startsWith("[")) {
                v4.add(endpoint);
            }
        }
        List<Transport> out = new ArrayList<>();
        for (String endpoint : v4.subList(0, Math.min(4, v4.size()))) {
            out.add(masque(account, endpoint, false, false));
        }
        for (String endpoint : v4.subList(0, Math.min(2, v4.size()))) {
            out.add(masque(account, endpoint, false, true));
        }
        return out;
    }

    private Transport wireGuard(WarpAccount account, String endpoint, boolean noise) throws JSONException {
        JSONObject outbound = new JSONObject()
                .put("protocol", "wireguard")
                .put("settings", new JSONObject()
                        .put("noKernelTun", true)
                        .put("secretKey", account.getPrivateKey())
                        .put("address", new JSONArray().put("172.16.0.2/32").put(account.getIpv6() + "/128"))
                        .put("mtu", TunSpec.MTU)
                        .put("reserved", new JSONArray().put(0).put(0).put(0))
                        .put("peers", new JSONArray().put(new JSONObject()
                                .put("endpoint", endpoint)
                                .put("publicKey", account.getPeerPublicKey()))));
        if (noise) {
            outbound.put("streamSettings", new JSONObject().put("finalmask", udpNoise()));
        }
        return new Transport(Family.WARP, endpoint, noise ? "noise" : "plain", outbound);
    }

    private Transport masque(MasqueAccount account, String endpoint, boolean h3, boolean obfuscated) throws JSONException {
        JSONObject stream = new JSONObject()
                .put("network", "masque")
                .put("masqueSettings", new JSONObject()
                        .put("warp", new JSONObject()
                                .put("privateKey", account.getPrivateKey())
                                .put("publicKey", account.getPeerPublicKey())
                                .put("address", new JSONArray().put(account.getIpv4()).put(account.getIpv6())))
                        .put("xmux", new JSONObject()
                                .put("maxConnections", 1)
                                .put("hMaxReusableSecs", "1800-3000")
                                .put("hKeepAlivePeriod", -1)))
                .put("security", "tls");
        JSONObject tls = new JSONObject()
                .put("serverName", MASQUE_SNI)
                .put("alpn", new JSONArray().put(h3 ? "h3" : "h2"));
        if (!h3) {
            tls.put("fingerprint", "chrome");
        }
        stream.put("tlsSettings", tls);
        if (obfuscated) {
            stream.put("finalmask", h3 ? udpNoise() : tlsFragment());
        }
        String host = endpoint.substring(0, endpoint.lastIndexOf(':'));
        if (host.startsWith("[") && host.endsWith("]")) {
            host = host.substring(1, host.length() - 1);
        }
        int port = Integer.parseInt(endpoint.substring(endpoint.lastIndexOf(':') + 1));
        JSONObject outbound = new JSONObject()
                .put("protocol", "masque")
                .put("settings", new JSONObject().put("address", host).put("port", port))
                .put("streamSettings", stream);
        return new Transport(h3 ? Family.MASQUE_H3 : Family.MASQUE_H2, endpoint, obfuscated ? "hidden" : "plain", outbound);
    }

    private JSONObject udpNoise() throws JSONException {
        JSONArray noise = new JSONArray()
                .put(new JSONObject().put("type", "exp").put("packet", "<b 0x123401000001000000000000076578616d706c6503636f6d0000010001>").put("delay", "0"));
        for (int i = 0; i < 4; i++) {
            noise.put(new JSONObject().put("rand", "40-70").put("randRange", "0-255").put("delay", "0"));
        }
        return new JSONObject().put("udp", new JSONArray().put(new JSONObject()
                .put("type", "noise")
                .put("settings", new JSONObject().put("reset", "30-60").put("noise", noise))));
    }

    private JSONObject tlsFragment() throws JSONException {
        return new JSONObject().put("tcp", new JSONArray().put(new JSONObject()
                .put("type", "fragment")
                .put("settings", new JSONObject()
                        .put("packets", "tlshello")
                        .put("lengths", new JSONArray().put("100-200"))
                        .put("delays", new JSONArray().put("0")))));
    }
}
