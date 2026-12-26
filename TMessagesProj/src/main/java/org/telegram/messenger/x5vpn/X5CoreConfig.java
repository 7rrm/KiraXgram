package org.telegram.messenger.x5vpn;

import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Generates the sing-box config handed to {@code HiddifyCoreKt.start(path, content)}.
 *
 * <p><b>Why this file was rewritten.</b> The first release shipped the legacy DNS shape
 * ({@code {"address":"1.1.1.1","strategy":"ipv4_only"}}) and the engine refused to start with
 * "dns.servers[0]: legacy DNS server formats are deprecated in sing-box 1.12.0 and removed in
 * sing-box 1.14.0". That is not a warning: at the pinned commit
 * ({@code hiddify-sing-box@21f051b4}, {@code option/dns.go}) {@code DNSServerOptions.UnmarshalJSONContext}
 * returns that error whenever {@code type} is empty or {@code "legacy"}. Every server below therefore
 * carries an explicit transport {@code type}, and the address lives in {@code server}/{@code server_port}
 * with the path in {@code path} — the shape {@code constant/dns.go} defines at v1.12.0.
 *
 * <p><b>Why rules instead of a group.</b> WARP registration itself needs to resolve
 * {@code api.cloudflareclient.com}. If the only resolver went <i>through</i> WARP the core would wait
 * for a tunnel that its own DNS was supposed to bring up. The obvious fix — a {@code group} server
 * with a fallback — is not available: {@code group} is a fork addition ({@code constant/dns.go:35} at
 * the pin, absent from upstream sing-box v1.12.0/v1.13.0), and this app should not need a fork to
 * resolve names. The types used here — {@code https}, {@code udp}, {@code local} — exist in both.
 * So the final target is plain DoH and the bootstrap names are pinned to the device resolver by
 * {@code dns.rules}. No loop is possible: {@code X5CorePlatform.autoDetectInterfaceControl} calls
 * {@code VpnService.protect} on every socket the core opens, so the core's own traffic bypasses the
 * tunnel it created.
 *
 * <p>Endpoint choice: {@code type:"warp"} — at this commit the WARP/MASQUE transport is an
 * <i>endpoint</i> whose profile carries the Cloudflare account; with an empty profile the core
 * registers a free account on the device ({@code v2/config/warp.go:140} →
 * {@code warp.CreateIdentityOnly}, {@code common/cloudflare/api.go:198} → {@code EnrollKey}). No
 * Cloudflare call is written in Java, and no key material is generated here.
 *
 * <p>Anything the user pastes into {@code x5_vpn/custom_config} wins verbatim.
 *
 * <p><b>Read this before changing the file.</b> The document built here is a <i>profile</i>, not the
 * running configuration: the core reads it as sing-box options ({@code ReadSingOptions}), keeps its
 * {@code endpoints} and {@code outbounds}, and generates the inbounds, the DNS and the route from its
 * own {@code HiddifyOptions} — see {@code config.BuildConfig} at the pin. So the tunnel is requested
 * through {@link #hiddifySettings()}, and the parts of this document that the core replaces are
 * marked where they stand.
 */
final class X5CoreConfig {

    static final String TUN_TAG = "tun-in";
    static final String WARP_TAG = "WARP";

    /** The core's cache key for the WARP account. Not 26 chars — see hiddifySettings(). */
    static final String WARP_ID = "x5-warp-account";

    private X5CoreConfig() {}

    static String build(String license, String detour, boolean preferMasque, List<String> extraDns) {
        try {
            JSONObject root = new JSONObject();

            JSONObject log = new JSONObject();
            log.put("level", "info");
            log.put("timestamp", true);
            root.put("log", log);

            // --- dns, new format -------------------------------------------------------------
            JSONArray servers = new JSONArray();

            JSONObject cf = new JSONObject();
            cf.put("tag", "cf-doh");
            cf.put("type", "https");          // required: empty or "legacy" is rejected outright
            cf.put("server", "1.1.1.1");
            cf.put("path", "/dns-query");
            cf.put("detour", WARP_TAG);        // resolution leaves through the tunnel
            // Only one DoH is named as the target. A second server no rule points at is decoration,
            // not redundancy — the fallback that matters is "device" below, reached by rules.
            servers.put(cf);

            JSONObject local = new JSONObject();
            local.put("tag", "device");
            local.put("type", "local");        // the OS resolver: no detour, used to bootstrap WARP
            servers.put(local);

            String customTag = null;
            int extraIndex = 0;
            for (String d : extraDns) {
                // Stable tags: the final target below has to name the same tag the server got, and
                // an index derived from the array length drifts the moment another server is added.
                String tag = customTag == null ? "x5-custom" : "x5-custom-" + (extraIndex + 2);
                if (customTag == null) customTag = tag;
                extraIndex++;
                JSONObject e = new JSONObject();
                e.put("tag", tag);
                e.put("type", "udp");
                e.put("server", d);
                e.put("server_port", 53);
                servers.put(e);
            }

            String target = customTag != null ? customTag : "cf-doh";
            JSONArray rules = new JSONArray();
            // Bootstrap first: the WARP handshake must resolve without a tunnel to hide behind.
            rules.put(domainRule(new String[]{
                    "api.cloudflareclient.com", "engage.cloudflareclient.com", "reg.cloudflareclient.com"},
                    "device"));
            // Local names must not be sent to a public resolver.
            rules.put(domainSuffixRule(new String[]{".local", ".lan", ".internal", ".home.arpa"}, "device"));
            // Android's connectivity probes: answering them through the tunnel makes the OS think the
            // network changed and tear the VPN down.
            rules.put(domainRule(new String[]{
                    "connectivitycheck.gstatic.com", "clients3.google.com", "play.googleapis.com"}, "device"));

            if (customTag != null) {
                // A resolver the user named wins for everything else: whoever writes down a server
                // does so because Cloudflare's is unreachable from where they are. The DoH hosts keep
                // their own route so they never depend on the server that is being bypassed.
                rules.put(domainRule(new String[]{"one.one.one.one", "dns.google"}, customTag));
            }

            JSONObject dns = new JSONObject();
            dns.put("servers", servers);
            dns.put("rules", rules);
            dns.put("final", target);
            dns.put("disable_expire", true);
            root.put("dns", dns);

            // No "inbounds" here, and that is deliberate. Until this line existed, the app wrote a
            // tun inbound of its own and the core threw it away: config.BuildConfig takes the
            // profile's inbounds only when enable-full-config is on (v2/config/builder.go:113), which
            // it is not, so the core built its own inbounds from its options instead — none of them a
            // tunnel, because enable-tun was off (see hiddifySettings()). The TUN is the core's to
            // create now: setInbound adds it with auto_route true and the platform interface attached
            // (v2/config/builder.go:671-726), which is what makes X5CorePlatform.openTun get called
            // at all. That is the arrangement the official Hiddify app uses, and the one Aura's VPN
            // has had from the start.

            // --- WARP endpoint ----------------------------------------------------------------
            JSONObject warp = new JSONObject();
            warp.put("type", "warp");
            warp.put("tag", WARP_TAG);
            // Verified against the pinned engine (option/wireguard.go at hiddify-sing-box
            // @21f051b4): WARPEndpointOptions has "unique_identifier" (the device identity the free
            // account is registered under) and "profile" whose WARPProfile has "license". The first
            // release put a WARP+ key into unique_identifier — the register call then treats a license
            // string as a device name and the upgrade is silently lost.
            warp.put("unique_identifier", "x5gram");
            JSONObject profile = new JSONObject();
            if (!TextUtils.isEmpty(license)) {
                profile.put("license", license);  // a 26-character WARP+ key, or nothing at all
            }
            if (!TextUtils.isEmpty(detour)) {
                profile.put("detour", detour); // WARP behind the user's own proxy, if they set one
            }
            warp.put("profile", profile);
            warp.put("mtu", 1280);
            // "auto" is the endpoint's own probe: the pinned option says the mode is
            // "wg", "awg", "masque", or "auto" (the fastest that answers), and leaving it empty
            // follows the masque/awg blocks. On a network where plain WireGuard UDP to Cloudflare
            // is dropped, an empty mode gives a tunnel that opens and carries nothing — which is
            // what happened on the phone. "auto" is also what makes the app behave like Aura's:
            // it keeps trying transports until one answers.
            warp.put("mode", "auto");
            JSONArray endpoints = new JSONArray();
            endpoints.put(warp);
            root.put("endpoints", endpoints);

            // The tunnel itself is an endpoint, and a route rule may target an endpoint by its tag
            // (sing-box 1.15 migration docs, "Migrate WireGuard allowed IPs": an endpoint tagged
            // "wg-ep" is addressed by "outbound": "wg-ep"). These two are kept out of the traffic
            // path and give the config the tags a detour can name later — "WARP" is not a fallback,
            // so a user who sees DNS work and traffic stall knows the endpoint is what failed.
            JSONArray outbounds = new JSONArray();
            outbounds.put(new JSONObject().put("type", "direct").put("tag", "direct"));
            outbounds.put(new JSONObject().put("type", "block").put("tag", "block"));
            root.put("outbounds", outbounds);

            // Kept for a user who pastes a full config of their own (custom_config below wins
            // verbatim) and for readability; with the core's own builder these two sections are
            // replaced by what it generates from the same profile, so nothing here decides routing.
            JSONObject route = new JSONObject();
            // Port 53 captured by the tunnel must be answered by the core — that is what makes the
            // dns.rules above decide anything. Without the hijack the query is simply forwarded
            // through WARP to whatever address the app chose and the rules are dead weight.
            // "hijack-dns" is the current action name (constant/rule.go: RuleActionTypeHijackDNS).
            JSONArray dnsRules = new JSONArray();
            dnsRules.put(new JSONObject().put("inbound", TUN_TAG)
                    .put("network", "udp").put("port", 53).put("action", "hijack-dns"));
            dnsRules.put(new JSONObject().put("inbound", TUN_TAG)
                    .put("network", "tcp").put("port", 53).put("action", "hijack-dns"));
            route.put("rules", dnsRules);
            route.put("final", WARP_TAG);
            route.put("auto_detect_interface", false);
            root.put("route", route);

            return root.toString(2);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * The core's own options — the document the official Hiddify app sends to
     * {@code ChangeHiddifySettings} between setup and start, which this app sends through the
     * {@code changeHiddifySettings} export of the patched AAR (see
     * {@code core-aar/ffi/x5_hiddify_settings.go} in this repository).
     *
     * <p><b>{@code enable-tun} is the whole point of this method.</b> The keys of this document are
     * the fields of {@code config.HiddifyOptions}, and its {@code InboundOptions}/{@code DNSOptions}/
     * {@code RouteOptions} are embedded without a JSON tag, so their keys sit at the root of the
     * document ({@code {"enable-tun":true}}, not {@code {"inbound_options":{"enable-tun":true}}}) —
     * verified against a test of the pinned core itself:
     * <pre>v2/hcore/adminbgservice/kill_switch_test.go:78
     *  killSwitchOn = `{"kill-switch":true,"kill-switch-allow-lan":false,"kill-switch-firewall":true,"enable-tun":true}`</pre>
     *
     * <p>Nothing else is switched on here that the user did not ask for: no system proxy, no LAN
     * sharing, no local port (VPN mode closes it by itself — {@code localPortOpen}), no fake DNS, no
     * ad blocking, and no kill switch. A kill switch that misfires takes the device offline, and the
     * tunnel has not yet been proven on a phone; when it has, it can be offered as its own switch.
     */
    static String hiddifySettings(X5WarpAccount account) {
        try {
            JSONObject o = new JSONObject();
            o.put("enable-tun", true);   // without this the core never asks for a tunnel
            o.put("log-level", "info");  // the reason a start failed lands in stderr0.log
            o.put("mtu", 1280);          // WireGuard's own MTU, so nothing has to fragment

            // ---------------------------------------------------------------- what Aura really does
            //
            // This block used to contain a split I invented: "default-outbound":"direct" plus a rule
            // sending UDP to the proxy, so messaging stayed direct and only calls took WARP. Her
            // screenshot of #14 (13:15) is the measurement that killed it: the row read
            // "no UDP answer through the tunnel in 4999 ms" while Telegram itself sat on
            // "يتم الاتصال بالخادم" — the tunnel was open, UDP did not cross it, and messaging was
            // stuck anyway. Re-reading Aura showed why the split was never part of the design:
            //
            //   * Aura's tunnel captures its OWN package. AuraVpnService.java:95-100 hands
            //     getPackageName() to TunnelGate, and its targetStatus lambda returns
            //     TargetStatus.READY unconditionally — the "app to capture" is itself, not another
            //     Telegram (TargetUnavailable at TunnelGate.java:38-40 only fires when establish()
            //     throws). So in Aura the MTProxy connection runs INSIDE the tunnel, over WARP.
            //     That is what she described: with the VPN on, the proxy still works.
            //   * Separation, where Aura has any, is per TRANSPORT and per DESTINATION, not per
            //     protocol: Transports.java picks WG/MASQUE families, and Core.protectWith
            //     (Core.java, Protector.protect) keeps the core's own upstream out of the tunnel it
            //     created — the same thing X5CorePlatform.protect() already does here.
            //
            // So the engine's own routing is left alone: warp.enable + warp.mode "auto". The core
            // registers WARP itself (v2/config/warp.go:130 GenerateWarpInfo, :159
            // getOrGenerateWarpLocallyIfNeeded) and auto turns MASQUE on with a data check
            // (:294-303: options.MASQUE = {Enabled:true, DataCheck:{Enabled:true}, StallTimeout:...}).
            // What must not be routed through a dead tunnel is the proxy's own address, and that is
            // done where it actually belongs — on the VPN interface's route table, in
            // X5CorePlatform.openTun — so no WARP state can ever take messaging down with it.
            JSONObject warp = new JSONObject();
            warp.put("enable", true);
            warp.put("mode", "auto");

            // Two ways to stop re-registering a Cloudflare device on every press of "connect", and both
            // come from the same branch of the engine (v2/config/warp.go:159-184):
            //
            //   if o.WireguardConfig.PrivateKey != "" { return o.WireguardConfig }        // skip
            //   dbWarpOptions, err := table.Get[WarpOptions](o.Id)                         // cache hit
            //   if err == nil && dbWarpOptions.WireguardConfig.PrivateKey != "" { return }  // skip
            //   ... GenerateWarpInfo(...) ; table.UpdateInsert(o)                           // register
            //
            // "id" is the cache key of the core's own database (its base path is
            // noBackupFilesDir/x5vpn, X5VpnService:91, so it survives reboots and updates). It must not
            // be 26 characters and must not have '_' at index 2, because the same function reads a
            // 26-char id as a WARP license key (warp.go:167-172) and would send it as one.
            warp.put("id", WARP_ID);
            if (X5WarpAccount.usable(account)) {
                // Our own copy of the account, in the spelling the Go struct uses
                // (v2/config/warp_account.go:12-18: "private-key", "peer-public-key",
                // "local-address-ipv4", "local-address-ipv6" - NOT the proto's underscores). With a
                // private key present the first branch applies and no registration happens at all.
                JSONObject wg = account.toEngineConfig();
                if (wg != null) {
                    warp.put("wireguardConfig", wg);
                }
            }
            o.put("warp", warp);

            return o.toString();
        } catch (Exception e) {
            return "{\"enable-tun\":true}";
        }
    }

    private static JSONObject domainRule(String[] domains, String server) throws JSONException {
        JSONArray arr = new JSONArray();
        for (String d : domains) arr.put(d);
        return new JSONObject().put("domain", arr)
                .put("action", "route").put("server", server);
    }

    private static JSONObject domainSuffixRule(String[] suffixes, String server) throws JSONException {
        JSONArray arr = new JSONArray();
        for (String d : suffixes) arr.put(d);
        return new JSONObject().put("domain_suffix", arr)
                .put("action", "route").put("server", server);
    }

    static List<String> emptyList() {
        return new ArrayList<>();
    }
}
