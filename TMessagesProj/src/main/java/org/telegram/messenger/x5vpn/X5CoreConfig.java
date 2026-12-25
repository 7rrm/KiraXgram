package org.telegram.messenger.x5vpn;

import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Generates the sing-box config handed to {@code HiddifyCoreKt.start(path, content)}.
 *
 * <p>Shape (verified against the pinned engine, {@code hiddify-sing-box@21f051b4}):
 * <ul>
 *   <li>a {@code tun} inbound — the interface itself is created by the app in
 *       {@link X5CorePlatform#openTun}, so {@code auto_route} and {@code strict_route} stay off;</li>
 *   <li>a {@code warp} <b>endpoint</b> (not an outbound): in this fork the WARP/MASQUE transport is an
 *       endpoint whose {@code profile} carries the Cloudflare account. Leaving the profile empty makes
 *       the core register a free WARP account on the device — {@code v2/config/warp.go:140} calls
 *       {@code warp.CreateIdentityOnly(license)} and {@code common/cloudflare/api.go:198} holds
 *       {@code EnrollKey} for the MASQUE variant. So no Cloudflare HTTP call is written here.</li>
 * </ul>
 *
 * <p>If the user stores a full config in {@code x5_vpn/custom_config}, that is used verbatim: the
 * engine schema is strict and this lets a hand-written config unblock a release without a code change.
 */
final class X5CoreConfig {

    static final String TUN_TAG = "tun-in";
    static final String WARP_TAG = "WARP";

    private X5CoreConfig() {}

    static String build(String license, String detour, boolean preferMasque, List<String> extraDns) {
        try {
            JSONObject root = new JSONObject();

            JSONObject log = new JSONObject();
            log.put("level", "info");
            log.put("timestamp", true);
            root.put("log", log);

            JSONArray dnsServers = new JSONArray();
            JSONObject cf = new JSONObject();
            cf.put("tag", "cloudflare");
            cf.put("address", "1.1.1.1");
            cf.put("strategy", "ipv4_only");
            if (TextUtils.isEmpty(detour)) {
                cf.put("detour", WARP_TAG); // resolution leaves through the tunnel too
            }
            dnsServers.put(cf);
            JSONObject gg = new JSONObject();
            gg.put("tag", "google");
            gg.put("address", "8.8.8.8");
            gg.put("strategy", "ipv4_only");
            gg.put("detour", WARP_TAG);
            dnsServers.put(gg);
            for (String d : extraDns) {
                JSONObject e = new JSONObject();
                e.put("tag", "custom-" + dnsServers.length());
                e.put("address", d);
                dnsServers.put(e);
            }
            JSONObject dns = new JSONObject();
            dns.put("servers", dnsServers);
            root.put("dns", dns);

            JSONObject tun = new JSONObject();
            tun.put("type", "tun");
            tun.put("tag", TUN_TAG);
            tun.put("inet4_address", new JSONArray().put("10.111.222.1/30"));
            tun.put("inet6_address", new JSONArray().put("fd6e:a75c:9d1f::1/126"));
            tun.put("mtu", 1280);
            tun.put("auto_route", false);   // the app builds the interface, not the core
            tun.put("strict_route", false); // never device-wide
            tun.put("sniff", true);
            JSONObject platform = new JSONObject();
            platform.put("http_proxy_enabled", false);
            tun.put("platform", platform);
            JSONArray inbounds = new JSONArray();
            inbounds.put(tun);
            root.put("inbounds", inbounds);

            JSONObject warp = new JSONObject();
            warp.put("type", "warp");
            warp.put("tag", WARP_TAG);
            // A 26-character WARP license, if the user pasted one; otherwise the core registers a
            // free account locally and stores it under this identifier.
            warp.put("unique_identifier", TextUtils.isEmpty(license) ? "x5gram" : license);
            JSONObject profile = new JSONObject();
            if (!TextUtils.isEmpty(detour)) {
                profile.put("detour", detour);
            }
            warp.put("profile", profile);
            warp.put("mtu", 1280);
            warp.put("noise", "dns-google"); // keeps the first WireGuard handshake from looking plain
            if (preferMasque) {
                warp.put("type", "warp");
                warp.put("address", new JSONArray().put("172.16.0.2/32"));
            }
            JSONArray endpoints = new JSONArray();
            endpoints.put(warp);
            root.put("endpoints", endpoints);

            JSONObject route = new JSONObject();
            route.put("final", WARP_TAG);
            route.put("auto_detect_interface", false);
            route.put("override_android_vpn", false);
            root.put("route", route);

            return root.toString(2);
        } catch (Exception e) {
            return null;
        }
    }

    static List<String> emptyList() {
        return new ArrayList<>();
    }
}
